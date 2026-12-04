package com.example.concertx.ui.home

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
    private val onDeleteClick: (TransactionItem) -> Unit,
) : ListAdapter<TransactionItem, TransactionAdapter.TransactionViewHolder>(DiffCallback) {

    private val draftQuantities = mutableMapOf<Long, Int>()
    private val rowErrors = mutableMapOf<Long, String>()

    object DiffCallback : DiffUtil.ItemCallback<TransactionItem>() {
        override fun areItemsTheSame(oldItem: TransactionItem, newItem: TransactionItem): Boolean {
            return oldItem.transactionId == newItem.transactionId
        }

        override fun areContentsTheSame(
            oldItem: TransactionItem,
            newItem: TransactionItem,
        ): Boolean {
            return oldItem == newItem
        }
    }

    fun setRowError(transactionId: Long, error: String?) {
        if (error != null) {
            rowErrors[transactionId] = error
        } else {
            rowErrors.remove(transactionId)
        }

        val position = currentList.indexOfFirst { it.transactionId == transactionId }
        if (position != -1) {
            notifyItemChanged(position)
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
            false,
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
            binding.tvTrxTitle.text = item.title
            binding.tvTrxLocation.text = "${item.venue}$LOCATION_SEPARATOR${item.city}"
            binding.tvTrxDate.text = Formatters.dateList(item.date)

            val isPast = Formatters.isPast(item.date)
            binding.tvTrxChipPast.visibility = if (isPast) View.VISIBLE else View.GONE

            binding.ivTrxThumb.setPoster(item.image)

            bindSavedPlate(item, isPast)
            bindStepper(item)
            bindError(item)

            binding.btnUpdateQuantity.setOnClickListener {
                val quantityToUpdate = stepperBinder?.currentValue() ?: 0
                onUpdateClick(item, quantityToUpdate)
            }

            binding.btnDelete.setOnClickListener {
                onDeleteClick(item)
            }
        }

        private fun bindSavedPlate(item: TransactionItem, isPast: Boolean) {
            val context = binding.root.context

            binding.tvSavedValue.text = item.quantity.toString()
            if (isPast) {
                binding.layoutSavedPlate.setBackgroundResource(R.drawable.bg_past_saved)
                binding.tvSavedLabel.setTextColor(
                    ContextCompat.getColor(context, R.color.cx_on_surface_variant),
                )
                binding.tvSavedValue.setTextColor(
                    ContextCompat.getColor(context, R.color.cx_on_surface),
                )
            } else {
                binding.layoutSavedPlate.setBackgroundResource(R.drawable.bg_saved_plate_active)
                binding.tvSavedLabel.setTextColor(
                    ContextCompat.getColor(context, R.color.cx_on_surface),
                )
                binding.tvSavedValue.setTextColor(
                    ContextCompat.getColor(context, R.color.cx_neon),
                )
            }
        }

        private fun bindStepper(item: TransactionItem) {
            val currentDraft = draftQuantities[item.transactionId] ?: item.quantity

            stepperBinder = QuantityStepperBinder(
                stepperLayout = binding.stepperContainer.tilStepper,
                maxStock = item.stock + item.quantity,
            ) { newQuantity ->
                draftQuantities[item.transactionId] = newQuantity
                val isChanged = newQuantity > 0 && newQuantity != item.quantity
                binding.btnUpdateQuantity.isEnabled = isChanged

                if (rowErrors.containsKey(item.transactionId)) {
                    rowErrors.remove(item.transactionId)
                    binding.layoutErrorLine.visibility = View.INVISIBLE
                }
            }
            stepperBinder?.setValue(currentDraft)

            val isDraftChanged = currentDraft > 0 && currentDraft != item.quantity
            binding.btnUpdateQuantity.isEnabled = isDraftChanged
        }

        private fun bindError(item: TransactionItem) {
            val error = rowErrors[item.transactionId]
            if (!error.isNullOrEmpty()) {
                binding.tvStepperError.text = error
                binding.layoutErrorLine.visibility = View.VISIBLE
            } else {
                binding.layoutErrorLine.visibility = View.INVISIBLE
            }
        }
    }
}
