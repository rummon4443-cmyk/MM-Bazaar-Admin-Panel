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
    private var refreshInProgress = false

    companion object {
        fun newInstance(key: String) = ManagementListFragment().apply {
            arguments = Bundle().apply { putString("KEY", key) }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentListWithFabBinding.bind(view)
        val key = arguments?.getString("KEY") ?: return

        val adapter = SimpleRowAdapter { itemCount ->
            binding.tvSecCount.text = "$itemCount টি"
            binding.tvSecEmpty.visibility = if (itemCount == 0) View.VISIBLE else View.GONE
            binding.rvSecList.visibility = if (itemCount == 0) View.GONE else View.VISIBLE
            binding.tvSecEmpty.text = if (searchQuery.isNotBlank()) {
                "আপনার খোঁজার সঙ্গে মেলে এমন কোনো তথ্য পাওয়া যায়নি"
            } else {
                when (key) {
                    "refunds" -> "এখন কোনো রিফান্ড রিকোয়েস্ট নেই"
                    "dropship" -> "এখনো কোনো সাপ্লায়ার যোগ করা হয়নি"
                    "bundles" -> "এখনো কোনো বান্ডেল তৈরি করা হয়নি"
                    "categories" -> "এখনো কোনো ক্যাটাগরি তৈরি করা হয়নি"
                    "banners" -> "এখনো কোনো ব্যানার যোগ করা হয়নি"
                    "ads" -> "এখনো কোনো বিজ্ঞাপন তৈরি করা হয়নি"
                    "coupons" -> "এখনো কোনো কুপন তৈরি করা হয়নি"
                    "users" -> "এখনো কোনো কাস্টমার পাওয়া যায়নি"
                    "reviews" -> "এখনো কোনো রিভিউ পাওয়া যায়নি"
                    "chats" -> "এখনো কোনো কাস্টমার চ্যাট নেই"
                    "activity" -> "এখনো কোনো অ্যাক্টিভিটি লগ নেই"
                    "staff" -> "এখনো কোনো স্টাফ যোগ করা হয়নি"
                    else -> "এই সেকশনে এখনো কোনো তথ্য নেই"
                }
            }
        }
        binding.rvSecList.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSecList.setHasFixedSize(true)
        binding.rvSecList.adapter = adapter
        binding.btnSecBack.setOnClickListener { parentFragmentManager.popBackStack() }

        binding.tvSecHeader.text = mapOf(
            "refunds" to "🔄 রিফান্ড রিকোয়েস্ট",
            "dropship" to "🚚 সাপ্লায়ার তালিকা",
            "bundles" to "🎁 বান্ডেল ও হোম অফার",
            "categories" to "📑 ক্যাটাগরি",
            "banners" to "🎨 ব্যানার",
            "ads" to "📣 বিজ্ঞাপন পরিচালনা",
            "coupons" to "🎟️ কুপন",
            "users" to "👥 কাস্টমার (রেজিস্টার্ড + গেস্ট)",
            "reviews" to "⭐ রিভিউ",
            "chats" to "💬 লাইভ চ্যাট ইনবক্স",
            "activity" to "📝 অ্যাক্টিভিটি লগ",
            "staff" to "👔 স্টাফ তালিকা"
        )[key] ?: key
        binding.tvSecDescription.text = mapOf(
            "refunds" to "রিফান্ড রিকোয়েস্ট যাচাই, অনুমোদন ও প্রত্যাখ্যান করুন",
            "dropship" to "সাপ্লায়ার, পেমেন্ট, পণ্য এবং সিঙ্ক রিপোর্ট পরিচালনা করুন",
            "bundles" to "বান্ডেল তৈরি করুন এবং হোমপেজ অফার আপডেট করুন",
            "categories" to "ক্যাটাগরি তৈরি, সাজানো ও সক্রিয়তা নিয়ন্ত্রণ করুন",
            "banners" to "হোমপেজের স্লাইডার ব্যানার পরিচালনা করুন",
            "ads" to "হোম স্ক্রিনের বিজ্ঞাপন, ছবি, CTA, লিংক ও সক্রিয়তা নিয়ন্ত্রণ করুন",
            "coupons" to "ডিসকাউন্ট কোড, সীমা ও ব্যবহার পর্যবেক্ষণ করুন",
            "users" to "কাস্টমার, গেস্ট অর্ডার ও অ্যাকাউন্ট স্ট্যাটাস দেখুন",
            "reviews" to "রিভিউয়ের উত্তর দিন এবং অনুপযুক্ত রিভিউ সরান",
            "chats" to "কাস্টমারের সঙ্গে সরাসরি কথোপকথন পরিচালনা করুন",
            "activity" to "অ্যাডমিন প্যানেলের সাম্প্রতিক কার্যক্রম দেখুন",
            "staff" to "স্টাফ অ্যাকাউন্ট ও অনুমতি পরিচালনা করুন"
        )[key] ?: "এই সেকশনের তথ্য ও কার্যক্রম পরিচালনা করুন"

        binding.fabAdd.visibility = if (key in listOf("dropship", "bundles", "categories", "banners", "ads", "coupons", "staff")) View.VISIBLE else View.GONE
        binding.fabAdd.setOnClickListener {
            when (key) {
                "dropship" -> showSupplierDialog(null)
                "categories" -> showCategoryDialog(null)
                "banners" -> showBannerDialog(null)
                "ads" -> showAdDialog(null)
                "coupons" -> showCouponDialog(null)
                "bundles" -> showBundleOrOfferDialog()
                "staff" -> showStaffDialog(null)
            }
        }

        binding.swipeRefreshList.setOnRefreshListener { refreshSectionData(key) }
        binding.btnSecRefresh.setOnClickListener { refreshSectionData(key) }

        binding.etSecSearch.doAfterTextChanged {
            searchQuery = it?.toString()?.trim()?.lowercase().orEmpty()
            refreshCurrent(key, adapter)
        }
        refreshCurrent(key, adapter)
    }

    private fun refreshSectionData(key: String) {
        if (refreshInProgress) return
        refreshInProgress = true
        _binding?.swipeRefreshList?.isRefreshing = true
        _binding?.btnSecRefresh?.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            val table = when (key) {
                "refunds" -> "orders"
                "dropship" -> "suppliers"
                "activity" -> "activity_logs"
                else -> key
            }
            runCatching { viewModel.refreshTable(table) }
                .onSuccess { viewModel.showMsg("তালিকা আপডেট হয়েছে", false) }
                .onFailure { viewModel.showMsg("রিফ্রেশ করা যায়নি: ${it.message}", true) }
            refreshInProgress = false
            _binding?.swipeRefreshList?.isRefreshing = false
            _binding?.btnSecRefresh?.isEnabled = true
        }
    }

    private fun refreshCurrent(key: String, adapter: SimpleRowAdapter) {
        refreshJob?.cancel()
        refreshJob = viewLifecycleOwner.lifecycleScope.launch {
            when (key) {
                "refunds" -> viewModel.orders.collectLatest { orders ->
                    adapter.submit(filterRows(orders.filter { it.refund_status == "requested" }.map { o ->
                        RowUi("#${o.id.take(8)} • ৳${o.total_amount.toInt()}", "কারণ: ${o.refund_reason ?: "নেই"}", badge = "রিফান্ড", actions = listOf(
                            "✓ অ্যাপ্রুভ" to {
                                confirmDestructive("রিফান্ড অনুমোদন", "অর্ডার #${o.id.take(8)}-এর রিফান্ড অনুমোদন করবেন?", danger = false) {
                                    viewModel.runTask("রিফান্ড অ্যাপ্রুভ", "orders", "products", "suppliers") {
                                        viewModel.repo.handleRefund(o, "approved")
                                    }
                                }
                            },
                            "✕ রিজেক্ট" to {
                                confirmDestructive("রিফান্ড প্রত্যাখ্যান", "এই রিফান্ড রিকোয়েস্টটি প্রত্যাখ্যান করবেন?") {
                                    viewModel.runTask("রিফান্ড রিজেক্ট", "orders") {
                                        viewModel.repo.handleRefund(o, "rejected")
                                    }
                                }
                            }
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
                        acts.add("📒 COD হিসাব" to { showSupplierLedgerDialog(s) })
                        acts.add("এডিট" to { showSupplierDialog(s) })
                        if (isResellhat) acts.add("রিসেট" to { showResellhatResetConfirmation(s) })
                        if (isResellhat) {
                            acts.add(0, "📊 Sync রিপোর্ট" to { openResellhatDashboard(s.id) })
                        } else {
                            acts.add("ডিলিট" to {
                                confirmDestructive("সাপ্লায়ার ডিলিট", "${s.name} সাপ্লায়ারটি মুছে ফেলবেন? সংশ্লিষ্ট পণ্যের সংযোগ বিচ্ছিন্ন হবে।") {
                                    viewModel.runTask("ডিলিট হয়েছে", "suppliers", "products") { viewModel.repo.deleteSupplier(s.id) }
                                }
                            })
                        }
                        RowUi(
                            s.name,
                            "📞 ${s.phone} • $count পণ্য • COD হিসাব দেখুন",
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
                            "ডিলিট" to {
                                confirmDestructive("ক্যাটাগরি ডিলিট", "${c.name} ক্যাটাগরিটি মুছে ফেলবেন?") {
                                    viewModel.runTask("ডিলিট হয়েছে", "categories") { viewModel.repo.deleteCategory(c.id) }
                                }
                            }
                        ))
                    }))
                }
                "ads" -> viewModel.ads.collectLatest { list ->
                    adapter.submit(filterRows(list.map { ad ->
                        RowUi(ad.title.ifBlank { "হোম বিজ্ঞাপন" }, "${ad.subtitle}\n${if (ad.is_active) "সক্রিয়" else "নিষ্ক্রিয়"} • অর্ডার: ${ad.sort_order}", ad.image_url, badge = ad.badge_text, actions = listOf(
                            "এডিট" to { showAdDialog(ad) },
                            "ডিলিট" to {
                                confirmDestructive("বিজ্ঞাপন ডিলিট", "‘${ad.title}’ বিজ্ঞাপনটি মুছে ফেলবেন?") {
                                    viewModel.runTask("বিজ্ঞাপন ডিলিট হয়েছে", "ads") { viewModel.repo.deleteAd(ad.id) }
                                }
                            }
                        ))
                    }))
                }
                "banners" -> viewModel.banners.collectLatest { list ->
                    adapter.submit(filterRows(list.map { b ->
                        RowUi(b.title.ifBlank { "ব্যানার" }, "অর্ডার: ${b.sort_order} • ${if (b.is_active) "সক্রিয়" else "নিষ্ক্রিয়"}", b.image_url.takeUnless { it.startsWith("mmbazaar-banner://") }, badge = if (b.image_url.startsWith("mmbazaar-banner://")) "BRAND" else null, actions = listOf(
                            "এডিট" to { showBannerDialog(b) },
                            "ডিলিট" to {
                                confirmDestructive("ব্যানার ডিলিট", "এই ব্যানারটি মুছে ফেলবেন?") {
                                    viewModel.runTask("ডিলিট হয়েছে", "banners") { viewModel.repo.deleteBanner(b.id) }
                                }
                            }
                        ))
                    }))
                }
                "coupons" -> viewModel.coupons.collectLatest { list ->
                    adapter.submit(filterRows(list.map { c ->
                        RowUi(c.code, "${if (c.type == "percent") "${c.value}%" else "৳${c.value}"} • ব্যবহার: ${c.used_count}/${c.usage_limit ?: "∞"}", actions = listOf(
                            "এডিট" to { showCouponDialog(c) },
                            "ডিলিট" to {
                                confirmDestructive("কুপন ডিলিট", "কুপন ${c.code} মুছে ফেলবেন?") {
                                    viewModel.runTask("ডিলিট হয়েছে", "coupons") { viewModel.repo.deleteCoupon(c.id) }
                                }
                            }
                        ))
                    }))
                }
                "bundles" -> viewModel.bundles.collectLatest { list ->
                    adapter.submit(filterRows(list.map { b ->
                        RowUi(b.name, "৳${b.price.toInt()} • ${b.products.size} টি প্রোডাক্ট", actions = listOf(
                            "এডিট" to { showBundleDialog(b) },
                            "ডিলিট" to {
                                confirmDestructive("বান্ডেল ডিলিট", "${b.name} বান্ডেলটি মুছে ফেলবেন?") {
                                    viewModel.runTask("ডিলিট হয়েছে", "bundles") { viewModel.repo.deleteBundle(b.id) }
                                }
                            }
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
                                val action = if (u.is_blocked) "আনব্লক" else "ব্লক"
                                confirmDestructive("কাস্টমার $action", "${u.name}-কে $action করবেন?") {
                                    viewModel.runTask("কাস্টমার স্ট্যাটাস আপডেট হয়েছে", "users") {
                                        viewModel.repo.toggleBlockUser(u.id, u.is_blocked)
                                    }
                                }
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
                            "ডিলিট" to {
                                confirmDestructive("রিভিউ ডিলিট", "এই রিভিউটি স্থায়ীভাবে মুছে ফেলবেন?") {
                                    viewModel.runTask("ডিলিট হয়েছে", "reviews", "products") { viewModel.repo.deleteReview(r.id, r.product_id) }
                                }
                            }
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
                            (if (s.is_active) "ব্লক" else "আনব্লক") to {
                                val action = if (s.is_active) "ব্লক" else "আনব্লক"
                                confirmDestructive("স্টাফ $action", "${s.name}-এর স্টাফ অ্যাকাউন্ট $action করবেন?") {
                                    viewModel.runTask("স্টাফ অ্যাকাউন্ট আপডেট হয়েছে", "staff") {
                                        viewModel.repo.toggleBlockStaff(s.id, !s.is_active)
                                    }
                                }
                            }
                        ))
                    }))
                }
            }
        }
    }

    private fun filterRows(rows: List<RowUi>) = if (searchQuery.isEmpty()) rows else rows.filter {
        it.title.contains(searchQuery, ignoreCase = true) ||
            it.subtitle.contains(searchQuery, ignoreCase = true) ||
            it.badge?.contains(searchQuery, ignoreCase = true) == true
    }

    private fun confirmDestructive(
        title: String,
        message: String,
        danger: Boolean = true,
        onConfirm: () -> Unit
    ) {
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("নিশ্চিত করুন") { _, _ -> onConfirm() }
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(
                if (danger) android.graphics.Color.rgb(190, 55, 55)
                else android.graphics.Color.rgb(23, 107, 80)
            )
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(android.graphics.Color.rgb(100, 116, 139))
        }
        dialog.show()
    }

    private fun formContainer(): LinearLayout = LinearLayout(requireContext()).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(12), dp(20), dp(18))
    }

    private fun formScroll(content: View): ScrollView = ScrollView(requireContext()).apply {
        isFillViewport = true
        addView(content)
    }

    private fun showValidatedForm(
        builder: AlertDialog.Builder,
        validate: () -> String?,
        onSave: () -> Unit
    ) {
        val dialog = builder
            .setPositiveButton("সেভ", null)
            .setNegativeButton("বাতিল", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val error = validate()
                if (error != null) {
                    Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show()
                } else {
                    dialog.dismiss()
                    onSave()
                }
            }
        }
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(android.graphics.Color.rgb(23, 107, 80))
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(android.graphics.Color.rgb(100, 116, 139))
    }

    private fun showSimpleInput(title: String, onOk: (String) -> Unit) {
        val box = formContainer()
        val input = supplierField(box, "আপনার উত্তর *", "", multiline = true)
        showValidatedForm(
            AlertDialog.Builder(requireContext()).setTitle(title).setView(formScroll(box)),
            validate = {
                if (input.text.toString().trim().isBlank()) "উত্তর লিখুন।" else null
            },
            onSave = { onOk(input.text.toString().trim()) }
        )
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
        val box = formContainer()
        val name = supplierField(box, "সাপ্লায়ারের নাম *", s?.name ?: "")
        val phone = supplierField(box, "ফোন নম্বর", s?.phone ?: "", android.text.InputType.TYPE_CLASS_PHONE)
        val whatsapp = supplierField(box, "WhatsApp নম্বর", s?.whatsapp ?: "", android.text.InputType.TYPE_CLASS_PHONE)
        val address = supplierField(box, "ঠিকানা", s?.address ?: "", multiline = true)
        val apiKey = supplierField(box, "API Key", s?.api_key ?: "")
        val endpoint = supplierField(box, "API Endpoint", s?.api_endpoint ?: "")
        val profit = supplierField(
            box, "লাভের হার (%)", (s?.profit_percent ?: 30.0).toString(),
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        if (isResellhat) {
            box.addView(TextView(requireContext()).apply {
                text = "প্রাইসিং নিয়ম: ক্রয়মূল্য + নির্ধারিত লাভ (%); অতিরিক্ত ডেলিভারি চার্জ যোগ হবে না।"
                textSize = 12f
                setTextColor(android.graphics.Color.rgb(23, 107, 80))
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = androidx.core.content.ContextCompat.getDrawable(requireContext(), R.drawable.bg_glass_card)
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        }
        val delivery = if (isResellhat) null else supplierField(
            box, "ডেলিভারি চার্জ (৳)", (s?.delivery_cost ?: 130.0).toString(),
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        showValidatedForm(
            AlertDialog.Builder(requireContext())
                .setTitle(if (s == null) "নতুন সাপ্লায়ার" else "সাপ্লায়ার এডিট")
                .setView(formScroll(box)),
            validate = {
                val profitValue = profit.text.toString().toDoubleOrNull()
                val deliveryValue = delivery?.text?.toString()?.toDoubleOrNull()
                val apiEndpoint = endpoint.text.toString().trim()
                when {
                    name.text.toString().trim().isBlank() -> "সাপ্লায়ারের নাম লিখুন।"
                    profitValue == null || profitValue < 0 -> "লাভের হার শূন্য বা তার বেশি দিন।"
                    delivery != null && (deliveryValue == null || deliveryValue < 0) -> "ডেলিভারি চার্জ শূন্য বা তার বেশি দিন।"
                    apiEndpoint.isNotBlank() && !android.util.Patterns.WEB_URL.matcher(apiEndpoint).matches() -> "সঠিক API Endpoint URL দিন।"
                    else -> null
                }
            },
            onSave = {
                val payload = buildJsonObject {
                    put("name", name.text.toString().trim())
                    put("phone", phone.text.toString().trim())
                    put("whatsapp", whatsapp.text.toString().trim().ifEmpty { phone.text.toString().trim() })
                    put("address", address.text.toString().trim())
                    put("api_key", apiKey.text.toString().trim())
                    put("api_endpoint", endpoint.text.toString().trim())
                    put("profit_percent", profit.text.toString().toDoubleOrNull() ?: 30.0)
                    put("delivery_cost", if (isResellhat) 0.0 else delivery?.text?.toString()?.toDoubleOrNull() ?: 130.0)
                    put("updated_at", AdminUtils.nowIso())
                    if (s == null) {
                        put("total_paid", 0.0)
                        put("payment_history", buildJsonArray {})
                        put("created_at", AdminUtils.nowIso())
                    }
                }
                viewModel.runTask("সাপ্লায়ার সেভ হয়েছে", "suppliers") { viewModel.repo.saveSupplier(s?.id, payload) }
            }
        )
    }


    private fun showSupplierLedgerDialog(s: Supplier) {
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { viewModel.repo.fetchSupplierSettlement(s.id) }
                .onSuccess { ledger ->
                    fun amount(key: String) = ledger[key]?.jsonPrimitive?.doubleOrNull ?: 0.0
                    val summary = "কাস্টমারের কাছ থেকে আদায়: ৳${amount("collected_total").toInt()}\n" +
                        "পণ্যের আসল দাম: ৳${amount("product_cost_total").toInt()}\n" +
                        "সাপ্লায়ারের ডেলিভারি: ৳${amount("delivery_cost_total").toInt()}\n" +
                        "অন্যান্য কর্তন: ৳${amount("other_deductions_total").toInt()}\n" +
                        "আপনাকে পাঠিয়েছে: ৳${amount("remitted_total").toInt()}\n\n" +
                        "সাপ্লায়ারের কাছে আপনার পাওনা: ৳${amount("outstanding").toInt()}"
                    AlertDialog.Builder(requireContext()).setTitle("সাপ্লায়ার হিসাব • ${s.name}")
                        .setMessage(summary)
                        .setPositiveButton("COD আদায় যোগ") { _, _ -> showSupplierCodDialog(s) }
                        .setNeutralButton("টাকা গ্রহণ যোগ") { _, _ -> showSupplierRemittanceDialog(s, amount("outstanding")) }
                        .setNegativeButton("বন্ধ", null).show()
                }
                .onFailure { viewModel.showMsg("হিসাব লোড হয়নি: ${it.message}", true) }
        }
    }

    private fun showSupplierCodDialog(s: Supplier) {
        val box = formContainer()
        val orderId = supplierField(box, "MM BAZAAR অর্ডার ID *", "")
        val ref = supplierField(box, "সাপ্লায়ার অর্ডার রেফারেন্স", "")
        val collected = supplierField(box, "বাস্তবে কাস্টমারের কাছ থেকে আদায় (৳) *", "", 8194)
        val cost = supplierField(box, "পণ্যের আসল দাম (৳) *", "", 8194)
        val delivery = supplierField(box, "সাপ্লায়ারের বাস্তব ডেলিভারি খরচ (৳) *", "", 8194)
        val other = supplierField(box, "অন্যান্য অনুমোদিত কর্তন (৳)", "0", 8194)
        val note = supplierField(box, "নোট", "", multiline = true)
        showValidatedForm(AlertDialog.Builder(requireContext()).setTitle("বাস্তব COD আদায় নিশ্চিত করুন").setView(formScroll(box)),
            validate = {
                val a=collected.text.toString().toDoubleOrNull(); val p=cost.text.toString().toDoubleOrNull()
                val d=delivery.text.toString().toDoubleOrNull(); val o=other.text.toString().toDoubleOrNull()
                when {
                    orderId.text.toString().trim().isBlank() -> "অর্ডার ID দিন।"
                    a == null || p == null || d == null || o == null || listOf(a,p,d,o).any { it < 0 } -> "সব টাকার পরিমাণ সঠিকভাবে দিন।"
                    a-p-d-o < 0 -> "কর্তন আদায় করা টাকার বেশি হতে পারবে না।"
                    else -> null
                }
            },
            onSave = {
                viewModel.runTask("COD হিসাব সেভ হয়েছে", "suppliers") {
                    viewModel.repo.recordSupplierCod(s.id, orderId.text.toString(), ref.text.toString(),
                        collected.text.toString().toDouble(), cost.text.toString().toDouble(),
                        delivery.text.toString().toDouble(), other.text.toString().toDoubleOrNull() ?: 0.0, note.text.toString())
                }
            })
    }

    private fun showSupplierRemittanceDialog(s: Supplier, due: Double) {
        if (due <= 0) { viewModel.showMsg("এখনো সাপ্লায়ারের কাছ থেকে পাওনা নেই।", true); return }
        val box = formContainer()
        val amount = supplierField(box, "আপনি যত টাকা পেয়েছেন (৳) *", "", 8194)
        val ref = supplierField(box, "Transaction ID / রেফারেন্স", "")
        val note = supplierField(box, "নোট", "", multiline = true)
        var method = "bkash"
        val dialog = AlertDialog.Builder(requireContext()).setTitle("সাপ্লায়ার থেকে টাকা গ্রহণ")
            .setSingleChoiceItems(arrayOf("বিকাশ", "নগদ", "হাতে নগদ"), 0) { _, which ->
                method = listOf("bkash", "nagad", "cash")[which]
            }.setView(formScroll(box)).setNegativeButton("বাতিল", null).setPositiveButton("সেভ", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val value = amount.text.toString().toDoubleOrNull()
                if (value == null || value <= 0 || value > due) {
                    amount.error = "৳${due.toInt()} এর মধ্যে সঠিক পরিমাণ দিন"
                    return@setOnClickListener
                }
                dialog.dismiss()
                viewModel.runTask("টাকা গ্রহণের হিসাব সেভ হয়েছে", "suppliers") {
                    viewModel.repo.recordSupplierRemittance(s.id, value, method, ref.text.toString(), note.text.toString())
                }
            }
        }
        dialog.show()
    }

    private fun showSupplierPayDialog(s: Supplier) {
        val box = formContainer()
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
        box.addView(summary, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(18) })

        val history = s.payment_history.takeLast(5).reversed().joinToString("\n") {
            "৳${it.amount.toInt()}  •  ${it.date.take(10)}\n${it.note}"
        }
        if (history.isNotBlank()) {
            box.addView(TextView(requireContext()).apply {
                text = "সাম্প্রতিক পেমেন্ট"
                textSize = 13f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(android.graphics.Color.rgb(31, 47, 70))
                setPadding(0, 0, 0, dp(8))
            })
            box.addView(TextView(requireContext()).apply {
                text = history
                textSize = 12f
                setTextColor(android.graphics.Color.rgb(100, 116, 139))
                setLineSpacing(dp(5).toFloat(), 1f)
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = androidx.core.content.ContextCompat.getDrawable(requireContext(), R.drawable.bg_glass_card)
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(18) })
        }

        val amount = supplierField(
            box, "পেমেন্টের পরিমাণ (৳) *", "",
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        val note = supplierField(box, "পেমেন্ট নোট", "", multiline = true)
        showValidatedForm(
            AlertDialog.Builder(requireContext()).setTitle("সাপ্লায়ার পেমেন্ট • ${s.name}").setView(formScroll(box)),
            validate = {
                val value = amount.text.toString().toDoubleOrNull()
                when {
                    value == null || value <= 0 -> "পেমেন্টের পরিমাণ শূন্যের বেশি দিন।"
                    value > s.dueAmount -> "পেমেন্টের পরিমাণ বর্তমান বকেয়ার চেয়ে বেশি হতে পারে না।"
                    else -> null
                }
            },
            onSave = {
                viewModel.runTask("পেমেন্ট সেভ হয়েছে", "suppliers") {
                    viewModel.repo.paySupplier(s, amount.text.toString().toDoubleOrNull() ?: 0.0, note.text.toString().trim())
                }
            }
        )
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
        val box = formContainer()
        val name = supplierField(box, "ক্যাটাগরির নাম *", c?.name ?: "")
        val order = supplierField(
            box, "সাজানোর ক্রম", (c?.sort_order ?: 1).toString(),
            android.text.InputType.TYPE_CLASS_NUMBER
        )
        val active = CheckBox(requireContext()).apply {
            text = "ক্যাটাগরি সক্রিয়"
            isChecked = c?.is_active ?: true
            setPadding(dp(2), dp(10), dp(2), dp(8))
        }
        box.addView(active)
        showValidatedForm(
            AlertDialog.Builder(requireContext()).setTitle(if (c == null) "নতুন ক্যাটাগরি" else "ক্যাটাগরি এডিট").setView(formScroll(box)),
            validate = {
                when {
                    name.text.toString().trim().isBlank() -> "ক্যাটাগরির নাম লিখুন।"
                    (order.text.toString().toIntOrNull() ?: -1) < 0 -> "সাজানোর ক্রম শূন্য বা তার বেশি দিন।"
                    else -> null
                }
            },
            onSave = {
                viewModel.runTask("ক্যাটাগরি সেভ হয়েছে", "categories") {
                    viewModel.repo.saveCategory(
                        c?.id,
                        name.text.toString().trim(),
                        order.text.toString().toIntOrNull() ?: 1,
                        active.isChecked
                    )
                }
            }
        )
    }

    private fun showBannerDialog(b: Banner?) {
        val box = formContainer()
        val title = supplierField(box, "ব্যানারের শিরোনাম", b?.title ?: "")
        val templates = listOf(
            "MM BAZAAR Signature" to "mmbazaar-banner://signature",
            "New Collection" to "mmbazaar-banner://collection",
            "Special Deals" to "mmbazaar-banner://deals"
        )
        box.addView(TextView(requireContext()).apply {
            text = "ব্যানারের ডিজাইন"
            textSize = 12f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.rgb(71, 85, 105))
            setPadding(dp(2), dp(10), dp(2), dp(6))
        })
        val template = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                templates.map { it.first }
            ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
            val selected = templates.indexOfFirst { it.second == b?.image_url }.coerceAtLeast(0)
            setSelection(selected)
        }
        box.addView(template, LinearLayout.LayoutParams(-1, dp(50)))
        box.addView(TextView(requireContext()).apply {
            text = "ছবি আপলোড লাগবে না। User App নিজেই MM BAZAAR-এর ব্র্যান্ড ডিজাইনে ব্যানার তৈরি করবে।"
            textSize = 11f
            setTextColor(android.graphics.Color.rgb(100, 116, 139))
            setPadding(dp(2), dp(4), dp(2), dp(8))
        })
        val link = supplierField(box, "গন্তব্য URL (ঐচ্ছিক)", b?.link_url ?: "", android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI)
        val order = supplierField(
            box, "সাজানোর ক্রম", (b?.sort_order ?: 1).toString(),
            android.text.InputType.TYPE_CLASS_NUMBER
        )
        val active = CheckBox(requireContext()).apply {
            text = "ব্যানার সক্রিয়"
            isChecked = b?.is_active ?: true
            setPadding(dp(2), dp(10), dp(2), dp(8))
        }
        box.addView(active)
        showValidatedForm(
            AlertDialog.Builder(requireContext()).setTitle(if (b == null) "নতুন ব্র্যান্ড ব্যানার" else "ব্র্যান্ড ব্যানার এডিট").setView(formScroll(box)),
            validate = {
                val linkUrl = link.text.toString().trim()
                val scheme = runCatching { android.net.Uri.parse(linkUrl).scheme }.getOrNull()
                when {
                    linkUrl.isNotBlank() && scheme !in listOf("http", "https", "mmbazaar") -> "গন্তব্য URL http(s) অথবা mmbazaar হতে হবে।"
                    (order.text.toString().toIntOrNull() ?: -1) < 0 -> "সাজানোর ক্রম শূন্য বা তার বেশি দিন।"
                    else -> null
                }
            },
            onSave = {
                val payload = buildJsonObject {
                    put("title", title.text.toString().trim())
                    put("image_url", templates[template.selectedItemPosition.coerceIn(templates.indices)].second)
                    put("link_url", link.text.toString().trim())
                    put("sort_order", order.text.toString().toIntOrNull() ?: 1)
                    put("is_active", active.isChecked)
                    if (b == null) put("created_at", AdminUtils.nowIso())
                }
                viewModel.runTask("ব্র্যান্ড ব্যানার সেভ হয়েছে", "banners") { viewModel.repo.saveBanner(b?.id, payload) }
            }
        )
    }

    private fun showAdDialog(ad: AdCampaign?) {
        val box = formContainer()
        val title = supplierField(box, "বিজ্ঞাপনের শিরোনাম *", ad?.title ?: "")
        val subtitle = supplierField(box, "ছোট বিবরণ", ad?.subtitle ?: "")
        val badge = supplierField(box, "ব্যাজ / ক্যাম্পেইন লেবেল", ad?.badge_text ?: "FEATURED")
        val button = supplierField(box, "বাটনের লেখা", ad?.button_text ?: "এখনই দেখুন")
        val image = supplierField(box, "বিজ্ঞাপনের ছবির URL *", ad?.image_url ?: "", android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI)
        val link = supplierField(box, "গন্তব্য লিংক (পণ্য / ওয়েবসাইট)", ad?.link_url ?: "", android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI)
        val order = supplierField(box, "প্রদর্শনের অগ্রাধিকার", (ad?.sort_order ?: 1).toString(), android.text.InputType.TYPE_CLASS_NUMBER)
        val active = CheckBox(requireContext()).apply {
            text = "বিজ্ঞাপন সক্রিয়"
            isChecked = ad?.is_active ?: true
            setPadding(dp(2), dp(10), dp(2), dp(8))
        }
        box.addView(active)
        showValidatedForm(
            AlertDialog.Builder(requireContext()).setTitle(if (ad == null) "নতুন বিজ্ঞাপন" else "বিজ্ঞাপন সম্পাদনা").setView(formScroll(box)),
            validate = {
                val imageUrl = image.text.toString().trim()
                val linkUrl = link.text.toString().trim()
                val linkScheme = runCatching { android.net.Uri.parse(linkUrl).scheme }.getOrNull()
                when {
                    title.text.toString().trim().isBlank() -> "বিজ্ঞাপনের শিরোনাম লিখুন।"
                    imageUrl.isBlank() || !android.util.Patterns.WEB_URL.matcher(imageUrl).matches() -> "সঠিক ছবির URL দিন।"
                    linkUrl.isNotBlank() && linkScheme !in listOf("http", "https", "mmbazaar") -> "গন্তব্য লিংক http(s) অথবা mmbazaar হতে হবে।"
                    (order.text.toString().toIntOrNull() ?: -1) < 0 -> "অগ্রাধিকার শূন্য বা তার বেশি দিন।"
                    else -> null
                }
            },
            onSave = {
                val payload = buildJsonObject {
                    put("title", title.text.toString().trim())
                    put("subtitle", subtitle.text.toString().trim())
                    put("badge_text", badge.text.toString().trim().ifBlank { "FEATURED" })
                    put("button_text", button.text.toString().trim().ifBlank { "এখনই দেখুন" })
                    put("image_url", image.text.toString().trim())
                    put("link_url", link.text.toString().trim())
                    put("sort_order", order.text.toString().toIntOrNull() ?: 1)
                    put("is_active", active.isChecked)
                    if (ad == null) put("created_at", AdminUtils.nowIso())
                }
                viewModel.runTask("বিজ্ঞাপন সেভ হয়েছে", "ads") { viewModel.repo.saveAd(ad?.id, payload) }
            }
        )
    }

    private fun showCouponDialog(c: Coupon?) {
        val box = formContainer()
        val code = supplierField(box, "কুপন কোড *", c?.code ?: "")
        val type = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, listOf("percent", "flat"))
            if (c?.type == "flat") setSelection(1)
        }
        box.addView(TextView(requireContext()).apply {
            text = "ডিসকাউন্টের ধরন"
            textSize = 12f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.rgb(71, 85, 105))
            setPadding(dp(2), dp(10), dp(2), dp(6))
        })
        box.addView(type, LinearLayout.LayoutParams(-1, dp(50)))
        val value = supplierField(
            box, "ডিসকাউন্টের পরিমাণ *", c?.value?.toString() ?: "",
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        val minimum = supplierField(
            box, "মিনিমাম অর্ডার (৳)", (c?.min_order ?: 0.0).toString(),
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        val maximum = supplierField(
            box, "সর্বোচ্চ ছাড় (ঐচ্ছিক)", c?.max_discount?.toString() ?: "",
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        val limit = supplierField(
            box, "ব্যবহার সীমা (ঐচ্ছিক)", c?.usage_limit?.toString() ?: "",
            android.text.InputType.TYPE_CLASS_NUMBER
        )
        val active = CheckBox(requireContext()).apply {
            text = "কুপন সক্রিয়"
            isChecked = c?.is_active ?: true
            setPadding(dp(2), dp(10), dp(2), dp(8))
        }
        box.addView(active)
        showValidatedForm(
            AlertDialog.Builder(requireContext()).setTitle(if (c == null) "নতুন কুপন" else "কুপন এডিট").setView(formScroll(box)),
            validate = {
                val amount = value.text.toString().toDoubleOrNull()
                val minOrder = minimum.text.toString().toDoubleOrNull()
                val maxDiscount = maximum.text.toString().trim()
                val usageLimit = limit.text.toString().trim()
                when {
                    code.text.toString().trim().isBlank() -> "কুপন কোড লিখুন।"
                    amount == null || amount <= 0 -> "ডিসকাউন্টের পরিমাণ শূন্যের বেশি হতে হবে।"
                    type.selectedItem.toString() == "percent" && amount > 100 -> "শতকরা ছাড় ১০০-এর বেশি হতে পারে না।"
                    minOrder == null || minOrder < 0 -> "মিনিমাম অর্ডারের পরিমাণ সঠিক নয়।"
                    maxDiscount.isNotBlank() && (maxDiscount.toDoubleOrNull() == null || maxDiscount.toDouble() < 0) -> "সর্বোচ্চ ছাড়ের পরিমাণ সঠিক নয়।"
                    usageLimit.isNotBlank() && (usageLimit.toIntOrNull() == null || usageLimit.toInt() <= 0) -> "ব্যবহার সীমা ১ বা তার বেশি দিন।"
                    else -> null
                }
            },
            onSave = {
                val couponCode = code.text.toString().trim().uppercase()
                val payload = buildJsonObject {
                    put("code", couponCode)
                    put("type", type.selectedItem.toString())
                    put("value", value.text.toString().toDoubleOrNull() ?: 0.0)
                    put("min_order", minimum.text.toString().toDoubleOrNull() ?: 0.0)
                    maximum.text.toString().toDoubleOrNull()?.let { put("max_discount", it) } ?: put("max_discount", JsonNull)
                    limit.text.toString().toIntOrNull()?.let { put("usage_limit", it) } ?: put("usage_limit", JsonNull)
                    put("is_active", active.isChecked)
                    if (c == null) { put("used_count", 0); put("created_at", AdminUtils.nowIso()) }
                }
                viewModel.runTask("কুপন সেভ হয়েছে", "coupons") { viewModel.repo.saveCoupon(c?.id, couponCode, payload) }
            }
        )
    }

    private fun showBundleOrOfferDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("বান্ডেল ও অফার")
            .setItems(arrayOf("🎁 নতুন বান্ডেল তৈরি", "🏠 হোমপেজের ৩টি অফার এডিট")) { _, index ->
                if (index == 0) showBundleDialog(null) else showHomeOffersDialog()
            }
            .setNegativeButton("বন্ধ", null)
            .show()
    }

    private fun showBundleDialog(b: BundleOffer?) {
        val products = viewModel.products.value
        if (products.isEmpty()) {
            Toast.makeText(requireContext(), "বান্ডেল তৈরির আগে পণ্য যোগ করুন।", Toast.LENGTH_LONG).show()
            return
        }
        val selected = BooleanArray(products.size) { b?.products?.contains(products[it].id) == true }
        AlertDialog.Builder(requireContext())
            .setTitle("বান্ডেলে পণ্য বাছাই")
            .setMultiChoiceItems(products.map { "${it.title} (৳${it.price.toInt()})" }.toTypedArray(), selected) { _, index, checked ->
                selected[index] = checked
            }
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("পরবর্তী") { _, _ ->
                val chosenIds = products.filterIndexed { index, _ -> selected[index] }.map { it.id }
                if (chosenIds.isEmpty()) {
                    Toast.makeText(requireContext(), "কমপক্ষে একটি পণ্য বাছাই করুন।", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                val box = formContainer()
                val name = supplierField(box, "বান্ডেলের নাম *", b?.name ?: "")
                val price = supplierField(
                    box, "বান্ডেল মূল্য (৳) *", b?.price?.toString() ?: "",
                    android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                )
                showValidatedForm(
                    AlertDialog.Builder(requireContext()).setTitle("বান্ডেলের তথ্য").setView(formScroll(box)),
                    validate = {
                        when {
                            name.text.toString().trim().isBlank() -> "বান্ডেলের নাম লিখুন।"
                            (price.text.toString().toDoubleOrNull() ?: 0.0) <= 0 -> "বান্ডেলের মূল্য শূন্যের বেশি দিন।"
                            else -> null
                        }
                    },
                    onSave = {
                        val payload = buildJsonObject {
                            put("name", name.text.toString().trim())
                            put("price", price.text.toString().toDoubleOrNull() ?: 0.0)
                            put("products", buildJsonArray { chosenIds.forEach { add(JsonPrimitive(it)) } })
                            put("is_active", true)
                            if (b == null) put("created_at", AdminUtils.nowIso())
                        }
                        viewModel.runTask("বান্ডেল সেভ হয়েছে", "bundles") { viewModel.repo.saveBundle(b?.id, payload) }
                    }
                )
            }
            .show()
    }

    private fun showHomeOffersDialog() {
        val settings = viewModel.settings.value
        val box = formContainer()
        val offer1Title = supplierField(box, "অফার ১ শিরোনাম", settings.offer1_title)
        val offer1Subtitle = supplierField(box, "অফার ১ বিবরণ", settings.offer1_sub)
        val offer2Title = supplierField(box, "অফার ২ শিরোনাম", settings.offer2_title)
        val offer2Subtitle = supplierField(box, "অফার ২ বিবরণ", settings.offer2_sub)
        val offer3Title = supplierField(box, "অফার ৩ শিরোনাম", settings.offer3_title)
        val offer3Subtitle = supplierField(box, "অফার ৩ বিবরণ", settings.offer3_sub)
        showValidatedForm(
            AlertDialog.Builder(requireContext()).setTitle("হোমপেজের ৩টি অফার").setView(formScroll(box)),
            validate = {
                val hasPartialOffer = listOf(
                    offer1Title to offer1Subtitle,
                    offer2Title to offer2Subtitle,
                    offer3Title to offer3Subtitle
                ).any { (title, subtitle) ->
                    title.text.toString().isBlank() != subtitle.text.toString().isBlank()
                }
                if (hasPartialOffer) "প্রতিটি অফারের শিরোনাম ও বিবরণ দুটোই দিন, অথবা দুটোই খালি রাখুন।" else null
            },
            onSave = {
                val updated = settings.copy(
                    offer1_title = offer1Title.text.toString().trim(),
                    offer1_sub = offer1Subtitle.text.toString().trim(),
                    offer2_title = offer2Title.text.toString().trim(),
                    offer2_sub = offer2Subtitle.text.toString().trim(),
                    offer3_title = offer3Title.text.toString().trim(),
                    offer3_sub = offer3Subtitle.text.toString().trim()
                )
                viewModel.runTask("হোমপেজ অফার সেভ হয়েছে", "settings") { viewModel.repo.saveSettings(updated) }
            }
        )
    }

    private fun showCustomerOrders(u: AppUser) {
        val list = viewModel.orders.value.filter { it.user_id == u.id || (u.phone.isNotBlank() && it.phone == u.phone) }
        val msg = if (list.isEmpty()) "কোনো অর্ডার নেই" else list.joinToString("\n\n") { "#${it.id.take(8)} • ৳${it.total_amount.toInt()} (${it.status})" }
        AlertDialog.Builder(requireContext()).setTitle("${u.name} - অর্ডার (${list.size})").setMessage(msg).setPositiveButton("বন্ধ", null).show()
    }

    private fun showStaffDialog(s: StaffMember?) {
        val box = formContainer()
        val name = supplierField(box, "স্টাফের নাম *", s?.name ?: "")
        val email = supplierField(box, "ইমেইল *", s?.email ?: "", android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        email.isEnabled = s == null
        val password = supplierField(
            box, if (s == null) "পাসওয়ার্ড * (কমপক্ষে ৬ অক্ষর)" else "পাসওয়ার্ড (এডিটে প্রয়োজন নেই)", "",
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        )
        password.isEnabled = s == null
        val roles = listOf("manager", "order_manager", "product_manager")
        val role = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, roles)
            s?.let { setSelection(roles.indexOf(it.role).coerceAtLeast(0)) }
        }
        box.addView(TextView(requireContext()).apply {
            text = "অ্যাক্সেস রোল"
            textSize = 12f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.rgb(71, 85, 105))
            setPadding(dp(2), dp(10), dp(2), dp(6))
        })
        box.addView(role, LinearLayout.LayoutParams(-1, dp(50)))
        showValidatedForm(
            AlertDialog.Builder(requireContext()).setTitle(if (s == null) "নতুন স্টাফ" else "স্টাফ এডিট").setView(formScroll(box)),
            validate = {
                when {
                    name.text.toString().trim().isBlank() -> "স্টাফের নাম লিখুন।"
                    s == null && !android.util.Patterns.EMAIL_ADDRESS.matcher(email.text.toString().trim()).matches() -> "সঠিক ইমেইল ঠিকানা দিন।"
                    s == null && password.text.toString().length < 6 -> "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।"
                    else -> null
                }
            },
            onSave = {
                viewModel.runTask("স্টাফ তথ্য সেভ হয়েছে", "staff") {
                    viewModel.repo.saveStaff(
                        s?.id,
                        name.text.toString().trim(),
                        email.text.toString().trim(),
                        password.text.toString(),
                        role.selectedItem.toString()
                    )
                }
            }
        )
    }

    private fun openChatDialog(chat: ChatThread) {
        viewModel.runTask("চ্যাট লোড হয়েছে", "chats") { viewModel.repo.markChatRead(chat.id) }
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(8))
        }
        val lv = ListView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(360))
            dividerHeight = dp(1)
            isNestedScrollingEnabled = true
        }
        box.addView(lv)
        val et = supplierField(box, "মেসেজ লিখুন *", "", multiline = true)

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
            if (txt.isBlank()) {
                et.error = "মেসেজ লিখুন"
                return@setOnClickListener
            }
            et.error = null
            et.text.clear()
            viewModel.runTask("মেসেজ পাঠানো হয়েছে", "chats") {
                viewModel.repo.sendAdminChat(chat.id, txt)
            }
        }
    }

    override fun onDestroyView() { refreshJob?.cancel(); super.onDestroyView(); _binding = null }
}

private class SimpleRowAdapter(
    private val onCountChanged: (Int) -> Unit
) : RecyclerView.Adapter<SimpleRowAdapter.VH>() {
    private var list = emptyList<RowUi>()
    fun submit(items: List<RowUi>) {
        list = items
        notifyDataSetChanged()
        onCountChanged(items.size)
    }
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
            tvRowBadge.setTextColor(
                if (isResellhat) android.graphics.Color.rgb(23, 107, 80)
                else android.graphics.Color.WHITE
            )
            tvRowBadge.setBackgroundColor(
                if (isResellhat) android.graphics.Color.rgb(220, 241, 231)
                else android.graphics.Color.rgb(190, 55, 55)
            )
            root.strokeColor = android.graphics.Color.rgb(226, 232, 240)
            root.strokeWidth = (1 * root.resources.displayMetrics.density).toInt()
            root.radius = 16f * root.resources.displayMetrics.density
            root.cardElevation = if (isResellhat) 3f * root.resources.displayMetrics.density else 1f * root.resources.displayMetrics.density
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
                    val isDangerAction = lbl.contains("ডিলিট") ||
                        lbl.contains("রিসেট") ||
                        lbl.contains("রিজেক্ট") ||
                        lbl == "ব্লক"
                    val isPositiveAction = lbl.contains("অ্যাপ্রুভ") ||
                        lbl.contains("আনব্লক") ||
                        lbl.contains("পেমেন্ট") ||
                        lbl.contains("WA")
                    when {
                        isResellhat && index == 0 -> {
                            setBackgroundColor(android.graphics.Color.rgb(23, 107, 80))
                            setTextColor(android.graphics.Color.WHITE)
                        }
                        isDangerAction -> {
                            setTextColor(android.graphics.Color.rgb(180, 55, 55))
                            strokeColor = android.content.res.ColorStateList.valueOf(android.graphics.Color.rgb(238, 202, 202))
                        }
                        isPositiveAction -> {
                            setTextColor(android.graphics.Color.rgb(23, 107, 80))
                            strokeColor = android.content.res.ColorStateList.valueOf(android.graphics.Color.rgb(190, 220, 203))
                        }
                        else -> {
                            setTextColor(android.graphics.Color.rgb(49, 68, 92))
                            strokeColor = android.content.res.ColorStateList.valueOf(android.graphics.Color.rgb(215, 224, 235))
                        }
                    }
                    contentDescription = lbl
                    setOnClickListener { act() }
                }
                llRowActions.addView(actionButton, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (6 * root.resources.displayMetrics.density).toInt()
                })
            }
            root.isClickable = r.onRowClick != null
            root.setOnClickListener { r.onRowClick?.invoke() }
        }
    }
}

class TogglesFragment : Fragment(R.layout.fragment_toggles) {
    private var _binding: FragmentTogglesBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminViewModel by activityViewModels()
    private var isPopulating = false
    private var hasUnsavedChanges = false
    private var pendingToggles: FeatureToggles? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentTogglesBinding.bind(view)
        binding.btnToggleBack.setOnClickListener { parentFragmentManager.popBackStack() }

        val switches = listOf(
            binding.swBrand, binding.swSize, binding.swColor, binding.swOldPrice,
            binding.swFlashSale, binding.swWishlist, binding.swHideOutStock,
            binding.swBanners, binding.swMarquee, binding.swGuest, binding.swWaCheckout
        )
        switches.forEach { toggle ->
            toggle.setOnCheckedChangeListener { _, _ ->
                if (!isPopulating) {
                    hasUnsavedChanges = true
                    updateToggleStatus()
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.toggles.collect { toggles ->
                isPopulating = true
                binding.swBrand.isChecked = toggles.f_p_brand
                binding.swSize.isChecked = toggles.f_p_size
                binding.swColor.isChecked = toggles.f_p_color
                binding.swOldPrice.isChecked = toggles.f_p_oldprice
                binding.swFlashSale.isChecked = toggles.f_s_flash_sale
                binding.swWishlist.isChecked = toggles.f_s_wishlist
                binding.swHideOutStock.isChecked = toggles.f_s_hide_out_stock
                binding.swBanners.isChecked = toggles.f_s_banners
                binding.swMarquee.isChecked = toggles.f_s_marquee_notice
                binding.swGuest.isChecked = toggles.f_s_guest_checkout
                binding.swWaCheckout.isChecked = toggles.f_s_wa_checkout
                isPopulating = false

                if (pendingToggles == toggles) {
                    pendingToggles = null
                    hasUnsavedChanges = false
                } else if (pendingToggles == null) {
                    hasUnsavedChanges = false
                }
                updateToggleStatus()
            }
        }

        binding.btnSaveToggles.setOnClickListener {
            val updated = FeatureToggles(
                binding.swBrand.isChecked,
                binding.swSize.isChecked,
                binding.swColor.isChecked,
                binding.swOldPrice.isChecked,
                binding.swFlashSale.isChecked,
                binding.swWishlist.isChecked,
                binding.swHideOutStock.isChecked,
                binding.swBanners.isChecked,
                binding.swMarquee.isChecked,
                binding.swGuest.isChecked,
                binding.swWaCheckout.isChecked
            )
            if (!hasUnsavedChanges) {
                viewModel.showMsg("কোনো নতুন পরিবর্তন নেই", false)
                return@setOnClickListener
            }
            pendingToggles = updated
            binding.btnSaveToggles.isEnabled = false
            val task = viewModel.runTask("ফিচার কন্ট্রোল সেভ হয়েছে", "settings") {
                viewModel.repo.saveToggles(updated)
            }
            task.invokeOnCompletion {
                activity?.runOnUiThread {
                    _binding?.btnSaveToggles?.isEnabled = true
                    _binding?.let { updateToggleStatus() }
                }
            }
        }
        updateToggleStatus()
    }

    private fun updateToggleStatus() {
        _binding?.let { current ->
            current.tvToggleStatus.text = if (hasUnsavedChanges) {
                "● পরিবর্তন সেভ করা হয়নি"
            } else {
                "✓ সব ফিচার সেটিংস আপডেটেড"
            }
            current.tvToggleStatus.setTextColor(
                if (hasUnsavedChanges) android.graphics.Color.rgb(180, 105, 25)
                else android.graphics.Color.rgb(23, 125, 83)
            )
            current.btnSaveToggles.isEnabled = hasUnsavedChanges
        }
    }

    override fun onDestroyView() {
        pendingToggles = null
        hasUnsavedChanges = false
        isPopulating = false
        super.onDestroyView()
        _binding = null
    }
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
