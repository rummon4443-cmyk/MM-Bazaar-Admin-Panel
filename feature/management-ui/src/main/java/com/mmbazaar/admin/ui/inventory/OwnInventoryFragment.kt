package com.mmbazaar.admin.ui.inventory

import android.app.AlertDialog
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.ui.AdminViewModel
import com.mmbazaar.admin.util.AdminUtils
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.util.Locale

class OwnInventoryFragment : Fragment() {
    private val viewModel: AdminViewModel by activityViewModels()
    private val inventoryViewModel: InventoryViewModel by viewModels()
    private var summaryContainer: LinearLayout? = null
    private var purchasesContainer: LinearLayout? = null
    private var adjustmentsContainer: LinearLayout? = null
    private var statusText: TextView? = null

    private val ownProducts: List<Product>
        get() = viewModel.products.value.filter {
            it.supplier_id.isNullOrBlank() || it.supplier_id == "own"
        }

    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val context = requireContext()
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(8))
        }

        val header = MaterialCardView(context).apply {
            radius = dp(20).toFloat()
            cardElevation = dp(3).toFloat()
            setCardBackgroundColor(color(R.color.palette_navy))
            strokeWidth = dp(1)
            strokeColor = color(R.color.palette_gold)
        }
        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(14), dp(12))
        }
        val back = MaterialButton(context, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "‹"
            textSize = 24f
            setTextColor(color(R.color.header_title))
            strokeColor = android.content.res.ColorStateList.valueOf(color(R.color.palette_gold))
            cornerRadius = dp(12)
            minWidth = dp(42)
            minimumWidth = dp(42)
            setOnClickListener { parentFragmentManager.popBackStack() }
        }
        headerRow.addView(back, LinearLayout.LayoutParams(dp(46), dp(44)))
        val heading = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), 0, 0, 0) }
        heading.addView(text("নিজস্ব পণ্যের হিসাব", 18f, color(R.color.header_title), true))
        heading.addView(text("ক্রয় • স্টক • বিক্রি • লাভ", 11f, color(R.color.palette_cream), false).apply {
            setPadding(0, dp(3), 0, 0)
        })
        headerRow.addView(heading, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val refresh = MaterialButton(context, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "↻"
            textSize = 20f
            setTextColor(color(R.color.header_title))
            strokeColor = android.content.res.ColorStateList.valueOf(color(R.color.palette_gold))
            cornerRadius = dp(12)
            minWidth = dp(44)
            minimumWidth = dp(44)
            setOnClickListener { loadSummary() }
        }
        headerRow.addView(refresh, LinearLayout.LayoutParams(dp(46), dp(44)))
        header.addView(headerRow)
        root.addView(header, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        val scroll = ScrollView(context).apply { clipToPadding = false; isFillViewport = false }
        val body = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(24))
        }
        statusText = text("হিসাব লোড হচ্ছে...", 13f, color(R.color.text_muted), false).apply {
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(12), dp(8), dp(12))
        }
        body.addView(statusText)
        summaryContainer = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        body.addView(summaryContainer)
        body.addView(text("হিসাব পরিচালনা", 17f, color(R.color.text_main), true).apply {
            setPadding(dp(2), dp(18), 0, dp(8))
        })
        val actions = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val purchaseButton = actionButton("＋ পণ্য ক্রয়", true)
        purchaseButton.setOnClickListener { showPurchaseDialog() }
        val adjustButton = actionButton("± স্টক সমন্বয়", false)
        adjustButton.setOnClickListener { showAdjustmentDialog() }
        actions.addView(purchaseButton, LinearLayout.LayoutParams(0, dp(50), 1f).apply { marginEnd = dp(6) })
        actions.addView(adjustButton, LinearLayout.LayoutParams(0, dp(50), 1f).apply { marginStart = dp(6) })
        body.addView(actions)
        val catalogButton = actionButton("নিজস্ব পণ্যের তালিকা ও নতুন পণ্য", false)
        catalogButton.setOnClickListener { openOwnCatalog() }
        body.addView(catalogButton, LinearLayout.LayoutParams(-1, dp(48)).apply {
            topMargin = dp(8)
            bottomMargin = dp(8)
        })

        body.addView(text("সাম্প্রতিক পণ্য ক্রয়", 16f, color(R.color.text_main), true).apply {
            setPadding(dp(2), dp(16), 0, dp(8))
        })
        purchasesContainer = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        body.addView(purchasesContainer)
        body.addView(text("সাম্প্রতিক স্টক সমন্বয়", 16f, color(R.color.text_main), true).apply {
            setPadding(dp(2), dp(16), 0, dp(8))
        })
        adjustmentsContainer = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        body.addView(adjustmentsContainer)

        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        loadSummary()
    }

    private fun loadSummary() {
        statusText?.text = "সার্ভার থেকে সর্বশেষ হিসাব আনা হচ্ছে..."
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                viewModel.refreshTable("products")
                val summary = inventoryViewModel.fetchSummary()
                renderSummary(summary)
                statusText?.visibility = View.GONE
            } catch (error: Exception) {
                statusText?.visibility = View.VISIBLE
                statusText?.text = "হিসাব লোড করা যায়নি: ${error.message ?: "সংযোগ সমস্যা"}"
            }
        }
    }

    private fun renderSummary(data: JsonObject) {
        val box = summaryContainer ?: return
        box.removeAllViews()
        val rows = listOf(
            listOf(
                "নিজস্ব পণ্য" to "${data.intValue("product_count")} টি",
                "মোট স্টক" to "${data.intValue("stock_units")} টি"
            ),
            listOf(
                "স্টকের ক্রয়মূল্য" to money(data.doubleValue("stock_value")),
                "মোট ক্রয়" to money(data.doubleValue("purchase_total"))
            ),
            listOf(
                "বিক্রয় (ডেলিভার্ড)" to money(data.doubleValue("sales_total")),
                "বিক্রীত পণ্যের খরচ" to money(data.doubleValue("cost_of_goods_sold"))
            ),
            listOf(
                "পণ্যের মোট লাভ" to money(data.doubleValue("gross_profit")),
                "ক্রয় করা ইউনিট" to "${data.intValue("purchase_units")} টি"
            )
        )
        rows.forEach { metrics ->
            val row = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL }
            metrics.forEach { (label, value) ->
                val card = MaterialCardView(requireContext()).apply {
                    radius = dp(16).toFloat()
                    cardElevation = dp(1).toFloat()
                    strokeWidth = dp(1)
                    strokeColor = color(R.color.palette_cream)
                    setCardBackgroundColor(color(R.color.bg_card))
                }
                val inner = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(13), dp(13), dp(10), dp(13))
                }
                inner.addView(text(label, 11f, color(R.color.text_muted), false))
                inner.addView(text(value, 17f, color(R.color.palette_navy), true).apply {
                    setPadding(0, dp(6), 0, 0)
                })
                card.addView(inner)
                row.addView(card, LinearLayout.LayoutParams(0, -2, 1f).apply {
                    if (metrics.first().first == label) marginEnd = dp(5) else marginStart = dp(5)
                    bottomMargin = dp(9)
                })
            }
            box.addView(row)
        }
        renderRecords(purchasesContainer, data["purchases"] as? JsonArray, true)
        renderRecords(adjustmentsContainer, data["adjustments"] as? JsonArray, false)
    }

    private fun renderRecords(target: LinearLayout?, records: JsonArray?, purchase: Boolean) {
        target ?: return
        target.removeAllViews()
        val list = records.orEmpty().take(20)
        if (list.isEmpty()) {
            target.addView(text(
                if (purchase) "এখনো কোনো পণ্য ক্রয়ের রেকর্ড নেই" else "এখনো কোনো স্টক সমন্বয় নেই",
                12f, color(R.color.text_muted), false
            ).apply { setPadding(dp(4), dp(8), dp(4), dp(8)) })
            return
        }
        list.forEach { element ->
            val item = element.jsonObject
            val title = item.stringValue("product_title").ifBlank { "পণ্য" }
            val subtitle = if (purchase) {
                "${item.intValue("quantity")} টি × ${money(item.doubleValue("unit_cost"))} = ${money(item.doubleValue("total_cost"))}"
            } else {
                val delta = item.intValue("quantity_delta")
                "${if (delta > 0) "+" else ""}$delta টি • ${item.stringValue("reason")}"
            }
            val meta = if (purchase) {
                listOf(item.stringValue("vendor_name"), item.stringValue("invoice_ref"), item.stringValue("created_at").take(10))
                    .filter { it.isNotBlank() }.joinToString(" • ")
            } else {
                "${item.intValue("stock_before")} → ${item.intValue("stock_after")} টি • ${item.stringValue("created_at").take(10)}"
            }
            val card = MaterialCardView(requireContext()).apply {
                radius = dp(13).toFloat()
                cardElevation = 0f
                strokeWidth = dp(1)
                strokeColor = color(R.color.palette_cream)
                setCardBackgroundColor(color(R.color.bg_card))
            }
            val content = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
            }
            content.addView(text(title, 13f, color(R.color.text_main), true))
            content.addView(text(subtitle, 12f, color(R.color.palette_emerald), true).apply {
                setPadding(0, dp(4), 0, 0)
            })
            if (meta.isNotBlank()) content.addView(text(meta, 10f, color(R.color.text_muted), false).apply {
                setPadding(0, dp(3), 0, 0)
            })
            card.addView(content)
            target.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) })
        }
    }

    private fun showPurchaseDialog() {
        val products = ownProducts
        if (products.isEmpty()) {
            AlertDialog.Builder(requireContext())
                .setTitle("নিজস্ব পণ্য নেই")
                .setMessage("পণ্য ক্রয়ের হিসাব যোগ করার আগে নিজস্ব পণ্যের তালিকায় অন্তত একটি পণ্য তৈরি করুন।")
                .setNegativeButton("বন্ধ", null)
                .setPositiveButton("পণ্য যোগ করুন") { _, _ -> openOwnCatalog() }
                .show()
            return
        }
        val form = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val spinner = productSpinner(products)
        form.addView(fieldLabel("নিজস্ব পণ্য"))
        form.addView(spinner, LinearLayout.LayoutParams(-1, dp(48)))
        val quantity = editField("কতটি কিনেছেন", InputType.TYPE_CLASS_NUMBER)
        val cost = editField("প্রতি পিস ক্রয়মূল্য (৳)", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val vendor = editField("বিক্রেতা / দোকানের নাম", InputType.TYPE_CLASS_TEXT)
        val invoice = editField("ইনভয়েস / চালান নম্বর (ঐচ্ছিক)", InputType.TYPE_CLASS_TEXT)
        val note = editField("নোট (ঐচ্ছিক)", InputType.TYPE_CLASS_TEXT)
        listOf(quantity, cost, vendor, invoice, note).forEach { form.addView(it, fieldParams()) }
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("নতুন পণ্য ক্রয় রেকর্ড")
            .setView(form)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("ক্রয় রেকর্ড করুন", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val qty = quantity.text.toString().toIntOrNull()
                val unitCost = cost.text.toString().toDoubleOrNull()
                if (qty == null || qty <= 0 || unitCost == null || unitCost < 0) {
                    toast("সঠিক পরিমাণ ও ক্রয়মূল্য লিখুন", true)
                    return@setOnClickListener
                }
                val product = products[spinner.selectedItemPosition]
                dialog.dismiss()
                viewLifecycleOwner.lifecycleScope.launch {
                    runCatching {
                        inventoryViewModel.recordPurchase(
                            product.id, qty, unitCost,
                            vendor.text.toString(), invoice.text.toString(), note.text.toString()
                        )
                        loadSummary()
                    }.onFailure { toast("ক্রয় রেকর্ড হয়নি: ${it.message}", true) }
                }
            }
        }
        dialog.show()
    }

    private fun showAdjustmentDialog() {
        val products = ownProducts
        if (products.isEmpty()) {
            toast("প্রথমে নিজস্ব পণ্য তৈরি করুন")
            openOwnCatalog()
            return
        }
        val form = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val spinner = productSpinner(products)
        form.addView(fieldLabel("নিজস্ব পণ্য"))
        form.addView(spinner, LinearLayout.LayoutParams(-1, dp(48)))
        val delta = editField("পরিমাণ (+ বাড়বে, - কমবে)", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED)
        val reason = editField("সমন্বয়ের কারণ লিখুন", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        form.addView(delta, fieldParams())
        form.addView(reason, fieldParams())
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("স্টক সমন্বয়")
            .setView(form)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("সমন্বয় সংরক্ষণ", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val amount = delta.text.toString().toIntOrNull()
                val why = reason.text.toString().trim()
                if (amount == null || amount == 0 || why.isBlank()) {
                    toast("শূন্য ছাড়া স্টক পরিবর্তনের পরিমাণ ও কারণ লিখুন", true)
                    return@setOnClickListener
                }
                val product = products[spinner.selectedItemPosition]
                dialog.dismiss()
                viewLifecycleOwner.lifecycleScope.launch {
                    runCatching {
                        inventoryViewModel.adjustStock(product.id, amount, why)
                        loadSummary()
                    }.onFailure { toast("স্টক সমন্বয় হয়নি: ${it.message}", true) }
                }
            }
        }
        dialog.show()
    }

    private fun openOwnCatalog() {
        parentFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.fragmentContainer, com.mmbazaar.admin.ui.products.ProductsFragment.newInstance(true))
            .addToBackStack("own-products-catalog")
            .commit()
    }

    private fun productSpinner(products: List<Product>) = Spinner(requireContext()).apply {
        adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            products.map { "${it.title} • স্টক ${it.stock} টি" }
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
    }

    private fun editField(hintText: String, type: Int) = EditText(requireContext()).apply {
        hint = hintText
        inputType = type
        textSize = 15f
        setSingleLine((type and InputType.TYPE_TEXT_FLAG_MULTI_LINE) == 0)
        minHeight = dp(54)
        setPadding(dp(16), dp(13), dp(16), dp(13))
        AdminUtils.styleFormField(this)
    }

    private fun fieldLabel(value: String) = text(value, 12f, color(R.color.text_muted), true).apply {
        setPadding(0, dp(8), 0, dp(5))
    }

    private fun fieldParams() = LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(8) }

    private fun actionButton(label: String, primary: Boolean) =
        MaterialButton(requireContext()).apply {
            text = label
            textSize = 13f
            cornerRadius = dp(14)
            if (primary) {
                backgroundTintList = android.content.res.ColorStateList.valueOf(color(R.color.gold_primary))
                setTextColor(color(R.color.palette_charcoal))
            } else {
                backgroundTintList = android.content.res.ColorStateList.valueOf(color(R.color.palette_navy))
                setTextColor(color(R.color.header_title))
            }
        }

    private fun text(value: String, size: Float, tint: Int, bold: Boolean) =
        TextView(requireContext()).apply {
            text = value
            textSize = size
            setTextColor(tint)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

    private fun color(id: Int) = ContextCompat.getColor(requireContext(), id)
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun money(value: Double) = "৳" + String.format(Locale.US, "%,.2f", value)

    private fun toast(message: String, isError: Boolean = false) =
        AdminUtils.showFeedback(requireView(), message, isError)

    private fun JsonObject.stringValue(key: String) =
        this[key]?.jsonPrimitive?.contentOrNull.orEmpty()

    private fun JsonObject.intValue(key: String) =
        this[key]?.jsonPrimitive?.intOrNull ?: 0

    private fun JsonObject.doubleValue(key: String) =
        this[key]?.jsonPrimitive?.doubleOrNull ?: 0.0

    override fun onDestroyView() {
        summaryContainer = null
        purchasesContainer = null
        adjustmentsContainer = null
        statusText = null
        super.onDestroyView()
    }
}
