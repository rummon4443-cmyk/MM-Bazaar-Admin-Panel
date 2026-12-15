package com.mmbazaar.admin.ui.products

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.activityViewModels
import coil.load
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.mmbazaar.admin.data.model.Product

class ProductDetailsBottomSheet : BottomSheetDialogFragment() {
    private val vm: CatalogViewModel by activityViewModels()
    private var productId = ""
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(requireContext()).apply {
        text = value; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        setPadding(dp(2), dp(5), dp(2), dp(5))
    }
    companion object {
        fun newInstance(id: String) = ProductDetailsBottomSheet().apply { arguments = Bundle().apply { putString("PID", id) } }
    }
    override fun onCreateView(inflater: android.view.LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        productId = arguments?.getString("PID").orEmpty()
        val p = vm.products.value.firstOrNull { it.id == productId } ?: return View(requireContext())
        val navy = Color.rgb(20, 43, 74)
        val blue = Color.rgb(20, 85, 200)
        val muted = Color.rgb(82, 97, 116)
        val root = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.rgb(247, 249, 252)) }
        val header = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(16), 0, dp(16), 0); setBackgroundColor(navy) }
        val back = label("‹", 30f, Color.WHITE).apply { gravity = Gravity.CENTER; setOnClickListener { dismiss() } }
        header.addView(back, LinearLayout.LayoutParams(dp(42), dp(56)))
        header.addView(label("Product Details", 18f, Color.WHITE, true), LinearLayout.LayoutParams(0, dp(56), 1f))
        val edit = label("✎", 23f, Color.WHITE).apply { gravity = Gravity.CENTER; setOnClickListener { openEditor(p) } }
        header.addView(edit, LinearLayout.LayoutParams(dp(42), dp(56)))
        root.addView(header)
        val scroll = ScrollView(requireContext())
        val body = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(18)) }
        scroll.addView(body)
        val hero = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val imageCard = MaterialCardView(requireContext()).apply { radius = dp(16).toFloat(); setCardBackgroundColor(Color.rgb(234, 240, 248)); strokeWidth = 0 }
        val image = ImageView(requireContext()).apply { scaleType = ImageView.ScaleType.CENTER_INSIDE; load(p.image_url.ifBlank { null }) { crossfade(true) } }
        imageCard.addView(image, ViewGroup.LayoutParams(-1, dp(150)))
        hero.addView(imageCard, LinearLayout.LayoutParams(dp(132), dp(150)))
        val info = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(13), 0, 0, 0) }
        info.addView(label(if (p.stock > 0) "● IN STOCK" else "● OUT OF STOCK", 10f, if (p.stock > 0) Color.rgb(8, 122, 80) else Color.RED, true))
        info.addView(label(p.title, 17f, navy, true))
        info.addView(label("৳" + p.price.toInt(), 23f, blue, true))
        if (p.old_price != null) info.addView(label("আগের দাম  ৳" + p.old_price.toInt(), 11f, muted))
        info.addView(label("★ " + String.format(java.util.Locale.US, "%.1f", p.avg_rating) + "  (" + p.review_count + " reviews)", 11f, navy))
        hero.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
        body.addView(hero)
        body.addView(label("OVERVIEW", 10f, muted, true).apply { setPadding(0, dp(20), 0, dp(5)) })
        body.addView(label(p.description.ifBlank { "এই পণ্যের কোনো বিবরণ যোগ করা হয়নি।" }, 13f, navy))
        fun section(title: String, rows: List<String>) {
            val card = MaterialCardView(requireContext()).apply { radius = dp(14).toFloat(); setCardBackgroundColor(Color.WHITE); strokeColor = Color.rgb(226, 232, 240); strokeWidth = dp(1); cardElevation = 0f }
            val content = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12)) }
            content.addView(label(title, 14f, navy, true))
            rows.forEach { content.addView(label(it, 12f, muted)) }
            card.addView(content)
            val lp = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) }
            body.addView(card, lp)
        }
        section("Inventory & Pricing", listOf("স্টকে আছে: " + p.stock + " টি", "ক্রয়মূল্য: ৳" + p.purchase_price.toInt() + "   •   বিক্রয়মূল্য: ৳" + p.price.toInt()))
        val category = vm.categories.value.firstOrNull { it.id == p.category_id }?.name ?: "নির্ধারিত নয়"
        val variantRows = listOf(if (p.sizes.isEmpty()) "সাইজ: নেই" else "সাইজ: " + p.sizes.joinToString(), if (p.colors.isEmpty()) "রং: নেই" else "রং: " + p.colors.joinToString(), "সোর্স: " + vm.productSource(p).label)
        section("Product Information", listOf("ব্র্যান্ড: " + p.brand.ifBlank { "নির্ধারিত নয়" }, "ক্যাটাগরি: " + category) + variantRows)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val update = MaterialButton(requireContext()).apply { text = "✎  Update Product"; setTextColor(Color.WHITE); backgroundTintList = android.content.res.ColorStateList.valueOf(blue); cornerRadius = dp(13); setOnClickListener { openEditor(p) } }
        val btnLp = LinearLayout.LayoutParams(-1, dp(52)).apply { setMargins(dp(14), dp(8), dp(14), dp(12)) }
        root.addView(update, btnLp)
        return root
    }
    private fun openEditor(p: Product) {
        ProductFormBottomSheet.newInstance(p.id, false).show(parentFragmentManager, "prodForm")
        dismiss()
    }
    override fun onStart() {
        super.onStart()
        val sheet = dialog as? BottomSheetDialog ?: return
        val height = (resources.displayMetrics.heightPixels * 0.94f).toInt()
        sheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        sheet.behavior.skipCollapsed = true
        sheet.behavior.peekHeight = height
        sheet.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.let {
            it.layoutParams = it.layoutParams.apply { this.height = height }
            it.requestLayout()
        }
    }
}