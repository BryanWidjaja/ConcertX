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

class PerforationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val notchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = ContextCompat.getColor(context, R.color.cx_surface)
    }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = ContextCompat.getColor(context, R.color.cx_outline_variant)
        pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
    }

    private val linePath = Path()
    private val notchRadius = 8f * resources.displayMetrics.density

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cy = height / 2f
        val w = width.toFloat()

        // Draw left notch (half circle cutout into the card)
        canvas.drawCircle(0f, cy, notchRadius, notchPaint)

        // Draw right notch (half circle cutout into the card)
        canvas.drawCircle(w, cy, notchRadius, notchPaint)

        // Draw dashed line between notches
        linePath.reset()
        linePath.moveTo(notchRadius + 4f, cy)
        linePath.lineTo(w - notchRadius - 4f, cy)
        canvas.drawPath(linePath, linePaint)
    }
}
