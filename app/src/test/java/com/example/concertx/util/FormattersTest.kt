package com.example.concertx.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun priceUsesIndonesianDigitGrouping() {
        val formatted = Formatters.price(1_500_000)

        assertEquals("Rp 1.500.000", formatted)
    }

    @Test
    fun listDateUsesShortMonth() {
        val formatted = Formatters.dateList("2026-10-29")

        assertEquals("29 Oct 2026", formatted)
    }

    @Test
    fun detailDateUsesWeekdayAndFullMonth() {
        val formatted = Formatters.dateDetail("2026-10-29")

        assertEquals("Thursday, 29 October 2026", formatted)
    }

    @Test
    fun datePartsSplitDayMonthAndYear() {
        val parts = Formatters.dateParts("2026-10-29")

        assertEquals(Pair("29 Oct", "2026"), parts)
    }

    @Test
    fun unparsableDateIsShownAsIs() {
        val formatted = Formatters.dateList("soon")

        assertEquals("soon", formatted)
    }
}
