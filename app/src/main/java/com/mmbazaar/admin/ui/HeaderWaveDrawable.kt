package com.mmbazaar.admin.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import androidx.annotation.ColorInt

class HeaderWaveDrawable(
    @ColorInt private val baseColor: Int = Color.rgb(91, 18, 42),
    @ColorInt private val waveColor: Int = Color.rgb(126, 31, 57),
    @ColorInt private val upperWaveColor: Int = Color.rgb(151, 43, 67),
    @ColorInt private val goldColor: Int = Color.rgb(245, 201, 139),
    private val borderWidth: Float
) : Drawable() {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = borderWidth
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        color = goldColor
    }

    private val basePath = Path()
    private val upperPath = Path()
    private val middlePath = Path()
    private val lowerPath = Path()
    private val outlinePath = Path()

    override fun draw(canvas: Canvas) {
        val b = bounds
        val l = b.left.toFloat()
        val t = b.top.toFloat()
        val r = b.right.toFloat()
        val bottom = b.bottom.toFloat()
        val w = r - l
        val h = bottom - t

        if (w <= 0f || h <= 0f) return

        basePath.reset()
        basePath.moveTo(l + w * 0.025f, t)
        basePath.lineTo(r - w * 0.025f, t)
        basePath.cubicTo(r, t + h * 0.12f, r - w * 0.015f, t + h * 0.30f, r, t + h * 0.43f)
        basePath.cubicTo(r - w * 0.025f, t + h * 0.72f, r - w * 0.07f, t + h * 0.91f, r - w * 0.15f, bottom - h * 0.025f)
        basePath.cubicTo(r - w * 0.38f, bottom + h * 0.015f, l + w * 0.36f, bottom - h * 0.015f, l + w * 0.15f, bottom - h * 0.025f)
        basePath.cubicTo(l + w * 0.055f, t + h * 0.91f, l, t + h * 0.73f, l, t + h * 0.48f)
        basePath.cubicTo(l - w * 0.01f, t + h * 0.27f, l, t + h * 0.10f, l + w * 0.025f, t)
        basePath.close()

        fillPaint.color = baseColor
        canvas.drawPath(basePath, fillPaint)

        upperPath.reset()
        upperPath.moveTo(l, t)
        upperPath.lineTo(r, t)
        upperPath.lineTo(r, t + h * 0.27f)
        upperPath.cubicTo(r - w * 0.18f, t + h * 0.38f, r - w * 0.32f, t + h * 0.19f, r - w * 0.49f, t + h * 0.29f)
        upperPath.cubicTo(l + w * 0.31f, t + h * 0.40f, l + w * 0.17f, t + h * 0.22f, l, t + h * 0.32f)
        upperPath.close()
        fillPaint.color = upperWaveColor
        canvas.drawPath(upperPath, fillPaint)

        middlePath.reset()
        middlePath.moveTo(l, t + h * 0.32f)
        middlePath.cubicTo(l + w * 0.18f, t + h * 0.22f, l + w * 0.29f, t + h * 0.43f, l + w * 0.48f, t + h * 0.35f)
        middlePath.cubicTo(l + w * 0.68f, t + h * 0.27f, l + w * 0.82f, t + h * 0.43f, r, t + h * 0.27f)
        middlePath.lineTo(r, t + h * 0.48f)
        middlePath.cubicTo(r - w * 0.20f, t + h * 0.61f, r - w * 0.36f, t + h * 0.43f, r - w * 0.53f, t + h * 0.55f)
        middlePath.cubicTo(l + w * 0.28f, t + h * 0.66f, l + w * 0.15f, t + h * 0.47f, l, t + h * 0.58f)
        middlePath.close()
        fillPaint.color = waveColor
        canvas.drawPath(middlePath, fillPaint)

        lowerPath.reset()
        lowerPath.moveTo(l, t + h * 0.58f)
        lowerPath.cubicTo(l + w * 0.20f, t + h * 0.47f, l + w * 0.31f, t + h * 0.68f, l + w * 0.51f, t + h * 0.59f)
        lowerPath.cubicTo(l + w * 0.72f, t + h * 0.49f, l + w * 0.85f, t + h * 0.65f, r, t + h * 0.48f)
        lowerPath.lineTo(r, bottom)
        lowerPath.lineTo(l, bottom)
        lowerPath.close()
        fillPaint.color = baseColor
        canvas.drawPath(lowerPath, fillPaint)

        outlinePath.set(basePath)
        goldPaint.alpha = 255
        canvas.drawPath(outlinePath, goldPaint)

        goldPaint.alpha = 115
        goldPaint.strokeWidth = borderWidth * 0.65f
        val accent = Path().apply {
            moveTo(l + w * 0.02f, t + h * 0.32f)
            cubicTo(l + w * 0.20f, t + h * 0.22f, l + w * 0.30f, t + h * 0.43f, l + w * 0.49f, t + h * 0.35f)
            cubicTo(l + w * 0.68f, t + h * 0.27f, l + w * 0.83f, t + h * 0.42f, r - w * 0.02f, t + h * 0.27f)
        }
        canvas.drawPath(accent, goldPaint)
        goldPaint.strokeWidth = borderWidth
        goldPaint.alpha = 255
    }

    override fun setAlpha(alpha: Int) {
        fillPaint.alpha = alpha
        goldPaint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fillPaint.colorFilter = colorFilter
        goldPaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
