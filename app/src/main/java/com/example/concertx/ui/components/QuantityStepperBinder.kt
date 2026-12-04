package com.example.concertx.ui.components

import android.content.res.ColorStateList
import android.text.Editable
import android.text.TextWatcher
import androidx.core.content.ContextCompat
import com.example.concertx.R
import com.google.android.material.textfield.TextInputLayout

class QuantityStepperBinder(
    private val stepperLayout: TextInputLayout,
    private val minQuantity: Int = 1,
    private val maxStock: Int = Int.MAX_VALUE,
    private val onQuantityChanged: ((Int) -> Unit)? = null,
) {
    private val editText = checkNotNull(stepperLayout.editText)
    private val colorEnabled = ContextCompat.getColor(stepperLayout.context, R.color.cx_on_surface)
    private val colorDisabled = ContextCompat.getColor(
        stepperLayout.context,
        R.color.cx_outline_variant,
    )
    private var isInternalUpdate = false

    init {
        setupListeners()
        updateIconStates(currentValue())
    }

    private fun setupListeners() {
        stepperLayout.setStartIconOnClickListener {
            val currentQuantity = currentValue()
            if (currentQuantity > minQuantity) {
                setValue(currentQuantity - 1)
            }
        }

        stepperLayout.setEndIconOnClickListener {
            val currentQuantity = currentValue()
            if (currentQuantity < maxStock) {
                val nextQuantity = if (currentQuantity <= 0) 1 else currentQuantity + 1
                setValue(nextQuantity)
            }
        }

        editText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(
                text: CharSequence?,
                start: Int,
                count: Int,
                after: Int,
            ) = Unit

            override fun onTextChanged(
                text: CharSequence?,
                start: Int,
                before: Int,
                count: Int,
            ) = Unit

            override fun afterTextChanged(editable: Editable?) {
                if (isInternalUpdate) {
                    return
                }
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

    fun setValue(quantity: Int) {
        isInternalUpdate = true
        val text = if (quantity <= 0) "" else quantity.toString()
        editText.setText(text)
        editText.setSelection(editText.text?.length ?: 0)
        isInternalUpdate = false

        updateIconStates(quantity)
        onQuantityChanged?.invoke(quantity)
    }

    fun updateIconStates(value: Int) {
        val canDecrease = value > minQuantity
        val decreaseColor = if (canDecrease) colorEnabled else colorDisabled
        stepperLayout.isStartIconCheckable = false
        stepperLayout.setStartIconTintList(ColorStateList.valueOf(decreaseColor))

        val canIncrease = value < maxStock
        val increaseColor = if (canIncrease) colorEnabled else colorDisabled
        stepperLayout.setEndIconTintList(ColorStateList.valueOf(increaseColor))
    }
}
