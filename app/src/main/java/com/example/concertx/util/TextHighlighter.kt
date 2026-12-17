package com.example.concertx.util

import android.content.Context
import android.graphics.Typeface
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import androidx.core.content.ContextCompat

import com.example.concertx.R

object TextHighlighter {

    fun highlight(context: Context, text: String, query: String): CharSequence {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isEmpty()) {
            return text
        }

        val spannable = SpannableStringBuilder(text)
        val highlightColor = ContextCompat.getColor(context, R.color.accent)
        var startIndex = text.indexOf(trimmedQuery, ignoreCase = true)

        while (startIndex >= 0) {
            val endIndex = startIndex + trimmedQuery.length
            spannable.setSpan(
                ForegroundColorSpan(highlightColor),
                startIndex,
                endIndex,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            spannable.setSpan(
                StyleSpan(Typeface.BOLD),
                startIndex,
                endIndex,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            startIndex = text.indexOf(trimmedQuery, endIndex, ignoreCase = true)
        }

        return spannable
    }
}
