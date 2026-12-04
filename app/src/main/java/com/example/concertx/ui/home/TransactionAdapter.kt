package com.example.concertx.ui.home

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.R
import com.example.concertx.data.model.TransactionItem
import com.example.concertx.databinding.ItemTransactionBinding
import com.example.concertx.ui.components.QuantityStepperBinder
import com.example.concertx.util.Formatters

class TransactionAdapter(
    private val onUpdateClick: (TransactionItem, Int) -> Unit,
    private val onDeleteClick: (TransactionItem) -> Unit
) : ListAdapter<TransactionItem, TransactionAdapter.TransactionViewHolder>(DiffCallback) {

    private val draftQuantities = mutableMapOf<Long, Int>()
    private val rowErrors = mutableMapOf<Long, String>()

    object DiffCallback : DiffUtil.ItemCallback<TransactionItem>() {
        override fun areItemsTheSame(oldItem: TransactionItem, newItem: TransactionItem): Boolean {
            return oldItem.transactionId == newItem.transactionId
        }

        override fun areContentsTheSame(oldItem: TransactionItem, newItem: TransactionItem): Boolean {
            return oldItem == newItem
        }
    }

    fun setRowError(transactionId: Long, error: String?) {
        if (error != null) {
            rowErrors[transactionId] = error
        } else {
            rowErrors.remove(transactionId)
        }
        val pos = currentList.indexOfFirst { it.transactionId == transactionId }
        if (pos != -1) {
            notifyItemChanged(pos)
        }
    }

    fun clearRowDraft(transactionId: Long) {
        draftQuantities.remove(transactionId)
        rowErrors.remove(transactionId)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val binding = ItemTransactionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return TransactionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class TransactionViewHolder(private val binding: ItemTransactionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private var stepperBinder: QuantityStepperBinder? = null

        fun bind(item: TransactionItem) {
            val context = binding.root.context

            binding.tvTrxTitle.text = item.title
            binding.tvTrxLocation.text = "${item.venue} · ${item.city}"
            binding.tvTrxDate.text = Formatters.dateList(item.date)

            val isPast = Formatters.isPast(item.date)
            binding.tvTrxChipPast.visibility = if (isPast) View.VISIBLE else View.GONE

            val resId = context.resources.getIdentifier(
                item.image,
                "drawable",
                context.packageName
            )
            if (resId != 0) {
                binding.ivTrxThumb.setImageResource(resId)
            } else {
                binding.ivTrxThumb.setImageResource(R.drawable.ic_poster_placeholder)
            }

            // Saved Quantity plate styling (Frame 12)
            binding.tvSavedValue.text = item.quantity.toString()
            if (isPast) {
                binding.layoutSavedPlate.setBackgroundResource(R.drawable.bg_past_saved)
                binding.tvSavedLabel.setTextColor(ContextCompat.getColor(context, R.color.cx_on_surface_variant))
                binding.tvSavedValue.setTextColor(ContextCompat.getColor(context, R.color.cx_on_surface))
            } else {
                binding.layoutSavedPlate.setBackgroundResource(R.drawable.bg_saved_plate_active)
                binding.tvSavedLabel.setTextColor(ContextCompat.getColor(context, R.color.cx_on_surface))
                binding.tvSavedValue.setTextColor(ContextCompat.getColor(context, R.color.cx_neon))
            }

            val currentDraft = draftQuantities[item.transactionId] ?: item.quantity

            // Stepper setup
            stepperBinder = QuantityStepperBinder(
                stepperLayout = binding.stepperContainer.tilStepper,
                maxStock = item.stock + item.quantity
            ) { newQty ->
                draftQuantities[item.transactionId] = newQty
                // Update button enabled only when draft differs from saved value (Frame 12 / RATIONALE)
                binding.btnUpdateQuantity.isEnabled = (newQty > 0 && newQty != item.quantity)

                // Clear inline error on edit
                if (rowErrors.containsKey(item.transactionId)) {
                    rowErrors.remove(item.transactionId)
                    binding.layoutErrorLine.visibility = View.INVISIBLE
                }
            }
            stepperBinder?.setValue(currentDraft)

            binding.btnUpdateQuantity.isEnabled = (currentDraft > 0 && currentDraft != item.quantity)

            // Inline Error display (Frame 12)
            val error = rowErrors[item.transactionId]
            if (!error.isNullOrEmpty()) {
                binding.tvStepperError.text = error
                binding.layoutErrorLine.visibility = View.VISIBLE
            } else {
                binding.layoutErrorLine.visibility = View.INVISIBLE
            }

            binding.btnUpdateQuantity.setOnClickListener {
                val qtyToUpdate = stepperBinder?.currentValue() ?: 0
                onUpdateClick(item, qtyToUpdate)
            }

            binding.btnDelete.setOnClickListener {
                onDeleteClick(item)
            }
        }
    }
}
