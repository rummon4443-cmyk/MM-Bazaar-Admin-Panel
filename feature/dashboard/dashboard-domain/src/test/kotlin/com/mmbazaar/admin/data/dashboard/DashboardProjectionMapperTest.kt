package com.mmbazaar.admin.data.dashboard

import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.Product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DashboardProjectionMapperTest {
    @Test fun customerInsightsExcludeApprovedRefundsAndAggregateRepeatCustomers() {
        val orders = listOf(
            Order(id = "1", user_id = "u1", status = "delivered", total_amount = 100.0, customer_name = "A"),
            Order(id = "2", user_id = "u1", status = "completed", total_amount = 50.0, customer_name = "A"),
            Order(id = "3", user_id = "u2", status = "delivered", refund_status = "approved", total_amount = 900.0)
        )
        val result = DashboardCustomerInsightsMapper.map(orders, 1)
        assertEquals(1, result.totalCustomers)
        assertEquals(1, result.repeatCustomers)
        assertEquals("A", result.topCustomer?.name)
        assertEquals(150.0, result.topCustomer?.spend ?: 0.0, 0.0)
    }
    @Test fun customerInsightsReturnNoTopCustomerWithoutVerifiedDelivery() {
        val result = DashboardCustomerInsightsMapper.map(listOf(Order(status = "pending")), 3)
        assertEquals(3, result.totalCustomers)
        assertEquals(0, result.repeatCustomers)
        assertNull(result.topCustomer)
    }
    @Test fun inventorySummarySeparatesMissingCostAndClampsNegativeStock() {
        val result = DashboardInventorySummaryMapper.map(listOf(Product(stock = -2, purchase_price = 10.0), Product(stock = 3, purchase_price = 5.0), Product(stock = 6, purchase_price = 0.0)))
        assertEquals(1, result.outOfStock)
        assertEquals(1, result.lowStock)
        assertEquals(9, result.availableUnits)
        assertEquals(15.0, result.knownCostValue, 0.0)
        assertEquals(1, result.missingCost)
    }
    @Test fun expenseRateIsZeroWhenSalesAreNotPositive() {
        assertEquals(0.0, DashboardFinanceMetricsPolicy.expenseRatePercent(10.0, 0.0), 0.0)
        assertEquals(0.0, DashboardFinanceMetricsPolicy.expenseRatePercent(10.0, -1.0), 0.0)
        assertEquals(12.5, DashboardFinanceMetricsPolicy.expenseRatePercent(25.0, 200.0), 0.0)
    }
}
