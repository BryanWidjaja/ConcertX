package com.example.concertx.util

import android.widget.ImageView

import com.example.concertx.R

private val POSTER_DRAWABLES = mapOf(
    "lany" to R.drawable.lany,
    "niki" to R.drawable.niki,
    "tulus" to R.drawable.tulus,
)

fun ImageView.setPoster(imageName: String) {
    val drawableId = POSTER_DRAWABLES[imageName] ?: R.drawable.ic_poster_placeholder
    setImageResource(drawableId)
}
