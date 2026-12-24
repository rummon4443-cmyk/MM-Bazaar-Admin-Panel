package com.mmbazaar.admin.ui.products

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.mmbazaar.admin.ui.AdminNavigator
import kotlinx.coroutines.launch

/** Dedicated product alerts screen; actions open the relevant filtered product list. */
class ProductNotificationsFragment : Fragment() {
    private val vm: ProductNotificationsViewModel by viewModels()
    private var content: LinearLayout? = null

    override fun onCreateView(inflater: android.view.LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        val c = requireContext()
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(18), dp(18), dp(18)); setBackgroundColor(Color.rgb(245,247,251)) }
        root.addView(TextView(c).apply { text = "প্রোডাক্ট নোটিফিকেশন"; textSize = 21f; setTypeface(typeface, Typeface.BOLD); setTextColor(Color.rgb(25,42,65)) })
        root.addView(TextView(c).apply { text = "স্টক ও ক্যাটাগরি সংক্রান্ত সতর্কতা আলাদা করে দেখুন"; textSize = 13f; setTextColor(Color.rgb(105,119,137)); setPadding(0, dp(5), 0, dp(16)) })
        content = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        root.addView(content)
        return root
    }

    override fun onViewCreated(view: View, state: Bundle?) {
        super.onViewCreated(view, state)
        viewLifecycleOwner.lifecycleScope.launch {
            vm.refresh().join()
            render()
        }
    }

    private fun render() {
        val summary = vm.summary.value
        content?.removeAllViews()
        vm.message.value?.let { message ->
            content?.addView(TextView(requireContext()).apply {
                text = message
                textSize = 13f
                setTextColor(Color.rgb(180,35,58))
                setPadding(0, dp(8), 0, dp(12))
            })
        }
        fun alert(title: String, detail: String, count: Int, tint: Int, click: () -> Unit) {
            val card = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(15), dp(14), dp(15), dp(14))
                setBackgroundColor(Color.WHITE)
            }
            card.addView(TextView(requireContext()).apply {
                text = title
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(tint)
            })
            card.addView(TextView(requireContext()).apply {
                text = "$count টি  •  $detail"
                textSize = 12f
                setTextColor(Color.rgb(102,116,135))
                setPadding(0, dp(4), 0, dp(8))
            })
            card.addView(Button(requireContext()).apply {
                text = "আলাদা পেজ খুলুন"
                setOnClickListener { click() }
            })
            content?.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        }
        val navigator = activity as? AdminNavigator
        alert("নিজস্ব পণ্যে কম স্টক", "স্টক ১ থেকে ১০ ইউনিট", summary.ownLowStock, Color.rgb(174,111,20)) {
            navigator?.openOwnProducts("own-low-stock")
        }
        alert("নিজস্ব পণ্যে স্টক শেষ", "স্টক শূন্য বা তার কম", summary.ownOutOfStock, Color.rgb(180,35,58)) {
            navigator?.openOwnProducts("own-out-of-stock")
        }
        alert("সাপ্লায়ার পণ্যে কম স্টক", "স্টক ১ থেকে ১০ ইউনিট", summary.supplierLowStock, Color.rgb(174,111,20)) {
            navigator?.openSupplierProducts("supplier-low-stock")
        }
        alert("সাপ্লায়ার পণ্যে স্টক শেষ", "স্টক শূন্য বা তার কম", summary.supplierOutOfStock, Color.rgb(180,35,58)) {
            navigator?.openSupplierProducts("supplier-out-of-stock")
        }
        alert("ক্যাটাগরি রিভিউ", "AI প্রস্তাব যাচাইয়ের অপেক্ষায়", summary.pendingCategoryReviews, Color.rgb(102,78,190)) {
            navigator?.openProductTool("category-review", "product-review")
        }
        if (summary.ownLowStock + summary.ownOutOfStock + summary.supplierLowStock +
            summary.supplierOutOfStock + summary.pendingCategoryReviews == 0 &&
            vm.message.value.isNullOrBlank()
        ) {
            content?.addView(TextView(requireContext()).apply {
                text = "এখন কোনো প্রোডাক্ট নোটিফিকেশন নেই"
                textSize = 14f
                setTextColor(Color.GRAY)
            })
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
