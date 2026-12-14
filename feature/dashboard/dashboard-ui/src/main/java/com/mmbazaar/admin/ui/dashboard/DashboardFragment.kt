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
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.ConcatAdapter
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.material.button.MaterialButton
import com.mmbazaar.admin.feature.dashboard.R as DashboardR
import com.mmbazaar.admin.feature.dashboard.sections.search.DashboardSearchViewModel
import com.mmbazaar.admin.feature.dashboard.sections.businessheader.DashboardBusinessHeaderViewModel
import com.mmbazaar.admin.feature.dashboard.sections.metrics.DashboardMetricsViewModel
import com.mmbazaar.admin.feature.dashboard.sections.executive.DashboardExecutiveViewModel
import com.mmbazaar.admin.feature.dashboard.sections.analytics.DashboardAnalyticsViewModel
import com.mmbazaar.admin.feature.dashboard.sections.alerts.DashboardAlertsViewModel
import com.mmbazaar.admin.feature.dashboard.sections.inventory.DashboardInventoryViewModel
import com.mmbazaar.admin.feature.dashboard.sections.customers.DashboardCustomersViewModel
import com.mmbazaar.admin.feature.dashboard.sections.finance.DashboardFinanceViewModel
import com.mmbazaar.admin.feature.dashboard.sections.livereport.DashboardLiveReportViewModel
import com.mmbazaar.admin.feature.dashboard.sections.insights.DashboardInsightsViewModel
import com.mmbazaar.admin.feature.dashboard.sections.activity.DashboardActivityViewModel
import com.mmbazaar.admin.feature.dashboard.sections.reportcenter.DashboardReportCenterViewModel
import com.mmbazaar.admin.feature.dashboard.sections.expensesummary.DashboardExpenseSummaryViewModel
import com.mmbazaar.admin.feature.dashboard.sections.recentexpenses.DashboardRecentExpensesViewModel
import com.mmbazaar.admin.feature.dashboard.sections.search.R as SearchR
import com.mmbazaar.admin.feature.dashboard.sections.businessheader.R as BusinessHeaderR
import com.mmbazaar.admin.feature.dashboard.sections.metrics.R as MetricsR
import com.mmbazaar.admin.feature.dashboard.sections.executive.R as ExecutiveR
import com.mmbazaar.admin.feature.dashboard.sections.analytics.R as AnalyticsR
import com.mmbazaar.admin.feature.dashboard.sections.alerts.R as AlertsR
import com.mmbazaar.admin.feature.dashboard.sections.inventory.R as InventoryR
import com.mmbazaar.admin.feature.dashboard.sections.customers.R as CustomersR
import com.mmbazaar.admin.feature.dashboard.sections.finance.R as FinanceR
import com.mmbazaar.admin.feature.dashboard.sections.livereport.R as LiveReportR
import com.mmbazaar.admin.feature.dashboard.sections.insights.R as InsightsR
import com.mmbazaar.admin.feature.dashboard.sections.activity.R as ActivityR
import com.mmbazaar.admin.feature.dashboard.sections.reportcenter.R as ReportCenterR
import com.mmbazaar.admin.feature.dashboard.sections.expensesummary.R as ExpenseSummaryR
import com.mmbazaar.admin.feature.dashboard.sections.recentexpenses.R as RecentExpensesR
import com.mmbazaar.admin.feature.dashboard.sections.search.SearchSectionAdapter
import com.mmbazaar.admin.feature.dashboard.sections.businessheader.BusinessHeaderSectionAdapter
import com.mmbazaar.admin.feature.dashboard.sections.metrics.MetricsSectionAdapter
import com.mmbazaar.admin.feature.dashboard.sections.executive.ExecutiveSectionAdapter
import com.mmbazaar.admin.feature.dashboard.sections.analytics.AnalyticsSectionAdapter
import com.mmbazaar.admin.feature.dashboard.sections.alerts.AlertsSectionAdapter
import com.mmbazaar.admin.feature.dashboard.sections.inventory.InventorySectionAdapter
import com.mmbazaar.admin.feature.dashboard.sections.customers.CustomersSectionAdapter
import com.mmbazaar.admin.feature.dashboard.sections.finance.FinanceSectionAdapter
import com.mmbazaar.admin.feature.dashboard.sections.livereport.LiveReportSectionAdapter
import com.mmbazaar.admin.feature.dashboard.sections.insights.InsightsSectionAdapter
import com.mmbazaar.admin.feature.dashboard.sections.activity.ActivitySectionAdapter
import com.mmbazaar.admin.feature.dashboard.sections.reportcenter.ReportCenterSectionAdapter
import com.mmbazaar.admin.feature.dashboard.sections.expensesummary.ExpenseSummarySectionAdapter
import com.mmbazaar.admin.feature.dashboard.sections.recentexpenses.RecentExpensesSectionAdapter
import com.mmbazaar.admin.data.model.Expense
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.ActivityLog
import com.mmbazaar.admin.feature.dashboard.databinding.FragmentDashboardBinding
import com.mmbazaar.admin.presentation.databinding.ItemSimpleRowBinding
import com.mmbazaar.admin.ui.AdminNavigator
import com.mmbazaar.admin.util.AdminUtils
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class DashboardFragment : Fragment(DashboardR.layout.fragment_dashboard) {
    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
 private var _sections: DashboardSectionViews? = null
 private val sections get() = _sections ?: error("Dashboard sections are not initialized")
 private var activityAdapter: ActivityLogAdapter? = null
    private val navigator: AdminNavigator? get() = activity as? AdminNavigator
    private val dashboardViewModel: DashboardViewModel by activityViewModels()
    private val searchSectionViewModel: DashboardSearchViewModel by activityViewModels()
    private val businessHeaderSectionViewModel: DashboardBusinessHeaderViewModel by activityViewModels()
    private val metricsSectionViewModel: DashboardMetricsViewModel by activityViewModels()
    private val executiveSectionViewModel: DashboardExecutiveViewModel by activityViewModels()
    private val analyticsSectionViewModel: DashboardAnalyticsViewModel by activityViewModels()
    private val alertsSectionViewModel: DashboardAlertsViewModel by activityViewModels()
    private val inventorySectionViewModel: DashboardInventoryViewModel by activityViewModels()
    private val customersSectionViewModel: DashboardCustomersViewModel by activityViewModels()
    private val financeSectionViewModel: DashboardFinanceViewModel by activityViewModels()
    private val liveReportSectionViewModel: DashboardLiveReportViewModel by activityViewModels()
    private val insightsSectionViewModel: DashboardInsightsViewModel by activityViewModels()
    private val activitySectionViewModel: DashboardActivityViewModel by activityViewModels()
    private val reportCenterSectionViewModel: DashboardReportCenterViewModel by activityViewModels()
    private val expenseSummarySectionViewModel: DashboardExpenseSummaryViewModel by activityViewModels()
    private val recentExpensesSectionViewModel: DashboardRecentExpensesViewModel by activityViewModels()
    private val headerAnimators = mutableListOf<Animator>()
    private var chartRangeDays: Int? = 30
    private var chartRangeLabel = "Last 30 days"
    private var dashboardSearchTarget = "auto"
    private val reportExportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) {
            reportCenterSectionViewModel.finishExport()
        } else {
            runCatching {
                val output = requireContext().contentResolver.openOutputStream(uri)
                    ?: error("ফাইল খোলা যায়নি")
                output.bufferedWriter(Charsets.UTF_8).use { it.write(buildDashboardCsv()) }
            }.onSuccess {
                reportCenterSectionViewModel.finishExport(message = "Dashboard report exported")
                navigator?.showMessage("ড্যাশবোর্ড রিপোর্ট এক্সপোর্ট হয়েছে")
            }.onFailure {
                reportCenterSectionViewModel.finishExport(error = it.message ?: "Report export failed")
                navigator?.showMessage("রিপোর্ট এক্সপোর্ট ব্যর্থ: ${it.message}", true)
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentDashboardBinding.bind(view)
 val sectionLayouts = listOf(
 SearchR.layout.section_search, BusinessHeaderR.layout.section_business_header,
 MetricsR.layout.section_metrics, ExecutiveR.layout.section_executive,
 AnalyticsR.layout.section_analytics, AlertsR.layout.section_alerts,
 InventoryR.layout.section_inventory, CustomersR.layout.section_customers,
 FinanceR.layout.section_finance, LiveReportR.layout.section_live_report,
 InsightsR.layout.section_insights, ActivityR.layout.section_activity,
 ReportCenterR.layout.section_report_center, ExpenseSummaryR.layout.section_expense_summary,
 RecentExpensesR.layout.section_recent_expenses, DashboardR.layout.section_dashboard_intelligence
 )
 // Keep legacy roots inflated for their existing bindings, but show consolidated sections only.
 binding.rvDashboardSections.layoutManager = LinearLayoutManager(requireContext())
 val inflater = LayoutInflater.from(requireContext())
 val sectionRoots = sectionLayouts.map { inflater.inflate(it, binding.rvDashboardSections, false) }
 _sections = DashboardSectionViews(sectionRoots)
 val sectionAdapters: List<RecyclerView.Adapter<out RecyclerView.ViewHolder>> = listOf(
 BusinessHeaderSectionAdapter(sectionRoots[1]),
 SearchSectionAdapter(sectionRoots[0]),
 AnalyticsSectionAdapter(sectionRoots[4]),
 MetricsSectionAdapter(sectionRoots[2]),
 ExecutiveSectionAdapter(sectionRoots[3]),
 AlertsSectionAdapter(sectionRoots[5]),
 DashboardSingleViewAdapter(sectionRoots[15]),
 RecentExpensesSectionAdapter(sectionRoots[14]),
 ActivitySectionAdapter(sectionRoots[11]),
 ReportCenterSectionAdapter(sectionRoots[12])
 )
 binding.rvDashboardSections.apply { adapter = ConcatAdapter(sectionAdapters); setHasFixedSize(false) }
        runDashboardSafely("header setup") {
            binding.dashboardHeader.headerCard.setBackgroundResource(DashboardR.drawable.bg_dashboard_header)
            binding.dashboardHeader.tvAdminBadge.text = "♛  ${navigator?.adminRoleLabel ?: "Admin"}"
            binding.dashboardHeader.tvWelcomeAdmin.text = "Welcome back, ${navigator?.adminDisplayName ?: "Admin"}"
            businessHeaderSectionViewModel.bindHeader("MM BAZAAR", binding.dashboardHeader.tvWelcomeAdmin.text.toString(), navigator?.adminRoleLabel ?: "Admin")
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
        dashboardViewModel.ensureLoaded()
        binding.swipeRefreshDash.setOnRefreshListener {
            dashboardViewModel.refreshAll()
            viewLifecycleOwner.lifecycleScope.launch {
                activitySectionViewModel.refreshActivityLogs()
                recentExpensesSectionViewModel.refreshExpenses()
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            activitySectionViewModel.ensureActivityLogsLoaded()
            recentExpensesSectionViewModel.ensureExpensesLoaded()
        }

        binding.dashboardHeader.btnHeaderMessages.setOnClickListener {
            navigator?.openMessages()
        }
        binding.dashboardHeader.btnHeaderLogout.setOnClickListener {
            navigator?.doLogout()
        }

        sections.btnDashFilter.setOnClickListener { anchor ->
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
                    searchSectionViewModel.setTarget(dashboardSearchTarget)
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

        sections.etDashSearch.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val q = v.text.toString().trim()
                if (q.isNotEmpty()) {
                    searchSectionViewModel.setQuery(q)
                    searchSectionViewModel.setTarget(dashboardSearchTarget)
                    val lower = q.lowercase()
                    val matchedOrder = dashboardViewModel.orders.value.any {
                        it.id.lowercase().contains(lower) ||
                            it.phone.contains(q) ||
                            it.customer_name.lowercase().contains(lower)
                    }
                    val searchOrders = dashboardSearchTarget == "orders" ||
                        (dashboardSearchTarget == "auto" && matchedOrder && navigator?.isSectionAllowed("orders") == true)
                    val navigator = activity as? AdminNavigator
                    if (searchOrders && navigator?.isSectionAllowed("orders") == true) {
                        navigator?.openOrdersSearch(q, "dashboard-search-orders")
                    } else if (!searchOrders && navigator?.isSectionAllowed("products") == true) {
                        navigator?.openProductsSearch(q, "dashboard-search-products")
                    } else {
                        navigator?.showMessage("এই অংশে প্রবেশের অনুমতি নেই", true)
                    }
                }
                true
            } else false
        }

        val expAdapter = ExpenseAdapter()
        sections.rvExpenses.layoutManager = LinearLayoutManager(requireContext())
        sections.rvExpenses.isNestedScrollingEnabled = false
        sections.rvExpenses.adapter = expAdapter
        sections.tvExpenseViewAll.setOnClickListener { showAllExpenses() }
        sections.tvExpenseLoadMore.setOnClickListener { recentExpensesSectionViewModel.loadMoreExpenses() }
        val activityRows = ActivityLogAdapter()
        activityAdapter = activityRows
        sections.rvRecentActivity.layoutManager = LinearLayoutManager(requireContext())
        sections.rvRecentActivity.isNestedScrollingEnabled = false
        sections.rvRecentActivity.adapter = activityRows
        sections.tvActivityLoadMore.setOnClickListener { activitySectionViewModel.loadMoreActivityLogs() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    dashboardViewModel.isRefreshing.collect {
                        binding.swipeRefreshDash.isRefreshing = it
                    }
                }
                launch {
                    recentExpensesSectionViewModel.hasMore.collect {
                        sections.tvExpenseLoadMore.visibility = if (it) View.VISIBLE else View.GONE
                    }
                }
                launch {
                    recentExpensesSectionViewModel.isLoadingMore.collect {
                        sections.tvExpenseLoadMore.isEnabled = !it
                        sections.tvExpenseLoadMore.alpha = if (it) 0.6f else 1f
                    }
                }
                launch {
                    activitySectionViewModel.hasMore.collect {
                        activitySectionViewModel.bindProgress(activitySectionViewModel.isLoading.value, activitySectionViewModel.error.value, it, activitySectionViewModel.isLoadingMore.value)
                        sections.tvActivityLoadMore.visibility = if (it) View.VISIBLE else View.GONE
                    }
                }
                launch {
                    activitySectionViewModel.isLoadingMore.collect {
                        activitySectionViewModel.bindProgress(activitySectionViewModel.isLoading.value, activitySectionViewModel.error.value, activitySectionViewModel.hasMore.value, it)
                        sections.tvActivityLoadMore.isEnabled = !it
                        sections.tvActivityLoadMore.alpha = if (it) 0.6f else 1f
                    }
                }
                launch {
                    dashboardViewModel.dashboardStats.collect { s ->
                        metricsSectionViewModel.bind(s)
                        sections.statSales.tvStatValue.text = "৳${s.totalSales.toInt()}"
                        sections.statOrders.tvStatValue.text = s.totalOrders.toString()
                        sections.statProfit.tvStatValue.text = "৳${s.netProfit.toInt()}"
                        sections.statPending.tvStatValue.text = s.pendingOrders.toString()
                        sections.statExpense.tvStatValue.text = "৳${s.totalExpenses.toInt()}"
                        sections.statSupplierDue.tvStatValue.text = "৳${s.supplierDue.toInt()}"
                        sections.statUsers.tvStatValue.text = s.totalCustomers.toString()
                        sections.statBlocked.tvStatValue.text = s.blockedCustomers.toString()

                        sections.tvOtherCostTotal.text = "৳${s.otherExpensesTotal.toInt()}"
                        expenseSummarySectionViewModel.bindSummary(s.otherExpensesTotal, recentExpensesSectionViewModel.expenses.value.size)
                        val todayOrders = dashboardViewModel.orders.value.filter {
                            it.created_at.startsWith(AdminUtils.todayLocalDate())
                        }
                        val delivered = s.todayOrders
                        val processing = todayOrders.count {
                            it.status !in listOf("delivered", "completed", "cancelled", "refunded")
                        }
                        sections.tvTodayOrders.text = s.todayOrders.toString()
                        sections.tvTodayDelivered.text = delivered.toString()
                        sections.tvTodayProcessing.text = processing.toString()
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
                    recentExpensesSectionViewModel.expenses.collect { expenses ->
                        recentExpensesSectionViewModel.bindPaging(recentExpensesSectionViewModel.uiState.value.isLoading, recentExpensesSectionViewModel.uiState.value.error, recentExpensesSectionViewModel.hasMore.value, recentExpensesSectionViewModel.isLoadingMore.value)
                        expenseSummarySectionViewModel.bindSummary(expenses.sumOf { expense -> expense.amount }, expenses.size)
                        expAdapter.submitList(expenses.sortedByDescending { it.created_at })
                        sections.tvExpensesEmpty.visibility = if (expenses.isEmpty()) View.VISIBLE else View.GONE
                        sections.rvExpenses.visibility = if (expenses.isEmpty()) View.GONE else View.VISIBLE
                        sections.tvExpenseLoadMore.visibility = if (recentExpensesSectionViewModel.hasMore.value) View.VISIBLE else View.GONE
                        sections.tvExpenseViewAll.isEnabled = expenses.isNotEmpty()
                        sections.tvExpenseViewAll.alpha = if (expenses.isNotEmpty()) 1f else 0.55f
                        updateFinancialIntelligence()
                        updateBusinessInsight()
                    }
                }
                launch {
                    dashboardViewModel.orders.collect {
                        updateChart(it)
                        updateSmartAlerts()
                        updateBusinessInsight()
                        updateExecutiveOverview()
                        updateCustomerIntelligence()
                        updateFinancialIntelligence()
                    }
                }
                launch {
                    dashboardViewModel.products.collect {
                        updateInventoryIntelligence()
                        updateSmartAlerts()
                        updateBusinessInsight()
                    }
                }
                launch {
                    dashboardViewModel.suppliers.collect {
                        updateSmartAlerts()
                        updateFinancialIntelligence()
                        updateBusinessInsight()
                    }
                }
                launch {
                    dashboardViewModel.users.collect {
                        updateSmartAlerts()
                        updateCustomerIntelligence()
                    }
                }
                launch {
                    activitySectionViewModel.activityLogs.collect { updateRecentActivity(it) }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                dashboardViewModel.chats.collect { threads ->
                    val unread = threads.count { it.unread_for_admin }
                    binding.dashboardHeader.tvMessagesBadge.text =
                        if (unread > 99) "99+" else unread.toString()
                    binding.dashboardHeader.tvMessagesBadge.visibility =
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
                navigator?.showMessage("ড্যাশবোর্ডের একটি অংশ লোড করা যায়নি", true)
            }
        }
    }

    private fun startHeaderAnimations() {
        val b = binding

        b.dashboardHeader.viewHeaderGlass.post {
            if (_binding !== b) return@post

            val shimmer = ObjectAnimator.ofFloat(
                b.dashboardHeader.viewHeaderGlass,
                View.TRANSLATION_X,
                -b.dashboardHeader.viewHeaderGlass.width.toFloat(),
                (b.dashboardHeader.headerCard.width + b.dashboardHeader.viewHeaderGlass.width).toFloat()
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
                b.dashboardHeader.headerLogoFrame, property, 1f, 1.055f, 1f
            ).apply {
                duration = 2600L
                repeatCount = ObjectAnimator.INFINITE
                interpolator = AccelerateDecelerateInterpolator()
            }
            headerAnimators.add(pulse)
            pulse.start()
        }

        val logoFloat = ObjectAnimator.ofFloat(
            b.dashboardHeader.headerLogoFrame, View.TRANSLATION_Y, 0f, -3f, 0f
        ).apply {
            duration = 2200L
            repeatCount = ObjectAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
        }
        headerAnimators.add(logoFloat)
        logoFloat.start()

        val logoRotation = ObjectAnimator.ofFloat(
            b.dashboardHeader.headerLogoFrame, View.ROTATION_Y, 0f, 9f, 0f, -5f, 0f
        ).apply {
            duration = 4200L
            repeatCount = ObjectAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
        }
        headerAnimators.add(logoRotation)
        logoRotation.start()

        b.dashboardHeader.headerCard.alpha = 0.82f
        b.dashboardHeader.headerCard.translationY = -14f
        b.dashboardHeader.headerCard.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(600L)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()

        listOf(b.dashboardHeader.btnHeaderMessages, b.dashboardHeader.btnHeaderLogout).forEachIndexed { index, button ->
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
        sections.statSales.tvStatLabel.text = "Confirmed Sales"
        sections.statSales.tvStatIcon.text = "▥"
        sections.statOrders.tvStatLabel.text = "Total Orders"
        sections.statOrders.tvStatIcon.text = "🛒"
        sections.statProfit.tvStatLabel.text = "Net Profit"
        sections.statProfit.tvStatIcon.text = "＄"
        sections.statPending.tvStatLabel.text = "Pending"
        sections.statPending.tvStatIcon.text = "⌛"
        sections.statExpense.tvStatLabel.text = "Total Expense"
        sections.statExpense.tvStatIcon.text = "▣"
        sections.statSupplierDue.tvStatLabel.text = "Supplier Due"
        sections.statSupplierDue.tvStatIcon.text = "🤝"
        sections.statUsers.tvStatLabel.text = "Customers"
        sections.statUsers.tvStatIcon.text = "♟"
        sections.statBlocked.tvStatLabel.text = "Blocked"
        sections.statBlocked.tvStatIcon.text = "⊘"

        sections.statSales.root.contentDescription = "Confirmed sales from delivered own products and supplier COD settlements."
        sections.statOrders.root.contentDescription = "Total orders. Tap to view orders."
        sections.statProfit.root.contentDescription = "Net profit. Tap to view orders."
        sections.statPending.root.contentDescription = "Pending orders. Tap to view pending orders."
        sections.statExpense.root.contentDescription = "Total expenses. Tap to view expenses."
        sections.statSupplierDue.root.contentDescription = "Supplier due. Tap to view suppliers."
        sections.statUsers.root.contentDescription = "Customers. Tap to view customers."
        sections.statBlocked.root.contentDescription = "Blocked customers. Tap to view customer list."

        val themedCards = listOf(
            Triple(sections.statSales, "#073E43", "#00D8C1"),
            Triple(sections.statOrders, "#092F67", "#20A5FF"),
            Triple(sections.statProfit, "#07543F", "#20E69A"),
            Triple(sections.statPending, "#50340B", "#FFC928"),
            Triple(sections.statExpense, "#123B63", "#60A5FA"),
            Triple(sections.statSupplierDue, "#064C59", "#19D5E8"),
            Triple(sections.statUsers, "#103C72", "#38BDF8"),
            Triple(sections.statBlocked, "#4A1D2B", "#F87171")
        )
        themedCards.forEach { (cardBinding, background, accent) ->
            val card = cardBinding.root as? MaterialCardView ?: return@forEach
            val base = Color.parseColor(background)
            val glow = Color.parseColor(accent)
            card.setCardBackgroundColor(Color.TRANSPARENT)
            card.strokeColor = glow
            card.strokeWidth = (resources.displayMetrics.density * 1.15f).toInt()
            card.cardElevation = 7f * resources.displayMetrics.density
            card.radius = 22f * resources.displayMetrics.density
            card.clipToOutline = true
            card.getChildAt(0)?.background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor(accent).let { Color.argb(105, Color.red(it), Color.green(it), Color.blue(it)) },
                    base,
                    Color.parseColor("#FF07182B")
                )
            ).apply {
                cornerRadius = 22f * resources.displayMetrics.density
            }
            cardBinding.tvStatLabel.setTextColor(Color.parseColor("#EAF6FF"))
            cardBinding.tvStatValue.setTextColor(Color.WHITE)
            cardBinding.tvStatIcon.background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(glow, Color.argb(115, Color.red(glow), Color.green(glow), Color.blue(glow)))
            ).apply {
                cornerRadius = 17f * resources.displayMetrics.density
                setStroke((resources.displayMetrics.density).toInt(), Color.argb(150, 255, 255, 255))
            }
            cardBinding.tvStatIcon.setTextColor(Color.WHITE)
        }
    }


    private fun setupStatNavigation() {
        fun openOrders(status: String = "all") {
            if (navigator?.isSectionAllowed("orders") != true) {
                navigator?.showMessage("এই অংশে প্রবেশের অনুমতি নেই", true)
                return
            }
            navigator?.openOrdersWithFilter(status, "dashboard-orders")
        }

        fun openManagement(key: String) {
            if (navigator?.isSectionAllowed(key) != true) {
                navigator?.showMessage("এই অংশে প্রবেশের অনুমতি নেই", true)
                return
            }
            navigator?.openManagement(key, "dashboard-$key")
        }

        listOf(sections.statSales.root, sections.statOrders.root, sections.statProfit.root).forEach { card ->
            card.isClickable = true
            card.isFocusable = true
            card.setOnClickListener { openOrders() }
        }
        sections.statPending.root.apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { openOrders("pending") }
        }
        sections.statExpense.root.apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { showAllExpenses() }
        }
        sections.statSupplierDue.root.apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { openManagement("dropship") }
        }
        sections.statUsers.root.apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { openManagement("users") }
        }
        sections.statBlocked.root.apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { openManagement("users") }
        }
    }

    private fun setupSmartAlertNavigation() {
        fun openOrders() {
            if (navigator?.isSectionAllowed("orders") != true) {
                navigator?.showMessage("এই অংশে প্রবেশের অনুমতি নেই", true)
                return
            }
            navigator?.openOrdersWithFilter("pending", "dashboard-alert-pending")
        }

        fun openManagement(key: String) {
            if (navigator?.isSectionAllowed(key) != true) {
                navigator?.showMessage("এই অংশে প্রবেশের অনুমতি নেই", true)
                return
            }
            navigator?.openManagement(key, "dashboard-alert-$key")
        }

        sections.tvAlertPending.setOnClickListener { openOrders() }
        sections.tvAlertLowStock.setOnClickListener {
            if (navigator?.isSectionAllowed("products") == true) {
                navigator?.openProducts("dashboard-alert-low-stock")
            } else {
                navigator?.showMessage("এই অংশে প্রবেশের অনুমতি নেই", true)
            }
        }
        sections.tvAlertSupplierDue.setOnClickListener { openManagement("dropship") }
        sections.tvAlertBlocked.setOnClickListener { openManagement("users") }
    }

    private fun updateSmartAlerts() {
        val stats = dashboardViewModel.dashboardStats.value
        alertsSectionViewModel.bind(
            orders = dashboardViewModel.orders.value,
            products = dashboardViewModel.products.value,
            supplierDue = stats.supplierDue,
            users = dashboardViewModel.users.value
        )
        val state = alertsSectionViewModel.uiState.value
        sections.tvAlertPending.text = "Pending orders"
        sections.tvAlertLowStock.text = "Low-stock products"
        sections.tvAlertSupplierDue.text = "Supplier due"
        sections.tvAlertBlocked.text = "Blocked customers"
        sections.findView<android.widget.TextView>(AlertsR.id.tvAlertPendingCount)?.text = state.pendingOrders.toString()
        sections.findView<android.widget.TextView>(AlertsR.id.tvAlertLowStockCount)?.text = state.lowStock.toString()
        sections.findView<android.widget.TextView>(AlertsR.id.tvAlertSupplierDueCount)?.text = "৳${state.supplierDue.toInt()}"
        sections.findView<android.widget.TextView>(AlertsR.id.tvAlertBlockedCount)?.text = state.blockedUsers.toString()
        sections.findView<View>(AlertsR.id.rowAlertPending)?.visibility = if (state.pendingOrders > 0) View.VISIBLE else View.GONE
        sections.findView<View>(AlertsR.id.rowAlertLowStock)?.visibility = if (state.lowStock > 0) View.VISIBLE else View.GONE
        sections.findView<View>(AlertsR.id.rowAlertSupplierDue)?.visibility = if (state.supplierDue > 0) View.VISIBLE else View.GONE
        sections.findView<View>(AlertsR.id.rowAlertBlocked)?.visibility = if (state.blockedUsers > 0) View.VISIBLE else View.GONE
        val pendingActive = state.pendingOrders > 0
        val stockActive = state.lowStock > 0
        val supplierActive = state.supplierDue > 0
        val blockedActive = state.blockedUsers > 0
        sections.findView<View>(AlertsR.id.dividerAlertPending)?.visibility =
            if (pendingActive && (stockActive || supplierActive || blockedActive)) View.VISIBLE else View.GONE
        sections.findView<View>(AlertsR.id.dividerAlertLowStock)?.visibility =
            if (stockActive && (supplierActive || blockedActive)) View.VISIBLE else View.GONE
        sections.findView<View>(AlertsR.id.dividerAlertSupplierDue)?.visibility =
            if (supplierActive && blockedActive) View.VISIBLE else View.GONE
        val alertsEnabled = requireContext()
            .getSharedPreferences("dashboard_widgets", 0)
            .getBoolean("alerts", true)
        sections.cardSmartAlerts.visibility = if (
            alertsEnabled && (pendingActive || stockActive || supplierActive || blockedActive)
        ) View.VISIBLE else View.GONE
    }

        private fun updateBusinessInsight() {
        val stats = dashboardViewModel.dashboardStats.value
        insightsSectionViewModel.bind(
            orders = dashboardViewModel.orders.value,
            products = dashboardViewModel.products.value,
            supplierDue = stats.supplierDue,
            otherExpenses = stats.otherExpensesTotal
        )
        sections.tvBusinessInsight.text = insightsSectionViewModel.uiState.value.message
        sections.tvIntelInsight.text = insightsSectionViewModel.uiState.value.message
    }

        private fun updateExecutiveOverview() {
        executiveSectionViewModel.bind(dashboardViewModel.dashboardStats.value)
        val state = executiveSectionViewModel.uiState.value
        sections.tvExecOrders.text = state.orders.toString()
        sections.tvExecRevenue.text = "৳${state.revenue.toInt()}"
        sections.tvExecAverage.text = "৳${state.averageOrderValue.toInt()}"
        sections.tvExecMonth.text = state.monthLabel
        val today = AdminUtils.todayLocalDate()
        val todayOrders = dashboardViewModel.orders.value.filter { it.created_at.startsWith(today) }
        sections.tvExecDelivered.text = todayOrders.count {
            it.status in listOf("delivered", "completed") && it.refund_status != "approved"
        }.toString()
        sections.tvExecProcessing.text = todayOrders.count {
            it.status !in listOf("delivered", "completed", "cancelled", "refunded")
        }.toString()
    }

        private fun updateInventoryIntelligence() {
        inventorySectionViewModel.bind(dashboardViewModel.products.value)
        sections.tvInventorySummary.text = inventorySectionViewModel.uiState.value.summary
        sections.tvIntelInventory.text = inventorySectionViewModel.uiState.value.summary
    }

        private fun updateCustomerIntelligence() {
        val stats = dashboardViewModel.dashboardStats.value
        customersSectionViewModel.bind(
            orders = dashboardViewModel.orders.value,
            knownCustomerCount = stats.totalCustomers,
            blockedCount = stats.blockedCustomers
        )
        sections.tvCustomerSummary.text = customersSectionViewModel.uiState.value.summary
        sections.tvIntelCustomers.text = customersSectionViewModel.uiState.value.summary
    }

        private fun updateFinancialIntelligence() {
        financeSectionViewModel.bind(dashboardViewModel.dashboardStats.value)
        sections.tvFinancialSummary.text = financeSectionViewModel.uiState.value.summary
        sections.tvIntelFinance.text = financeSectionViewModel.uiState.value.summary
    }

        private fun updateRecentActivity(logs: List<ActivityLog>) {
        val adapter = activityAdapter ?: return
        val sorted = logs.sortedByDescending { it.at }
        activitySectionViewModel.bindProgress(false, null, activitySectionViewModel.hasMore.value, activitySectionViewModel.isLoadingMore.value)
        adapter.submitList(sorted)
        sections.tvActivityEmpty.visibility = if (sorted.isEmpty()) View.VISIBLE else View.GONE
        sections.rvRecentActivity.visibility = if (sorted.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun setupReportCenter() {
        sections.btnReportExport.setOnClickListener {
            reportCenterSectionViewModel.beginExport()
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
            val stats = dashboardViewModel.dashboardStats.value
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
                "Total expenses" to stats.totalExpenses.toInt().toString()
            ).forEach { append(cell(it.first)).append(',').append(cell(it.second)).append('\n') }
            append("\nOrders\nOrder ID,Customer,Phone,Status,Total,Created at\n")
            dashboardViewModel.orders.value.forEach { order ->
                append(listOf(order.id, order.customer_name, order.phone, order.status,
                    order.total_amount.toString(), order.created_at).joinToString(",") { cell(it) }).append('\n')
            }
            append("\nExpenses\nTitle,Amount,Created at\n")
            recentExpensesSectionViewModel.expenses.value.forEach { expense ->
                append(listOf(expense.title, expense.amount.toString(), expense.created_at)
                    .joinToString(",") { cell(it) }).append('\n')
            }
            append("\nInventory\nProduct,Stock,Sale price,Purchase price\n")
            dashboardViewModel.products.value.forEach { product ->
                append(listOf(product.title, product.stock.toString(), product.price.toString(),
                    product.purchase_price.toString()).joinToString(",") { cell(it) }).append('\n')
            }
        }
    }

    private fun setupDashboardCustomization() {
        val widgets = listOf(
            Triple("executive", ExecutiveR.id.cardExecutive, "Executive overview"),
            Triple("analytics", AnalyticsR.id.cardAnalytics, "Sales analytics"),
            Triple("alerts", AlertsR.id.cardSmartAlerts, "Smart alerts"),
            Triple("intelligence", DashboardR.id.cardBusinessIntelligence, "Business intelligence"),
            Triple("recent_expense", RecentExpensesR.id.cardRecentExpenses, "Recent expenses"),
            Triple("activity", ActivityR.id.cardActivity, "Recent activity"),
            Triple("report", ReportCenterR.id.cardReportCenter, "Report center")
        )
        val prefs = requireContext().getSharedPreferences("dashboard_widgets", 0)
        sections.btnDashboardCustomize.setOnClickListener { anchor ->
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
                    sections.findView<View>(widget.second)?.visibility =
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
            "executive" to ExecutiveR.id.cardExecutive,
            "analytics" to AnalyticsR.id.cardAnalytics,
            "alerts" to AlertsR.id.cardSmartAlerts,
            "intelligence" to DashboardR.id.cardBusinessIntelligence,
            "activity" to ActivityR.id.cardActivity,
            "report" to ReportCenterR.id.cardReportCenter,
            "recent_expense" to RecentExpensesR.id.cardRecentExpenses
        ).forEach { (key, id) ->
            sections.findView<View>(id)?.visibility =
                if (prefs.getBoolean(key, true)) View.VISIBLE else View.GONE
        }
    }

    private fun setupAnalyticsPeriod() {
        sections.tvAnalyticsPeriod.setOnClickListener { anchor ->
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
                    sections.tvAnalyticsPeriod.text = "$chartRangeLabel  ▾"
                    analyticsSectionViewModel.setRange(chartRangeDays ?: 0, chartRangeLabel)
                    updateChart(dashboardViewModel.orders.value)
                    true
                }
                show()
            }
        }
    }

    private fun showAllExpenses() {
        navigator?.openFinance("dashboard-expenses")
    }

    private fun setupChartStyle() {
        sections.salesChart.apply {
            description.isEnabled = false
            legend.isEnabled = false
            setTouchEnabled(true)
            setPinchZoom(false)
            setScaleEnabled(false)
            axisRight.isEnabled = false
            axisLeft.apply {
                textColor = Color.rgb(190, 207, 228)
                textSize = 10f
                setDrawGridLines(true)
                gridColor = Color.rgb(54, 73, 98)
                axisMinimum = 0f
                setDrawAxisLine(false)
            }
            xAxis.apply {
                isEnabled = true
                position = com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM
                textColor = Color.rgb(169, 187, 209)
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
            setNoDataTextColor(Color.rgb(198, 220, 244))
        }
    }

    private fun updateLiveReport(todayOrders: Int, todaySales: Double) {
        val orders = dashboardViewModel.orders.value
        val processing = orders.count {
            it.created_at.startsWith(AdminUtils.todayLocalDate()) &&
                it.status !in listOf("delivered", "completed", "cancelled", "refunded")
        }
        liveReportSectionViewModel.bind(
            todayOrders = todayOrders,
            todaySales = todaySales,
            orders = orders,
            products = dashboardViewModel.products.value,
            users = dashboardViewModel.users.value,
            processing = processing
        )
        sections.tvLiveReport.text = liveReportSectionViewModel.uiState.value.message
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

        analyticsSectionViewModel.bindTotal(validOrders.sumOf { order -> order.total_amount })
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

        sections.tvAnalyticsTotal.text =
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
            sections.tvAnalyticsComparison.text = when {
                previousRevenue > 0.0 -> {
                    val change = ((currentRevenue - previousRevenue) / previousRevenue) * 100.0
                    val arrow = if (change >= 0) "↑" else "↓"
                    "$arrow ${String.format(Locale.US, "%.1f", kotlin.math.abs(change))}% vs previous $periodLabel"
                }
                currentRevenue > 0.0 -> "New sales in this $periodLabel period"
                else -> "No sales in either $periodLabel period"
            }
            sections.tvAnalyticsComparison.contentDescription =
                "Current period revenue compared with previous $periodLabel"
            sections.tvAnalyticsComparison.setTextColor(
                when {
                    previousRevenue > 0.0 && currentRevenue >= previousRevenue -> Color.rgb(36, 126, 82)
                    previousRevenue > 0.0 -> Color.rgb(176, 62, 67)
                    else -> Color.rgb(148, 163, 184)
                }
            )
        } else {
            sections.tvAnalyticsComparison.text =
                "All-time view • monthly trend (latest 12 months)"
        }

        val dataSet = LineDataSet(entries, "Sales").apply {
            color = Color.rgb(37, 226, 205)
            setCircleColor(Color.rgb(93, 255, 226))
            circleRadius = 3.5f
            circleHoleRadius = 2f
            lineWidth = 2.5f
            setDrawValues(false)
            setDrawFilled(true)
            fillColor = Color.rgb(20, 160, 156)
            fillAlpha = 115
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawCircles(entries.size <= 14)
        }
        sections.salesChart.apply {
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
        oldBinding?.dashboardHeader?.headerCard?.animate()?.cancel()
        oldBinding?.rvDashboardSections?.adapter = null
        activityAdapter = null
        _sections = null
        _binding = null
        super.onDestroyView()
    }
}

private class DashboardSingleViewAdapter(private val itemView: View) :
    RecyclerView.Adapter<DashboardSingleViewAdapter.Holder>() {
    class Holder(view: View) : RecyclerView.ViewHolder(view)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(itemView)
    override fun onBindViewHolder(holder: Holder, position: Int) = Unit
    override fun getItemCount() = 1
}


private class ExpenseAdapter : ListAdapter<Expense, ExpenseAdapter.VH>(DIFF) {
    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val title = itemView.findViewById<android.widget.TextView>(DashboardR.id.tvExpenseTitle)
        val date = itemView.findViewById<android.widget.TextView>(DashboardR.id.tvExpenseDate)
        val amount = itemView.findViewById<android.widget.TextView>(DashboardR.id.tvExpenseAmount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        LayoutInflater.from(parent.context).inflate(DashboardR.layout.item_dashboard_expense, parent, false)
    )

    override fun onBindViewHolder(holder: VH, position: Int) {
        val expense = getItem(position)
        holder.title.text = expense.title.ifBlank { "Expense" }
        holder.date.text = expense.created_at.replace("T", " ").take(16)
        holder.amount.text = "৳${expense.amount.toInt()}"
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Expense>() {
            override fun areItemsTheSame(oldItem: Expense, newItem: Expense) =
                oldItem.id.isNotBlank() && oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Expense, newItem: Expense) = oldItem == newItem
        }
    }
}

private class ActivityLogAdapter : ListAdapter<ActivityLog, ActivityLogAdapter.VH>(DIFF) {
    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val title = itemView.findViewById<android.widget.TextView>(DashboardR.id.tvActivityTitle)
        val meta = itemView.findViewById<android.widget.TextView>(DashboardR.id.tvActivityMeta)
        val marker = itemView.findViewById<android.widget.TextView>(DashboardR.id.tvActivityMarker)
        val timeline = itemView.findViewById<View>(DashboardR.id.viewActivityTimeline)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        LayoutInflater.from(parent.context).inflate(DashboardR.layout.item_dashboard_activity, parent, false)
    )

    override fun onBindViewHolder(holder: VH, position: Int) {
        val log = getItem(position)
        val action = log.action.ifBlank { "Activity" }
        val normalized = action.lowercase()
        holder.title.text = action
        holder.meta.text = "${log.by.ifBlank { "System" }} • ${log.at.replace("T", " ").take(16)}"
        holder.marker.text = when {
            "order" in normalized -> "O"
            "product" in normalized || "stock" in normalized -> "P"
            "user" in normalized || "customer" in normalized -> "U"
            "expense" in normalized || "payment" in normalized -> "৳"
            else -> "•"
        }
        holder.timeline.visibility = if (position == itemCount - 1) View.INVISIBLE else View.VISIBLE
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ActivityLog>() {
            override fun areItemsTheSame(oldItem: ActivityLog, newItem: ActivityLog) =
                oldItem.id.isNotBlank() && oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: ActivityLog, newItem: ActivityLog) = oldItem == newItem
        }
    }
}
