package com.example.concertx.ui.home

import android.os.Bundle
import android.view.LayoutInflater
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
private const val KEY_DRAFT_TEXTS = "key_draft_texts"
private const val KEY_ROW_ERRORS = "key_row_errors"

class TransactionAdapter(
    private val onUpdateClick: (TransactionItem, String) -> Unit,
    private val onDeleteClick: (TransactionItem) -> Unit,
) : ListAdapter<TransactionItem, TransactionAdapter.TransactionViewHolder>(DiffCallback) {

    private val draftTexts = mutableMapOf<Long, String>()
    private val rowErrors = mutableMapOf<Long, String>()
    private var recyclerView: RecyclerView? = null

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
        if (position == -1) {
            return
        }

        val holder = recyclerView?.findViewHolderForAdapterPosition(position)
        if (holder is TransactionViewHolder) {
            holder.showError(error)
        } else {
            notifyItemChanged(position)
        }
    }

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        super.onAttachedToRecyclerView(recyclerView)
        this.recyclerView = recyclerView
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        super.onDetachedFromRecyclerView(recyclerView)
        this.recyclerView = null
    }

    fun clearRowDraft(transactionId: Long) {
        draftTexts.remove(transactionId)
        rowErrors.remove(transactionId)
    }

    fun saveState(outState: Bundle) {
        outState.putBundle(KEY_DRAFT_TEXTS, textsToBundle(draftTexts))
        outState.putBundle(KEY_ROW_ERRORS, textsToBundle(rowErrors))
    }

    fun restoreState(savedState: Bundle?) {
        if (savedState == null) {
            return
        }

        bundleToTexts(savedState.getBundle(KEY_DRAFT_TEXTS), draftTexts)
        bundleToTexts(savedState.getBundle(KEY_ROW_ERRORS), rowErrors)
    }

    private fun textsToBundle(texts: Map<Long, String>): Bundle {
        val bundle = Bundle()
        for ((transactionId, text) in texts) {
            bundle.putString(transactionId.toString(), text)
        }
        return bundle
    }

    private fun bundleToTexts(bundle: Bundle?, texts: MutableMap<Long, String>) {
        if (bundle == null) {
            return
        }

        for (key in bundle.keySet()) {
            val text = bundle.getString(key) ?: continue
            texts[key.toLong()] = text
        }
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
            binding.tvTrxLocation.text = Formatters.location(item.venue, item.city)
            binding.tvTrxDate.text = Formatters.dateList(item.date)

            binding.ivTrxThumb.setPoster(item.image)

            bindSavedPlate(item)
            bindStepper(item)
            bindDescriptions(item)

            binding.btnUpdateQuantity.setOnClickListener {
                onUpdateClick(item, stepperBinder.currentText())
            }

            binding.btnDelete.setOnClickListener {
                onDeleteClick(item)
            }
        }

        fun showError(error: String?) {
            stepperLayout.error = error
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

        private fun bindSavedPlate(item: TransactionItem) {
            val context = binding.root.context
            val radius = context.resources.getDimension(R.dimen.corner_small)

            binding.tvSavedValue.text = Formatters.quantity(item.quantity)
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

        private fun bindDescriptions(item: TransactionItem) {
            val context = binding.root.context

            stepperLayout.editText?.contentDescription =
                context.getString(R.string.cd_row_quantity, item.title)
            binding.btnUpdateQuantity.contentDescription =
                context.getString(R.string.cd_row_update, item.title)
            binding.btnDelete.contentDescription =
                context.getString(R.string.cd_row_delete, item.title)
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
