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

        // মাঝখানের উঁচু কার্ভ বাম্পের জন্য উপরের বেসলাইন নিচে নামানো হয়েছে
        // এবং নিচের অংশ ও দুই পাশ রাউন্ডেড রাখা হয়েছে যাতে নিচে সাদা অংশ পরিষ্কার থাকে
        val bumpH = centerBumpHeightPx.coerceAtMost(h * 0.28f)
        val baseTop = top + bumpH
        val r = cornerRadiusPx.coerceAtMost((right - left) * 0.25f).coerceAtMost((bottom - baseTop) * 0.45f)

        val cx = (left + right) * 0.5f
        val bumpStartX = (cx - centerBumpHalfWidthPx).coerceAtLeast(left + r + 8f)
        val bumpEndX = (cx + centerBumpHalfWidthPx).coerceAtMost(right - r - 8f)
        val bumpPeakY = top

        path.reset()
        // বাম-নিচের রাউন্ড কর্নার থেকে শুরু
        path.moveTo(left + r, bottom)
        path.quadTo(left, bottom, left, bottom - r)

        // বাম পাশ হয়ে উপরের রাউন্ড কর্নার
        path.lineTo(left, baseTop + r)
        path.quadTo(left, baseTop, left + r, baseTop)

        // মাঝখানের উঁচু কার্ভ বাম্পের শুরু পর্যন্ত
        path.lineTo(bumpStartX, baseTop)

        // মাঝখানের মসৃণ উঁচু রাউন্ড কার্ভ (বাম ঢাল -> চূড়া -> ডান ঢাল)
        val controlOffsetX = (bumpEndX - bumpStartX) * 0.30f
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

        // ডান পাশ হয়ে উপরের রাউন্ড কর্নার
        path.lineTo(right - r, baseTop)
        path.quadTo(right, baseTop, right, baseTop + r)

        // ডান পাশ হয়ে ডান-নিচের রাউন্ড কর্নার ও নিচের প্রান্ত বন্ধ করা
        path.lineTo(right, bottom - r)
        path.quadTo(right, bottom, right - r, bottom)
        path.lineTo(left + r, bottom)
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
