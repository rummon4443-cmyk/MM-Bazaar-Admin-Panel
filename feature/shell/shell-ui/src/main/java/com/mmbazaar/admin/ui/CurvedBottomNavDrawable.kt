package com.mmbazaar.admin.ui

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import androidx.annotation.ColorInt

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
        val inset = borderWidthPx / 2f
        val left = bounds.left + inset
        val top = bounds.top + inset
        val right = bounds.right - inset
        val bottom = bounds.bottom - inset

        val width = right - left
        val height = bottom - top
        if (width <= 0f || height <= 0f) return

        val radius = cornerRadiusPx.coerceAtMost(height / 2f).coerceAtMost(width / 4f)
        val centerX = (left + right) / 2f
        val half = centerBumpHalfWidthPx.coerceAtMost(width * 0.22f)
        val depth = centerBumpHeightPx.coerceAtMost(height * 0.48f)

        val startX = centerX - half
        val endX = centerX + half

        path.reset()
        path.moveTo(left + radius, top)
        path.lineTo(startX, top)

        // Smooth concave cradle for the raised center capsule.
        path.cubicTo(
            startX + half * 0.42f, top,
            centerX - half * 0.58f, top + depth,
            centerX, top + depth
        )
        path.cubicTo(
            centerX + half * 0.58f, top + depth,
            endX - half * 0.42f, top,
            endX, top
        )

        path.lineTo(right - radius, top)
        path.quadTo(right, top, right, top + radius)
        path.lineTo(right, bottom - radius)
        path.quadTo(right, bottom, right - radius, bottom)
        path.lineTo(left + radius, bottom)
        path.quadTo(left, bottom, left, bottom - radius)
        path.lineTo(left, top + radius)
        path.quadTo(left, top, left + radius, top)
        path.close()

        // Translucent navy glass with a subtle teal highlight along the upper edge.
        fillPaint.shader = LinearGradient(
            0f, top, 0f, bottom,
            intArrayOf(
                android.graphics.Color.parseColor("#D91B4965"),
                android.graphics.Color.parseColor("#C9112F4C"),
                android.graphics.Color.parseColor("#E6071A2D")
            ),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        borderPaint.color = android.graphics.Color.parseColor("#668BD3C7")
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
