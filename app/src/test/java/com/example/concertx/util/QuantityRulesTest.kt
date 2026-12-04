package com.example.concertx.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuantityRulesTest {

    @Test
    fun emptyTextIsReportedAsEmpty() {
        val result = QuantityRules.check("  ", limit = 10)

        assertEquals(QuantityCheck.Empty, result)
    }

    @Test
    fun zeroIsReportedAsNotPositive() {
        val result = QuantityRules.check("0", limit = 10)

        assertEquals(QuantityCheck.NotPositive, result)
    }

    @Test
    fun nonNumericTextIsReportedAsNotPositive() {
        val result = QuantityRules.check("abc", limit = 10)

        assertEquals(QuantityCheck.NotPositive, result)
    }

    @Test
    fun quantityAboveLimitReportsTheLimit() {
        val result = QuantityRules.check("11", limit = 10)

        assertEquals(QuantityCheck.OverLimit(10), result)
    }

    @Test
    fun quantityAtLimitIsValid() {
        val result = QuantityRules.check("10", limit = 10)

        assertEquals(QuantityCheck.Valid(10), result)
    }

    @Test
    fun surroundingSpacesAreIgnored() {
        val result = QuantityRules.check(" 3 ", limit = 10)

        assertEquals(QuantityCheck.Valid(3), result)
    }

    @Test
    fun positiveNumberEnablesBuy() {
        val isEnabled = QuantityRules.isPositiveNumber("2")

        assertTrue(isEnabled)
    }

    @Test
    fun emptyOrZeroDoesNotEnableBuy() {
        val isEmptyEnabled = QuantityRules.isPositiveNumber("")
        val isZeroEnabled = QuantityRules.isPositiveNumber("0")

        assertFalse(isEmptyEnabled || isZeroEnabled)
    }

    @Test
    fun clampKeepsValueInsideBounds() {
        val belowMinimum = QuantityRules.clamp(0, minimum = 1, maximum = 5)
        val aboveMaximum = QuantityRules.clamp(9, minimum = 1, maximum = 5)

        assertEquals(listOf(1, 5), listOf(belowMinimum, aboveMaximum))
    }
}
