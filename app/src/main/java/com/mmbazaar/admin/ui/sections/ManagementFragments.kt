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
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.doubleOrNull



class ManagementListFragment : Fragment(R.layout.fragment_list_with_fab) {
    private var _binding: FragmentListWithFabBinding? = null
    private val binding get() = _binding!!
    internal val viewModel: AdminViewModel by activityViewModels()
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
                        acts.add("↕ সমন্বয়" to { showSupplierAdjustmentDialog(s) })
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

    internal fun formContainer(): LinearLayout = LinearLayout(requireContext()).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(10), dp(18), dp(18))
        clipToPadding = false
    }

    internal fun formScroll(content: View): ScrollView = ScrollView(requireContext()).apply {
        isFillViewport = true
        addView(content)
    }

    internal fun showValidatedForm(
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
                    viewModel.showMsg(error, true)
                } else {
                    dialog.dismiss()
                    onSave()
                }
            }
        }
        dialog.show()
        dialog.window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        dialog.window?.setLayout(
            minOf(resources.displayMetrics.widthPixels - dp(28), dp(560)),
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(android.graphics.Color.rgb(23, 107, 80))
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(android.graphics.Color.rgb(100, 116, 139))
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
