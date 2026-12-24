package com.mmbazaar.admin.ui.products

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.viewModels
import coil.load
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.ui.media.ImageViewer

class ProductDetailsBottomSheet : BottomSheetDialogFragment() {
    private val vm: ProductDetailsViewModel by viewModels()
    private var productId = ""
    private var currentProduct: Product? = null
    private lateinit var stockValue: TextView
    private lateinit var stockStatus: TextView
    private lateinit var overviewPanel: LinearLayout
    private lateinit var specsPanel: LinearLayout
    private lateinit var stockPanel: LinearLayout
    private lateinit var tabs: List<TextView>
    private val navy = Color.rgb(11, 59, 130)
    private val dark = Color.rgb(26, 43, 64)
    private val muted = Color.rgb(91, 106, 125)
    private val green = Color.rgb(19, 122, 85)
    private val red = Color.rgb(180, 35, 58)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(requireContext()).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(dp(2), dp(5), dp(2), dp(5))
        }

    companion object {
        fun newInstance(id: String) = ProductDetailsBottomSheet().apply {
            arguments = Bundle().apply { putString("PID", id) }
        }
    }

    override fun onCreateView(inflater: android.view.LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        productId = arguments?.getString("PID").orEmpty()
        return android.widget.FrameLayout(requireContext()).apply {
            setBackgroundColor(Color.rgb(247, 249, 252))
            addView(TextView(requireContext()).apply {
                text = "পণ্যের তথ্য লোড হচ্ছে..."
                textSize = 14f
                setTextColor(muted)
                gravity = Gravity.CENTER
            }, ViewGroup.LayoutParams(-1, -1))
        }
    }

    override fun onViewCreated(view: View, state: Bundle?) {
        super.onViewCreated(view, state)
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { vm.refresh() }
                .onSuccess {
                    val product = vm.products.firstOrNull { it.id == productId }
                    val frame = view as? android.widget.FrameLayout ?: return@onSuccess
                    frame.removeAllViews()
                    if (product == null) frame.addView(label("পণ্যটি পাওয়া যায়নি। তালিকা রিফ্রেশ করে আবার চেষ্টা করুন।", 14f, dark))
                    else { currentProduct = product; frame.addView(createContent(product), ViewGroup.LayoutParams(-1, -1)) }
                }
                .onFailure {
                    (view as? android.widget.FrameLayout)?.let { frame ->
                        frame.removeAllViews()
                        frame.addView(label("পণ্যের তথ্য লোড হয়নি: ${it.message}", 14f, red))
                    }
                }
        }
    }

    private fun createContent(p: Product): View {
        val root = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(247, 249, 252))
        }
        val header = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, dp(10), 0)
            setBackgroundColor(navy)
        }
        header.addView(actionText("‹", 28f) { dismiss() }, LinearLayout.LayoutParams(dp(40), dp(58)))
        header.addView(label("Product Details", 17f, Color.WHITE, true), LinearLayout.LayoutParams(0, dp(58), 1f))
        header.addView(actionText("✎", 20f) { openEditor() }, LinearLayout.LayoutParams(dp(38), dp(58)))
        header.addView(actionText("⋮", 23f) { showActions() }, LinearLayout.LayoutParams(dp(34), dp(58)))
        root.addView(header)

        val scroll = ScrollView(requireContext())
        val body = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(18))
        }
        scroll.addView(body)
        val hero = MaterialCardView(requireContext()).apply {
            radius = dp(18).toFloat()
            setCardBackgroundColor(Color.WHITE)
            strokeColor = Color.rgb(229, 235, 243)
            strokeWidth = dp(1)
            cardElevation = 0f
        }
        val heroRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        val image = ImageView(requireContext()).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = p.title
            load(p.image_url.takeIf { it.isNotBlank() }) { crossfade(true) }
            setBackgroundColor(Color.rgb(239, 243, 248))
        }
        image.isClickable = true
        image.isFocusable = true
        image.setOnClickListener {
            val imageUrl = currentProduct?.image_url.orEmpty()
            if (imageUrl.isNotBlank()) ImageViewer(requireContext()).show(imageUrl)
        }
        heroRow.addView(image, LinearLayout.LayoutParams(dp(122), dp(138)))
        val summary = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        summary.addView(label(
            if (p.stock > 10) "● IN STOCK" else if (p.stock > 0) "● LOW STOCK" else "● OUT OF STOCK",
            10f, if (p.stock > 10) green else if (p.stock > 0) Color.rgb(174, 111, 20) else red, true
        ))
        summary.addView(label(p.title, 16f, dark, true))
        summary.addView(label("৳" + p.price.toInt(), 22f, navy, true))
        p.old_price?.takeIf { it > p.price && it > 0 }?.let { old ->
            summary.addView(label("আগের দাম  ৳" + old.toInt(), 11f, muted))
            val discount = (((old - p.price) / old) * 100).toInt()
            summary.addView(label(discount.toString() + "% ছাড়", 11f, green, true))
        }
        summary.addView(label("★ " + String.format(java.util.Locale.US, "%.1f", p.avg_rating) + "  ·  " + p.review_count + " reviews", 11f, muted))
        heroRow.addView(summary, LinearLayout.LayoutParams(0, -2, 1f))
        hero.addView(heroRow)
        body.addView(hero)

        val tabRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(16), 0, dp(12))
        }
        tabs = listOf(tabText("Overview"), tabText("Specifications"), tabText("Stock & Info"))
        tabs.forEachIndexed { index, tab ->
            tabRow.addView(tab, LinearLayout.LayoutParams(0, dp(42), 1f))
            tab.setOnClickListener { setActiveTab(index) }
        }
        body.addView(tabRow)

        overviewPanel = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
        specsPanel = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
        stockPanel = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
        addCard(overviewPanel, "Product Description", listOf(p.description.ifBlank { "এই পণ্যের কোনো বিবরণ যোগ করা হয়নি।" }))
        val highlights = mutableListOf<String>()
        if (p.brand.isNotBlank()) highlights.add("ব্র্যান্ড: " + p.brand)
        if (p.sizes.isNotEmpty()) highlights.add("সাইজ: " + p.sizes.joinToString())
        if (p.colors.isNotEmpty()) highlights.add("রং: " + p.colors.joinToString())
        if (highlights.isEmpty()) highlights.add("অতিরিক্ত ফিচার বা ভ্যারিয়েন্ট তথ্য যোগ করা হয়নি।")
        addCard(overviewPanel, "Highlights", highlights)

        val category = vm.categories.firstOrNull { it.id == p.category_id }?.name ?: "নির্ধারিত নয়"
        addCard(specsPanel, "Specifications", listOf(
            "Product ID: " + p.id,
            "ব্র্যান্ড: " + p.brand.ifBlank { "নির্ধারিত নয়" },
            "ক্যাটাগরি: " + category,
            "পণ্যের ধরন: " + vm.productSourceLabel(p),
            "সাইজ: " + if (p.sizes.isEmpty()) "নেই" else p.sizes.joinToString(),
            "রং: " + if (p.colors.isEmpty()) "নেই" else p.colors.joinToString()
        ))
        addCard(specsPanel, "Pricing", listOf(
            "বিক্রয়মূল্য: ৳" + p.price.toInt(),
            "ক্রয়মূল্য: ৳" + p.purchase_price.toInt(),
            "আগের মূল্য: " + (p.old_price?.let { "৳" + it.toInt() } ?: "নির্ধারিত নয়")
        ))

        val inventory = card("Inventory Management")
        val inventoryContent = inventory.tag as LinearLayout
        stockStatus = label("", 12f, green, true)
        stockValue = label("", 30f, navy, true).apply { gravity = Gravity.CENTER }
        inventoryContent.addView(stockStatus)
        inventoryContent.addView(stockValue)
        inventoryContent.addView(label("Low-stock alert threshold: 10 units", 11f, muted))
        val manageStock = MaterialButton(requireContext()).apply {
            text = "স্টক ম্যানেজমেন্ট খুলুন"
            cornerRadius = dp(10)
            backgroundTintList = android.content.res.ColorStateList.valueOf(navy)
            setTextColor(Color.WHITE)
            setOnClickListener {
                (activity as? com.mmbazaar.admin.ui.AdminNavigator)
                    ?.openProductTool("stock", "product-stock")
                dismiss()
            }
        }
        inventoryContent.addView(manageStock, LinearLayout.LayoutParams(-1, dp(48)).apply {
            topMargin = dp(10)
        })
        stockPanel.addView(inventory, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(11) })
        updateStockDisplay(p.stock)
        addCard(stockPanel, "Inventory Summary", listOf(
            "স্টক শূন্য হলে পণ্যটি Out of Stock হিসেবে দেখানো হবে।",
            "১ থেকে ১০ ইউনিট থাকলে Low Stock সতর্কতা দেখানো হবে।"
        ))

        body.addView(overviewPanel)
        body.addView(specsPanel)
        body.addView(stockPanel)
        setActiveTab(0)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val update = MaterialButton(requireContext()).apply {
            text = "✎  Update Product"
            setTextColor(Color.WHITE)
            backgroundTintList = android.content.res.ColorStateList.valueOf(navy)
            cornerRadius = dp(13)
            setOnClickListener { openEditor() }
        }
        root.addView(update, LinearLayout.LayoutParams(-1, dp(52)).apply {
            setMargins(dp(14), dp(8), dp(14), dp(12))
        })
        return root
    }

    private fun actionText(value: String, size: Float, action: () -> Unit) =
        label(value, size, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            isClickable = true
            setOnClickListener { action() }
        }

    private fun tabText(value: String) = label(value, 11f, muted, true).apply {
        gravity = Gravity.CENTER
        isClickable = true
        background = roundedBackground(Color.WHITE, Color.rgb(225, 232, 241))
    }

    private fun roundedBackground(fill: Int, stroke: Int) =
        android.graphics.drawable.GradientDrawable().apply {
            setColor(fill)
            setStroke(dp(1), stroke)
            cornerRadius = dp(11).toFloat()
        }

    private fun card(title: String): LinearLayout {
        val material = MaterialCardView(requireContext()).apply {
            radius = dp(15).toFloat()
            setCardBackgroundColor(Color.WHITE)
            strokeColor = Color.rgb(229, 235, 243)
            strokeWidth = dp(1)
            cardElevation = 0f
        }
        val content = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            addView(label(title, 14f, dark, true))
        }
        material.addView(content)
        return LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            addView(material)
            tag = content
        }
    }

    private fun addCard(panel: LinearLayout, title: String, rows: List<String>) {
        val block = card(title)
        val content = block.tag as LinearLayout
        rows.forEach { content.addView(label(it, 12f, muted)) }
        panel.addView(block, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(11) })
    }

    private fun updateStockDisplay(stock: Int) {
        stockValue.text = stock.toString() + " units"
        stockStatus.text = when {
            stock <= 0 -> "● OUT OF STOCK"
            stock <= 10 -> "● LOW STOCK"
            else -> "● IN STOCK"
        }
        stockStatus.setTextColor(when {
            stock <= 0 -> red
            stock <= 10 -> Color.rgb(174, 111, 20)
            else -> green
        })
    }

    private fun setActiveTab(index: Int) {
        overviewPanel.visibility = if (index == 0) View.VISIBLE else View.GONE
        specsPanel.visibility = if (index == 1) View.VISIBLE else View.GONE
        stockPanel.visibility = if (index == 2) View.VISIBLE else View.GONE
        tabs.forEachIndexed { i, tab ->
            tab.background = roundedBackground(
                if (i == index) Color.rgb(225, 236, 253) else Color.WHITE,
                if (i == index) navy else Color.rgb(225, 232, 241)
            )
            tab.setTextColor(if (i == index) navy else muted)
        }
    }

    private fun openEditor() {
        val p = currentProduct ?: return
        (activity as? com.mmbazaar.admin.ui.AdminNavigator)?.openProductEdit(p.id, "product-edit")
        dismiss()
    }

    private fun showActions() {
        AlertDialog.Builder(requireContext())
            .setTitle("Product actions")
            .setItems(arrayOf("Edit product", "Delete product")) { _, which ->
                if (which == 0) openEditor() else confirmDelete()
            }
            .show()
    }

    private fun confirmDelete() {
        val p = currentProduct ?: return
        AlertDialog.Builder(requireContext())
            .setTitle("প্রোডাক্ট ডিলিট?")
            .setMessage("'" + p.title + "' স্থায়ীভাবে ডিলিট হবে। এই কাজটি ফিরিয়ে আনা যাবে না।")
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("ডিলিট") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    runCatching { vm.deleteProduct(p.id) }
                        .onSuccess {
                            android.widget.Toast.makeText(requireContext(), "প্রোডাক্ট ডিলিট হয়েছে", android.widget.Toast.LENGTH_SHORT).show()
                            dismiss()
                        }
                        .onFailure {
                            android.widget.Toast.makeText(requireContext(), "প্রোডাক্ট ডিলিট হয়নি: ${it.message}", android.widget.Toast.LENGTH_LONG).show()
                        }
                }
            }
            .show()
    }

    override fun onStart() {
        super.onStart()
        val sheet = dialog as? BottomSheetDialog ?: return
        sheet.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        sheet.behavior.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
            isDraggable = false
            peekHeight = resources.displayMetrics.heightPixels
        }
        sheet.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.let {
            it.setBackgroundColor(Color.rgb(247, 249, 252))
            it.layoutParams = it.layoutParams.apply {
                width = ViewGroup.LayoutParams.MATCH_PARENT
                height = ViewGroup.LayoutParams.MATCH_PARENT
            }
            it.requestLayout()
        }
    }
}
