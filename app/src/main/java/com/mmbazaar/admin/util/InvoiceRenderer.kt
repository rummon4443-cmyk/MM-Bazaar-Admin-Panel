package com.mmbazaar.admin.util

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.core.content.FileProvider
import com.mmbazaar.admin.R
import com.mmbazaar.admin.data.model.Order
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

object InvoiceRenderer {
    private const val WIDTH = 1050
    private const val NAVY = 0xFF7890A8.toInt()       // light muted blue
    private const val GOLD = 0xFFC9AD78.toInt()       // soft champagne gold
    private const val INK = 0xFF2D4054.toInt()
    private const val PAPER = 0xFFFFFEFB.toInt()
    private const val SOFT_BLUE = 0xFFEAF0F5.toInt()

    private fun paint(color: Int, size: Float, bold: Boolean = false) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            typeface = if (bold) Typeface.create("sans-serif", Typeface.BOLD)
                       else Typeface.create("sans-serif", Typeface.NORMAL)
        }

    private fun money(value: Double) =
        String.format(Locale.US, "%,.0f", value)

    fun share(context: Context, order: Order) {
        // Download product thumbnails off the UI thread before drawing the bill.
        Thread {
            val images = order.items.map { item ->
                if (item.imageUrl.isBlank()) null else runCatching {
                    val connection = URL(item.imageUrl).openConnection() as HttpURLConnection
                    connection.connectTimeout = 8000
                    connection.readTimeout = 8000
                    connection.instanceFollowRedirects = true
                    connection.inputStream.use { BitmapFactory.decodeStream(it) }
                        .also { connection.disconnect() }
                }.getOrNull()
            }
            val bitmap = render(context, order, images)
            val id = order.id.take(8).uppercase(Locale.ROOT)
            val file = File(context.cacheDir, "MM_BAZAAR_Bill_${id}.png")
            FileOutputStream(file).use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            bitmap.recycle()
            Handler(Looper.getMainLooper()).post {
                val uri = FileProvider.getUriForFile(
                    context, "${context.packageName}.fileprovider", file
                )
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, "আপনার অর্ডার #$id এর বিল।")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "বিল শেয়ার করুন"))
            }
        }.start()
    }

    private fun render(
        context: Context,
        order: Order,
        images: List<Bitmap?>
    ): Bitmap {
        val rowHeight = 150
        val tableTop = 550
        val tableHeader = 82
        val itemCount = order.items.size
        val tableBottom = tableTop + tableHeader + itemCount * rowHeight
        val totalsTop = tableBottom + 40
        val footerTop = totalsTop + 300
        val height = footerTop + 210
        val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)
        c.drawColor(PAPER)

        // Soft MM BAZAAR watermark.
        runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.bg_mm_watermark)?.let {
                val dst = Rect(100, tableTop, 950, totalsTop + 230)
                c.drawBitmap(it, null, dst, Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 34 })
                it.recycle()
            }
        }

        val outline = paint(GOLD, 1f).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        c.drawRoundRect(16f, 16f, 1034f, (height - 16).toFloat(), 30f, 30f, outline)

        // Premium navy and gold header.
        c.drawRoundRect(20f, 20f, 1030f, 260f, 24f, 24f, paint(NAVY, 1f))
        runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_mm_logo)?.let {
                c.drawBitmap(it, null, Rect(65, 50, 250, 225),
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                it.recycle()
            }
        }
        val brand = paint(GOLD, 72f, true).apply { textAlign = Paint.Align.CENTER }
        c.drawText("MM BAZAAR", 600f, 115f, brand)
        val subtitle = paint(Color.WHITE, 34f).apply { textAlign = Paint.Align.CENTER }
        c.drawText("বিশ্বস্ত অনলাইন শপিং", 600f, 165f, subtitle)
        val tag = paint(GOLD, 38f, true).apply { textAlign = Paint.Align.CENTER }
        c.drawRoundRect(790f, 185f, 1000f, 245f, 20f, 20f, outline)
        c.drawText("INVOICE", 895f, 228f, tag)

        // Customer / invoice information.
        val panel = paint(GOLD, 1f).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        c.drawRoundRect(40f, 290f, 1010f, 510f, 22f, 22f, panel)
        c.drawRect(40f, 315f, 53f, 485f, paint(NAVY, 1f))
        val info = paint(INK, 31f)
        val id = order.id.take(8).uppercase(Locale.ROOT)
        c.drawText("ইনভয়েস: #$id", 80f, 350f, info)
        c.drawText("গ্রাহক: ${order.customer_name.take(38)}", 80f, 400f, info)
        c.drawText("ফোন: ${order.phone.take(28)}", 80f, 450f, info)
        c.drawText("ঠিকানা: ${order.address.take(48)}", 80f, 495f, info)

        // Product table with every ordered item and its downloaded image.
        c.drawRoundRect(30f, tableTop.toFloat(), 1020f, tableBottom.toFloat(),
            22f, 22f, panel)
        c.drawRoundRect(30f, tableTop.toFloat(), 1020f,
            (tableTop + tableHeader).toFloat(), 20f, 20f, paint(NAVY, 1f))
        val header = paint(INK, 29f, true).apply {
            textAlign = Paint.Align.CENTER
        }
        c.drawText("পণ্যের ছবি", 135f, (tableTop + 53).toFloat(), header)
        c.drawText("পণ্যের নাম", 445f, (tableTop + 53).toFloat(), header)
        c.drawText("পরিমাণ", 755f, (tableTop + 53).toFloat(), header)
        c.drawText("মোট মূল্য", 925f, (tableTop + 53).toFloat(), header)

        val divider = paint(GOLD, 1f).apply { strokeWidth = 2f }
        c.drawLine(240f, tableTop.toFloat(), 240f, tableBottom.toFloat(), divider)
        c.drawLine(665f, tableTop.toFloat(), 665f, tableBottom.toFloat(), divider)
        c.drawLine(835f, tableTop.toFloat(), 835f, tableBottom.toFloat(), divider)

        order.items.forEachIndexed { index, item ->
            val top = tableTop + tableHeader + index * rowHeight
            if (index > 0) c.drawLine(30f, top.toFloat(), 1020f, top.toFloat(), divider)
            val image = images.getOrNull(index)
            if (image != null) {
                val dst = Rect(55, top + 12, 225, top + rowHeight - 12)
                c.drawRoundRect(dst.left.toFloat(), dst.top.toFloat(),
                    dst.right.toFloat(), dst.bottom.toFloat(), 14f, 14f, panel)
                c.save()
                val clip = Path().apply {
                    addRoundRect(RectF(dst), 12f, 12f, Path.Direction.CW)
                }
                c.clipPath(clip)
                c.drawBitmap(image, null, dst,
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                c.restore()
                image.recycle()
            } else {
                c.drawRoundRect(55f, (top + 12).toFloat(), 225f,
                    (top + rowHeight - 12).toFloat(), 14f, 14f, panel)
                val placeholder = paint(INK, 22f).apply { textAlign = Paint.Align.CENTER }
                c.drawText("ছবি নেই", 140f, (top + 83).toFloat(), placeholder)
            }
            val namePaint = paint(INK, 27f, true)
            c.drawText(item.title.take(27), 260f, (top + 82).toFloat(), namePaint)
            val qtyPaint = paint(INK, 28f).apply { textAlign = Paint.Align.CENTER }
            c.drawText(item.qty.toString(), 750f, (top + 82).toFloat(), qtyPaint)
            c.drawText("৳${money(item.price * item.qty)}", 855f,
                (top + 82).toFloat(), paint(INK, 25f, true))
        }

        // Totals, with no payment-status panel.
        c.drawRoundRect(650f, totalsTop.toFloat(), 1015f,
            (totalsTop + 250).toFloat(), 22f, 22f, panel)
        val totalText = paint(INK, 30f, true)
        c.drawText("সাবটোটাল: ৳${money(order.subtotal)}", 680f,
            (totalsTop + 58).toFloat(), totalText)
        c.drawText("ডেলিভারি: ৳${money(order.delivery_charge)}", 680f,
            (totalsTop + 112).toFloat(), totalText)
        c.drawRoundRect(665f, (totalsTop + 145).toFloat(), 1000f,
            (totalsTop + 235).toFloat(), 16f, 16f, paint(SOFT_BLUE, 1f))
        c.drawText("সর্বমোট: ৳${money(order.total_amount)}", 690f,
            (totalsTop + 203).toFloat(), paint(INK, 29f, true))

        val thanks = paint(NAVY, 31f, true)
        c.drawText("আমাদের সাথে কেনাকাটার জন্য ধন্যবাদ!", 65f,
            (totalsTop + 205).toFloat(), thanks)

        // Signature footer.
        c.drawRect(20f, footerTop.toFloat(), 1030f, (height - 20).toFloat(),
            paint(SOFT_BLUE, 1f))
        val dashed = paint(INK, 1f).apply {
            strokeWidth = 2f
            pathEffect = DashPathEffect(floatArrayOf(8f, 8f), 0f)
        }
        c.drawLine(75f, (footerTop + 100).toFloat(), 455f,
            (footerTop + 100).toFloat(), dashed)
        c.drawLine(595f, (footerTop + 100).toFloat(), 975f,
            (footerTop + 100).toFloat(), dashed)
        c.drawText("ডেলিভারি ম্যানের স্বাক্ষর", 90f,
            (footerTop + 155).toFloat(), paint(INK, 26f))
        c.drawText("গ্রাহকের স্বাক্ষর", 690f,
            (footerTop + 155).toFloat(), paint(INK, 26f))

        return bitmap
    }
}
