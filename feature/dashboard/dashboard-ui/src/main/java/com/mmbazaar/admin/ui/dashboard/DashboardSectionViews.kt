package com.mmbazaar.admin.ui.dashboard

import android.view.View
import com.mmbazaar.admin.feature.dashboard.R as DashboardR
import com.mmbazaar.admin.feature.dashboard.sections.search.R as SearchR
import com.mmbazaar.admin.feature.dashboard.sections.businessheader.R as BusinessHeaderR
import com.mmbazaar.admin.feature.dashboard.sections.metrics.R as MetricsR
import com.mmbazaar.admin.feature.dashboard.sections.executive.R as ExecutiveR
import com.mmbazaar.admin.feature.dashboard.sections.analytics.R as AnalyticsR
import com.mmbazaar.admin.feature.dashboard.sections.alerts.R as AlertsR
import com.mmbazaar.admin.feature.dashboard.sections.activity.R as ActivityR
import com.mmbazaar.admin.feature.dashboard.sections.reportcenter.R as ReportCenterR
import com.mmbazaar.admin.feature.dashboard.sections.recentexpenses.R as RecentExpensesR
import com.mmbazaar.admin.feature.dashboard.sections.metrics.databinding.ItemDashboardStatSectionBinding

class DashboardSectionViews(private val roots: List<View>) {
    private fun <T : View> requireView(clazz: Class<T>, id: Int): T =
        findView<T>(id) ?: error("Dashboard view not found: $id")
    fun <T : View> findView(id: Int): T? =
        roots.firstNotNullOfOrNull { it.findViewById<T>(id) }

    val etDashSearch: com.google.android.material.textfield.TextInputEditText get() = requireView(com.google.android.material.textfield.TextInputEditText::class.java, SearchR.id.etDashSearch)
    val btnDashFilter: android.widget.ImageView get() = requireView(android.widget.ImageView::class.java, SearchR.id.btnDashFilter)
    val btnDashboardCustomize: android.widget.TextView get() = requireView(android.widget.TextView::class.java, BusinessHeaderR.id.btnDashboardCustomize)
    val statSales: ItemDashboardStatSectionBinding get() = ItemDashboardStatSectionBinding.bind(requireView(View::class.java, MetricsR.id.statSales) as View)
    val statOrders: ItemDashboardStatSectionBinding get() = ItemDashboardStatSectionBinding.bind(requireView(View::class.java, MetricsR.id.statOrders) as View)
    val statProfit: ItemDashboardStatSectionBinding get() = ItemDashboardStatSectionBinding.bind(requireView(View::class.java, MetricsR.id.statProfit) as View)
    val statPending: ItemDashboardStatSectionBinding get() = ItemDashboardStatSectionBinding.bind(requireView(View::class.java, MetricsR.id.statPending) as View)
    val statExpense: ItemDashboardStatSectionBinding get() = ItemDashboardStatSectionBinding.bind(requireView(View::class.java, MetricsR.id.statExpense) as View)
    val statSupplierDue: ItemDashboardStatSectionBinding get() = ItemDashboardStatSectionBinding.bind(requireView(View::class.java, MetricsR.id.statSupplierDue) as View)
    val statUsers: ItemDashboardStatSectionBinding get() = ItemDashboardStatSectionBinding.bind(requireView(View::class.java, MetricsR.id.statUsers) as View)
    val statBlocked: ItemDashboardStatSectionBinding get() = ItemDashboardStatSectionBinding.bind(requireView(View::class.java, MetricsR.id.statBlocked) as View)
    val cardExecutive: com.google.android.material.card.MaterialCardView get() = requireView(com.google.android.material.card.MaterialCardView::class.java, ExecutiveR.id.cardExecutive)
    val tvExecOrders: android.widget.TextView get() = requireView(android.widget.TextView::class.java, ExecutiveR.id.tvExecOrders)
    val tvExecRevenue: android.widget.TextView get() = requireView(android.widget.TextView::class.java, ExecutiveR.id.tvExecRevenue)
    val tvExecAverage: android.widget.TextView get() = requireView(android.widget.TextView::class.java, ExecutiveR.id.tvExecAverage)
    val tvExecMonth: android.widget.TextView get() = requireView(android.widget.TextView::class.java, ExecutiveR.id.tvExecMonth)
    val tvExecDelivered: android.widget.TextView get() = requireView(android.widget.TextView::class.java, ExecutiveR.id.tvExecDelivered)
    val tvExecProcessing: android.widget.TextView get() = requireView(android.widget.TextView::class.java, ExecutiveR.id.tvExecProcessing)
    val tvIntelFinance: android.widget.TextView get() = requireView(android.widget.TextView::class.java, DashboardR.id.tvIntelFinance)
    val tvIntelInventory: android.widget.TextView get() = requireView(android.widget.TextView::class.java, DashboardR.id.tvIntelInventory)
    val tvIntelCustomers: android.widget.TextView get() = requireView(android.widget.TextView::class.java, DashboardR.id.tvIntelCustomers)
    val tvIntelInsight: android.widget.TextView get() = requireView(android.widget.TextView::class.java, DashboardR.id.tvIntelInsight)
    val cardAnalytics: com.google.android.material.card.MaterialCardView get() = requireView(com.google.android.material.card.MaterialCardView::class.java, AnalyticsR.id.cardAnalytics)
    val tvAnalyticsPeriod: android.widget.TextView get() = requireView(android.widget.TextView::class.java, AnalyticsR.id.tvAnalyticsPeriod)
    val tvAnalyticsTotal: android.widget.TextView get() = requireView(android.widget.TextView::class.java, AnalyticsR.id.tvAnalyticsTotal)
    val tvAnalyticsComparison: android.widget.TextView get() = requireView(android.widget.TextView::class.java, AnalyticsR.id.tvAnalyticsComparison)
    val salesChart: com.github.mikephil.charting.charts.LineChart get() = requireView(com.github.mikephil.charting.charts.LineChart::class.java, AnalyticsR.id.salesChart)
    val cardSmartAlerts: com.google.android.material.card.MaterialCardView get() = requireView(com.google.android.material.card.MaterialCardView::class.java, AlertsR.id.cardSmartAlerts)
    val tvAlertPending: android.widget.TextView get() = requireView(android.widget.TextView::class.java, AlertsR.id.tvAlertPending)
    val tvAlertLowStock: android.widget.TextView get() = requireView(android.widget.TextView::class.java, AlertsR.id.tvAlertLowStock)
    val tvAlertSupplierDue: android.widget.TextView get() = requireView(android.widget.TextView::class.java, AlertsR.id.tvAlertSupplierDue)
    val tvAlertBlocked: android.widget.TextView get() = requireView(android.widget.TextView::class.java, AlertsR.id.tvAlertBlocked)
    val cardActivity: com.google.android.material.card.MaterialCardView get() = requireView(com.google.android.material.card.MaterialCardView::class.java, ActivityR.id.cardActivity)
    val cardReportCenter: com.google.android.material.card.MaterialCardView get() = requireView(com.google.android.material.card.MaterialCardView::class.java, ReportCenterR.id.cardReportCenter)
    val btnReportExport: com.google.android.material.button.MaterialButton get() = requireView(com.google.android.material.button.MaterialButton::class.java, ReportCenterR.id.btnReportExport)
    val cardRecentExpenses: com.google.android.material.card.MaterialCardView get() = requireView(com.google.android.material.card.MaterialCardView::class.java, RecentExpensesR.id.cardRecentExpenses)
    val tvExpenseViewAll: android.widget.TextView get() = requireView(android.widget.TextView::class.java, RecentExpensesR.id.tvExpenseViewAll)
    val tvExpensesEmpty: android.widget.TextView get() = requireView(android.widget.TextView::class.java, RecentExpensesR.id.tvExpensesEmpty)
    val rvExpenses: androidx.recyclerview.widget.RecyclerView get() = requireView(androidx.recyclerview.widget.RecyclerView::class.java, RecentExpensesR.id.rvExpenses)
    val tvExpenseLoadMore: android.widget.TextView get() = requireView(android.widget.TextView::class.java, RecentExpensesR.id.tvExpenseLoadMore)
    val rvRecentActivity: androidx.recyclerview.widget.RecyclerView get() = requireView(androidx.recyclerview.widget.RecyclerView::class.java, ActivityR.id.rvRecentActivity)
    val tvActivityEmpty: android.widget.TextView get() = requireView(android.widget.TextView::class.java, ActivityR.id.tvActivityEmpty)
    val tvActivityLoadMore: android.widget.TextView get() = requireView(android.widget.TextView::class.java, ActivityR.id.tvActivityLoadMore)
}
