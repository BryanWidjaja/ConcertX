package com.example.concertx.util

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {

    private val idLocale = Locale.forLanguageTag("id-ID")
    private val numberFormat = NumberFormat.getIntegerInstance(idLocale)

    private val inputDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH)
    private val listDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val detailDateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)
    private val dayMonthFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val yearFormatter = DateTimeFormatter.ofPattern("yyyy", Locale.ENGLISH)

    fun price(price: Int): String {
        return "Rp " + numberFormat.format(price)
    }

    fun dateList(dateStr: String): String {
        return try {
            val date = LocalDate.parse(dateStr.trim(), inputDateFormatter)
            date.format(listDateFormatter)
        } catch (e: Exception) {
            dateStr
        }
    }

    fun dateDetail(dateStr: String): String {
        return try {
            val date = LocalDate.parse(dateStr.trim(), inputDateFormatter)
            date.format(detailDateFormatter)
        } catch (e: Exception) {
            dateStr
        }
    }

    fun dateParts(dateStr: String): Pair<String, String> {
        return try {
            val date = LocalDate.parse(dateStr.trim(), inputDateFormatter)
            Pair(date.format(dayMonthFormatter), date.format(yearFormatter))
        } catch (e: Exception) {
            Pair(dateStr, "")
        }
    }

    fun isPast(dateStr: String): Boolean {
        return try {
            val date = LocalDate.parse(dateStr.trim(), inputDateFormatter)
            date.isBefore(LocalDate.now())
        } catch (e: Exception) {
            false
        }
    }
}
