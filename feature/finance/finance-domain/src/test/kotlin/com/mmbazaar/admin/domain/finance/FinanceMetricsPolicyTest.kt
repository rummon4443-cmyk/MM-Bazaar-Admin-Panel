package com.mmbazaar.admin.domain.finance

import com.mmbazaar.admin.data.model.DashboardFinancialSummary
import com.mmbazaar.admin.data.model.Order
import org.junit.Assert.assertEquals
import org.junit.Test

class FinanceMetricsPolicyTest {
    @Test
    fun calculatesExpenseRate() {
        assertEquals(12.5, FinanceMetricsPolicy.expenseRatePercent(250.0, 2000.0), 0.0001)
    }

    @Test
    fun returnsZeroForInvalidSalesOrExpenseValues() {
        assertEquals(0.0, FinanceMetricsPolicy.expenseRatePercent(250.0, 0.0), 0.0)
        assertEquals(0.0, FinanceMetricsPolicy.expenseRatePercent(250.0, -1.0), 0.0)
        assertEquals(0.0, FinanceMetricsPolicy.expenseRatePercent(Double.NaN, 100.0), 0.0)
        assertEquals(0.0, FinanceMetricsPolicy.expenseRatePercent(10.0, Double.POSITIVE_INFINITY), 0.0)
    }

    @Test
    fun projectsSupplierLedgerWithoutRecalculatingServerDue() {
        val metrics = FinanceMetricsPolicy.supplierLedger(
            DashboardFinancialSummary(
                supplier_collected = 1200.0,
                supplier_product_cost = 700.0,
                supplier_delivery_cost = 100.0,
                supplier_other_deductions = 25.0,
                supplier_remitted = 300.0,
                supplier_adjustments = 10.0,
                supplier_due = 85.0
            )
        )

        assertEquals(1200.0, metrics.collected, 0.0)
        assertEquals(700.0, metrics.productCost, 0.0)
        assertEquals(100.0, metrics.deliveryCost, 0.0)
        assertEquals(25.0, metrics.otherDeductions, 0.0)
        assertEquals(300.0, metrics.remitted, 0.0)
        assertEquals(10.0, metrics.adjustments, 0.0)
        assertEquals(85.0, metrics.due, 0.0)
    }

    @Test
    fun keepsOwnProductCostsAndOtherExpensesSeparate() {
        val summary = DashboardFinancialSummary(
            own_sales = 1500.0,
            own_cogs = 900.0,
            other_expenses_total = 125.0,
            total_expenses = 1125.0,
            total_sales = 2000.0
        )

        val own = FinanceMetricsPolicy.ownProductLedger(summary)
        val expenses = FinanceMetricsPolicy.expenseLedger(summary)

        assertEquals(1500.0, own.sales, 0.0)
        assertEquals(900.0, own.cogs, 0.0)
        assertEquals(125.0, expenses.otherExpenses, 0.0)
        assertEquals(1125.0, expenses.totalExpenses, 0.0)
        assertEquals(6.25, expenses.expenseRatePercent, 0.0001)
    }

    @Test
    fun separatesAppAndWebCustomerPayableTotalsAndExcludesRefundedOrders() {
        val metrics = FinanceMetricsPolicy.sourceMetrics(
            listOf(
                Order(source = "app", payable_amount = 500.0, total_amount = 520.0, status = "delivered"),
                Order(source = "website", payable_amount = 800.0, total_amount = 820.0, status = "completed"),
                Order(source = null, order_source = "browser", payable_amount = 200.0, total_amount = 220.0, status = "delivered"),
                Order(source = "app", payable_amount = 900.0, total_amount = 900.0, status = "cancelled"),
                Order(source = "web", payable_amount = 1000.0, total_amount = 1000.0, status = "delivered", refund_status = "approved"),
                Order(status = "delivered", payable_amount = 150.0, total_amount = 150.0)
            )
        )

        assertEquals(2, metrics.appOrders)
        assertEquals(650.0, metrics.appSales, 0.0)
        assertEquals(2, metrics.webOrders)
        assertEquals(1000.0, metrics.webSales, 0.0)
    }

    @Test
    fun usesFinalPayableAmountWithoutFallingBackToPreDiscountTotal() {
        val metrics = FinanceMetricsPolicy.sourceMetrics(
            listOf(
                Order(source = "app", payable_amount = 0.0, total_amount = 300.0, status = "delivered"),
                Order(source = "web", payable_amount = 450.0, total_amount = 500.0, status = "delivered")
            )
        )

        assertEquals(0.0, metrics.appSales, 0.0)
        assertEquals(450.0, metrics.webSales, 0.0)
    }
}
