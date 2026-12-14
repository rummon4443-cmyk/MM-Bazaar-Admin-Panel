package com.mmbazaar.admin.domain.dashboard

import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.Product

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DashboardProjectionMapperTest {
    @Test
    fun customerInsightsCountRepeatDeliveredCustomersAndExcludeApprovedRefunds() {
        val orders = listOf(
            Order(user_id = "u1", customer_name = "Asha", total_amount = 100.0, status = "delivered"),
            Order(user_id = "u1", customer_name = "Asha", total_amount = 50.0, status = "completed"),
            Order(user_id = "u2", customer_name = "Rafi", total_amount = 900.0, status = "delivered"),
            Order(user_id = "u3", customer_name = "Refunded", total_amount = 500.0, status = "delivered", refund_status = "approved"),
            Order(user_id = "u4", customer_name = "Pending", total_amount = 700.0, status = "pending")
        )
        val result = DashboardCustomerInsightsMapper.map(orders, knownCustomerCount = 4)
        assertEquals(4, result.totalCustomers)
        assertEquals(1, result.repeatCustomers)
        assertEquals("Rafi", result.topCustomer?.name)
        assertEquals(900.0, result.topCustomer?.spend ?: 0.0, 0.0)
        assertEquals(1, result.topCustomer?.orderCount)
    }

    @Test
    fun customerInsightsHandleNoEligibleOrders() {
        val result = DashboardCustomerInsightsMapper.map(
            listOf(Order(user_id = "guest", status = "pending")), knownCustomerCount = 0
        )
        assertEquals(0, result.totalCustomers)
        assertEquals(0, result.repeatCustomers)
        assertNull(result.topCustomer)
    }

    @Test
    fun inventorySummarySeparatesStockAndKnownCost() {
        val result = DashboardInventorySummaryMapper.map(listOf(
            Product(stock = 0, purchase_price = 20.0),
            Product(stock = 3, purchase_price = 10.0),
            Product(stock = 8, purchase_price = 5.0),
            Product(stock = 2, purchase_price = 0.0)
        ))
        assertEquals(1, result.outOfStock)
        assertEquals(2, result.lowStock)
        assertEquals(13, result.availableUnits)
        assertEquals(70.0, result.knownCostValue, 0.0)
        assertEquals(1, result.missingCost)
    }

    @Test
    fun expenseRateIsSafeForZeroSalesAndNormalForPositiveSales() {
        assertEquals(0.0, DashboardFinanceMetricsPolicy.expenseRatePercent(50.0, 0.0), 0.0)
        assertEquals(12.5, DashboardFinanceMetricsPolicy.expenseRatePercent(125.0, 1000.0), 0.0)
    }
}
