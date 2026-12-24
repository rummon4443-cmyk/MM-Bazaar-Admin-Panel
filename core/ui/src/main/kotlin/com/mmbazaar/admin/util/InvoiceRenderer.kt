package com.mmbazaar.admin.util

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.Handler
import android.os.Looper
import androidx.core.content.FileProvider
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.data.model.Order
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/** Renders a customer-facing MM BAZAAR invoice in the supplied navy-and-gold reference style. */
object InvoiceRenderer {
    private const val WIDTH = 1050
    private const val NAVY = 0xFFF2F2F2.toInt()
    private const val NAVY_2 = 0xFFE8E8E8.toInt()
    private const val GOLD = 0xFFBDBDBD.toInt()
    private const val GOLD_LIGHT = 0xFF303030.toInt()
    private const val PAPER = 0xFFFFFFFF.toInt()
    private const val INK = 0xFF202020.toInt()
    private const val MUTED = 0xFF777777.toInt()
    private const val WHITE = Color.WHITE

    private fun textPaint(size: Float, color: Int = INK, bold: Boolean = false): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            textSize = size
            this.color = color
            typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

    private fun rounded(
        c: Canvas, l: Float, t: Float, r: Float, b: Float, radius: Float,
        color: Int, stroke: Int? = null, strokeWidth: Float = 2f
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        c.drawRoundRect(l, t, r, b, radius, radius, p)
        if (stroke != null) {
            p.color = stroke
            p.style = Paint.Style.STROKE
            p.strokeWidth = strokeWidth
            c.drawRoundRect(l, t, r, b, radius, radius, p)
        }
    }

    private fun fit(c: Canvas, value: String, x: Float, baseline: Float, maxWidth: Float, p: Paint) {
        if (value.isBlank()) return
        var s = value.replace('\n', ' ').trim()
        if (p.measureText(s) > maxWidth) {
            while (s.isNotEmpty() && p.measureText("$s…") > maxWidth) s = s.dropLast(1)
            s += "…"
        }
        c.drawText(s, x, baseline, p)
    }

    private fun money(v: Double): String = String.format(Locale.US, "%,.0f", v)

    private fun drawImageFit(c: Canvas, bitmap: Bitmap, dst: Rect, crop: Boolean = false, alpha: Int = 255) {
        if (bitmap.width <= 0 || bitmap.height <= 0) return
        val save = c.save()
        c.clipRect(dst)
        val scale = if (crop) maxOf(dst.width().toFloat() / bitmap.width, dst.height().toFloat() / bitmap.height)
                    else minOf(dst.width().toFloat() / bitmap.width, dst.height().toFloat() / bitmap.height)
        val w = bitmap.width * scale
        val h = bitmap.height * scale
        val left = dst.centerX() - w / 2f
        val top = dst.centerY() - h / 2f
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.alpha = alpha }
        c.drawBitmap(bitmap, null, RectF(left, top, left + w, top + h), p)
        c.restoreToCount(save)
    }

    fun share(context: Context, order: Order, hotlineNumber: String = "") {
        Thread {
            val images = order.items.map { item ->
                if (item.imageUrl.isBlank()) null else runCatching {
                    val connection = URL(item.imageUrl).openConnection() as HttpURLConnection
                    connection.connectTimeout = 8000
                    connection.readTimeout = 8000
                    connection.instanceFollowRedirects = true
                    try {
                        connection.inputStream.use { BitmapFactory.decodeStream(it) }
                    } finally {
                        connection.disconnect()
                    }
                }.getOrNull()
            }
            val bitmap = render(context, order, images, hotlineNumber)
            val id = order.id.take(8).uppercase(Locale.ROOT)
            val file = File(context.cacheDir, "MM_BAZAAR_Bill_${id}.png")
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            images.filterNotNull().forEach { if (!it.isRecycled) it.recycle() }

            Handler(Looper.getMainLooper()).post {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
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

    private fun render(context: Context, order: Order, images: List<Bitmap?>, hotlineNumber: String): Bitmap {
        val margin = 30f
        val tableTop = 535
        val headerH = 76
        val rowH = 184
        val rows = maxOf(1, order.items.size)
        val tableBottom = tableTop + headerH + rows * rowH
        val summaryTop = tableBottom + 26
        val summaryH = 220
        val infoStripTop = summaryTop + summaryH + 24
        val infoStripH = 132
        val footerTop = infoStripTop + infoStripH + 26
        val height = footerTop + 190

        val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)
        c.drawColor(PAPER)

        // Clean white invoice canvas with a thin neutral border. No watermark/background image.
        rounded(c, 14f, 14f, 1036f, height - 14f, 18f, PAPER, GOLD, 2f)

        // Plain light header with neutral borders.
        rounded(c, 22f, 22f, 1028f, 244f, 16f, 0xFFF7F7F7.toInt(), GOLD, 2f)
        val goldBand = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE5E5E5.toInt() }
        val topPath = Path().apply {
            moveTo(25f, 215f); lineTo(230f, 244f); lineTo(820f, 244f)
            lineTo(1025f, 215f); lineTo(1025f, 230f); lineTo(820f, 253f)
            lineTo(230f, 253f); lineTo(25f, 230f); close()
        }
        c.drawPath(topPath, goldBand)
        val brand = textPaint(69f, GOLD_LIGHT, true).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.create("serif", Typeface.BOLD) }
        c.drawText("MM BAZAAR", 565f, 112f, brand)
        val subtitle = textPaint(31f, INK, true).apply { textAlign = Paint.Align.CENTER }
        c.drawText("বিশ্বস্ত অনলাইন শপিং", 565f, 158f, subtitle)
        val hotlinePaint = textPaint(27f, INK, false).apply { textAlign = Paint.Align.CENTER }
        val hotlineText = hotlineNumber.trim()
            .takeIf { it.isNotBlank() }
            ?.let { "গ্রাহকসেবা • $it" }
            ?: "গ্রাহকসেবা • MM BAZAAR"
        fit(c, hotlineText, 565f, 207f, 470f, hotlinePaint)
        rounded(c, 805f, 112f, 995f, 174f, 20f, 0xFFF7F7F7.toInt(), GOLD, 2f)
        val inv = textPaint(32f, GOLD_LIGHT, true).apply { textAlign = Paint.Align.CENTER }
        c.drawText("INVOICE", 900f, 153f, inv)

        // Customer block: stacked rows, matching the reference image.
        rounded(c, margin, 270f, 1020f, 500f, 20f, 0xFFFCFCFA.toInt(), GOLD, 3f)
        rounded(c, 30f, 288f, 40f, 482f, 5f, 0xFFBDBDBD.toInt())
        val info = textPaint(29f, INK, true)
        val infoRows = listOf(
            "▤  ইনভয়েস: #${order.id.take(8).uppercase(Locale.ROOT)}",
            "●  গ্রাহক: ${order.customer_name}",
            "☎  ফোন: ${order.phone}",
            "◆  ঠিকানা: ${order.address}"
        )
        infoRows.forEachIndexed { i, line -> fit(c, line, 80f, 326f + i * 52f, 900f, if (i == 3) textPaint(20f, INK, true) else info) }

        // Product table with the same four-column structure.
        rounded(c, margin, tableTop.toFloat(), 1020f, tableBottom.toFloat(), 18f, WHITE, GOLD, 3f)
        rounded(c, margin, tableTop.toFloat(), 1020f, (tableTop + headerH).toFloat(), 18f, NAVY, GOLD, 2f)
        val head = textPaint(28f, INK, true).apply { textAlign = Paint.Align.CENTER }
        c.drawText("পণ্যের ছবি", 125f, (tableTop + 49).toFloat(), head)
        c.drawText("পণ্যের নাম", 450f, (tableTop + 49).toFloat(), head)
        c.drawText("পরিমাণ", 755f, (tableTop + 49).toFloat(), head)
        c.drawText("মোট মূল্য", 925f, (tableTop + 49).toFloat(), head)

        val x1 = 238f
        val x2 = 680f
        val x3 = 838f
        val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD; strokeWidth = 2f }
        for (i in 0 until rows) {
            val top = tableTop + headerH + i * rowH
            if (i > 0) c.drawLine(margin, top.toFloat(), 1020f, top.toFloat(), grid)
            val item = order.items.getOrNull(i)
            val imageRect = Rect(52, top + 15, 222, top + rowH - 15)
            rounded(c, imageRect.left.toFloat(), imageRect.top.toFloat(), imageRect.right.toFloat(),
                imageRect.bottom.toFloat(), 15f, WHITE, GOLD, 3f)
            val productImage = images.getOrNull(i)
            if (productImage != null && !productImage.isRecycled) {
                drawImageFit(c, productImage, Rect(imageRect.left + 7, imageRect.top + 7,
                    imageRect.right - 7, imageRect.bottom - 7), crop = false)
            } else {
                val noImg = textPaint(19f, MUTED, true).apply { textAlign = Paint.Align.CENTER }
                c.drawText("ছবি নেই", imageRect.exactCenterX(), imageRect.exactCenterY(), noImg)
            }
            if (item != null) {
                val name = buildString {
                    append(item.title)
                    if (item.selectedSize.isNotBlank()) append(" • ${item.selectedSize}")
                    if (item.selectedColor.isNotBlank()) append(" • ${item.selectedColor}")
                }
                val namePaint = textPaint(23f, INK, true)
                val nameWords = name.split(Regex("\\s+"))
                var nameLine1 = ""
                var nameLine2 = ""
                for (word in nameWords) {
                    val candidate = if (nameLine1.isEmpty()) word else "$nameLine1 $word"
                    if (namePaint.measureText(candidate) <= 405f && nameLine2.isEmpty()) nameLine1 = candidate
                    else nameLine2 = if (nameLine2.isEmpty()) word else "$nameLine2 $word"
                }
                fit(c, nameLine1, 258f, (top + 83).toFloat(), 405f, namePaint)
                if (nameLine2.isNotEmpty()) fit(c, nameLine2, 258f, (top + 116).toFloat(), 405f, namePaint)
                val qty = textPaint(29f, INK, true).apply { textAlign = Paint.Align.CENTER }
                c.drawText(item.qty.toString(), 759f, (top + 99).toFloat(), qty)
                val amount = textPaint(27f, INK, true).apply { textAlign = Paint.Align.CENTER }
                c.drawText("৳${money(item.price * item.qty)}", 929f, (top + 99).toFloat(), amount)
            }
        }
        c.drawLine(x1, tableTop.toFloat(), x1, tableBottom.toFloat(), grid)
        c.drawLine(x2, tableTop.toFloat(), x2, tableBottom.toFloat(), grid)
        c.drawLine(x3, tableTop.toFloat(), x3, tableBottom.toFloat(), grid)
        rounded(c, margin, tableTop.toFloat(), 1020f, tableBottom.toFloat(), 18f, Color.TRANSPARENT, GOLD, 3f)

        // Totals panel on the right; use the existing order amounts without recalculating them.
        rounded(c, 600f, summaryTop.toFloat(), 1020f, (summaryTop + summaryH).toFloat(),
            20f, 0xFFFFFEFC.toInt(), GOLD, 4f)
        val label = textPaint(28f, INK, true)
        val value = textPaint(29f, INK, true).apply { textAlign = Paint.Align.RIGHT }
        c.drawText("সাবটোটাল:", 635f, (summaryTop + 55).toFloat(), label)
        c.drawText("৳${money(order.subtotal)}", 985f, (summaryTop + 55).toFloat(), value)
        c.drawText("ডেলিভারি:", 635f, (summaryTop + 108).toFloat(), label)
        c.drawText("৳${money(order.delivery_charge)}", 985f, (summaryTop + 108).toFloat(), value)
        rounded(c, 612f, (summaryTop + 139).toFloat(), 1008f, (summaryTop + 207).toFloat(),
            14f, NAVY, GOLD, 3f)
        c.drawText("সর্বমোট: ৳${money(order.total_amount)}", 810f,
            (summaryTop + 184).toFloat(), textPaint(32f, GOLD_LIGHT, true).apply { textAlign = Paint.Align.CENTER })

        // Payment panel uses payment_method only; it deliberately does not falsely claim "paid".
        rounded(c, 55f, infoStripTop.toFloat(), 435f, (infoStripTop + infoStripH).toFloat(),
            24f, NAVY, GOLD, 4f)
        val paymentMethod = when (order.payment_method.lowercase(Locale.ROOT)) {
            "cod", "cash", "cash_on_delivery" -> "ক্যাশ অন ডেলিভারি"
            "bkash" -> "বিকাশ"
            "nagad" -> "নগদ"
            else -> order.payment_method.ifBlank { "উল্লেখ নেই" }
        }
        val payTitle = textPaint(27f, INK, true).apply { textAlign = Paint.Align.CENTER }
        val payValue = textPaint(27f, GOLD_LIGHT, true).apply { textAlign = Paint.Align.CENTER }
        c.drawText("পেমেন্ট পদ্ধতি", 245f, (infoStripTop + 51).toFloat(), payTitle)
        fit(c, paymentMethod, 105f, (infoStripTop + 96).toFloat(), 280f, payValue)
        if (!order.trx_id.isNullOrBlank()) {
            fit(c, "TrxID: ${order.trx_id}", 90f, (infoStripTop + 121).toFloat(), 310f,
                textPaint(17f, WHITE, false))
        }

        val thanks = textPaint(34f, NAVY, true).apply { textAlign = Paint.Align.CENTER }
        c.drawText("আমাদের সাথে কেনাকাটার জন্য ধন্যবাদ!", 735f,
            (infoStripTop + 75).toFloat(), thanks)
        val flourish = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GOLD
            style = Paint.Style.STROKE
            strokeWidth = 5f
            strokeCap = Paint.Cap.ROUND
        }
        c.drawArc(520f, (infoStripTop + 82).toFloat(), 980f, (infoStripTop + 150).toFloat(),
            15f, 145f, false, flourish)

        // Navy signature footer with gold divider and two signature lines.
        rounded(c, 22f, footerTop.toFloat(), 1028f, (height - 22).toFloat(), 20f, NAVY, GOLD, 4f)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE8D9B5.toInt()
            strokeWidth = 2.5f
            pathEffect = DashPathEffect(floatArrayOf(9f, 8f), 0f)
        }
        val customerLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF777777.toInt()
            strokeWidth = 2f
        }
        c.drawLine(585f, (footerTop + 91).toFloat(), 972f, (footerTop + 91).toFloat(), customerLine)
        val footerText = textPaint(25f, INK, true)
        c.drawText("গ্রাহকের স্বাক্ষর", 675f, (footerTop + 139).toFloat(), footerText)

        return bitmap
    }
}
