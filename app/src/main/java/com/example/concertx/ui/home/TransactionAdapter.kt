package com.example.concertx.ui.home

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView

import com.example.concertx.R
import com.example.concertx.data.model.TransactionItem
import com.example.concertx.databinding.ItemTransactionBinding
import com.example.concertx.ui.components.QuantityStepperBinder
import com.example.concertx.ui.components.SignalPlateDrawable
import com.example.concertx.util.Formatters
import com.example.concertx.util.setPoster

class TransactionAdapter(
    private val onUpdateClick: (TransactionItem, Int) -> Unit,
    private val onDeleteClick: (TransactionItem) -> Unit,
) : RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder>() {

    private var items: List<TransactionItem> = emptyList()

    @SuppressLint("NotifyDataSetChanged")
    fun updateItems(newItems: List<TransactionItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val binding = ItemTransactionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return TransactionViewHolder(binding, onUpdateClick, onDeleteClick)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int {
        return items.size
    }

    class TransactionViewHolder(
        private val binding: ItemTransactionBinding,
        private val onUpdateClick: (TransactionItem, Int) -> Unit,
        private val onDeleteClick: (TransactionItem) -> Unit,
    ) : RecyclerView.ViewHolder(binding.root) {

        private val stepperLayout = binding.stepperTransaction.tilQuantity
        private val stepperBinder = QuantityStepperBinder(stepperLayout)

        init {
            val context = binding.root.context
            val radius = context.resources.getDimension(R.dimen.corner_small)
            stepperLayout.isErrorEnabled = true
            binding.layoutSavedPlate.background = SignalPlateDrawable.create(
                context,
                topStartRadius = radius,
                bottomRadius = radius,
            )
        }

        fun bind(item: TransactionItem) {
            binding.ivTransactionThumb.setPoster(item.image)
            binding.tvTransactionTitle.text = item.title
            binding.tvTransactionLocation.text = Formatters.formatLocation(item.venue, item.city)
            binding.tvTransactionDate.text = Formatters.formatDate(item.date)
            binding.tvSavedValue.text = item.quantity.toString()
            stepperLayout.error = null

            stepperBinder.bind(item.quantity.toString()) {
                stepperLayout.error = null
            }

            binding.btnUpdateQuantity.setOnClickListener {
                submitQuantity(item)
            }
            binding.btnDelete.setOnClickListener {
                onDeleteClick(item)
            }
        }

        private fun submitQuantity(item: TransactionItem) {
            val quantityText = stepperBinder.getCurrentText().trim()
            if (quantityText.isEmpty()) {
                stepperLayout.error = "Please enter a quantity"
                return
            }

            val newQuantity = quantityText.toIntOrNull()
            if (newQuantity == null || newQuantity <= 0) {
                stepperLayout.error = "Quantity must be a number above 0"
                return
            }

            stepperLayout.error = null
            onUpdateClick(item, newQuantity)
        }
    }
}
