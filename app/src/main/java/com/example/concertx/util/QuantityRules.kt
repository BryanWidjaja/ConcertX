package com.example.concertx.util

sealed interface QuantityCheck {
    data object Empty : QuantityCheck

    data object NotPositive : QuantityCheck

    data class OverLimit(val limit: Int) : QuantityCheck

    data class Valid(val quantity: Int) : QuantityCheck
}

object QuantityRules {

    fun check(text: String, limit: Int): QuantityCheck {
        val trimmed = text.trim()

        if (trimmed.isEmpty()) {
            return QuantityCheck.Empty
        }

        val quantity = trimmed.toIntOrNull()

        if (quantity == null || quantity <= 0) {
            return QuantityCheck.NotPositive
        }
        if (quantity > limit) {
            return QuantityCheck.OverLimit(limit)
        }

        return QuantityCheck.Valid(quantity)
    }

    fun isPositiveNumber(text: String): Boolean {
        val quantity = text.trim().toIntOrNull() ?: 0
        return quantity > 0
    }

    fun clamp(value: Int, minimum: Int, maximum: Int): Int {
        return value.coerceIn(minimum, maximum.coerceAtLeast(minimum))
    }
}
