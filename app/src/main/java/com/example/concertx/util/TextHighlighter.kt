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

        val backgroundColor = ContextCompat.getColor(context, R.color.cx_accent_container)
        val foregroundColor = ContextCompat.getColor(context, R.color.cx_on_accent_container)

        var index = lowerFull.indexOf(lowerQuery)
        while (index >= 0) {
            val endIndex = index + lowerQuery.length
            spannable.setSpan(
                BackgroundColorSpan(backgroundColor),
                index,
                endIndex,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            spannable.setSpan(
                ForegroundColorSpan(foregroundColor),
                index,
                endIndex,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            index = lowerFull.indexOf(lowerQuery, endIndex)
        }

        return spannable
    }
}
