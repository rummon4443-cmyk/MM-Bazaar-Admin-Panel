package com.mmbazaar.admin.ui.products

import android.Manifest
import android.app.Activity
import android.app.Dialog
import android.content.ContentValues
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.media.MediaScannerConnection
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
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
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import com.mmbazaar.admin.R
import com.mmbazaar.admin.databinding.DialogProductImageBinding
import kotlin.math.max
import kotlin.math.min

class ProductImageViewer(private val context: Context) {

    private val downloadExecutor = Executors.newSingleThreadExecutor()
    private val httpClient = OkHttpClient()

    private fun downloadImage(imageUrl: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            if (context is Activity) {
                ActivityCompat.requestPermissions(
                    context,
                    arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                    7301
                )
                Toast.makeText(
                    context,
                    "স্টোরেজ অনুমতি দিন, তারপর আবার ডাউনলোড চাপুন",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(context, "স্টোরেজ অনুমতি প্রয়োজন", Toast.LENGTH_LONG).show()
            }
            return
        }

        Toast.makeText(context, "ছবি ডাউনলোড হচ্ছে...", Toast.LENGTH_SHORT).show()

        downloadExecutor.execute {
            var saved = false
            try {
                val request = Request.Builder().url(imageUrl).build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    val body = response.body ?: throw IllegalStateException("ছবি পাওয়া যায়নি")
                    val mimeType = body.contentType()?.toString()?.substringBefore(';')
                        ?: "image/jpeg"
                    val extension = when {
                        mimeType.contains("png", ignoreCase = true) -> "png"
                        mimeType.contains("webp", ignoreCase = true) -> "webp"
                        mimeType.contains("gif", ignoreCase = true) -> "gif"
                        else -> "jpg"
                    }
                    val fileName = "MM-Bazaar-${System.currentTimeMillis()}.$extension"

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val values = ContentValues().apply {
                            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                            put(
                                MediaStore.Images.Media.RELATIVE_PATH,
                                "${Environment.DIRECTORY_PICTURES}/MM-Bazaar"
                            )
                            put(MediaStore.Images.Media.IS_PENDING, 1)
                        }
                        val resolver = context.contentResolver
                        val uri = resolver.insert(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            values
                        ) ?: throw IllegalStateException("Gallery-তে ফাইল তৈরি করা যায়নি")

                        try {
                            resolver.openOutputStream(uri)?.use { output ->
                                body.byteStream().use { input -> input.copyTo(output) }
                            } ?: throw IllegalStateException("ফাইল সেভ করা যায়নি")
                            val completed = ContentValues().apply {
                                put(MediaStore.Images.Media.IS_PENDING, 0)
                            }
                            resolver.update(uri, completed, null, null)
                        } catch (error: Exception) {
                            resolver.delete(uri, null, null)
                            throw error
                        }
                    } else {
                        val pictures = Environment.getExternalStoragePublicDirectory(
                            Environment.DIRECTORY_PICTURES
                        )
                        val folder = File(pictures, "MM-Bazaar")
                        if (!folder.exists() && !folder.mkdirs()) {
                            throw IllegalStateException("ফোল্ডার তৈরি করা যায়নি")
                        }
                        val file = File(folder, fileName)
                        FileOutputStream(file).use { output ->
                            body.byteStream().use { input -> input.copyTo(output) }
                        }
                        MediaScannerConnection.scanFile(
                            context,
                            arrayOf(file.absolutePath),
                            arrayOf(mimeType),
                            null
                        )
                    }
                    saved = true
                }
            } catch (error: Exception) {
                android.util.Log.e("ProductImageViewer", "Image download failed", error)
            }

            (context as? Activity)?.runOnUiThread {
                Toast.makeText(
                    context,
                    if (saved) "ছবি Gallery-তে সেভ হয়েছে" else "ছবি ডাউনলোড করা যায়নি",
                    Toast.LENGTH_LONG
                ).show()
            } ?: run {
                Toast.makeText(
                    context,
                    if (saved) "ছবি Gallery-তে সেভ হয়েছে" else "ছবি ডাউনলোড করা যায়নি",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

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

        binding.btnDownloadImage.setOnClickListener {
            downloadImage(imageUrl)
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
