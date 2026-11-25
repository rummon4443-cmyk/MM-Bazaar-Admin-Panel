
package com.mmbazaar.admin.ui.products

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.drawable.ColorDrawable
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import androidx.core.view.ViewCompat
import coil.load
import com.mmbazaar.admin.R
import com.mmbazaar.admin.databinding.DialogProductImageBinding

class ProductImageViewer(private val context: Context) {

    fun show(imageUrl: String) {
        val dialog = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val binding = DialogProductImageBinding.inflate(dialog.layoutInflater)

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

        imageView.scaleType = ImageView.ScaleType.MATRIX
        imageView.isClickable = true

        fun resetZoom() {
            if (imageWidth <= 0f || imageHeight <= 0f) return

            val viewWidth = imageView.width.toFloat()
            val viewHeight = imageView.height.toFloat()

            baseScale = minOf(
                viewWidth / imageWidth,
                viewHeight / imageHeight
            )

            currentScale = baseScale

            val dx = (viewWidth - imageWidth * baseScale) / 2f
            val dy = (viewHeight - imageHeight * baseScale) / 2f

            matrix.setScale(baseScale, baseScale)
            matrix.postTranslate(dx, dy)

            imageView.imageMatrix = matrix
        }

        fun limitMatrix() {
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

            val maxX = if (scaledWidth > viewWidth) 0f else minX

            val minY = if (scaledHeight > viewHeight) {
                viewHeight - scaledHeight
            } else {
                (viewHeight - scaledHeight) / 2f
            }

            val maxY = if (scaledHeight > viewHeight) 0f else minY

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

                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    val maxScale = baseScale * 5f

                    val newScale = (currentScale * detector.scaleFactor)
                        .coerceIn(baseScale, maxScale)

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
            }
        )

        val gestureDetector = GestureDetector(
            context,
            object : GestureDetector.SimpleOnGestureListener() {

                override fun onDoubleTap(e: MotionEvent): Boolean {

                    if (currentScale > baseScale * 1.1f) {
                        resetZoom()
                    } else {
                        val zoomScale = (baseScale * 2.5f)
                            .coerceAtMost(baseScale * 5f)

                        val factor = zoomScale / currentScale

                        matrix.postScale(
                            factor,
                            factor,
                            e.x,
                            e.y
                        )

                        currentScale = zoomScale
                        limitMatrix()
                    }

                    return true
                }

                override fun onScroll(
                    e1: MotionEvent?,
                    e2: MotionEvent,
                    distanceX: Float,
                    distanceY: Float
                ): Boolean {

                    if (currentScale > baseScale) {
                        matrix.postTranslate(-distanceX, -distanceY)
                        limitMatrix()
                    }

                    return true
                }
            }
        )

        imageView.setOnTouchListener { _, event ->

            scaleDetector.onTouchEvent(event)
            gestureDetector.onTouchEvent(event)

            if (event.action == MotionEvent.ACTION_UP) {
                ViewCompat.performClickOn(imageView)
            }

            true
        }

        imageView.addOnLayoutChangeListener {
                _, _, _, _, _, _, _, _, _ ->

            if (imageWidth > 0f && imageHeight > 0f) {
                resetZoom()
            }
        }

        imageView.load(imageUrl) {
            crossfade(true)

            listener(
                onSuccess = { _, result ->
                    imageWidth = result.drawable.intrinsicWidth.toFloat()
                    imageHeight = result.drawable.intrinsicHeight.toFloat()

                    imageView.post {
                        resetZoom()
                    }
                }
            )
        }

        binding.tvImageCounter.text = "1 / 1"

        binding.btnCloseImage.setOnClickListener {
            dialog.dismiss()
        }

        dialog.setOnDismissListener {
            imageView.setImageDrawable(null)
        }

        dialog.show()

        dialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT
        )
    }
}
