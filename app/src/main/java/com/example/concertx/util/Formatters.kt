package com.example.concertx.util

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

const val LOCATION_SEPARATOR = " · "

object Formatters {

    private val indonesianLocale = Locale.forLanguageTag("id-ID")
    private val numberFormat = NumberFormat.getIntegerInstance(indonesianLocale)

    private val inputDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH)
    private val listDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val detailDateFormatter = DateTimeFormatter.ofPattern(
        "EEEE, d MMMM yyyy",
        Locale.ENGLISH,
    )
    private val dayMonthFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val yearFormatter = DateTimeFormatter.ofPattern("yyyy", Locale.ENGLISH)

    fun price(price: Int): String {
        return "Rp " + numberFormat.format(price)
    }

    fun location(venue: String, city: String): String {
        return String.format(Locale.ROOT, "%s%s%s", venue, LOCATION_SEPARATOR, city)
    }

    fun quantity(quantity: Int): String {
        return String.format(Locale.ROOT, "%d", quantity)
    }

    fun dateList(dateText: String): String {
        return try {
            val date = LocalDate.parse(dateText.trim(), inputDateFormatter)
            date.format(listDateFormatter)
        } catch (error: DateTimeParseException) {
            dateText
        }
    }

    fun dateDetail(dateText: String): String {
        return try {
            val date = LocalDate.parse(dateText.trim(), inputDateFormatter)
            date.format(detailDateFormatter)
        } catch (error: DateTimeParseException) {
            dateText
        }
    }

    fun dateParts(dateText: String): Pair<String, String> {
        return try {
            val date = LocalDate.parse(dateText.trim(), inputDateFormatter)
            Pair(date.format(dayMonthFormatter), date.format(yearFormatter))
        } catch (error: DateTimeParseException) {
            Pair(dateText, "")
        }
    }
}
