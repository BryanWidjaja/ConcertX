package com.example.concertx.util

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

object Formatters {

    const val LOCATION_SEPARATOR = " · "

    private val priceFormatter = NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID"))
    private val inputDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH)
    private val listDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val detailDateFormatter = DateTimeFormatter.ofPattern(
        "EEEE, d MMMM yyyy",
        Locale.ENGLISH,
    )
    private val dayMonthFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val yearFormatter = DateTimeFormatter.ofPattern("yyyy", Locale.ENGLISH)

    fun formatPrice(amount: Int): String {
        return "Rp ${priceFormatter.format(amount)}"
    }

    fun formatLocation(venue: String, city: String): String {
        return "$venue$LOCATION_SEPARATOR$city"
    }

    fun formatDate(dateText: String): String {
        return parseDate(dateText)?.format(listDateFormatter) ?: dateText
    }

    fun formatDetailDate(dateText: String): String {
        return parseDate(dateText)?.format(detailDateFormatter) ?: dateText
    }

    fun formatDateParts(dateText: String): Pair<String, String> {
        val date = parseDate(dateText) ?: return Pair(dateText, "")
        return Pair(date.format(dayMonthFormatter), date.format(yearFormatter))
    }

    private fun parseDate(dateText: String): LocalDate? {
        return try {
            LocalDate.parse(dateText.trim(), inputDateFormatter)
        } catch (_: DateTimeParseException) {
            null
        }
    }
}
