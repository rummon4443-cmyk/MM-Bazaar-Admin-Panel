package com.mmbazaar.admin.ui.products

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.drawable.ColorDrawable
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.WindowManager
import android.widget.ImageView
import coil.load
import com.mmbazaar.admin.R
import com.mmbazaar.admin.databinding.DialogProductImageBinding
import kotlin.math.max
import kotlin.math.min

class ProductImageViewer(private val context: Context) {

    fun show(imageUrl: String) {
        val dialog = Dialog(
            context,
            android.R.style.Theme_Black_NoTitleBar_Fullscreen
        )

        val binding = DialogProductImageBinding.inflate(
            dialog.layoutInflater
        )

        dialog.setContentView(binding.root)

        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.BLACK))
            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
            addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        }

        val imageView = binding.ivFullProductImage
        val matrix = Matrix()

        var baseScale = 1f
        var currentScale = 1f

        var imageWidth = 0f
        var imageHeight = 0f

        var lastX = 0f
        var lastY = 0f
        var moved = false

        imageView.scaleType = ImageView.ScaleType.MATRIX
        imageView.isClickable = true

        fun resetZoom() {
            if (
                imageWidth <= 0f ||
                imageHeight <= 0f ||
                imageView.width <= 0 ||
                imageView.height <= 0
            ) {
                return
            }

            val viewWidth = imageView.width.toFloat()
            val viewHeight = imageView.height.toFloat()

            baseScale = min(
                viewWidth / imageWidth,
                viewHeight / imageHeight
            )

            currentScale = baseScale

            val dx = (viewWidth - imageWidth * baseScale) / 2f
            val dy = (viewHeight - imageHeight * baseScale) / 2f

            matrix.reset()
            matrix.setScale(baseScale, baseScale)
            matrix.postTranslate(dx, dy)

            imageView.imageMatrix = matrix
        }

        fun limitMatrix() {
            if (
                imageWidth <= 0f ||
                imageHeight <= 0f ||
                imageView.width <= 0 ||
                imageView.height <= 0
            ) {
                return
            }

            val values = FloatArray(9)
            matrix.getValues(values)

            val viewWidth = imageView.width.toFloat()
            val viewHeight = imageView.height.toFloat()

            val scaledWidth = imageWidth * currentScale
            val scaledHeight = imageHeight * currentScale

            val minX = if (scaledWidth > viewWidth) {
                viewWidth - scaledWidth
            } else {
                (viewWidth - scaledWidth) / 2f
            }

            val maxX = if (scaledWidth > viewWidth) {
                0f
            } else {
                minX
            }

            val minY = if (scaledHeight > viewHeight) {
                viewHeight - scaledHeight
            } else {
                (viewHeight - scaledHeight) / 2f
            }

            val maxY = if (scaledHeight > viewHeight) {
                0f
            } else {
                minY
            }

            values[Matrix.MTRANS_X] =
                values[Matrix.MTRANS_X].coerceIn(minX, maxX)

            values[Matrix.MTRANS_Y] =
                values[Matrix.MTRANS_Y].coerceIn(minY, maxY)

            matrix.setValues(values)
            imageView.imageMatrix = matrix
        }

        val scaleDetector = ScaleGestureDetector(
            context,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {

                override fun onScale(
                    detector: ScaleGestureDetector
                ): Boolean {

                    if (baseScale <= 0f || currentScale <= 0f) {
                        return false
                    }

                    val maxScale = baseScale * 5f

                    val newScale = (
                        currentScale * detector.scaleFactor
                    ).coerceIn(baseScale, maxScale)

                    val factor = newScale / currentScale

                    matrix.postScale(
                        factor,
                        factor,
                        detector.focusX,
                        detector.focusY
                    )

                    currentScale = newScale

                    limitMatrix()

                    return true
                }

                override fun onScaleEnd(
                    detector: ScaleGestureDetector
                ) {
                    if (currentScale <= baseScale * 1.02f) {
                        resetZoom()
                    }
                }
            }
        )

        val gestureDetector = GestureDetector(
            context,
            object : GestureDetector.SimpleOnGestureListener() {

                override fun onDown(e: MotionEvent): Boolean {
                    return true
                }

                override fun onDoubleTap(e: MotionEvent): Boolean {

                    if (currentScale > baseScale * 1.1f) {
                        resetZoom()
                    } else {
                        val targetScale = baseScale * 2.5f
                        val factor = targetScale / currentScale

                        matrix.postScale(
                            factor,
                            factor,
                            e.x,
                            e.y
                        )

                        currentScale = targetScale

                        limitMatrix()
                    }

                    return true
                }
            }
        )

        imageView.setOnTouchListener { _, event ->

            scaleDetector.onTouchEvent(event)
            gestureDetector.onTouchEvent(event)

            when (event.actionMasked) {

                MotionEvent.ACTION_DOWN -> {
                    lastX = event.x
                    lastY = event.y
                    moved = false
                }

                MotionEvent.ACTION_POINTER_DOWN -> {
                    moved = true
                }

                MotionEvent.ACTION_MOVE -> {

                    if (
                        event.pointerCount == 1 &&
                        !scaleDetector.isInProgress &&
                        currentScale > baseScale * 1.01f
                    ) {
                        val dx = event.x - lastX
                        val dy = event.y - lastY

                        if (kotlin.math.abs(dx) > 1f ||
                            kotlin.math.abs(dy) > 1f
                        ) {
                            moved = true
                        }

                        matrix.postTranslate(dx, dy)
                        limitMatrix()
                    }

                    lastX = event.x
                    lastY = event.y
                }

                MotionEvent.ACTION_POINTER_UP -> {
                    val remainingIndex =
                        if (event.actionIndex == 0) 1 else 0

                    if (remainingIndex < event.pointerCount) {
                        lastX = event.getX(remainingIndex)
                        lastY = event.getY(remainingIndex)
                    }
                }

                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        imageView.performClick()
                    }
                }

                MotionEvent.ACTION_CANCEL -> {
                    moved = false
                }
            }

            true
        }

        imageView.addOnLayoutChangeListener {
                _, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom ->

            val sizeChanged =
                right - left != oldRight - oldLeft ||
                bottom - top != oldBottom - oldTop

            if (sizeChanged && imageWidth > 0f && imageHeight > 0f) {
                resetZoom()
            }
        }

        binding.tvImageCounter.text = "1 / 1"

        binding.btnCloseImage.setOnClickListener {
            dialog.dismiss()
        }

        dialog.setOnDismissListener {
            imageView.setImageDrawable(null)
            matrix.reset()
        }

        dialog.show()

        dialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT
        )

        imageView.load(imageUrl) {
            crossfade(true)

            listener(
                onSuccess = { _, result ->

                    imageWidth =
                        result.drawable.intrinsicWidth.toFloat()

                    imageHeight =
                        result.drawable.intrinsicHeight.toFloat()

                    imageView.post {
                        resetZoom()
                    }
                }
            )
        }
    }
}
