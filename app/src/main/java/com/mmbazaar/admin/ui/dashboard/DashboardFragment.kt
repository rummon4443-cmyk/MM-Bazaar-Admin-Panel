package com.mmbazaar.admin.ui.dashboard

import android.animation.Animator
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.material.card.MaterialCardView
import android.animation.ObjectAnimator
import android.app.AlertDialog
import android.widget.PopupMenu
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.material.button.MaterialButton
import com.mmbazaar.admin.R
import com.mmbazaar.admin.data.model.Expense
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.databinding.FragmentDashboardBinding
import com.mmbazaar.admin.databinding.ItemSimpleRowBinding
import com.mmbazaar.admin.ui.AdminViewModel
import com.mmbazaar.admin.ui.MainActivity
import com.mmbazaar.admin.ui.orders.OrdersFragment
import com.mmbazaar.admin.ui.products.ProductsFragment
import com.mmbazaar.admin.ui.sections.ManagementListFragment
import com.mmbazaar.admin.util.AdminUtils
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class DashboardFragment : Fragment(R.layout.fragment_dashboard) {
    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminViewModel by activityViewModels()
    private val headerAnimators = mutableListOf<Animator>()
    private var chartRangeDays: Int? = 30
    private var chartRangeLabel = "Last 30 days"
    private var dashboardSearchTarget = "auto"
    private val reportExportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val output = requireContext().contentResolver.openOutputStream(uri)
                    ?: error("ফাইল খোলা যায়নি")
                output.bufferedWriter(Charsets.UTF_8).use { it.write(buildDashboardCsv()) }
            }.onSuccess {
                viewModel.showMsg("ড্যাশবোর্ড রিপোর্ট এক্সপোর্ট হয়েছে")
            }.onFailure {
                viewModel.showMsg("রিপোর্ট এক্সপোর্ট ব্যর্থ: ${it.message}", true)
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentDashboardBinding.bind(view)
        runDashboardSafely("header setup") {
            binding.headerCard.setBackgroundResource(R.drawable.bg_dashboard_header)
            binding.tvAdminBadge.text = "♛  ${viewModel.adminRole.value.label}"
            startHeaderAnimations()
        }
        runDashboardSafely("stat cards") { setupStatCards() }
        runDashboardSafely("stat navigation") { setupStatNavigation() }
        runDashboardSafely("smart alert navigation") { setupSmartAlertNavigation() }
        runDashboardSafely("analytics period") { setupAnalyticsPeriod() }
        runDashboardSafely("chart style") { setupChartStyle() }
        runDashboardSafely("dashboard customization") { setupDashboardCustomization() }
        runDashboardSafely("report center") { setupReportCenter() }
        runDashboardSafely("widget preferences") { applyDashboardWidgetPreferences() }
        binding.swipeRefreshDash.setOnRefreshListener { viewModel.refreshAll() }

        binding.btnHeaderMessages.setOnClickListener {
            (activity as? MainActivity)?.openMessages()
        }
        binding.btnHeaderLogout.setOnClickListener {
            (activity as? MainActivity)?.doLogout()
        }

        binding.btnDashFilter.setOnClickListener { anchor ->
            PopupMenu(requireContext(), anchor).apply {
                menu.add(0, 0, 0, "Auto detect")
                menu.add(0, 1, 1, "Search orders")
                menu.add(0, 2, 2, "Search products")
                setOnMenuItemClickListener { item ->
                    dashboardSearchTarget = when (item.itemId) {
                        1 -> "orders"
                        2 -> "products"
                        else -> "auto"
                    }
                    anchor.contentDescription = when (dashboardSearchTarget) {
                        "orders" -> "Search orders"
                        "products" -> "Search products"
                        else -> "Auto detect search type"
                    }
                    true
                }
                show()
            }
        }

        binding.etDashSearch.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val q = v.text.toString().trim()
                if (q.isNotEmpty()) {
                    val lower = q.lowercase()
                    val matchedOrder = viewModel.orders.value.any {
                        it.id.lowercase().contains(lower) ||
                            it.phone.contains(q) ||
                            it.customer_name.lowercase().contains(lower)
                    }
                    val searchOrders = dashboardSearchTarget == "orders" ||
                        (dashboardSearchTarget == "auto" && matchedOrder && viewModel.isSectionAllowed("orders"))
                    if (searchOrders && viewModel.isSectionAllowed("orders")) {
                        viewModel.orderSearchQuery.value = q
                        parentFragmentManager.beginTransaction()
                            .replace(R.id.fragmentContainer, OrdersFragment())
                            .addToBackStack("dashboard-search-orders")
                            .commit()
                    } else if (!searchOrders && viewModel.isSectionAllowed("products")) {
                        viewModel.productSearchQuery.value = q
                        parentFragmentManager.beginTransaction()
                            .replace(R.id.fragmentContainer, ProductsFragment.newInstance(false))
                            .addToBackStack("dashboard-search-products")
                            .commit()
                    } else {
                        viewModel.showMsg("এই অংশে প্রবেশের অনুমতি নেই", true)
                    }
                }
                true
            } else false
        }

        binding.btnAddExpense.setOnClickListener {
            val title = binding.etExpTitle.text?.toString()?.trim().orEmpty()
            val amount = binding.etExpAmount.text?.toString()?.toDoubleOrNull() ?: 0.0
            if (title.isEmpty() || amount <= 0) {
                viewModel.showMsg("সঠিক বিবরণ ও টাকা দিন", true)
                return@setOnClickListener
            }
            viewModel.runTask("খরচ যোগ হয়েছে", "expenses") {
                viewModel.repo.addExpense(title, amount)
            }
            binding.etExpTitle.text?.clear()
            binding.etExpAmount.text?.clear()
        }

        val expAdapter = ExpenseAdapter { exp ->
            AlertDialog.Builder(requireContext())
                .setTitle("খরচ মুছে ফেলবেন?")
                .setMessage("${exp.title} • ৳${exp.amount.toInt()}")
                .setNegativeButton("বাতিল", null)
                .setPositiveButton("ডিলিট") { _, _ ->
                    viewModel.runTask("খরচ ডিলিট হয়েছে", "expenses") {
                        viewModel.repo.deleteExpense(exp.id)
                    }
                }
                .show()
        }
        binding.rvExpenses.layoutManager = LinearLayoutManager(requireContext())
        binding.rvExpenses.adapter = expAdapter
        binding.tvExpenseViewAll.setOnClickListener { showAllExpenses() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.isRefreshing.collect {
                        binding.swipeRefreshDash.isRefreshing = it
                    }
                }
                launch {
                    viewModel.adminName.collect {
                        binding.tvWelcomeAdmin.text = "Welcome back, $it"
                    }
                }
                launch {
                    viewModel.dashboardStats.collect { s ->
                        binding.statSales.tvStatValue.text = "৳${s.totalSales.toInt()}"
                        binding.statOrders.tvStatValue.text = s.totalOrders.toString()
                        binding.statProfit.tvStatValue.text = "৳${s.netProfit.toInt()}"
                        binding.statPending.tvStatValue.text = s.pendingOrders.toString()
                        binding.statExpense.tvStatValue.text = "৳${s.totalExpenses.toInt()}"
                        binding.statSupplierDue.tvStatValue.text = "৳${s.supplierDue.toInt()}"
                        binding.statUsers.tvStatValue.text = s.totalCustomers.toString()
                        binding.statBlocked.tvStatValue.text = s.blockedCustomers.toString()

                        binding.tvOtherCostTotal.text = "৳${s.otherExpensesTotal.toInt()}"
                        val todayOrders = viewModel.orders.value.filter {
                            it.created_at.startsWith(AdminUtils.todayLocalDate())
                        }
                        val delivered = todayOrders.count {
                            it.status in listOf("delivered", "completed") && it.refund_status != "approved"
                        }
                        val processing = todayOrders.count {
                            it.status !in listOf("delivered", "completed", "cancelled", "refunded")
                        }
                        binding.tvTodayOrders.text = s.todayOrders.toString()
                        binding.tvTodayDelivered.text = delivered.toString()
                        binding.tvTodayProcessing.text = processing.toString()
                        updateLiveReport(s.todayOrders, s.todaySales)
                        updateSmartAlerts()
                        updateBusinessInsight()
                        updateExecutiveOverview()
                        updateFinancialIntelligence()
                        updateInventoryIntelligence()
                        updateCustomerIntelligence()
                    }
                }
                launch {
                    viewModel.expenses.collect { expenses ->
                        val recent = expenses.sortedByDescending { it.created_at }.take(5)
                        expAdapter.submit(recent)
                        binding.tvExpensesEmpty.visibility = if (expenses.isEmpty()) View.VISIBLE else View.GONE
                        binding.rvExpenses.visibility = if (expenses.isEmpty()) View.GONE else View.VISIBLE
                        binding.tvExpenseViewAll.isEnabled = expenses.isNotEmpty()
                        binding.tvExpenseViewAll.alpha = if (expenses.isNotEmpty()) 1f else 0.55f
                        updateFinancialIntelligence()
                        updateBusinessInsight()
                    }
                }
                launch {
                    viewModel.orders.collect {
                        updateChart(it)
                        updateSmartAlerts()
                        updateBusinessInsight()
                        updateExecutiveOverview()
                        updateCustomerIntelligence()
                        updateFinancialIntelligence()
                    }
                }
                launch {
                    viewModel.products.collect {
                        updateInventoryIntelligence()
                        updateSmartAlerts()
                        updateBusinessInsight()
                    }
                }
                launch {
                    viewModel.suppliers.collect {
                        updateSmartAlerts()
                        updateFinancialIntelligence()
                        updateBusinessInsight()
                    }
                }
                launch {
                    viewModel.users.collect {
                        updateSmartAlerts()
                        updateCustomerIntelligence()
                    }
                }
                launch {
                    viewModel.logs.collect { updateRecentActivity(it) }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.chats.collect { threads ->
                    val unread = threads.count { it.unread_for_admin }
                    binding.tvMessagesBadge.text =
                        if (unread > 99) "99+" else unread.toString()
                    binding.tvMessagesBadge.visibility =
                        if (unread > 0) View.VISIBLE else View.GONE
                }
            }
        }
    }

    private inline fun runDashboardSafely(section: String, block: () -> Unit) {
        try {
            block()
        } catch (error: Exception) {
            Log.e("DashboardFragment", "Dashboard section failed: $section", error)
            if (_binding != null) {
                viewModel.showMsg("ড্যাশবোর্ডের একটি অংশ লোড করা যায়নি", true)
            }
        }
    }

    private fun startHeaderAnimations() {
        val b = binding

        b.viewHeaderGlass.post {
            if (_binding !== b) return@post

            val shimmer = ObjectAnimator.ofFloat(
                b.viewHeaderGlass,
                View.TRANSLATION_X,
                -b.viewHeaderGlass.width.toFloat(),
                (b.headerCard.width + b.viewHeaderGlass.width).toFloat()
            ).apply {
                duration = 3200L
                repeatCount = ObjectAnimator.INFINITE
                interpolator = AccelerateDecelerateInterpolator()
            }
            headerAnimators.add(shimmer)
            shimmer.start()
        }

        listOf(View.SCALE_X, View.SCALE_Y).forEach { property ->
            val pulse = ObjectAnimator.ofFloat(
                b.headerLogoFrame, property, 1f, 1.055f, 1f
            ).apply {
                duration = 2600L
                repeatCount = ObjectAnimator.INFINITE
                interpolator = AccelerateDecelerateInterpolator()
            }
            headerAnimators.add(pulse)
            pulse.start()
        }

        val logoFloat = ObjectAnimator.ofFloat(
            b.headerLogoFrame, View.TRANSLATION_Y, 0f, -3f, 0f
        ).apply {
            duration = 2200L
            repeatCount = ObjectAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
        }
        headerAnimators.add(logoFloat)
        logoFloat.start()

        val logoRotation = ObjectAnimator.ofFloat(
            b.headerLogoFrame, View.ROTATION_Y, 0f, 9f, 0f, -5f, 0f
        ).apply {
            duration = 4200L
            repeatCount = ObjectAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
        }
        headerAnimators.add(logoRotation)
        logoRotation.start()

        b.headerCard.alpha = 0.82f
        b.headerCard.translationY = -14f
        b.headerCard.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(600L)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()

        listOf(b.btnHeaderMessages, b.btnHeaderLogout).forEachIndexed { index, button ->
            button.alpha = 0f
            button.scaleX = 0.82f
            button.scaleY = 0.82f
            button.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(index * 100L)
                .setDuration(420L)
                .setInterpolator(AccelerateDecelerateInterpolator())
                .start()

            val softPulse = ObjectAnimator.ofFloat(
                button, View.ALPHA, 1f, 0.82f, 1f
            ).apply {
                duration = 2100L
                startDelay = 600L + index * 180L
                repeatCount = ObjectAnimator.INFINITE
                interpolator = AccelerateDecelerateInterpolator()
            }
            headerAnimators.add(softPulse)
            softPulse.start()
        }
    }

    private fun setupStatCards() {
        binding.statSales.tvStatLabel.text = "Confirmed Sales"
        binding.statSales.tvStatIcon.text = "▥"
        binding.statOrders.tvStatLabel.text = "Total Orders"
        binding.statOrders.tvStatIcon.text = "🛒"
        binding.statProfit.tvStatLabel.text = "Net Profit"
        binding.statProfit.tvStatIcon.text = "＄"
        binding.statPending.tvStatLabel.text = "Pending"
        binding.statPending.tvStatIcon.text = "⌛"
        binding.statExpense.tvStatLabel.text = "Total Expense"
        binding.statExpense.tvStatIcon.text = "▣"
        binding.statSupplierDue.tvStatLabel.text = "Supplier Due"
        binding.statSupplierDue.tvStatIcon.text = "🤝"
        binding.statUsers.tvStatLabel.text = "Customers"
        binding.statUsers.tvStatIcon.text = "♟"
        binding.statBlocked.tvStatLabel.text = "Blocked"
        binding.statBlocked.tvStatIcon.text = "⊘"

        binding.statSales.root.contentDescription = "Total sales. Tap to view orders."
        binding.statOrders.root.contentDescription = "Total orders. Tap to view orders."
        binding.statProfit.root.contentDescription = "Net profit. Tap to view orders."
        binding.statPending.root.contentDescription = "Pending orders. Tap to view pending orders."
        binding.statExpense.root.contentDescription = "Total expenses. Tap to view expenses."
        binding.statSupplierDue.root.contentDescription = "Supplier due. Tap to view suppliers."
        binding.statUsers.root.contentDescription = "Customers. Tap to view customers."
        binding.statBlocked.root.contentDescription = "Blocked customers. Tap to view customer list."

        val themedCards = listOf(
            Triple(binding.statSales, "#174B3A", "#45A889"),
            Triple(binding.statOrders, "#173C62", "#5C9BD4"),
            Triple(binding.statProfit, "#43285E", "#B38AD9"),
            Triple(binding.statPending, "#5A3D12", "#E6B85C"),
            Triple(binding.statExpense, "#642E32", "#D77D83"),
            Triple(binding.statSupplierDue, "#124F5A", "#55B8C5"),
            Triple(binding.statUsers, "#2F3E70", "#8194EA"),
            Triple(binding.statBlocked, "#3C414C", "#A7ADB8")
        )
        themedCards.forEach { (cardBinding, background, accent) ->
            val card = cardBinding.root as? MaterialCardView ?: return@forEach
            card.setCardBackgroundColor(Color.parseColor(background))
            card.strokeColor = Color.parseColor(accent)
            card.strokeWidth = (resources.displayMetrics.density * 1.2f).toInt()
            cardBinding.tvStatLabel.setTextColor(Color.parseColor("#E8EDF5"))
            cardBinding.tvStatValue.setTextColor(Color.WHITE)
            cardBinding.tvStatIcon.backgroundTintList =
                android.content.res.ColorStateList.valueOf(Color.parseColor(accent))
            cardBinding.tvStatIcon.setTextColor(Color.parseColor(background))
        }
    }


    private fun setupStatNavigation() {
        fun openOrders(status: String = "all") {
            if (!viewModel.isSectionAllowed("orders")) {
                viewModel.showMsg("এই অংশে প্রবেশের অনুমতি নেই", true)
                return
            }
            viewModel.orderStatusFilter.value = status
            viewModel.orderSearchQuery.value = ""
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, OrdersFragment())
                .addToBackStack("dashboard-orders")
                .commit()
        }

        fun openManagement(key: String) {
            if (!viewModel.isSectionAllowed(key)) {
                viewModel.showMsg("এই অংশে প্রবেশের অনুমতি নেই", true)
                return
            }
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, ManagementListFragment.newInstance(key))
                .addToBackStack("dashboard-$key")
                .commit()
        }

        listOf(binding.statSales.root, binding.statOrders.root, binding.statProfit.root).forEach { card ->
            card.isClickable = true
            card.isFocusable = true
            card.setOnClickListener { openOrders() }
        }
        binding.statPending.root.apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { openOrders("pending") }
        }
        binding.statExpense.root.apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { showAllExpenses() }
        }
        binding.statSupplierDue.root.apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { openManagement("dropship") }
        }
        binding.statUsers.root.apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { openManagement("users") }
        }
        binding.statBlocked.root.apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { openManagement("users") }
        }
    }

    private fun setupSmartAlertNavigation() {
        fun openOrders() {
            if (!viewModel.isSectionAllowed("orders")) {
                viewModel.showMsg("এই অংশে প্রবেশের অনুমতি নেই", true)
                return
            }
            viewModel.orderStatusFilter.value = "pending"
            viewModel.orderSearchQuery.value = ""
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, OrdersFragment())
                .addToBackStack("dashboard-alert-pending")
                .commit()
        }

        fun openManagement(key: String) {
            if (!viewModel.isSectionAllowed(key)) {
                viewModel.showMsg("এই অংশে প্রবেশের অনুমতি নেই", true)
                return
            }
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, ManagementListFragment.newInstance(key))
                .addToBackStack("dashboard-alert-$key")
                .commit()
        }

        binding.tvAlertPending.setOnClickListener { openOrders() }
        binding.tvAlertLowStock.setOnClickListener {
            if (viewModel.isSectionAllowed("products")) {
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, ProductsFragment.newInstance(false))
                    .addToBackStack("dashboard-alert-low-stock")
                    .commit()
            } else {
                viewModel.showMsg("এই অংশে প্রবেশের অনুমতি নেই", true)
            }
        }
        binding.tvAlertSupplierDue.setOnClickListener { openManagement("dropship") }
        binding.tvAlertBlocked.setOnClickListener { openManagement("users") }
    }

    private fun updateSmartAlerts() {
        val pending = viewModel.orders.value.count { it.status == "pending" }
        val lowStock = viewModel.products.value.count { it.stock < 5 }
        val supplierDue = viewModel.suppliers.value.sumOf { it.dueAmount }
        val blocked = viewModel.users.value.count { it.is_blocked }

        binding.tvAlertPending.text = "🛒  Pending orders: $pending"
        binding.tvAlertLowStock.text = "📦  Low-stock products: $lowStock"
        binding.tvAlertSupplierDue.text = "🤝  Supplier due: ৳${supplierDue.toInt()}"
        binding.tvAlertBlocked.text = "⛔  Blocked customers: $blocked"

        binding.tvAlertPending.alpha = if (pending > 0) 1f else 0.68f
        binding.tvAlertLowStock.alpha = if (lowStock > 0) 1f else 0.68f
        binding.tvAlertSupplierDue.alpha = if (supplierDue > 0) 1f else 0.68f
        binding.tvAlertBlocked.alpha = if (blocked > 0) 1f else 0.68f
    }

    private fun updateBusinessInsight() {
        val productMap = viewModel.products.value.associateBy { it.id }
        val quantities = mutableMapOf<String, Int>()
        viewModel.orders.value
            .filter { it.status in listOf("delivered", "completed") && it.refund_status != "approved" }
            .forEach { order ->
                order.items.forEach { item ->
                    quantities[item.id] = (quantities[item.id] ?: 0) + item.qty
                }
            }
        val topProduct = quantities.maxByOrNull { it.value }?.let { (id, qty) ->
            productMap[id]?.let { "\${it.title} ($qty টি)" }
        }
        val lowStockCount = viewModel.products.value.count { it.stock < 5 }
        val pendingCount = viewModel.orders.value.count { it.status == "pending" }
        val due = viewModel.dashboardStats.value.supplierDue
        val expenses = viewModel.dashboardStats.value.otherExpensesTotal
        val primaryInsight = when {
            pendingCount >= 10 -> "$pendingCount টি অর্ডার Pending আছে। আগে অর্ডারগুলো প্রসেস করুন।"
            lowStockCount > 0 -> "$lowStockCount টি পণ্যের স্টক ৫-এর নিচে। রিস্টক যাচাই করুন।"
            due > 0 -> "সাপ্লায়ার বকেয়া ৳\${due.toInt()}। পেমেন্টের হিসাব মিলিয়ে নিন।"
            topProduct != null -> "সবচেয়ে বেশি ডেলিভারি হওয়া পণ্য: $topProduct।"
            else -> "নতুন ডেলিভারি ও COD হিসাব এলে এখানে ব্যবসার গুরুত্বপূর্ণ পরামর্শ দেখানো হবে।"
        }
        binding.tvBusinessInsight.text =
            "$primaryInsight\\nমোট রেকর্ডকৃত অন্যান্য খরচ: ৳\${expenses.toInt()}।"
    }

    private fun updateExecutiveOverview() {
        val stats = viewModel.dashboardStats.value
        val averageOrder = if (stats.deliveredOrders == 0) 0.0
            else stats.totalSales / stats.deliveredOrders
        binding.tvExecOrders.text = stats.todayOrders.toString()
        binding.tvExecRevenue.text = "৳\${stats.todaySales.toInt()}"
        binding.tvExecAverage.text = "৳\${averageOrder.toInt()}"
        binding.tvExecMonth.text = "৳\${stats.monthSales.toInt()}"
    }

    private fun updateInventoryIntelligence() {
        val products = viewModel.products.value
        val outOfStock = products.count { it.stock <= 0 }
        val lowStock = products.count { it.stock in 1..4 }
        val availableUnits = products.sumOf { it.stock.coerceAtLeast(0) }
        val knownCostProducts = products.filter { it.purchase_price > 0.0 }
        val knownCostValue = knownCostProducts.sumOf { it.purchase_price * it.stock.coerceAtLeast(0) }
        val missingCost = products.count { it.stock > 0 && it.purchase_price <= 0.0 }
        binding.tvInventorySummary.text =
            "মোট পণ্য: ${products.size}  •  স্টকে ইউনিট: $availableUnits\n" +
                "স্টক শেষ: $outOfStock  •  কম স্টক (১–৪): $lowStock\n" +
                "জানা ক্রয়মূল্যে স্টক ভ্যালু: ৳${knownCostValue.toInt()}\n" +
                "ক্রয়মূল্য অনুপস্থিত এমন স্টক পণ্য: $missingCost"
    }

    private fun updateCustomerIntelligence() {
        val orders = viewModel.orders.value.filter {
            it.status in listOf("delivered", "completed") && it.refund_status != "approved"
        }
        val customerOrders = orders.groupBy { order ->
            order.user_id.takeIf { it.isNotBlank() && it != "guest" }
                ?: order.phone.takeIf { it.isNotBlank() }
                ?: "order-\${order.id}"
        }
        val repeatCustomers = customerOrders.values.count { it.size > 1 }
        val topCustomer = customerOrders.values
            .map { customerOrdersList ->
                val spend = customerOrdersList.sumOf { it.total_amount }
                val first = customerOrdersList.first()
                Triple(first.customer_name.ifBlank { "কাস্টমার" }, spend, customerOrdersList.size)
            }
            .filter { it.second > 0.0 }
            .maxByOrNull { it.second }
        val total = maxOf(viewModel.dashboardStats.value.totalCustomers, customerOrders.size)
        binding.tvCustomerSummary.text =
            "মোট পরিচিত কাস্টমার: $total  •  একাধিক ডেলিভারি ক্রয়: $repeatCustomers\\n" +
                (topCustomer?.let { "সর্বোচ্চ ক্রয়: \${it.first}  •  ৳\${it.second.toInt()} (\${it.third} অর্ডার)" }
                    ?: "এখনো যাচাইকৃত ডেলিভারি ক্রয়ের তথ্য নেই")
    }

    private fun updateFinancialIntelligence() {
        val stats = viewModel.dashboardStats.value
        val expenseRate = if (stats.totalSales > 0.0) {
            stats.otherExpensesTotal / stats.totalSales * 100.0
        } else 0.0
        binding.tvFinancialSummary.text =
            "মোট নিশ্চিত বিক্রি: ৳\${stats.totalSales.toInt()}  •  গ্রস লাভ: ৳\${stats.grossProfit.toInt()}\\n" +
                "নিজস্ব পণ্য: বিক্রি ৳\${stats.ownSales.toInt()} − ক্রয় ৳\${stats.ownCogs.toInt()}\\n" +
                "সাপ্লায়ার COD: আদায় ৳\${stats.supplierCollected.toInt()} − পণ্য ৳\${stats.supplierProductCost.toInt()} − ডেলিভারি ৳\${stats.supplierDeliveryCost.toInt()} − কর্তন ৳\${stats.supplierOtherDeductions.toInt()}\\n" +
                "সাপ্লায়ার পাঠিয়েছে: ৳\${stats.supplierRemitted.toInt()}  •  এখনো পাওনা: ৳\${stats.supplierDue.toInt()}\\n" +
                "অন্যান্য খরচ: ৳\${stats.otherExpensesTotal.toInt()}  •  আনুমানিক নেট লাভ: ৳\${stats.netProfit.toInt()}\\n" +
                "বিক্রির তুলনায় অন্যান্য খরচ: \${String.format(Locale.US, "%.1f", expenseRate)}%"
    }

    private fun updateRecentActivity(logs: List<com.mmbazaar.admin.data.model.ActivityLog>) {
        val recent = logs.sortedByDescending { it.at }.take(7)
        binding.tvRecentActivity.text = recent.joinToString("\n") { log ->
            "• ${log.action.ifBlank { "Activity" }}  |  ${log.by.ifBlank { "System" }}  |  ${log.at.take(16)}"
        }.ifEmpty { "এখনো কোনো activity log পাওয়া যায়নি।" }
    }

    private fun setupReportCenter() {
        binding.btnReportExport.setOnClickListener {
            reportExportLauncher.launch("MM-Bazaar-Dashboard-${AdminUtils.todayLocalDate()}.csv")
        }
    }

    private fun buildDashboardCsv(): String {
        fun cell(value: String): String {
            val safe = if (value.trimStart().startsWith("=") || value.trimStart().startsWith("+") ||
                value.trimStart().startsWith("-") || value.trimStart().startsWith("@")) "'$value" else value
            return "\"" + safe.replace("\"", "\"\"") + "\""
        }
        return buildString {
            append("\uFEFFMM Bazaar Dashboard Report\n")
            append("Metric,Value\n")
            val stats = viewModel.dashboardStats.value
            listOf(
                "Delivered sales (own products + supplier COD)" to stats.totalSales.toInt().toString(),
                "Gross profit" to stats.grossProfit.toInt().toString(),
                "Estimated net profit" to stats.netProfit.toInt().toString(),
                "Total orders" to stats.totalOrders.toString(),
                "Delivered orders" to stats.deliveredOrders.toString(),
                "Pending orders" to stats.pendingOrders.toString(),
                "Cancelled orders" to stats.cancelledOrders.toString(),
                "Refunded orders" to stats.refundedOrders.toString(),
                "Own product sales" to stats.ownSales.toInt().toString(),
                "Own product COGS" to stats.ownCogs.toInt().toString(),
                "Supplier COD collected" to stats.supplierCollected.toInt().toString(),
                "Supplier product cost" to stats.supplierProductCost.toInt().toString(),
                "Supplier delivery cost" to stats.supplierDeliveryCost.toInt().toString(),
                "Supplier other deductions" to stats.supplierOtherDeductions.toInt().toString(),
                "Supplier remitted to us" to stats.supplierRemitted.toInt().toString(),
                "Supplier outstanding" to stats.supplierDue.toInt().toString(),
                "Supplier adjustments" to stats.supplierAdjustments.toInt().toString(),
                "Other recorded expenses" to stats.otherExpensesTotal.toInt().toString(),
                "Total expenses" to stats.totalExpenses.toInt().toString()            ).forEach { append(cell(it.first)).append(',').append(cell(it.second)).append('\n') }
            append("\nOrders\nOrder ID,Customer,Phone,Status,Total,Created at\n")
            viewModel.orders.value.forEach { order ->
                append(listOf(order.id, order.customer_name, order.phone, order.status,
                    order.total_amount.toString(), order.created_at).joinToString(",") { cell(it) }).append('\n')
            }
            append("\nExpenses\nTitle,Amount,Created at\n")
            viewModel.expenses.value.forEach { expense ->
                append(listOf(expense.title, expense.amount.toString(), expense.created_at)
                    .joinToString(",") { cell(it) }).append('\n')
            }
            append("\nInventory\nProduct,Stock,Sale price,Purchase price\n")
            viewModel.products.value.forEach { product ->
                append(listOf(product.title, product.stock.toString(), product.price.toString(),
                    product.purchase_price.toString()).joinToString(",") { cell(it) }).append('\n')
            }
        }
    }

    private fun setupDashboardCustomization() {
        val widgets = listOf(
            Triple("executive", R.id.cardExecutive, "Executive overview"),
            Triple("analytics", R.id.cardAnalytics, "Sales analytics"),
            Triple("alerts", R.id.cardSmartAlerts, "Smart alerts"),
            Triple("inventory", R.id.cardInventory, "Inventory intelligence"),
            Triple("customers", R.id.cardCustomers, "Customer intelligence"),
            Triple("finance", R.id.cardFinance, "Financial intelligence"),
            Triple("live", R.id.cardLiveReport, "Live report"),
            Triple("insight", R.id.cardBusinessInsight, "Business insight"),
            Triple("activity", R.id.cardActivity, "Recent activity"),
            Triple("report", R.id.cardReportCenter, "Report center"),
            Triple("expense", R.id.cardExpenseSummary, "Expense entry"),
            Triple("recent_expense", R.id.cardRecentExpenses, "Recent expenses")
        )
        val prefs = requireContext().getSharedPreferences("dashboard_widgets", 0)
        binding.btnDashboardCustomize.setOnClickListener { anchor ->
            PopupMenu(requireContext(), anchor).apply {
                widgets.forEachIndexed { index, widget ->
                    val visible = prefs.getBoolean(widget.first, true)
                    menu.add(0, index, index, widget.third).apply {
                        isCheckable = true
                        isChecked = visible
                    }
                }
                setOnMenuItemClickListener { item ->
                    val widget = widgets.getOrNull(item.itemId) ?: return@setOnMenuItemClickListener false
                    val show = !prefs.getBoolean(widget.first, true)
                    prefs.edit().putBoolean(widget.first, show).apply()
                    binding.root.findViewById<View>(widget.second)?.visibility =
                        if (show) View.VISIBLE else View.GONE
                    true
                }
                show()
            }
        }
    }

    private fun applyDashboardWidgetPreferences() {
        val prefs = requireContext().getSharedPreferences("dashboard_widgets", 0)
        listOf(
            "executive" to R.id.cardExecutive,
            "analytics" to R.id.cardAnalytics,
            "alerts" to R.id.cardSmartAlerts,
            "inventory" to R.id.cardInventory,
            "customers" to R.id.cardCustomers,
            "finance" to R.id.cardFinance,
            "live" to R.id.cardLiveReport,
            "insight" to R.id.cardBusinessInsight,
            "activity" to R.id.cardActivity,
            "report" to R.id.cardReportCenter,
            "expense" to R.id.cardExpenseSummary,
            "recent_expense" to R.id.cardRecentExpenses
        ).forEach { (key, id) ->
            binding.root.findViewById<View>(id)?.visibility =
                if (prefs.getBoolean(key, true)) View.VISIBLE else View.GONE
        }
    }

    private fun setupAnalyticsPeriod() {
        binding.tvAnalyticsPeriod.setOnClickListener { anchor ->
            PopupMenu(requireContext(), anchor).apply {
                menu.add(0, 7, 0, "Last 7 days")
                menu.add(0, 30, 1, "Last 30 days")
                menu.add(0, 90, 2, "Last 90 days")
                menu.add(0, 0, 3, "All time")
                setOnMenuItemClickListener { item ->
                    chartRangeDays = item.itemId.takeIf { it > 0 }
                    chartRangeLabel = when (item.itemId) {
                        7 -> "Last 7 days"
                        30 -> "Last 30 days"
                        90 -> "Last 90 days"
                        else -> "All time"
                    }
                    binding.tvAnalyticsPeriod.text = "$chartRangeLabel  ▾"
                    updateChart(viewModel.orders.value)
                    true
                }
                show()
            }
        }
    }

    private fun showAllExpenses() {
        val expenses = viewModel.expenses.value.sortedByDescending { it.created_at }
        if (expenses.isEmpty()) {
            viewModel.showMsg("এখনো কোনো খরচ যোগ করা হয়নি")
            return
        }
        val labels = expenses.map {
            "${it.title}  •  ৳${it.amount.toInt()}\n${it.created_at.take(10)}"
        }.toTypedArray()
        AlertDialog.Builder(requireContext())
            .setTitle("সব খরচ (${expenses.size})")
            .setItems(labels) { _, which ->
                val expense = expenses[which]
                AlertDialog.Builder(requireContext())
                    .setTitle("খরচ মুছে ফেলবেন?")
                    .setMessage("${expense.title} • ৳${expense.amount.toInt()}")
                    .setNegativeButton("বাতিল", null)
                    .setPositiveButton("ডিলিট") { _, _ ->
                        viewModel.runTask("খরচ ডিলিট হয়েছে", "expenses") {
                            viewModel.repo.deleteExpense(expense.id)
                        }
                    }
                    .show()
            }
            .setPositiveButton("বন্ধ করুন", null)
            .show()
    }

    private fun setupChartStyle() {
        binding.salesChart.apply {
            description.isEnabled = false
            legend.isEnabled = false
            setTouchEnabled(true)
            setPinchZoom(false)
            setScaleEnabled(false)
            axisRight.isEnabled = false
            axisLeft.apply {
                textColor = Color.rgb(65, 43, 49)
                textSize = 10f
                setDrawGridLines(true)
                gridColor = Color.rgb(231, 213, 202)
                axisMinimum = 0f
                setDrawAxisLine(false)
            }
            xAxis.apply {
                isEnabled = true
                position = com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM
                textColor = Color.rgb(105, 79, 75)
                textSize = 9f
                setDrawGridLines(false)
                setDrawAxisLine(false)
                granularity = 1f
                labelRotationAngle = -20f
            }
            axisLeft.apply {
                setLabelCount(4, true)
                valueFormatter = object : com.github.mikephil.charting.formatter.ValueFormatter() {
                    override fun getFormattedValue(value: Float): String =
                        "৳" + value.toInt().toString()
                }
            }
            setExtraOffsets(8f, 8f, 8f, 4f)
            setNoDataText("এখনো বিক্রির তথ্য নেই")
            setNoDataTextColor(Color.rgb(126, 31, 57))
        }
    }

    private fun updateLiveReport(todayOrders: Int, todaySales: Double) {
        val prodSales = mutableMapOf<String, Int>()
        val userSpend = mutableMapOf<String, Double>()
        viewModel.orders.value.forEach { o ->
            if (o.status in listOf("delivered", "completed") && o.refund_status != "approved") {
                o.items.forEach { prodSales[it.id] = (prodSales[it.id] ?: 0) + it.qty }
            }
            if (o.status in listOf("delivered", "completed") && o.refund_status != "approved" && o.user_id != "guest") {
                userSpend[o.user_id] = (userSpend[o.user_id] ?: 0.0) + o.total_amount
            }
        }
        val prodMap = viewModel.products.value.associateBy { it.id }
        val userMap = viewModel.users.value.associateBy { it.id }

        val topProds = prodSales.entries.sortedByDescending { it.value }.take(3)
            .mapNotNull { (pid, qty) -> prodMap[pid]?.let { "• ${it.title} ($qty টি)" } }
            .joinToString("\n").ifEmpty { "ডেটা নেই" }

        val vipUsers = userSpend.entries.sortedByDescending { it.value }.take(3)
            .mapNotNull { (uid, amt) -> userMap[uid]?.let { "• ${it.name} (৳${amt.toInt()})" } }
            .joinToString("\n").ifEmpty { "ডেটা নেই" }

        val lowStock = viewModel.products.value.filter { it.stock < 5 }.take(4)
            .joinToString("\n") { "• ${it.title} (স্টক: ${it.stock})" }
            .ifEmpty { "সব প্রোডাক্টের স্টক ঠিক আছে" }

        // Kept for compatibility with the existing live-report data pipeline.
        binding.tvLiveReport.text =
            "আজকের অর্ডার: $todayOrders টি | আজকের বিক্রয়: ৳${todaySales.toInt()}\n\n" +
                "🔥 টপ সেলিং:\n$topProds\n\n👑 VIP কাস্টমার:\n$vipUsers\n\n⚠️ লো স্টক:\n$lowStock"
    }


    private fun updateChart(orders: List<Order>) {
        val today = AdminUtils.todayLocalDate()
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val todayDate = runCatching { parser.parse(today) }.getOrNull()
        val validOrders = orders.filter {
            it.status in listOf("delivered", "completed") &&
                it.refund_status != "approved" &&
                it.created_at.length >= 10 &&
                it.created_at.substring(0, 10) <= today
        }

        val days = chartRangeDays
        val startDate = if (days != null && todayDate != null) {
            Calendar.getInstance().apply {
                time = todayDate
                add(Calendar.DAY_OF_YEAR, -(days - 1))
            }.time
        } else null
        val cutoff = startDate?.let { parser.format(it) }
        val visibleOrders = validOrders.filter {
            cutoff == null || it.created_at.substring(0, 10) >= cutoff
        }

        val labels = mutableListOf<String>()
        val entries = mutableListOf<Entry>()
        if (days != null && startDate != null && todayDate != null) {
            val bucketDays = if (days == 90) 7 else 1
            val bucketCount = (days + bucketDays - 1) / bucketDays
            val labelFormat = SimpleDateFormat(
                if (bucketDays == 7) "MM/dd" else "MM-dd",
                Locale.US
            )
            for (index in 0 until bucketCount) {
                val bucketStart = Calendar.getInstance().apply {
                    time = startDate
                    add(Calendar.DAY_OF_YEAR, index * bucketDays)
                }
                val bucketEnd = Calendar.getInstance().apply {
                    time = bucketStart.time
                    add(Calendar.DAY_OF_YEAR, bucketDays - 1)
                }
                if (bucketEnd.time.after(todayDate)) bucketEnd.time = todayDate
                val from = parser.format(bucketStart.time)
                val to = parser.format(bucketEnd.time)
                val revenue = visibleOrders.asSequence()
                    .filter {
                        val date = it.created_at.substring(0, 10)
                        date >= from && date <= to
                    }
                    .sumOf { it.total_amount }
                labels.add(labelFormat.format(bucketStart.time))
                entries.add(Entry(index.toFloat(), revenue.toFloat()))
            }
        } else {
            val monthly = visibleOrders
                .groupBy { it.created_at.substring(0, 7) }
                .toSortedMap()
                .entries
                .toList()
                .takeLast(12)
            val monthLabel = SimpleDateFormat("MM/yy", Locale.US)
            monthly.forEachIndexed { index, month ->
                val date = runCatching { parser.parse("${month.key}-01") }.getOrNull()
                labels.add(date?.let { monthLabel.format(it) } ?: month.key)
                entries.add(
                    Entry(index.toFloat(), month.value.sumOf { it.total_amount }.toFloat())
                )
            }
        }

        binding.tvAnalyticsTotal.text =
            "৳${visibleOrders.sumOf { it.total_amount }.toInt()}"

        if (days != null && todayDate != null) {
            val periodLabel = when (days) {
                7 -> "7 days"
                30 -> "30 days"
                else -> "90 days"
            }
            val previousStart = Calendar.getInstance().apply {
                time = todayDate
                add(Calendar.DAY_OF_YEAR, -(days * 2 - 1))
            }.let { parser.format(it.time) }
            val previousEnd = Calendar.getInstance().apply {
                time = todayDate
                add(Calendar.DAY_OF_YEAR, -days)
            }.let { parser.format(it.time) }
            val previousRevenue = validOrders.asSequence()
                .filter {
                    val date = it.created_at.substring(0, 10)
                    date >= previousStart && date <= previousEnd
                }
                .sumOf { it.total_amount }
            val currentRevenue = visibleOrders.sumOf { it.total_amount }
            binding.tvAnalyticsComparison.text = when {
                previousRevenue > 0.0 -> {
                    val change = ((currentRevenue - previousRevenue) / previousRevenue) * 100.0
                    val arrow = if (change >= 0) "↑" else "↓"
                    "$arrow ${String.format(Locale.US, "%.1f", kotlin.math.abs(change))}% vs previous $periodLabel"
                }
                currentRevenue > 0.0 -> "New sales in this $periodLabel period"
                else -> "No sales in either $periodLabel period"
            }
            binding.tvAnalyticsComparison.contentDescription =
                "Current period revenue compared with previous $periodLabel"
            binding.tvAnalyticsComparison.setTextColor(
                when {
                    previousRevenue > 0.0 && currentRevenue >= previousRevenue -> Color.rgb(36, 126, 82)
                    previousRevenue > 0.0 -> Color.rgb(176, 62, 67)
                    else -> Color.rgb(139, 113, 104)
                }
            )
        } else {
            binding.tvAnalyticsComparison.text =
                "All-time view • monthly trend (latest 12 months)"
        }

        val dataSet = LineDataSet(entries, "Sales").apply {
            color = Color.rgb(126, 31, 57)
            setCircleColor(Color.rgb(126, 31, 57))
            circleRadius = 3.5f
            circleHoleRadius = 2f
            lineWidth = 2.5f
            setDrawValues(false)
            setDrawFilled(true)
            fillColor = Color.rgb(224, 143, 137)
            fillAlpha = 90
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawCircles(entries.size <= 14)
        }
        binding.salesChart.apply {
            data = if (visibleOrders.isEmpty() || entries.isEmpty()) null else LineData(dataSet)
            xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            xAxis.setLabelCount(labels.size.coerceAtMost(7).coerceAtLeast(1), false)
            setNoDataText(
                if (chartRangeDays == null) "এখনো বিক্রির তথ্য নেই"
                else "এই সময়সীমায় বিক্রির তথ্য নেই"
            )
            animateX(650)
            invalidate()
        }
    }

    override fun onDestroyView() {
        val oldBinding = _binding
        headerAnimators.forEach { animator -> runCatching { animator.cancel() } }
        headerAnimators.clear()
        oldBinding?.headerCard?.animate()?.cancel()
        _binding = null
        super.onDestroyView()
    }
}

private class ExpenseAdapter(private val onDelete: (Expense) -> Unit) :
    RecyclerView.Adapter<ExpenseAdapter.VH>() {

    private var list = emptyList<Expense>()

    fun submit(items: List<Expense>) {
        list = items
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemSimpleRowBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemSimpleRowBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = list.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val expense = list[position]
        holder.b.tvRowTitle.text = expense.title
        holder.b.tvRowSubtitle.text = "৳${expense.amount.toInt()} • ${expense.created_at.take(10)}"
        holder.b.llRowActions.removeAllViews()
        holder.b.llRowActions.addView(
            MaterialButton(
                holder.b.root.context,
                null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle
            ).apply {
                text = "ডিলিট"
                textSize = 11f
                setOnClickListener { onDelete(expense) }
            }
        )
    }
}
