package com.mmbazaar.admin.util

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.EditText
import com.google.android.material.snackbar.Snackbar
import android.net.Uri
import androidx.core.content.FileProvider
import com.mmbazaar.admin.R
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.Product
import java.io.File
import java.io.FileOutputStream
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.*

object AdminUtils {
    fun styleFormField(field: EditText) {
        val density = field.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        field.textSize = 15f
        field.setTextColor(field.context.getColor(R.color.text_main))
        field.setHintTextColor(field.context.getColor(R.color.text_muted))
        field.minHeight = dp(54)
        field.setPadding(dp(16), dp(13), dp(16), dp(13))
        field.background = androidx.core.content.ContextCompat.getDrawable(field.context, R.drawable.bg_login_field)
    }

    fun showFeedback(anchor: View, message: String, isError: Boolean = false) {
        val context = anchor.context
        val snackbar = Snackbar.make(
            anchor,
            if (isError) "⚠  $message" else "✓  $message",
            if (isError) Snackbar.LENGTH_LONG else Snackbar.LENGTH_SHORT
        )
        val color = context.getColor(if (isError) R.color.status_danger else R.color.palette_navy)
        snackbar.view.background = GradientDrawable().apply {
            setColor(color)
            cornerRadius = 16f * context.resources.displayMetrics.density
        }
        snackbar.setTextColor(context.getColor(android.R.color.white))
        snackbar.setAction("বন্ধ") { snackbar.dismiss() }
        snackbar.setActionTextColor(context.getColor(R.color.palette_gold))
        snackbar.animationMode = Snackbar.ANIMATION_MODE_SLIDE
        snackbar.show()
    }

    private val SMART_SYNONYMS = listOf(
        listOf("ঘড়ি","ঘড়ি","watch","watches","smartwatch","clock","timepiece"),
        listOf("জুতা","স্যান্ডেল","স্নিকার","shoe","shoes","sandal","sandals","sneaker","footwear","boot","loafer"),
        listOf("চশমা","সানগ্লাস","glass","glasses","sunglass","sunglasses","eyewear"),
        listOf("পারফিউম","সুগন্ধি","আতর","বডি স্প্রে","perfume","perfumes","fragrance","attar","spray","cologne"),
        listOf("ব্যাগ","মানিব্যাগ","পার্স","ব্যাকপ্যাক","bag","bags","purse","backpack","wallet","handbag"),
        listOf("জামা","শার্ট","টিশার্ট","টি-শার্ট","গেঞ্জি","প্যান্ট","পাঞ্জাবি","shirt","t-shirt","tshirt","polo","pant","pants","panjabi","jeans","men","mens"),
        listOf("শাড়ি","শাড়ী","শাড়ি","থ্রি পিস","বোরকা","হিজাব","কুর্তি","মহিলা","মেয়ে","মেয়ে","women","womens","lady","ladies","saree","kurti","borka","hijab","dress"),
        listOf("বিউটি","ক্রিম","ত্বক","মেকআপ","লিপস্টিক","ফেসওয়াশ","beauty","skin","skincare","cream","serum","cosmetic","cosmetics","makeup","facewash"),
        listOf("গয়না","গয়না","গহনা","আংটি","চুড়ি","চুরি","নেকলেস","jewel","jewelry","jewellery","gold","ring","necklace","bangle","earring"),
        listOf("মোবাইল","ফোন","ইলেকট্রনিক্স","হেডফোন","এয়ারবাড","চার্জার","mobile","phone","electronic","electronics","gadget","gadgets","headphone","earbuds","airpods","charger","speaker"),
        listOf("খেলনা","বাচ্চা","toy","toys","kid","kids","baby"),
        listOf("খাতা","বই","কলম","স্টেশনারি","stationery","book","books","pen","notebook"),
        listOf("রান্না","কিচেন","বোতল","ফ্লাস্ক","kitchen","cook","cookware","utensil","bottle","flask","blender"),
        listOf("ঘর","হোম","লাইট","ল্যাম্প","চাদর","home","living","decor","furniture","lamp","bedsheet"),
        listOf("খাবার","ফুড","গ্রোসারি","food","grocery","snack","honey","tea"),
        listOf("ব্যায়াম","ব্যায়াম","স্বাস্থ্য","ফিটনেস","health","fitness","gym")
    )

    fun nfc(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFC).lowercase(Locale.ROOT)

    fun getSmartSearchTokens(rawTerm: String): List<String> {
        val norm = nfc(rawTerm).trim()
        if (norm.isEmpty()) return emptyList()
        val tokens = linkedSetOf(norm)
        for (group in SMART_SYNONYMS) {
            val ng = group.map { nfc(it) }
            if (ng.any { it.contains(norm) || (norm.length >= 2 && norm.contains(it)) }) {
                tokens.addAll(ng)
            }
        }
        return tokens.toList()
    }

    fun nowIso(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date())

    fun todayLocalDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun buildWhatsAppUrl(rawPhone: String, message: String): String {
        var clean = rawPhone.replace(Regex("[^0-9]"), "")
        clean = when {
            clean.startsWith("880") && clean.length == 13 -> clean
            clean.startsWith("88") && clean.length == 12 -> "880" + clean.drop(2)
            clean.startsWith("0") && clean.length == 11 -> "880" + clean.drop(1)
            clean.startsWith("1") && clean.length == 10 -> "880$clean"
            else -> clean
        }
        return "https://wa.me/$clean?text=${Uri.encode(message)}"
    }

    fun openWhatsApp(context: Context, phone: String, message: String) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(buildWhatsAppUrl(phone, message))))
    }

    fun shareInvoiceImage(context: Context, order: Order, hotline: String = "") {
        InvoiceRenderer.share(context, order, hotline)
    }

    fun shareCatalogImages(context: Context, products: List<Product>) {
        if (products.isEmpty()) return
        val pages = products.chunked(10)
        val files = mutableListOf<File>()
        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D4AF63"); textSize = 36f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
        val txtP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#172B4D"); textSize = 23f }
        val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#64748B"); textSize = 18f }
        pages.forEachIndexed { pageIdx, chunk ->
            val bitmap = Bitmap.createBitmap(800, 1200, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap); canvas.drawColor(Color.WHITE)
            canvas.drawText("MM BAZAAR - ক্যাটালগ (${pageIdx + 1}/${pages.size})", 400f, 70f, titleP)
            var y = 140f
            chunk.forEachIndexed { idx, p ->
                canvas.drawText("${pageIdx * 10 + idx + 1}. ${p.title.take(34)}", 40f, y, txtP)
                canvas.drawText("৳${p.price.toInt()}", 660f, y, txtP)
                canvas.drawText("স্টক: ${p.stock} | সাইজ: ${p.sizes.joinToString(",").ifBlank { "নেই" }}", 60f, y + 30f, subP)
                y += 95f
            }
            val file = File(context.cacheDir, "Catalog_Page_${pageIdx + 1}.png")
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            files.add(file)
        }
        shareImageFiles(context, files, "MM BAZAAR প্রোডাক্ট ক্যাটালগ")
    }

    private fun shareImageFiles(context: Context, files: List<File>, text: String) {
        val uris = ArrayList(files.map { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it) })
        val intent = if (uris.size == 1) Intent(Intent.ACTION_SEND).apply { type = "image/png"; putExtra(Intent.EXTRA_STREAM, uris.first()); putExtra(Intent.EXTRA_TEXT, text) }
        else Intent(Intent.ACTION_SEND_MULTIPLE).apply { type = "image/png"; putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris); putExtra(Intent.EXTRA_TEXT, text) }
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(intent, "শেয়ার করুন"))
    }
}
