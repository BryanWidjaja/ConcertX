package com.example.concertx.util

import android.content.Context
import android.text.Spannable
import android.text.SpannableString
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import androidx.core.content.ContextCompat
import com.example.concertx.R

object TextHighlighter {

    fun highlight(context: Context, fullText: String, query: String?): CharSequence {
        if (query.isNullOrBlank()) {
            return fullText
        }

        val spannable = SpannableString(fullText)
        val lowerFull = fullText.lowercase()
        val lowerQuery = query.trim().lowercase()

        val bgColor = ContextCompat.getColor(context, R.color.cx_accent_container)
        val fgColor = ContextCompat.getColor(context, R.color.cx_on_accent_container)

        var index = lowerFull.indexOf(lowerQuery)
        while (index >= 0) {
            val end = index + lowerQuery.length
            spannable.setSpan(
                BackgroundColorSpan(bgColor),
                index,
                end,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            spannable.setSpan(
                ForegroundColorSpan(fgColor),
                index,
                end,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            index = lowerFull.indexOf(lowerQuery, end)
        }

        return spannable
    }
}
