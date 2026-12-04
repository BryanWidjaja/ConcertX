package com.example.concertx.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.concertx.R

private const val LINE_STROKE_WIDTH = 2f
private const val DASH_LENGTH = 12f
private const val DASH_GAP = 8f
private const val NOTCH_RADIUS_DP = 8f
private const val LINE_INSET = 4f

class PerforationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val notchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = ContextCompat.getColor(context, R.color.cx_surface)
    }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = LINE_STROKE_WIDTH
        color = ContextCompat.getColor(context, R.color.cx_outline_variant)
        pathEffect = DashPathEffect(floatArrayOf(DASH_LENGTH, DASH_GAP), 0f)
    }

    private val linePath = Path()
    private val notchRadius = NOTCH_RADIUS_DP * resources.displayMetrics.density

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val centerY = height / 2f
        val viewWidth = width.toFloat()

        canvas.drawCircle(0f, centerY, notchRadius, notchPaint)
        canvas.drawCircle(viewWidth, centerY, notchRadius, notchPaint)

        linePath.reset()
        linePath.moveTo(notchRadius + LINE_INSET, centerY)
        linePath.lineTo(viewWidth - notchRadius - LINE_INSET, centerY)
        canvas.drawPath(linePath, linePaint)
    }
}
