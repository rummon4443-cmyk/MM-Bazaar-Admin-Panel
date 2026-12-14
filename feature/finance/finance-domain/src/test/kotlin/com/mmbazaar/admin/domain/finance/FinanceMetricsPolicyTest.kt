package com.mmbazaar.admin.domain.finance

import com.mmbazaar.admin.data.model.DashboardFinancialSummary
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
    fun separatesAppAndWebCustomerPayableTotalsAndExcludesRefundedOrders() {
        val metrics = FinanceMetricsPolicy.sourceMetrics(
            listOf(
                FinanceOrderSourceRecord("app", null, 500.0, 520.0, "delivered"),
                FinanceOrderSourceRecord("website", null, 800.0, 820.0, "completed"),
                FinanceOrderSourceRecord(null, "browser", 200.0, 220.0, "delivered"),
                FinanceOrderSourceRecord("app", null, 900.0, 900.0, "cancelled"),
                FinanceOrderSourceRecord("web", null, 1000.0, 1000.0, "delivered", "approved"),
                FinanceOrderSourceRecord(null, null, 150.0, 150.0, "delivered")
            )
        )

        assertEquals(2, metrics.appOrders)
        assertEquals(650.0, metrics.appSales, 0.0)
        assertEquals(2, metrics.webOrders)
        assertEquals(1000.0, metrics.webSales, 0.0)
    }

    @Test
    fun prefersPayableAmountAndUsesTotalAmountOnlyWhenPayableIsMissing() {
        val metrics = FinanceMetricsPolicy.sourceMetrics(
            listOf(
                FinanceOrderSourceRecord("app", null, 0.0, 300.0, "delivered"),
                FinanceOrderSourceRecord("web", null, null, 450.0, "delivered")
            )
        )

        assertEquals(0.0, metrics.appSales, 0.0)
        assertEquals(450.0, metrics.webSales, 0.0)
    }
}
