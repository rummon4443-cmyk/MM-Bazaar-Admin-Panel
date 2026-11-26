package com.mmbazaar.admin.ui

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import androidx.annotation.ColorInt

class CurvedBottomNavDrawable(
    @ColorInt fillColor: Int,
    private val cornerRadiusPx: Float,
    private val centerBumpHeightPx: Float,
    private val centerBumpHalfWidthPx: Float
) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = fillColor
    }

    private val path = Path()

    fun setFillColor(@ColorInt color: Int) {
        paint.color = color
        invalidateSelf()
    }

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return

        val left = bounds.left.toFloat()
        val top = bounds.top.toFloat()
        val right = bounds.right.toFloat()
        val bottom = bounds.bottom.toFloat()

        // মাঝখানের আইকনের কাছে সামান্য উঁচু রাউন্ড বাম্পের জন্য উপরের বেসলাইন একটু নিচে নামানো হয়েছে,
        // যাতে বাম্পের সর্বোচ্চ চূড়া bounds.top (0) পর্যন্ত উঠে ক্লিপ না হয়।
        val bumpH = centerBumpHeightPx.coerceAtMost(h * 0.24f)
        val baseTop = top + bumpH
        val r = cornerRadiusPx.coerceAtMost((right - left) * 0.25f)

        val cx = (left + right) * 0.5f
        val bumpStartX = (cx - centerBumpHalfWidthPx).coerceAtLeast(left + r + 8f)
        val bumpEndX = (cx + centerBumpHalfWidthPx).coerceAtMost(right - r - 8f)
        val bumpPeakY = top

        path.reset()
        // বাম-নিচ থেকে শুরু (স্ক্রিনের নিচের প্রান্তে সোজা)
        path.moveTo(left, bottom)
        // বাম পাশের উপরের রাউন্ড কর্নার
        path.lineTo(left, baseTop + r)
        path.quadTo(left, baseTop, left + r, baseTop)

        // বাম দিক থেকে মাঝখানের উঁচু কার্ভের শুরু পর্যন্ত
        path.lineTo(bumpStartX, baseTop)

        // মাঝখানের মসৃণ উঁচু রাউন্ড কার্ভ (বাম ঢাল -> চূড়া -> ডান ঢাল)
        val controlOffsetX = (bumpEndX - bumpStartX) * 0.28f
        path.cubicTo(
            bumpStartX + controlOffsetX, baseTop,
            cx - controlOffsetX, bumpPeakY,
            cx, bumpPeakY
        )
        path.cubicTo(
            cx + controlOffsetX, bumpPeakY,
            bumpEndX - controlOffsetX, baseTop,
            bumpEndX, baseTop
        )

        // ডান দিক থেকে ডান পাশের উপরের রাউন্ড কর্নার পর্যন্ত
        path.lineTo(right - r, baseTop)
        path.quadTo(right, baseTop, right, baseTop + r)

        // ডান-নিচ হয়ে বন্ধ করা
        path.lineTo(right, bottom)
        path.close()

        canvas.drawPath(path, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
