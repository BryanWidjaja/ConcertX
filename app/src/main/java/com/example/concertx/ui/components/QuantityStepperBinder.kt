package com.example.concertx.ui.components

import android.view.View
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.R as MaterialR
import com.google.android.material.textfield.TextInputLayout

private const val MIN_QUANTITY = 1
private const val MAX_QUANTITY = 9999

class QuantityStepperBinder(stepperLayout: TextInputLayout) {

    private val editText = checkNotNull(stepperLayout.editText)
    private val decreaseIcon: View = stepperLayout.findViewById(MaterialR.id.text_input_start_icon)
    private val increaseIcon: View = stepperLayout.findViewById(MaterialR.id.text_input_end_icon)
    private var maxQuantity = MAX_QUANTITY
    private var onUserChange: () -> Unit = {}
    private var isProgrammaticChange = false

    init {
        stepperLayout.setStartIconOnClickListener {
            stepBy(-1)
        }
        stepperLayout.setEndIconOnClickListener {
            stepBy(1)
        }
        editText.doAfterTextChanged {
            refreshIconStates()
            if (!isProgrammaticChange) {
                onUserChange()
            }
        }
    }

    fun bind(text: String, maxQuantity: Int = MAX_QUANTITY, onUserChange: () -> Unit) {
        this.maxQuantity = maxQuantity
        this.onUserChange = onUserChange
        isProgrammaticChange = true
        editText.setText(text)
        editText.setSelection(text.length)
        isProgrammaticChange = false
        refreshIconStates()
    }

    fun getCurrentText(): String {
        return editText.text?.toString().orEmpty()
    }

    private fun stepBy(delta: Int) {
        if (maxQuantity < MIN_QUANTITY) {
            return
        }
        val currentValue = getCurrentText().trim().toIntOrNull() ?: 0
        val nextValue = (currentValue + delta).coerceIn(MIN_QUANTITY, maxQuantity)
        if (nextValue == currentValue) {
            return
        }

        val nextText = nextValue.toString()
        editText.setText(nextText)
        editText.setSelection(nextText.length)
    }

    private fun refreshIconStates() {
        val currentValue = getCurrentText().trim().toIntOrNull()
        decreaseIcon.isEnabled = currentValue != null && currentValue > MIN_QUANTITY
        increaseIcon.isEnabled = (currentValue ?: 0) < maxQuantity
    }
}
