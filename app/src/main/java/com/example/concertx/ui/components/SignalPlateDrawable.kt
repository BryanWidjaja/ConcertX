package com.example.concertx.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.ShapeAppearanceModel
import com.google.android.material.shape.ShapeAppearancePathProvider

import com.example.concertx.R

private const val PLATE_HOLD_FRACTION = 0.7f
private const val PLATE_STROKE_DP = 1f

class SignalPlateDrawable private constructor(
    context: Context,
    private val shapeModel: ShapeAppearanceModel,
) : Drawable() {

    private val strokeWidthPixels = PLATE_STROKE_DP * context.resources.displayMetrics.density
    private val startColor = ContextCompat.getColor(context, R.color.plate)
    private val endColor = ContextCompat.getColor(context, R.color.plate_tint)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokeWidthPixels
        color = ContextCompat.getColor(context, R.color.plate_edge)
    }
    private val plateBounds = RectF()
    private val outlinePath = Path()
    private val pathProvider = ShapeAppearancePathProvider()

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        val halfStroke = strokeWidthPixels / 2

        plateBounds.set(bounds)
        plateBounds.inset(halfStroke, halfStroke)
        outlinePath.reset()
        pathProvider.calculatePath(shapeModel, 1f, plateBounds, outlinePath)
        fillPaint.shader = LinearGradient(
            plateBounds.left,
            plateBounds.top,
            plateBounds.right,
            plateBounds.bottom,
            intArrayOf(startColor, startColor, endColor),
            floatArrayOf(0f, PLATE_HOLD_FRACTION, 1f),
            Shader.TileMode.CLAMP,
        )
    }

    override fun draw(canvas: Canvas) {
        canvas.drawPath(outlinePath, fillPaint)
        canvas.drawPath(outlinePath, strokePaint)
    }

    override fun setAlpha(alpha: Int) {
        fillPaint.alpha = alpha
        strokePaint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fillPaint.colorFilter = colorFilter
        strokePaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    companion object {
        fun create(
            context: Context,
            topStartRadius: Float,
            bottomRadius: Float,
        ): SignalPlateDrawable {
            val cutSize = context.resources.getDimension(R.dimen.cut_corner)
            val shapeModel = ShapeAppearanceModel.builder()
                .setTopLeftCorner(CornerFamily.ROUNDED, topStartRadius)
                .setTopRightCorner(CornerFamily.CUT, cutSize)
                .setBottomLeftCorner(CornerFamily.ROUNDED, bottomRadius)
                .setBottomRightCorner(CornerFamily.ROUNDED, bottomRadius)
                .build()
            return SignalPlateDrawable(context, shapeModel)
        }
    }
}
