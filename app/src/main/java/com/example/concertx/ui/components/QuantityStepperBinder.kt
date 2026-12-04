package com.example.concertx.ui.components

import android.content.res.ColorStateList
import android.text.Editable
import android.text.TextWatcher
import androidx.core.content.ContextCompat
import com.example.concertx.R
import com.example.concertx.databinding.ViewQuantityStepperBinding
import com.google.android.material.textfield.TextInputLayout

class QuantityStepperBinder(
    private val stepperLayout: TextInputLayout,
    private val minQuantity: Int = 1,
    private val maxStock: Int = Int.MAX_VALUE,
    private val onQuantityChanged: ((Int) -> Unit)? = null
) {
    private val editText = stepperLayout.editText!!
    private val colorEnabled = ContextCompat.getColor(stepperLayout.context, R.color.cx_on_surface)
    private val colorDisabled = ContextCompat.getColor(stepperLayout.context, R.color.cx_outline_variant)
    private var isInternalUpdate = false

    init {
        setupListeners()
        updateIconStates(currentValue())
    }

    private fun setupListeners() {
        stepperLayout.setStartIconOnClickListener {
            val curr = currentValue()
            if (curr > minQuantity) {
                setValue(curr - 1)
            }
        }

        stepperLayout.setEndIconOnClickListener {
            val curr = currentValue()
            if (curr < maxStock) {
                setValue(if (curr <= 0) 1 else curr + 1)
            }
        }

        editText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (isInternalUpdate) return
                val value = currentValue()
                updateIconStates(value)
                onQuantityChanged?.invoke(value)
            }
        })
    }

    fun currentValue(): Int {
        val text = editText.text?.toString()?.trim() ?: ""
        return text.toIntOrNull() ?: 0
    }

    fun setValue(qty: Int) {
        isInternalUpdate = true
        val text = if (qty <= 0) "" else qty.toString()
        editText.setText(text)
        editText.setSelection(editText.text?.length ?: 0)
        isInternalUpdate = false

        updateIconStates(qty)
        onQuantityChanged?.invoke(qty)
    }

    fun updateIconStates(value: Int) {
        val canDecrease = value > minQuantity
        stepperLayout.isStartIconCheckable = false
        stepperLayout.setStartIconTintList(
            ColorStateList.valueOf(if (canDecrease) colorEnabled else colorDisabled)
        )

        val canIncrease = value < maxStock
        stepperLayout.setEndIconTintList(
            ColorStateList.valueOf(if (canIncrease) colorEnabled else colorDisabled)
        )
    }
}
