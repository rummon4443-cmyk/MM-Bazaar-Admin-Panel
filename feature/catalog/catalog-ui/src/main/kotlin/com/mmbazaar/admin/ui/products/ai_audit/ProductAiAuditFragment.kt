package com.mmbazaar.admin.ui.products

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/** Dedicated screen for the image + text category audit workflow. */
class ProductAiAuditFragment : Fragment() {
    private val vm: CatalogViewModel by activityViewModels()
    private var auditJob: Job? = null
    private var status: TextView? = null
    private var start: Button? = null
    private var cancel: Button? = null

    override fun onCreateView(inflater: android.view.LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        val c = requireContext()
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(18), dp(18), dp(20)); setBackgroundColor(Color.rgb(245,247,251)) }
        root.addView(TextView(c).apply { text = "ক্যাটাগরি AI অডিট"; textSize = 21f; setTypeface(typeface, Typeface.BOLD); setTextColor(Color.rgb(25,42,65)) })
        root.addView(TextView(c).apply { text = "প্রতিটি পণ্যের ছবি ও লেখা আলাদাভাবে যাচাই হবে। নিশ্চিত মিল না পেলে পণ্য ক্যাটাগরি রিভিউতে পাঠানো হবে। Gemini API quota/billing প্রযোজ্য হতে পারে।"; textSize = 13f; setTextColor(Color.rgb(99,116,137)); setPadding(0, dp(8), 0, dp(18)) })
        status = TextView(c).apply { text = "অডিট শুরু করার জন্য প্রস্তুত"; textSize = 14f; setTextColor(Color.rgb(40,55,75)); setPadding(dp(14), dp(16), dp(14), dp(16)); setBackgroundColor(Color.WHITE) }
        root.addView(status, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })
        start = Button(c).apply { text = "সম্পূর্ণ AI অডিট শুরু"; setOnClickListener { runAudit() } }
        root.addView(start, LinearLayout.LayoutParams(-1, dp(52)))
        cancel = Button(c).apply { text = "অডিট থামান"; isEnabled = false; setOnClickListener { auditJob?.cancel() } }
        root.addView(cancel, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(8) })
        return root
    }

    private fun runAudit() {
        start?.isEnabled = false
        cancel?.isEnabled = true
        auditJob = viewLifecycleOwner.lifecycleScope.launch {
            var total = 0; var verified = 0; var review = 0; var failed = 0; var remaining = Int.MAX_VALUE
            try {
                while (remaining > 0) {
                    val result = vm.runCategoryVisionBatch(5)
                    val processed = result["processed"]?.jsonPrimitive?.intOrNull ?: 0
                    verified += result["verified"]?.jsonPrimitive?.intOrNull ?: 0
                    review += result["needs_review"]?.jsonPrimitive?.intOrNull ?: 0
                    failed += result["failed"]?.jsonPrimitive?.intOrNull ?: 0
                    remaining = result["remaining"]?.jsonPrimitive?.intOrNull ?: 0
                    total += processed
                    status?.text = "যাচাই হয়েছে: $total\nসঠিকভাবে মিলেছে: $verified\nরিভিউ প্রয়োজন: $review\nব্যর্থ: $failed\nবাকি: $remaining"
                    if (processed == 0) break
                }
                vm.refreshCatalogTable("products").join()
                status?.text = "অডিট সম্পন্ন\nমোট: $total\nসঠিক: $verified\nরিভিউ: $review\nব্যর্থ: $failed"
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                status?.text = "অডিট থামানো হয়েছে। ইতোমধ্যে সম্পন্ন ফলাফল সংরক্ষিত আছে।"
                throw cancelled
            } catch (error: Exception) {
                status?.text = "অডিট ব্যর্থ: ${error.message ?: "অজানা সমস্যা"}"
            } finally {
                start?.isEnabled = true
                cancel?.isEnabled = false
            }
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
