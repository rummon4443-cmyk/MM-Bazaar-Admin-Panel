package com.mmbazaar.admin.domain.finance

import com.mmbazaar.admin.core.model.DashboardFinancialSummary
import com.mmbazaar.admin.core.model.Order

/**
 * Pure Finance projections. Server-ledger totals remain authoritative for supplier
 * settlement and profit; channel totals are customer-payable order attribution only.
 */
data class FinanceSourceMetrics(
    val appOrders: Int = 0,
    val appSales: Double = 0.0,
    val webOrders: Int = 0,
    val webSales: Double = 0.0
)

data class OwnProductLedgerMetrics(
    val sales: Double = 0.0,
    val cogs: Double = 0.0
)

data class ExpenseLedgerMetrics(
    val otherExpenses: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val expenseRatePercent: Double = 0.0
)

data class SupplierLedgerMetrics(
    val collected: Double = 0.0,
    val productCost: Double = 0.0,
    val deliveryCost: Double = 0.0,
    val otherDeductions: Double = 0.0,
    val remitted: Double = 0.0,
    val adjustments: Double = 0.0,
    /** Authoritative receivable returned by admin_get_dashboard_financial_summary. */
    val due: Double = 0.0
)

object FinanceMetricsPolicy {
    fun expenseRatePercent(otherExpenses: Double, sales: Double): Double {
        if (!sales.isFinite() || sales <= 0.0 || !otherExpenses.isFinite()) return 0.0
        return (otherExpenses.coerceAtLeast(0.0) / sales) * 100.0
    }

    fun ownProductLedger(summary: DashboardFinancialSummary) = OwnProductLedgerMetrics(
        sales = summary.own_sales.finiteOrZero(),
        cogs = summary.own_cogs.finiteOrZero()
    )

    fun expenseLedger(summary: DashboardFinancialSummary) = ExpenseLedgerMetrics(
        otherExpenses = summary.other_expenses_total.finiteOrZero(),
        totalExpenses = summary.total_expenses.finiteOrZero(),
        expenseRatePercent = expenseRatePercent(
            otherExpenses = summary.other_expenses_total,
            sales = summary.total_sales
        )
    )

    fun supplierLedger(summary: DashboardFinancialSummary) = SupplierLedgerMetrics(
        collected = summary.supplier_collected.finiteOrZero(),
        productCost = summary.supplier_product_cost.finiteOrZero(),
        deliveryCost = summary.supplier_delivery_cost.finiteOrZero(),
        otherDeductions = summary.supplier_other_deductions.finiteOrZero(),
        remitted = summary.supplier_remitted.finiteOrZero(),
        adjustments = summary.supplier_adjustments.finiteOrZero(),
        due = summary.supplier_due.finiteOrZero()
    )

    fun sourceMetrics(records: List<Order>): FinanceSourceMetrics {
        var appOrders = 0
        var appSales = 0.0
        var webOrders = 0
        var webSales = 0.0

        records.forEach { record ->
            val status = record.status.trim().lowercase()
            if (status !in setOf("delivered", "completed")) return@forEach
            if (record.refund_status.equals("approved", ignoreCase = true)) return@forEach

            // payable_amount is the customer's final charge; total_amount may include
            // pre-discount values and must not silently inflate channel sales.
            val amount = record.payable_amount.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0

            when (normalizeSource(record.source, record.order_source)) {
                OrderSource.WEB -> {
                    webOrders++
                    webSales += amount
                }
                OrderSource.APP -> {
                    appOrders++
                    appSales += amount
                }
            }
        }

        return FinanceSourceMetrics(
            appOrders = appOrders,
            appSales = appSales,
            webOrders = webOrders,
            webSales = webSales
        )
    }

    private fun normalizeSource(source: String?, orderSource: String?): OrderSource {
        val value = sequenceOf(source, orderSource)
            .filterNotNull()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            ?.lowercase()
            ?: return OrderSource.APP

        return when (value) {
            "web", "website", "browser", "storefront" -> OrderSource.WEB
            "app", "android", "ios", "mobile" -> OrderSource.APP
            else -> if ("web" in value) OrderSource.WEB else OrderSource.APP
        }
    }

    private fun Double.finiteOrZero(): Double = if (isFinite()) this else 0.0

    private enum class OrderSource { APP, WEB }
}
