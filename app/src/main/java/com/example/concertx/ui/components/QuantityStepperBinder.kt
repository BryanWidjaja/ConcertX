package com.example.concertx.ui.components

import android.text.Editable
import android.text.TextWatcher
import android.view.View
import com.example.concertx.util.QuantityRules
import com.google.android.material.textfield.TextInputLayout
import com.google.android.material.R as MaterialR

class QuantityStepperBinder(
    stepperLayout: TextInputLayout,
    private val minQuantity: Int = 1,
) {
    private val editText = checkNotNull(stepperLayout.editText)
    private val decreaseIcon: View = stepperLayout.findViewById(MaterialR.id.text_input_start_icon)
    private val increaseIcon: View = stepperLayout.findViewById(MaterialR.id.text_input_end_icon)
    private var maxQuantity = Int.MAX_VALUE
    private var onUserChange: (String) -> Unit = {}
    private var isProgrammaticChange = false

    init {
        stepperLayout.setStartIconOnClickListener {
            stepBy(-1)
        }
        stepperLayout.setEndIconOnClickListener {
            stepBy(1)
        }
        editText.addTextChangedListener(UserEditWatcher())
    }

    fun bind(text: String, maxQuantity: Int, onUserChange: (String) -> Unit) {
        this.maxQuantity = maxQuantity
        this.onUserChange = onUserChange
        isProgrammaticChange = true
        editText.setText(text)
        editText.setSelection(text.length)
        isProgrammaticChange = false
        refreshIconStates()
    }

    fun currentText(): String {
        return editText.text?.toString().orEmpty()
    }

    private fun stepBy(delta: Int) {
        val currentValue = currentText().trim().toIntOrNull() ?: 0
        val nextValue = QuantityRules.clamp(currentValue + delta, minQuantity, maxQuantity)

        if (nextValue == currentValue) {
            return
        }

        val nextText = nextValue.toString()
        editText.setText(nextText)
        editText.setSelection(nextText.length)
    }

    private fun refreshIconStates() {
        val currentValue = currentText().trim().toIntOrNull()
        decreaseIcon.isEnabled = currentValue != null && currentValue > minQuantity
        increaseIcon.isEnabled = (currentValue ?: 0) < maxQuantity
    }

    private inner class UserEditWatcher : TextWatcher {

        override fun beforeTextChanged(
            text: CharSequence?,
            start: Int,
            count: Int,
            after: Int,
        ) = Unit

        override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) = Unit

        override fun afterTextChanged(editable: Editable?) {
            refreshIconStates()

            if (!isProgrammaticChange) {
                onUserChange(currentText())
            }
        }
    }
}
