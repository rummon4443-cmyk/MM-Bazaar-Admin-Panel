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
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.mmbazaar.admin.domain.catalog.ProductFilter
import com.mmbazaar.admin.ui.AdminNavigator
import kotlinx.coroutines.launch

/** Dedicated product alerts screen; actions open the relevant filtered product list. */
class ProductNotificationsFragment : Fragment() {
    private val vm: CatalogViewModel by activityViewModels()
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
            vm.refreshCatalogTable("products").join()
            render()
        }
    }

    private fun render() {
        val products = vm.products.value
        val low = products.count { it.stock in 1..10 }
        val out = products.count { it.stock <= 0 }
        viewLifecycleOwner.lifecycleScope.launch {
            val reviews = runCatching { vm.fetchCategoryReviews().size }.getOrDefault(0)
            content?.removeAllViews()
            fun alert(title: String, detail: String, count: Int, tint: Int, filter: ProductFilter? = null, review: Boolean = false) {
                val card = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(15), dp(14), dp(15), dp(14)); setBackgroundColor(Color.WHITE) }
                card.addView(TextView(requireContext()).apply { text = title; textSize = 15f; setTypeface(typeface, Typeface.BOLD); setTextColor(tint) })
                card.addView(TextView(requireContext()).apply { text = "$count টি  •  $detail"; textSize = 12f; setTextColor(Color.rgb(102,116,135)); setPadding(0, dp(4), 0, dp(8)) })
                card.addView(Button(requireContext()).apply {
                    text = if (review) "রিভিউ খুলুন" else "পণ্য দেখুন"
                    setOnClickListener {
                        if (review) (activity as? AdminNavigator)?.openProductTool("category-review", "product-review")
                        else {
                            (activity as? AdminNavigator)?.openProductList("product-alert-list", filter?.name)
                        }
                    }
                })
                content?.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
            }
            alert("কম স্টক", "স্টক ১ থেকে ১০ ইউনিট", low, Color.rgb(174,111,20), ProductFilter.LOW_STOCK)
            alert("স্টক শেষ", "স্টক শূন্য বা তার কম", out, Color.rgb(180,35,58), ProductFilter.OUT_OF_STOCK)
            alert("ক্যাটাগরি রিভিউ", "AI প্রস্তাব যাচাইয়ের অপেক্ষায়", reviews, Color.rgb(102,78,190), review = true)
            if (low + out + reviews == 0) content?.addView(TextView(requireContext()).apply { text = "এখন কোনো প্রোডাক্ট নোটিফিকেশন নেই"; textSize = 14f; setTextColor(Color.GRAY) })
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
