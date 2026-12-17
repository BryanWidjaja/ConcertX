package com.example.concertx.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat

import com.example.concertx.R

private const val DASH_LENGTH_DP = 5f
private const val DASH_GAP_DP = 5f
private const val STROKE_WIDTH_DP = 1f
private const val NOTCH_RADIUS_DP = 6f

class PerforationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density
    private val notchRadius = NOTCH_RADIUS_DP * density
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = STROKE_WIDTH_DP * density
        color = ContextCompat.getColor(context, R.color.outline_variant)
        pathEffect = DashPathEffect(
            floatArrayOf(DASH_LENGTH_DP * density, DASH_GAP_DP * density),
            0f,
        )
    }
    private val notchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = ContextCompat.getColor(context, R.color.surface)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val centerY = height / 2f
        val lineStartX = notchRadius
        val lineEndX = width - notchRadius
        canvas.drawLine(lineStartX, centerY, lineEndX, centerY, linePaint)
        canvas.drawCircle(0f, centerY, notchRadius, notchPaint)
        canvas.drawCircle(width.toFloat(), centerY, notchRadius, notchPaint)
    }
}
