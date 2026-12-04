package com.example.concertx.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.R
import com.example.concertx.data.model.TransactionItem
import com.example.concertx.databinding.ItemTransactionBinding
import com.example.concertx.ui.components.QuantityStepperBinder
import com.example.concertx.ui.components.SignalPlateDrawable
import com.example.concertx.util.Formatters

private const val LARGE_FONT_SCALE = 1.5f

class TransactionAdapter(
    private val onUpdateClick: (TransactionItem, String) -> Unit,
    private val onDeleteClick: (TransactionItem) -> Unit,
) : ListAdapter<TransactionItem, TransactionAdapter.TransactionViewHolder>(DiffCallback) {

    private val draftTexts = mutableMapOf<Long, String>()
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
        draftTexts.remove(transactionId)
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

        private val stepperLayout = binding.stepperContainer.tilStepper
        private val stepperBinder = QuantityStepperBinder(stepperLayout)

        init {
            stepperLayout.isErrorEnabled = true

            if (binding.root.resources.configuration.fontScale >= LARGE_FONT_SCALE) {
                stackLargeFontLayout()
            }
        }

        fun bind(item: TransactionItem) {
            binding.tvTrxTitle.text = item.title
            binding.tvTrxLocation.text = "${item.venue}$LOCATION_SEPARATOR${item.city}"
            binding.tvTrxDate.text = Formatters.dateList(item.date)

            val isPast = Formatters.isPast(item.date)
            binding.tvTrxChipPast.visibility = if (isPast) View.VISIBLE else View.GONE

            binding.ivTrxThumb.setPoster(item.image)

            bindSavedPlate(item, isPast)
            bindStepper(item)

            binding.btnUpdateQuantity.setOnClickListener {
                onUpdateClick(item, stepperBinder.currentText())
            }

            binding.btnDelete.setOnClickListener {
                onDeleteClick(item)
            }
        }

        private fun stackLargeFontLayout() {
            val spacing = binding.root.resources.getDimensionPixelSize(R.dimen.space_8)

            binding.layoutTrxHeader.orientation = LinearLayout.VERTICAL
            binding.layoutTrxInfo.layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = spacing
            }
            binding.layoutSavedPlate.orientation = LinearLayout.VERTICAL
            binding.tvSavedLabel.layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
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
                val radius = context.resources.getDimension(R.dimen.corner_small)

                binding.layoutSavedPlate.background = SignalPlateDrawable.create(
                    context,
                    topStartRadius = radius,
                    bottomRadius = radius,
                )
                binding.tvSavedLabel.setTextColor(
                    ContextCompat.getColor(context, R.color.cx_on_surface),
                )
                binding.tvSavedValue.setTextColor(
                    ContextCompat.getColor(context, R.color.cx_neon),
                )
            }
        }

        private fun bindStepper(item: TransactionItem) {
            val savedText = item.quantity.toString()
            val draftText = draftTexts[item.transactionId] ?: savedText

            stepperBinder.bind(draftText, maxQuantity = item.stock + item.quantity) { text ->
                draftTexts[item.transactionId] = text
                rowErrors.remove(item.transactionId)
                stepperLayout.error = null
                binding.btnUpdateQuantity.isEnabled = text != savedText
            }
            stepperLayout.error = rowErrors[item.transactionId]
            binding.btnUpdateQuantity.isEnabled = draftText != savedText
        }
    }
}
