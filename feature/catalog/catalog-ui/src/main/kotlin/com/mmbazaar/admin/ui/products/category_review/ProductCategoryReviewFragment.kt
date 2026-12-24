package com.mmbazaar.admin.ui.products

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.mmbazaar.admin.data.model.ProductCategoryReview
import kotlinx.coroutines.launch

/** Independent queue for human verification of AI category suggestions. */
class ProductCategoryReviewFragment : Fragment() {
    private val vm: CatalogViewModel by activityViewModels()
    private var body: LinearLayout? = null
    private var loading: TextView? = null

    override fun onCreateView(inflater: android.view.LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        val c = requireContext()
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(18), dp(16), dp(18)); setBackgroundColor(Color.rgb(245,247,251)) }
        root.addView(TextView(c).apply { text = "ক্যাটাগরি রিভিউ"; textSize = 21f; setTypeface(typeface, Typeface.BOLD); setTextColor(Color.rgb(25,42,65)) })
        loading = TextView(c).apply { text = "রিভিউ তালিকা লোড হচ্ছে..."; textSize = 13f; setTextColor(Color.GRAY); setPadding(0, dp(10), 0, dp(10)) }
        root.addView(loading)
        val scroll = android.widget.ScrollView(c)
        body = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        return root
    }

    override fun onViewCreated(view: View, state: Bundle?) {
        super.onViewCreated(view, state)
        loadReviews()
    }

    private fun loadReviews() {
        viewLifecycleOwner.lifecycleScope.launch {
            vm.refreshCatalogTable("categories").join()
            vm.refreshCatalogTable("products").join()
            val reviews = runCatching { vm.fetchCategoryReviews() }.getOrElse {
                loading?.text = "রিভিউ লোড হয়নি: ${it.message}"
                return@launch
            }
            val categories = vm.categories.value.filter { it.is_active }
            val products = vm.products.value.associateBy { it.id }
            body?.removeAllViews()
            loading?.text = if (reviews.isEmpty()) "কোনো অপেক্ষমাণ রিভিউ নেই" else "${reviews.size}টি পণ্যের ক্যাটাগরি যাচাই বাকি"
            if (categories.isEmpty() && reviews.isNotEmpty()) {
                loading?.text = "আগে সক্রিয় ক্যাটাগরি তৈরি করুন"
                return@launch
            }
            reviews.forEach { review ->
                val product = products[review.product_id]
                val card = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(14), dp(13), dp(14), dp(14))
                    setBackgroundColor(Color.WHITE)
                }
                card.addView(TextView(requireContext()).apply {
                    text = product?.title ?: "পণ্য পাওয়া যায়নি"
                    textSize = 15f; setTypeface(typeface, Typeface.BOLD); setTextColor(Color.rgb(31,45,64))
                })
                card.addView(TextView(requireContext()).apply {
                    val confidence = ((review.confidence ?: 0.0) * 100).toInt().coerceIn(0,100)
                    text = "বর্তমান: ${categories.firstOrNull { it.id == review.previous_category_id }?.name ?: "নির্ধারিত নয়"}  •  AI প্রস্তাব: ${categories.firstOrNull { it.id == review.suggested_category_id }?.name ?: "নেই"}  •  Confidence: $confidence%"
                    textSize = 12f; setTextColor(Color.rgb(102,116,135)); setPadding(0, dp(5), 0, dp(10))
                })
                val picker = Spinner(requireContext()).apply {
                    adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, categories.map { it.name })
                    val idx = categories.indexOfFirst { it.id == review.suggested_category_id }
                    setSelection(if (idx >= 0) idx else 0)
                }
                card.addView(picker, LinearLayout.LayoutParams(-1, dp(48)))
                val save = Button(requireContext()).apply {
                    text = "এই ক্যাটাগরি অনুমোদন করুন"
                    setOnClickListener {
                        val chosen = categories.getOrNull(picker.selectedItemPosition) ?: return@setOnClickListener
                        isEnabled = false
                        viewLifecycleOwner.lifecycleScope.launch {
                            runCatching {
                                vm.approveCategoryReview(review.product_id, chosen.id)
                                vm.refreshCatalogTable("products").join()
                                card.visibility = View.GONE
                                vm.showMsg("ক্যাটাগরি রিভিউ সম্পন্ন")
                            }.onFailure {
                                isEnabled = true
                                vm.showMsg("ক্যাটাগরি সেভ হয়নি: ${it.message}", true)
                            }
                        }
                    }
                }
                card.addView(save, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(8) })
                body?.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
            }
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
