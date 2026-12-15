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
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.search.AdminSearchText
import java.io.File
import java.io.FileOutputStream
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

    fun nfc(s: String): String = AdminSearchText.nfc(s)

    fun getSmartSearchTokens(rawTerm: String): List<String> =
        AdminSearchText.getSmartSearchTokens(rawTerm)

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

}
