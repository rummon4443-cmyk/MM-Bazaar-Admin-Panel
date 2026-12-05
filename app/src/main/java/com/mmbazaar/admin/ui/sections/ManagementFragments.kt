package com.mmbazaar.admin.ui.sections

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.google.android.material.button.MaterialButton
import com.mmbazaar.admin.R
import com.mmbazaar.admin.data.model.*
import com.mmbazaar.admin.databinding.FragmentListWithFabBinding
import com.mmbazaar.admin.databinding.FragmentSettingsBinding
import com.mmbazaar.admin.databinding.FragmentTogglesBinding
import com.mmbazaar.admin.databinding.ItemSimpleRowBinding
import com.mmbazaar.admin.ui.AdminViewModel
import com.mmbazaar.admin.util.AdminUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class RowUi(
    val title: String,
    val subtitle: String,
    val imageUrl: String? = null,
    val badge: String? = null,
    val actions: List<Pair<String, () -> Unit>> = emptyList(),
    val onRowClick: (() -> Unit)? = null
)

class ManagementListFragment : Fragment(R.layout.fragment_list_with_fab) {
    private var _binding: FragmentListWithFabBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminViewModel by activityViewModels()
    private var searchQuery = ""
    private var refreshJob: Job? = null

    companion object {
        fun newInstance(key: String) = ManagementListFragment().apply {
            arguments = Bundle().apply { putString("KEY", key) }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentListWithFabBinding.bind(view)
        val key = arguments?.getString("KEY") ?: return

        val adapter = SimpleRowAdapter()
        binding.rvSecList.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSecList.adapter = adapter

        binding.tvSecHeader.text = mapOf(
            "refunds" to "🔄 রিফান্ড রিকোয়েস্ট",
            "dropship" to "🚚 সাপ্লায়ার তালিকা",
            "bundles" to "🎁 বান্ডেল ও হোম অফার",
            "categories" to "📑 ক্যাটাগরি",
            "banners" to "🎨 ব্যানার",
            "coupons" to "🎟️ কুপন",
            "users" to "👥 কাস্টমার (রেজিস্টার্ড + গেস্ট)",
            "reviews" to "⭐ রিভিউ",
            "chats" to "💬 লাইভ চ্যাট ইনবক্স",
            "activity" to "📝 অ্যাক্টিভিটি লগ",
            "staff" to "👔 স্টাফ তালিকা"
        )[key] ?: key

        binding.fabAdd.visibility = if (key in listOf("dropship", "bundles", "categories", "banners", "coupons", "staff")) View.VISIBLE else View.GONE
        binding.fabAdd.setOnClickListener {
            when (key) {
                "dropship" -> showSupplierDialog(null)
                "categories" -> showCategoryDialog(null)
                "banners" -> showBannerDialog(null)
                "coupons" -> showCouponDialog(null)
                "bundles" -> showBundleOrOfferDialog()
                "staff" -> showStaffDialog(null)
            }
        }

        binding.swipeRefreshList.setOnRefreshListener {
            lifecycleScope.launch {
                val tbl = when (key) { "refunds" -> "orders"; "dropship" -> "suppliers"; "activity" -> "activity_logs"; else -> key }
                runCatching { viewModel.refreshTable(tbl) }
                _binding?.swipeRefreshList?.isRefreshing = false
            }
        }

        binding.etSecSearch.doAfterTextChanged {
            searchQuery = it?.toString()?.trim()?.lowercase().orEmpty()
            refreshCurrent(key, adapter)
        }
        refreshCurrent(key, adapter)
    }

    private fun refreshCurrent(key: String, adapter: SimpleRowAdapter) {
        refreshJob?.cancel()
        refreshJob = viewLifecycleOwner.lifecycleScope.launch {
            when (key) {
                "refunds" -> viewModel.orders.collectLatest { orders ->
                    adapter.submit(filterRows(orders.filter { it.refund_status == "requested" }.map { o ->
                        RowUi("#${o.id.take(8)} • ৳${o.total_amount.toInt()}", "কারণ: ${o.refund_reason ?: "নেই"}", badge = "রিফান্ড", actions = listOf(
                            "✓ অ্যাপ্রুভ" to { viewModel.runTask("রিফান্ড অ্যাপ্রুভ", "orders", "products", "suppliers") { viewModel.repo.handleRefund(o, "approved") } },
                            "✕ রিজেক্ট" to { viewModel.runTask("রিফান্ড রিজেক্ট", "orders") { viewModel.repo.handleRefund(o, "rejected") } }
                        ))
                    }))
                }
                "dropship" -> viewModel.suppliers.collectLatest { sups ->
                    val prods = viewModel.products.value
                    adapter.submit(filterRows(sups.map { s ->
                        val count = prods.count { it.supplier_id == s.id }
                        val acts = mutableListOf<Pair<String, () -> Unit>>()
                        if (s.whatsapp.isNotBlank()) acts.add("🟢 WA" to { AdminUtils.openWhatsApp(requireContext(), s.whatsapp, "হ্যালো ${s.name}") })
                        val isResellhat = s.id == "fw2EDBdANABh1eilCTXd" ||
                            s.name.contains("resell", ignoreCase = true)
                        acts.add("💰 পেমেন্ট" to { showSupplierPayDialog(s) })
                        acts.add("এডিট" to { showSupplierDialog(s) })
                        acts.add("রিসেট" to {
                            if (isResellhat) showResellhatResetConfirmation(s)
                            else viewModel.runTask("ব্যালেন্স রিসেট", "suppliers") { viewModel.repo.resetSupplierBalance(s.id) }
                        })
                        if (isResellhat) {
                            acts.add(0, "📊 Sync রিপোর্ট" to { openResellhatDashboard(s.id) })
                        } else {
                            acts.add("ডিলিট" to { viewModel.runTask("ডিলিট হয়েছে", "suppliers", "products") { viewModel.repo.deleteSupplier(s.id) } })
                        }
                        RowUi(
                            s.name,
                            "📞 ${s.phone} • $count পণ্য • বাকি: ৳${s.dueAmount.toInt()}",
                            badge = if (isResellhat) "LIVE REPORT" else null,
                            actions = acts,
                            onRowClick = if (isResellhat) ({ openResellhatDashboard(s.id) }) else null
                        )
                    }))
                }
                "categories" -> viewModel.categories.collectLatest { cats ->
                    adapter.submit(filterRows(cats.map { c ->
                        RowUi(c.name, "অর্ডার: ${c.sort_order} • ${if (c.is_active) "সক্রিয়" else "নিষ্ক্রিয়"}", actions = listOf(
                            "এডিট" to { showCategoryDialog(c) },
                            "ডিলিট" to { viewModel.runTask("ডিলিট হয়েছে", "categories") { viewModel.repo.deleteCategory(c.id) } }
                        ))
                    }))
                }
                "banners" -> viewModel.banners.collectLatest { list ->
                    adapter.submit(filterRows(list.map { b ->
                        RowUi(b.title.ifBlank { "ব্যানার" }, "অর্ডার: ${b.sort_order} • ${if (b.is_active) "সক্রিয়" else "নিষ্ক্রিয়"}", b.image_url, actions = listOf(
                            "এডিট" to { showBannerDialog(b) },
                            "ডিলিট" to { viewModel.runTask("ডিলিট হয়েছে", "banners") { viewModel.repo.deleteBanner(b.id) } }
                        ))
                    }))
                }
                "coupons" -> viewModel.coupons.collectLatest { list ->
                    adapter.submit(filterRows(list.map { c ->
                        RowUi(c.code, "${if (c.type == "percent") "${c.value}%" else "৳${c.value}"} • ব্যবহার: ${c.used_count}/${c.usage_limit ?: "∞"}", actions = listOf(
                            "এডিট" to { showCouponDialog(c) },
                            "ডিলিট" to { viewModel.runTask("ডিলিট হয়েছে", "coupons") { viewModel.repo.deleteCoupon(c.id) } }
                        ))
                    }))
                }
                "bundles" -> viewModel.bundles.collectLatest { list ->
                    adapter.submit(filterRows(list.map { b ->
                        RowUi(b.name, "৳${b.price.toInt()} • ${b.products.size} টি প্রোডাক্ট", actions = listOf(
                            "এডিট" to { showBundleDialog(b) },
                            "ডিলিট" to { viewModel.runTask("ডিলিট হয়েছে", "bundles") { viewModel.repo.deleteBundle(b.id) } }
                        ))
                    }))
                }
                "users" -> viewModel.users.collectLatest { regUsers ->
                    val merged = regUsers.toMutableList()
                    viewModel.orders.value.forEach { o ->
                        if (merged.none { it.id == o.user_id || (o.phone.isNotBlank() && it.phone == o.phone) }) {
                            merged.add(AppUser(id = o.user_id.ifBlank { o.phone }, name = o.customer_name.ifBlank { "গেস্ট" }, phone = o.phone, isGuest = true))
                        }
                    }
                    adapter.submit(filterRows(merged.map { u ->
                        val acts = mutableListOf("📋 অর্ডার" to { showCustomerOrders(u) })
                        if (!u.isGuest) {
                            acts.add((if (u.is_blocked) "আনব্লক" else "ব্লক") to {
                                viewModel.runTask("আপডেট হয়েছে", "users") { viewModel.repo.toggleBlockUser(u.id, u.is_blocked) }
                            })
                        }
                        RowUi("${u.name}${if (u.is_blocked) " (ব্লকড)" else ""}", "📞 ${u.phone} • ⭐${u.loyalty_points}", badge = if (u.isGuest) "গেস্ট" else null, actions = acts)
                    }))
                }
                "reviews" -> viewModel.reviews.collectLatest { list ->
                    val prods = viewModel.products.value.associateBy { it.id }
                    adapter.submit(filterRows(list.map { r ->
                        RowUi("${r.user_name} (${"⭐".repeat(r.rating.toInt().coerceIn(0, 5))})", "পণ্য: ${prods[r.product_id]?.title ?: "অজানা"}\n${r.text}${if (!r.reply.isNullOrBlank()) "\n💬 উত্তর: ${r.reply}" else ""}", actions = listOf(
                            "💬 উত্তর" to { showSimpleInput("রিভিউয়ের উত্তর") { rep -> viewModel.runTask("উত্তর সেভ", "reviews") { viewModel.repo.replyReview(r.id, rep) } } },
                            "ডিলিট" to { viewModel.runTask("ডিলিট হয়েছে", "reviews", "products") { viewModel.repo.deleteReview(r.id, r.product_id) } }
                        ))
                    }))
                }
                "chats" -> viewModel.chats.collectLatest { list ->
                    adapter.submit(filterRows(list.map { c ->
                        RowUi(c.user_name.ifBlank { "Customer" }, c.last_message.ifBlank { "মেসেজ নেই" }, badge = if (c.unread_for_admin) "New" else null, onRowClick = { openChatDialog(c) })
                    }))
                }
                "activity" -> viewModel.logs.collectLatest { list ->
                    adapter.submit(filterRows(list.map { RowUi(it.action, "${it.by} • ${it.at.take(16)}") }))
                }
                "staff" -> viewModel.staff.collectLatest { list ->
                    adapter.submit(filterRows(list.map { s ->
                        RowUi("${s.name}${if (!s.is_active) " (ব্লকড)" else ""}", "📧 ${s.email} • ${s.role}", actions = listOf(
                            "এডিট" to { showStaffDialog(s) },
                            (if (s.is_active) "ব্লক" else "আনব্লক") to { viewModel.runTask("আপডেট হয়েছে", "staff") { viewModel.repo.toggleBlockStaff(s.id, !s.is_active) } }
                        ))
                    }))
                }
            }
        }
    }

    private fun filterRows(rows: List<RowUi>) = if (searchQuery.isEmpty()) rows else rows.filter {
        it.title.lowercase().contains(searchQuery) || it.subtitle.lowercase().contains(searchQuery)
    }

    private fun showSimpleInput(title: String, onOk: (String) -> Unit) {
        val et = EditText(requireContext())
        AlertDialog.Builder(requireContext()).setTitle(title).setView(et).setPositiveButton("সেভ") { _, _ -> onOk(et.text.toString().trim()) }.setNegativeButton("বাতিল", null).show()
    }

    private fun openResellhatDashboard(supplierId: String) {
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, com.mmbazaar.admin.ui.sections.SupplierDashboardFragment.newInstance(supplierId))
            .addToBackStack("resellhat-dashboard")
            .commit()
    }

    private fun showResellhatResetConfirmation(s: Supplier) {
        val message = TextView(requireContext()).apply {
            text = "Resell Hat-এর বর্তমান পেমেন্ট/ব্যালেন্স হিসাব রিসেট হবে। এই কাজটি করার আগে নিশ্চিত হয়ে নিন।"
            textSize = 14f
            setTextColor(android.graphics.Color.rgb(71, 85, 105))
            setLineSpacing(dp(4).toFloat(), 1f)
            setPadding(dp(22), dp(12), dp(22), dp(12))
        }
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("ব্যালেন্স রিসেট নিশ্চিত করুন")
            .setView(message)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("রিসেট করুন") { _, _ ->
                viewModel.runTask("ব্যালেন্স রিসেট", "suppliers") {
                    viewModel.repo.resetSupplierBalance(s.id)
                }
            }
            .show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(android.graphics.Color.rgb(190, 55, 55))
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(android.graphics.Color.rgb(100, 116, 139))
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun showSupplierDialog(s: Supplier?) {
        val isResellhat = s?.id == "fw2EDBdANABh1eilCTXd" ||
            s?.name?.contains("resell", ignoreCase = true) == true
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(20))
        }
        val etN = supplierField(box, "সাপ্লায়ারের নাম", s?.name ?: "")
        val etP = supplierField(box, "ফোন নম্বর", s?.phone ?: "", android.text.InputType.TYPE_CLASS_PHONE)
        val etW = supplierField(box, "WhatsApp নম্বর", s?.whatsapp ?: "", android.text.InputType.TYPE_CLASS_PHONE)
        val etA = supplierField(box, "ঠিকানা", s?.address ?: "", multiline = true)
        val etK = supplierField(box, "API Key", s?.api_key ?: "")
        val etE = supplierField(box, "API Endpoint", s?.api_endpoint ?: "")
        // Android decimal numeric fields use TYPE_NUMBER_FLAG_DECIMAL.
        val etPct = supplierField(box, "লাভের হার (%)", (s?.profit_percent ?: 30.0).toString(), android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val etB = supplierField(box, "মোট বিল (৳)", (s?.total_bill ?: 0.0).toString(), android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        if (isResellhat) {
            box.addView(TextView(requireContext()).apply {
                text = "প্রাইসিং নিয়ম: ক্রয়মূল্য + নির্ধারিত লাভ (%)। অতিরিক্ত ডেলিভারি চার্জ যোগ হবে না।"
                textSize = 12f
                setTextColor(android.graphics.Color.rgb(23, 107, 80))
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = androidx.core.content.ContextCompat.getDrawable(requireContext(), R.drawable.bg_glass_card)
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 12 })
        }
        val etDel = supplierField(box, "ডেলিভারি চার্জ (৳)", (s?.delivery_cost ?: 130.0).toString(), android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        if (isResellhat) box.removeView(etDel.parent as View)
        val scroll = ScrollView(requireContext()).apply { isFillViewport = true; addView(box) }
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(if (s == null) "নতুন সাপ্লায়ার" else "সাপ্লায়ার এডিট")
            .setView(scroll)
            .setPositiveButton("সেভ") { _, _ ->
                val payload = buildJsonObject {
                    put("name", etN.text.toString().trim())
                    put("phone", etP.text.toString().trim())
                    put("whatsapp", etW.text.toString().trim().ifEmpty { etP.text.toString().trim() })
                    put("address", etA.text.toString().trim())
                    put("api_key", etK.text.toString().trim())
                    put("api_endpoint", etE.text.toString().trim())
                    put("profit_percent", etPct.text.toString().toDoubleOrNull() ?: 30.0)
                    if (isResellhat) put("delivery_cost", 0.0)
                    else put("delivery_cost", etDel.text.toString().toDoubleOrNull() ?: 130.0)
                    put("total_bill", etB.text.toString().toDoubleOrNull() ?: 0.0)
                    put("updated_at", AdminUtils.nowIso())
                    if (s == null) {
                        put("total_paid", 0.0)
                        put("payment_history", buildJsonArray {})
                        put("created_at", AdminUtils.nowIso())
                    }
                }
                viewModel.runTask("সাপ্লায়ার সেভ হয়েছে", "suppliers") { viewModel.repo.saveSupplier(s?.id, payload) }
            }
            .setNegativeButton("বাতিল", null)
            .show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(android.graphics.Color.rgb(23, 107, 80))
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(android.graphics.Color.rgb(100, 116, 139))
    }

    private fun showSupplierPayDialog(s: Supplier) {
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(20))
        }
        val summary = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = androidx.core.content.ContextCompat.getDrawable(requireContext(), R.drawable.bg_luxury_header)
        }
        summary.addView(TextView(requireContext()).apply {
            text = "বর্তমান বকেয়া"
            textSize = 12f
            setTextColor(android.graphics.Color.WHITE)
        })
        summary.addView(TextView(requireContext()).apply {
            text = "৳${s.dueAmount.toInt()}"
            textSize = 27f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.WHITE)
            setPadding(0, dp(6), 0, dp(5))
        })
        summary.addView(TextView(requireContext()).apply {
            text = "মোট বিল ৳${s.total_bill.toInt()}   •   পরিশোধ ৳${s.total_paid.toInt()}"
            textSize = 11f
            setTextColor(android.graphics.Color.rgb(235, 229, 211))
        })
        box.addView(summary, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 20 })
        val histTxt = s.payment_history.takeLast(5).reversed().joinToString("\n") {
            "৳${it.amount.toInt()}  •  ${it.date.take(10)}\n${it.note}"
        }
        if (histTxt.isNotBlank()) {
            box.addView(TextView(requireContext()).apply {
                text = "সাম্প্রতিক পেমেন্ট"
                textSize = 13f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(android.graphics.Color.rgb(31, 47, 70))
                setPadding(0, 0, 0, dp(8))
            })
            box.addView(TextView(requireContext()).apply {
                text = histTxt
                textSize = 12f
                setTextColor(android.graphics.Color.rgb(100, 116, 139))
                setLineSpacing(5f, 1f)
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = androidx.core.content.ContextCompat.getDrawable(requireContext(), R.drawable.bg_glass_card)
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 18 })
        }
        val etAmt = supplierField(box, "পেমেন্টের পরিমাণ (৳)", "", android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val etNote = supplierField(box, "পেমেন্ট নোট", "", multiline = true)
        val scroll = ScrollView(requireContext()).apply { isFillViewport = true; addView(box) }
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("পেমেন্ট • ${s.name}")
            .setView(scroll)
            .setPositiveButton("সেভ") { _, _ ->
                viewModel.runTask("পেমেন্ট সেভ", "suppliers") {
                    viewModel.repo.paySupplier(s, etAmt.text.toString().toDoubleOrNull() ?: 0.0, etNote.text.toString())
                }
            }
            .setNegativeButton("বাতিল", null)
            .show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(android.graphics.Color.rgb(23, 107, 80))
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(android.graphics.Color.rgb(100, 116, 139))
    }

    private fun supplierField(
        parent: LinearLayout,
        label: String,
        value: String,
        inputType: Int = android.text.InputType.TYPE_CLASS_TEXT,
        multiline: Boolean = false
    ): EditText {
        val wrapper = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
        wrapper.addView(TextView(requireContext()).apply {
            text = label
            textSize = 12f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.rgb(71, 85, 105))
            setPadding(dp(2), dp(10), dp(2), dp(6))
        })
        val edit = EditText(requireContext()).apply {
            setText(value)
            this.inputType = inputType
            textSize = 14f
            setTextColor(android.graphics.Color.rgb(31, 41, 55))
            setHintTextColor(android.graphics.Color.rgb(148, 163, 184))
            setPadding(dp(14), dp(12), dp(14), dp(12))
            minHeight = (52 * resources.displayMetrics.density).toInt()
            background = androidx.core.content.ContextCompat.getDrawable(requireContext(), R.drawable.bg_login_field)
            if (multiline) {
                minLines = 2
                maxLines = 4
                gravity = android.view.Gravity.TOP or android.view.Gravity.START
            } else isSingleLine = true
        }
        wrapper.addView(edit, LinearLayout.LayoutParams(-1, -2))
        parent.addView(wrapper, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 4 })
        return edit
    }

    private fun showCategoryDialog(c: Category?) {
        val box = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 24, 48, 0) }
        val etN = EditText(requireContext()).apply { hint = "নাম *"; setText(c?.name ?: "") }
        val etO = EditText(requireContext()).apply { hint = "অর্ডার"; setText((c?.sort_order ?: 1).toString()) }
        val cb = CheckBox(requireContext()).apply { text = "চালু"; isChecked = c?.is_active ?: true }
        listOf(etN, etO, cb).forEach { box.addView(it) }
        AlertDialog.Builder(requireContext()).setTitle("ক্যাটাগরি").setView(box).setPositiveButton("সেভ") { _, _ ->
            viewModel.runTask("সেভ হয়েছে", "categories") { viewModel.repo.saveCategory(c?.id, etN.text.toString().trim(), etO.text.toString().toIntOrNull() ?: 1, cb.isChecked) }
        }.setNegativeButton("বাতিল", null).show()
    }

    private fun showBannerDialog(b: Banner?) {
        val box = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 24, 48, 0) }
        val etT = EditText(requireContext()).apply { hint = "টাইটেল"; setText(b?.title ?: "") }
        val etImg = EditText(requireContext()).apply { hint = "ছবির লিংক *"; setText(b?.image_url ?: "") }
        val etL = EditText(requireContext()).apply { hint = "লিংক"; setText(b?.link_url ?: "") }
        val etO = EditText(requireContext()).apply { hint = "অর্ডার"; setText((b?.sort_order ?: 1).toString()) }
        val cb = CheckBox(requireContext()).apply { text = "চালু"; isChecked = b?.is_active ?: true }
        listOf(etT, etImg, etL, etO, cb).forEach { box.addView(it) }
        AlertDialog.Builder(requireContext()).setTitle("ব্যানার").setView(box).setPositiveButton("সেভ") { _, _ ->
            val payload = buildJsonObject {
                put("title", etT.text.toString()); put("image_url", etImg.text.toString().trim()); put("link_url", etL.text.toString().trim())
                put("sort_order", etO.text.toString().toIntOrNull() ?: 1); put("is_active", cb.isChecked)
                if (b == null) put("created_at", AdminUtils.nowIso())
            }
            viewModel.runTask("সেভ হয়েছে", "banners") { viewModel.repo.saveBanner(b?.id, payload) }
        }.setNegativeButton("বাতিল", null).show()
    }

    private fun showCouponDialog(c: Coupon?) {
        val box = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 24, 48, 0) }
        val etCode = EditText(requireContext()).apply { hint = "কোড *"; setText(c?.code ?: "") }
        val spType = Spinner(requireContext()).apply { adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, listOf("percent", "flat")) }
        if (c?.type == "flat") spType.setSelection(1)
        val etVal = EditText(requireContext()).apply { hint = "পরিমাণ *"; setText(c?.value?.toString() ?: "") }
        val etMin = EditText(requireContext()).apply { hint = "মিনিমাম"; setText((c?.min_order ?: 0.0).toString()) }
        val etMax = EditText(requireContext()).apply { hint = "সর্বোচ্চ ছাড় (ঐচ্ছিক)"; setText(c?.max_discount?.toString() ?: "") }
        val etLim = EditText(requireContext()).apply { hint = "ব্যবহার সীমা (ঐচ্ছিক)"; setText(c?.usage_limit?.toString() ?: "") }
        val cb = CheckBox(requireContext()).apply { text = "চালু"; isChecked = c?.is_active ?: true }
        listOf(etCode, spType, etVal, etMin, etMax, etLim, cb).forEach { box.addView(it) }
        AlertDialog.Builder(requireContext()).setTitle("কুপন").setView(box).setPositiveButton("সেভ") { _, _ ->
            val code = etCode.text.toString().trim().uppercase()
            val payload = buildJsonObject {
                put("code", code); put("type", spType.selectedItem.toString()); put("value", etVal.text.toString().toDoubleOrNull() ?: 0.0)
                put("min_order", etMin.text.toString().toDoubleOrNull() ?: 0.0)
                etMax.text.toString().toDoubleOrNull()?.let { put("max_discount", it) } ?: put("max_discount", JsonNull)
                etLim.text.toString().toIntOrNull()?.let { put("usage_limit", it) } ?: put("usage_limit", JsonNull)
                put("is_active", cb.isChecked)
                if (c == null) { put("used_count", 0); put("created_at", AdminUtils.nowIso()) }
            }
            viewModel.runTask("কুপন সেভ", "coupons") { viewModel.repo.saveCoupon(c?.id, code, payload) }
        }.setNegativeButton("বাতিল", null).show()
    }

    private fun showBundleOrOfferDialog() {
        AlertDialog.Builder(requireContext()).setTitle("নির্বাচন করুন")
            .setItems(arrayOf("🎁 নতুন বান্ডেল", "🏠 হোম পেজ ৩টি অফার এডিট")) { _, w ->
                if (w == 0) showBundleDialog(null) else showHomeOffersDialog()
            }.show()
    }

    private fun showBundleDialog(b: BundleOffer?) {
        val prods = viewModel.products.value
        val selected = BooleanArray(prods.size) { b?.products?.contains(prods[it].id) == true }
        AlertDialog.Builder(requireContext()).setTitle("প্রোডাক্ট বাছাই")
            .setMultiChoiceItems(prods.map { "${it.title} (৳${it.price.toInt()})" }.toTypedArray(), selected) { _, i, chk -> selected[i] = chk }
            .setPositiveButton("পরবর্তী") { _, _ ->
                val chosenIds = prods.filterIndexed { i, _ -> selected[i] }.map { it.id }
                val box = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 24, 48, 0) }
                val etN = EditText(requireContext()).apply { hint = "নাম *"; setText(b?.name ?: "") }
                val etP = EditText(requireContext()).apply { hint = "মূল্য *"; setText(b?.price?.toString() ?: "") }
                box.addView(etN); box.addView(etP)
                AlertDialog.Builder(requireContext()).setTitle("বান্ডেল সেভ").setView(box).setPositiveButton("সেভ") { _, _ ->
                    val payload = buildJsonObject {
                        put("name", etN.text.toString().trim()); put("price", etP.text.toString().toDoubleOrNull() ?: 0.0)
                        put("products", buildJsonArray { chosenIds.forEach { add(JsonPrimitive(it)) } }); put("is_active", true)
                        if (b == null) put("created_at", AdminUtils.nowIso())
                    }
                    viewModel.runTask("বান্ডেল সেভ", "bundles") { viewModel.repo.saveBundle(b?.id, payload) }
                }.show()
            }.show()
    }

    private fun showHomeOffersDialog() {
        val s = viewModel.settings.value
        val box = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 24, 48, 0) }
        val o1t = EditText(requireContext()).apply { hint = "অফার ১ টাইটেল"; setText(s.offer1_title) }
        val o1s = EditText(requireContext()).apply { hint = "অফার ১ সাব"; setText(s.offer1_sub) }
        val o2t = EditText(requireContext()).apply { hint = "অফার ২ টাইটেল"; setText(s.offer2_title) }
        val o2s = EditText(requireContext()).apply { hint = "অফার ২ সাব"; setText(s.offer2_sub) }
        val o3t = EditText(requireContext()).apply { hint = "অফার ৩ টাইটেল"; setText(s.offer3_title) }
        val o3s = EditText(requireContext()).apply { hint = "অফার ৩ সাব"; setText(s.offer3_sub) }
        listOf(o1t, o1s, o2t, o2s, o3t, o3s).forEach { box.addView(it) }
        AlertDialog.Builder(requireContext()).setTitle("হোম পেজ অফার").setView(box).setPositiveButton("সেভ") { _, _ ->
            val updated = s.copy(
                offer1_title = o1t.text.toString(), offer1_sub = o1s.text.toString(),
                offer2_title = o2t.text.toString(), offer2_sub = o2s.text.toString(),
                offer3_title = o3t.text.toString(), offer3_sub = o3s.text.toString()
            )
            viewModel.runTask("অফার সেভ", "settings") { viewModel.repo.saveSettings(updated) }
        }.setNegativeButton("বাতিল", null).show()
    }

    private fun showCustomerOrders(u: AppUser) {
        val list = viewModel.orders.value.filter { it.user_id == u.id || (u.phone.isNotBlank() && it.phone == u.phone) }
        val msg = if (list.isEmpty()) "কোনো অর্ডার নেই" else list.joinToString("\n\n") { "#${it.id.take(8)} • ৳${it.total_amount.toInt()} (${it.status})" }
        AlertDialog.Builder(requireContext()).setTitle("${u.name} - অর্ডার (${list.size})").setMessage(msg).setPositiveButton("বন্ধ", null).show()
    }

    private fun showStaffDialog(s: StaffMember?) {
        val box = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 24, 48, 0) }
        val etN = EditText(requireContext()).apply { hint = "নাম *"; setText(s?.name ?: "") }
        val etE = EditText(requireContext()).apply { hint = "ইমেইল *"; setText(s?.email ?: ""); isEnabled = s == null }
        val etP = EditText(requireContext()).apply { hint = "পাসওয়ার্ড (৬+)"; isEnabled = s == null }
        val roles = listOf("manager", "order_manager", "product_manager")
        val spR = Spinner(requireContext()).apply { adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, roles) }
        s?.let { spR.setSelection(roles.indexOf(it.role).coerceAtLeast(0)) }
        listOf(etN, etE, etP, spR).forEach { box.addView(it) }
        AlertDialog.Builder(requireContext()).setTitle("স্টাফ").setView(box).setPositiveButton("সেভ") { _, _ ->
            viewModel.runTask("স্টাফ সেভ", "staff") {
                viewModel.repo.saveStaff(s?.id, etN.text.toString().trim(), etE.text.toString().trim(), etP.text.toString(), spR.selectedItem.toString())
            }
        }.setNegativeButton("বাতিল", null).show()
    }

    private fun openChatDialog(chat: ChatThread) {
        viewModel.runTask("চ্যাট লোড হয়েছে", "chats") { viewModel.repo.markChatRead(chat.id) }
        val box = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 20, 36, 0) }
        val lv = ListView(requireContext()).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 680) }
        val et = EditText(requireContext()).apply { hint = "মেসেজ লিখুন..." }
        box.addView(lv); box.addView(et)

        val job = viewLifecycleOwner.lifecycleScope.launch {
            while (isActive) {
                runCatching {
                    val msgs = viewModel.repo.fetchChatMessages(chat.id)
                    val items = msgs.map { "${if (it.sender_id == "admin") "🟢 আপনি: " else "👤 কাস্টমার: "}${it.text}" }
                    lv.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, items)
                    if (items.isNotEmpty()) lv.setSelection(items.lastIndex)
                }
                delay(3000)
            }
        }
        val dlg = AlertDialog.Builder(requireContext()).setTitle("💬 ${chat.user_name}")
            .setView(box).setPositiveButton("পাঠান", null)
            .setNegativeButton("বন্ধ") { d, _ -> job.cancel(); d.dismiss() }
            .setOnDismissListener { job.cancel() }.create()
        dlg.show()
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val txt = et.text.toString().trim()
            if (txt.isNotEmpty()) {
                et.text.clear()
                viewModel.runTask("পাঠানো হয়েছে", "chats") { viewModel.repo.sendAdminChat(chat.id, txt) }
            }
        }
    }

    override fun onDestroyView() { refreshJob?.cancel(); super.onDestroyView(); _binding = null }
}

private class SimpleRowAdapter : RecyclerView.Adapter<SimpleRowAdapter.VH>() {
    private var list = emptyList<RowUi>()
    fun submit(items: List<RowUi>) { list = items; notifyDataSetChanged() }
    inner class VH(val b: ItemSimpleRowBinding) : RecyclerView.ViewHolder(b.root)
    override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(ItemSimpleRowBinding.inflate(LayoutInflater.from(p.context), p, false))
    override fun getItemCount() = list.size
    override fun onBindViewHolder(h: VH, pos: Int) {
        val r = list[pos]
        with(h.b) {
            val isResellhat = r.badge == "LIVE REPORT"
            tvRowTitle.text = r.title
            tvRowSubtitle.text = r.subtitle
            tvRowTitle.setTextColor(if (isResellhat) android.graphics.Color.rgb(20, 43, 68) else android.graphics.Color.rgb(41, 45, 50))
            ivThumb.visibility = if (r.imageUrl != null) View.VISIBLE else View.GONE
            if (r.imageUrl != null) ivThumb.load(r.imageUrl)
            tvRowBadge.visibility = if (r.badge != null) View.VISIBLE else View.GONE
            tvRowBadge.text = r.badge
            if (isResellhat) {
                tvRowBadge.setTextColor(android.graphics.Color.rgb(23, 107, 80))
                tvRowBadge.setBackgroundColor(android.graphics.Color.rgb(220, 241, 231))
                root.strokeColor = android.graphics.Color.rgb(190, 220, 203)
                root.strokeWidth = (1 * root.resources.displayMetrics.density).toInt()
                root.radius = 18f * root.resources.displayMetrics.density
                root.cardElevation = 3f * root.resources.displayMetrics.density
            }
            llRowActions.removeAllViews()
            r.actions.forEachIndexed { index, pair ->
                val (lbl, act) = pair
                val actionButton = MaterialButton(
                    root.context,
                    null,
                    if (isResellhat && index == 0) com.google.android.material.R.attr.materialButtonStyle
                    else com.google.android.material.R.attr.materialButtonOutlinedStyle
                ).apply {
                    text = lbl
                    textSize = 11f
                    isAllCaps = false
                    cornerRadius = (12 * root.resources.displayMetrics.density).toInt()
                    insetTop = 0
                    insetBottom = 0
                    minWidth = 0
                    minHeight = (38 * root.resources.displayMetrics.density).toInt()
                    setPadding(
                        (12 * root.resources.displayMetrics.density).toInt(), 0,
                        (12 * root.resources.displayMetrics.density).toInt(), 0
                    )
                    if (isResellhat && index == 0) {
                        setBackgroundColor(android.graphics.Color.rgb(23, 107, 80))
                        setTextColor(android.graphics.Color.WHITE)
                    } else if (isResellhat && lbl.contains("রিসেট")) {
                        setTextColor(android.graphics.Color.rgb(180, 55, 55))
                        strokeColor = android.content.res.ColorStateList.valueOf(android.graphics.Color.rgb(238, 202, 202))
                    } else if (isResellhat && lbl.contains("পেমেন্ট")) {
                        setTextColor(android.graphics.Color.rgb(23, 107, 80))
                        strokeColor = android.content.res.ColorStateList.valueOf(android.graphics.Color.rgb(190, 220, 203))
                    }
                    setOnClickListener { act() }
                }
                llRowActions.addView(actionButton, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (6 * root.resources.displayMetrics.density).toInt()
                })
            }
            root.setOnClickListener { r.onRowClick?.invoke() }
        }
    }
}

class TogglesFragment : Fragment(R.layout.fragment_toggles) {
    private var _binding: FragmentTogglesBinding? = null; private val binding get() = _binding!!
    private val viewModel: AdminViewModel by activityViewModels()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState); _binding = FragmentTogglesBinding.bind(view)
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.toggles.collect { t ->
                binding.swBrand.isChecked = t.f_p_brand; binding.swSize.isChecked = t.f_p_size; binding.swColor.isChecked = t.f_p_color
                binding.swOldPrice.isChecked = t.f_p_oldprice; binding.swFlashSale.isChecked = t.f_s_flash_sale; binding.swWishlist.isChecked = t.f_s_wishlist
                binding.swHideOutStock.isChecked = t.f_s_hide_out_stock; binding.swBanners.isChecked = t.f_s_banners; binding.swMarquee.isChecked = t.f_s_marquee_notice
                binding.swGuest.isChecked = t.f_s_guest_checkout; binding.swWaCheckout.isChecked = t.f_s_wa_checkout
            }
        }
        binding.btnSaveToggles.setOnClickListener {
            viewModel.runTask("টগল সেভ হয়েছে", "settings") {
                viewModel.repo.saveToggles(FeatureToggles(
                    binding.swBrand.isChecked, binding.swSize.isChecked, binding.swColor.isChecked, binding.swOldPrice.isChecked,
                    binding.swFlashSale.isChecked, binding.swWishlist.isChecked, binding.swHideOutStock.isChecked,
                    binding.swBanners.isChecked, binding.swMarquee.isChecked, binding.swGuest.isChecked, binding.swWaCheckout.isChecked
                ))
            }
        }
    }
    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}

class SettingsFragment : Fragment(R.layout.fragment_settings) {
    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminViewModel by activityViewModels()
    private var isPopulatingSettings = false
    private var hasUnsavedChanges = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSettingsBinding.bind(view)
        setupSectionNavigation()
        setupSettingsSearch()
        setupLivePreview()
        setupDirtyTracking()
        SettingsControlCenter(this, viewModel) { target ->
            when (target) {
                "store" -> scrollToSection(binding.sectionStoreProfile)
                "payment" -> scrollToSection(binding.sectionPaymentConfig)
                "delivery" -> scrollToSection(binding.sectionDeliveryPricing)
                "system" -> scrollToSection(binding.sectionSystemControls)
                "policies" -> scrollToSection(binding.sectionStorePolicies)
            }
        }.bind(view)

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.settings.collect { s ->
                if (hasUnsavedChanges && !isSettingsUiMatching(s)) {
                    updateHealthStatus()
                    return@collect
                }
                isPopulatingSettings = true
                binding.etStoreName.setText(s.store_name)
                binding.etMarquee.setText(s.marquee)
                binding.etPhone.setText(s.phone)
                binding.etWa.setText(s.whatsapp)
                binding.etBkash.setText(s.bkash)
                binding.etNagad.setText(s.nagad)
                binding.etDelIn.setText(s.del_in.toString())
                binding.etDelOut.setText(s.del_out.toString())
                binding.etTax.setText(s.tax.toString())
                binding.etMinOrder.setText(s.min_order.toString())
                binding.etFreeDel.setText(s.free_delivery_threshold.toString())
                binding.swBkashOn.isChecked = s.bkash_on
                binding.swNagadOn.isChecked = s.nagad_on
                binding.swCodOn.isChecked = s.cod_on
                binding.swMaintenance.isChecked = s.maintenance
                binding.swWelcomeEnabled.isChecked = s.auto_welcome_enabled
                binding.etWelcomeMsg.setText(s.auto_welcome_message)
                binding.etPolAbout.setText(s.policy_about)
                binding.etPolReturn.setText(s.policy_return)
                binding.etPolPrivacy.setText(s.policy_privacy)
                isPopulatingSettings = false
                hasUnsavedChanges = false
                updateDirtyIndicator()
                updateHealthStatus()
                updateLivePreview()
            }
        }

        binding.btnSaveSettings.setOnClickListener {
            val errors = validateSettings()
            if (errors.isNotEmpty()) {
                binding.tvSettingsHealth.text = "⚠ " + errors.first()
                binding.tvSettingsHealth.setTextColor(android.graphics.Color.rgb(180, 65, 55))
                Toast.makeText(requireContext(), errors.first(), Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            val updated = viewModel.settings.value.copy(
                store_name = binding.etStoreName.text.toString().trim(),
                marquee = binding.etMarquee.text.toString().trim(),
                phone = binding.etPhone.text.toString().trim(),
                whatsapp = binding.etWa.text.toString().trim(),
                bkash = binding.etBkash.text.toString().trim(),
                nagad = binding.etNagad.text.toString().trim(),
                del_in = binding.etDelIn.text.toString().toDoubleOrNull() ?: 60.0,
                del_out = binding.etDelOut.text.toString().toDoubleOrNull() ?: 120.0,
                tax = binding.etTax.text.toString().toDoubleOrNull() ?: 0.0,
                min_order = binding.etMinOrder.text.toString().toDoubleOrNull() ?: 0.0,
                free_delivery_threshold = binding.etFreeDel.text.toString().toDoubleOrNull() ?: 0.0,
                bkash_on = binding.swBkashOn.isChecked,
                nagad_on = binding.swNagadOn.isChecked,
                cod_on = binding.swCodOn.isChecked,
                maintenance = binding.swMaintenance.isChecked,
                auto_welcome_enabled = binding.swWelcomeEnabled.isChecked,
                auto_welcome_message = binding.etWelcomeMsg.text.toString().trim(),
                policy_about = binding.etPolAbout.text.toString(),
                policy_return = binding.etPolReturn.text.toString(),
                policy_privacy = binding.etPolPrivacy.text.toString()
            )
            viewModel.runTask("সব সেটিংস সেভ হয়েছে", "settings") {
                viewModel.repo.saveSettings(updated)
            }
        }
    }

    private fun isSettingsUiMatching(s: com.mmbazaar.admin.data.model.GlobalSettings): Boolean {
        fun number(text: CharSequence?) = text?.toString()?.trim()?.toDoubleOrNull()
        return binding.etStoreName.text.toString().trim() == s.store_name &&
            binding.etMarquee.text.toString().trim() == s.marquee &&
            binding.etPhone.text.toString().trim() == s.phone &&
            binding.etWa.text.toString().trim() == s.whatsapp &&
            binding.etBkash.text.toString().trim() == s.bkash &&
            binding.etNagad.text.toString().trim() == s.nagad &&
            number(binding.etDelIn.text) == s.del_in &&
            number(binding.etDelOut.text) == s.del_out &&
            number(binding.etTax.text) == s.tax &&
            number(binding.etMinOrder.text) == s.min_order &&
            number(binding.etFreeDel.text) == s.free_delivery_threshold &&
            binding.swBkashOn.isChecked == s.bkash_on &&
            binding.swNagadOn.isChecked == s.nagad_on &&
            binding.swCodOn.isChecked == s.cod_on &&
            binding.swMaintenance.isChecked == s.maintenance &&
            binding.swWelcomeEnabled.isChecked == s.auto_welcome_enabled &&
            binding.etWelcomeMsg.text.toString().trim() == s.auto_welcome_message &&
            binding.etPolAbout.text.toString() == s.policy_about &&
            binding.etPolReturn.text.toString() == s.policy_return &&
            binding.etPolPrivacy.text.toString() == s.policy_privacy
    }

    private fun setupSectionNavigation() {
        binding.btnNavStore.setOnClickListener { scrollToSection(binding.sectionStoreProfile) }
        binding.btnNavPayment.setOnClickListener { scrollToSection(binding.sectionPaymentConfig) }
        binding.btnNavDelivery.setOnClickListener { scrollToSection(binding.sectionDeliveryPricing) }
        binding.btnNavSystem.setOnClickListener { scrollToSection(binding.sectionSystemControls) }
        binding.btnNavPolicies.setOnClickListener { scrollToSection(binding.sectionStorePolicies) }
        binding.btnNavFeatures.setOnClickListener { scrollToSection(binding.settingsFeatureHub.root) }
    }

    private fun scrollToSection(section: View) {
        binding.settingsScrollView.post {
            binding.settingsScrollView.smoothScrollTo(0, section.top)
        }
    }

    private fun setupSettingsSearch() {
        val sections = listOf(
            binding.settingsFeatureHub.root to listOf(
                "automation", "সময়", "সময়", "ডেলিভারি ক্যালকুলেটর", "জোন", "প্রমোশন", "নোটিফিকেশন",
                "sales", "stock", "order intelligence", "customer", "profit", "expense",
                "quick action", "global search", "report", "invoice", "guide",
                "biometric", "security", "role", "activity", "sync", "offline",
                "backup", "restore", "inventory", "seo", "social", "history"
            ),
            binding.sectionStoreProfile to listOf("স্টোর", "প্রোফাইল", "নাম", "ফোন", "হটলাইন", "whatsapp", "মার্কি"),
            binding.sectionPaymentConfig to listOf("পেমেন্ট", "বিকাশ", "নগদ", "ক্যাশ", "payment"),
            binding.sectionDeliveryPricing to listOf("ডেলিভারি", "চার্জ", "ভ্যাট", "অর্ডার", "ফ্রি"),
            binding.sectionSystemControls to listOf("সিস্টেম", "মেইনটেনেন্স", "ওয়েলকাম", "maintenance"),
            binding.sectionStorePolicies to listOf("পলিসি", "about", "return", "privacy", "রিটার্ন")
        )
        binding.etSettingsSearch.doAfterTextChanged { editable ->
            val query = editable?.toString()?.trim()?.lowercase().orEmpty()
            sections.forEach { pair ->
                val section = pair.first
                val keywords = pair.second
                section.visibility = if (query.isBlank() || keywords.any { it.contains(query) }) View.VISIBLE else View.GONE
            }
        }
    }

    private fun setupLivePreview() {
        listOf(binding.etStoreName, binding.etMarquee, binding.etPhone, binding.etBkash, binding.etNagad).forEach { field ->
            field.doAfterTextChanged { updateLivePreview() }
        }
        listOf(binding.swBkashOn, binding.swNagadOn, binding.swCodOn).forEach { toggle ->
            toggle.setOnCheckedChangeListener { _, _ -> updateLivePreview() }
        }
    }

    private fun updateLivePreview() {
        val store = binding.etStoreName.text?.toString()?.trim().orEmpty().ifBlank { "আপনার স্টোরের নাম" }
        val notice = binding.etMarquee.text?.toString()?.trim().orEmpty().ifBlank { "স্টোরের নোটিশ এখানে দেখাবে" }
        val phone = binding.etPhone.text?.toString()?.trim().orEmpty().ifBlank { "নম্বর যোগ করা হয়নি" }
        val methods = mutableListOf<String>()
        if (binding.swBkashOn.isChecked) methods.add("বিকাশ")
        if (binding.swNagadOn.isChecked) methods.add("নগদ")
        if (binding.swCodOn.isChecked) methods.add("ক্যাশ অন ডেলিভারি")
        val paymentText = methods.joinToString(" • ").ifBlank { "কোনো পেমেন্ট পদ্ধতি চালু নেই" }
        binding.tvSettingsPreview.text = store + "\n" + notice + "\nযোগাযোগ: " + phone + "\nপেমেন্ট: " + paymentText
    }

    private fun setupDirtyTracking() {
        val fields = listOf(
            binding.etStoreName, binding.etMarquee, binding.etPhone, binding.etWa,
            binding.etBkash, binding.etNagad, binding.etDelIn, binding.etDelOut,
            binding.etTax, binding.etMinOrder, binding.etFreeDel, binding.etWelcomeMsg,
            binding.etPolAbout, binding.etPolReturn, binding.etPolPrivacy
        )
        fields.forEach { field ->
            field.doAfterTextChanged {
                if (!isPopulatingSettings) markSettingsDirty()
            }
        }
        listOf(binding.swBkashOn, binding.swNagadOn, binding.swCodOn, binding.swMaintenance, binding.swWelcomeEnabled).forEach { toggle ->
            toggle.setOnCheckedChangeListener { _, _ ->
                if (!isPopulatingSettings) markSettingsDirty()
                updateLivePreview()
                updateHealthStatus()
            }
        }
    }

    private fun markSettingsDirty() {
        hasUnsavedChanges = true
        updateDirtyIndicator()
        updateHealthStatus()
        updateLivePreview()
    }

    private fun updateDirtyIndicator() {
        binding.tvSettingsDirty.text = if (hasUnsavedChanges) "● পরিবর্তন সেভ করা হয়নি" else "✓ সব পরিবর্তন সেভ করা আছে"
        binding.tvSettingsDirty.setTextColor(
            if (hasUnsavedChanges) android.graphics.Color.rgb(180, 105, 25)
            else android.graphics.Color.rgb(23, 125, 83)
        )
    }

    private fun validateSettings(): List<String> {
        val errors = mutableListOf<String>()
        val storeName = binding.etStoreName.text?.toString()?.trim().orEmpty()
        val phone = binding.etPhone.text?.toString()?.filter { it.isDigit() }.orEmpty()
        val bkash = binding.etBkash.text?.toString()?.filter { it.isDigit() }.orEmpty()
        val nagad = binding.etNagad.text?.toString()?.filter { it.isDigit() }.orEmpty()
        val deliveryIn = binding.etDelIn.text?.toString()?.toDoubleOrNull()
        val deliveryOut = binding.etDelOut.text?.toString()?.toDoubleOrNull()
        val tax = binding.etTax.text?.toString()?.toDoubleOrNull()
        val minimum = binding.etMinOrder.text?.toString()?.toDoubleOrNull()
        val freeDelivery = binding.etFreeDel.text?.toString()?.toDoubleOrNull()
        if (storeName.isBlank()) errors += "স্টোরের নাম লিখুন।"
        if (phone.isNotBlank() && !phone.matches(Regex("01[3-9][0-9]{8}"))) errors += "হটলাইন নম্বরটি ১১ সংখ্যার বৈধ বাংলাদেশি নম্বর হতে হবে।"
        if (binding.swBkashOn.isChecked && !bkash.matches(Regex("01[3-9][0-9]{8}"))) errors += "বিকাশ চালু রাখতে বৈধ ১১ সংখ্যার নম্বর দিন।"
        if (binding.swNagadOn.isChecked && !nagad.matches(Regex("01[3-9][0-9]{8}"))) errors += "নগদ চালু রাখতে বৈধ ১১ সংখ্যার নম্বর দিন।"
        if (deliveryIn == null || deliveryIn < 0) errors += "ঢাকার ভেতরের ডেলিভারি চার্জ সঠিকভাবে দিন।"
        if (deliveryOut == null || deliveryOut < 0) errors += "ঢাকার বাইরের ডেলিভারি চার্জ সঠিকভাবে দিন।"
        if (tax == null || tax !in 0.0..100.0) errors += "ভ্যাট ০ থেকে ১০০-এর মধ্যে হতে হবে।"
        if (minimum == null || minimum < 0) errors += "মিনিমাম অর্ডারের পরিমাণ সঠিকভাবে দিন।"
        if (freeDelivery == null || freeDelivery < 0) errors += "ফ্রি ডেলিভারি threshold সঠিকভাবে দিন।"
        return errors
    }

    private fun updateHealthStatus() {
        val issues = validateSettings()
        if (issues.isEmpty()) {
            binding.tvSettingsHealth.text = "✓ কনফিগারেশন ঠিক আছে · স্টোর সেটিংস প্রস্তুত"
            binding.tvSettingsHealth.setTextColor(android.graphics.Color.rgb(23, 125, 83))
        } else {
            binding.tvSettingsHealth.text = "⚠ " + issues.size + "টি বিষয় যাচাই প্রয়োজন · " + issues.first()
            binding.tvSettingsHealth.setTextColor(android.graphics.Color.rgb(180, 105, 25))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
