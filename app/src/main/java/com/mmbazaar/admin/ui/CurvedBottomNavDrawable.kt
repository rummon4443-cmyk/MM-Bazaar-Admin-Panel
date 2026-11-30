package com.mmbazaar.admin.ui

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import androidx.annotation.ColorInt

/** Navy navigation rail with a shallow concave cradle for the raised center capsule. */
class CurvedBottomNavDrawable(
    @ColorInt fillColor: Int,
    private val cornerRadiusPx: Float,
    private val centerBumpHeightPx: Float,
    private val centerBumpHalfWidthPx: Float,
    @ColorInt borderColor: Int,
    private val borderWidthPx: Float
) : Drawable() {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = fillColor
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = borderWidthPx
        color = borderColor
    }
    private val path = Path()

    override fun draw(canvas: Canvas) {
        val left = bounds.left.toFloat()
        val top = bounds.top.toFloat()
        val right = bounds.right.toFloat()
        val bottom = bounds.bottom.toFloat()
        val width = right - left
        val height = bottom - top
        if (width <= 0f || height <= 0f) return

        val radius = cornerRadiusPx.coerceAtMost(width * 0.18f).coerceAtMost(height * 0.42f)
        val centerX = (left + right) / 2f
        val half = centerBumpHalfWidthPx.coerceAtMost(width * 0.19f)
        val startX = centerX - half
        val endX = centerX + half
        val cradleDepth = centerBumpHeightPx.coerceAtMost(height * 0.46f)

        path.reset()
        path.moveTo(left + radius, top)
        path.lineTo(startX, top)
        // Concave cradle: the navy bar dips down beneath the raised cream Dashboard capsule.
        path.cubicTo(startX + half * 0.48f, top, centerX - half * 0.58f, top + cradleDepth, centerX, top + cradleDepth)
        path.cubicTo(centerX + half * 0.58f, top + cradleDepth, endX - half * 0.48f, top, endX, top)
        path.lineTo(right - radius, top)
        path.quadTo(right, top, right, top + radius)
        path.lineTo(right, bottom - radius)
        path.quadTo(right, bottom, right - radius, bottom)
        path.lineTo(left + radius, bottom)
        path.quadTo(left, bottom, left, bottom - radius)
        path.lineTo(left, top + radius)
        path.quadTo(left, top, left + radius, top)
        path.close()

        canvas.drawPath(path, fillPaint)
        canvas.drawPath(path, borderPaint)
    }

    override fun setAlpha(alpha: Int) {
        fillPaint.alpha = alpha
        borderPaint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fillPaint.colorFilter = colorFilter
        borderPaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
