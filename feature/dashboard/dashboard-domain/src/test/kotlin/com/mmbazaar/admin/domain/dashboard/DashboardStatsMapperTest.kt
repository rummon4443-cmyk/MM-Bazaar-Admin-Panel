package com.mmbazaar.admin.domain.dashboard

import com.mmbazaar.admin.core.model.AppUser
import com.mmbazaar.admin.core.model.ChatThread
import com.mmbazaar.admin.core.model.DashboardFinancialSummary
import com.mmbazaar.admin.core.model.Order

import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardStatsMapperTest {

    @Test
    fun mapsFinancialTotalsWithoutRecalculatingThemInUiLayer() {
        val finance = DashboardFinancialSummary(
            total_sales = 1250.0,
            net_profit = 310.0,
            total_orders = 8,
            pending_orders = 2,
            supplier_due = 450.0,
            gross_profit = 500.0,
            total_expenses = 190.0
        )

        val result = DashboardStatsMapper.map(emptyList(), emptyList(), emptyList(), finance)

        assertEquals(1250.0, result.totalSales, 0.0)
        assertEquals(310.0, result.netProfit, 0.0)
        assertEquals(8, result.totalOrders)
        assertEquals(2, result.pendingOrders)
        assertEquals(450.0, result.supplierDue, 0.0)
        assertEquals(500.0, result.grossProfit, 0.0)
        assertEquals(190.0, result.totalExpenses, 0.0)
    }

    @Test
    fun ignoresCustomersWithoutAnyStableIdentity() {
        val users = listOf(AppUser(id = "", phone = ""))
        val orders = listOf(Order(user_id = "guest", phone = ""))
        val chats = listOf(ChatThread(user_id = "guest", phone = ""))

        val result = DashboardStatsMapper.map(users = users, orders = orders, chats = chats, finance = DashboardFinancialSummary())

        assertEquals(0, result.totalCustomers)
        assertEquals(0, result.blockedCustomers)
    }

    @Test
    fun deduplicatesCustomersAcrossUsersOrdersAndChats() {
        val users = listOf(
            AppUser(id = "user-1", phone = "01700000001"),
            AppUser(id = "", phone = "01700000002", is_blocked = true)
        )
        val orders = listOf(
            Order(user_id = "user-1", phone = "01700000001"),
            Order(user_id = "guest", phone = "01700000002"),
            Order(user_id = "guest", phone = "01700000003")
        )
        val chats = listOf(
            ChatThread(user_id = "user-1", phone = "01700000001"),
            ChatThread(user_id = "guest", phone = "01700000003"),
            ChatThread(user_id = "", phone = "01700000004")
        )

        val result = DashboardStatsMapper.map(orders, users, chats, DashboardFinancialSummary())

        assertEquals(4, result.totalCustomers)
        assertEquals(1, result.blockedCustomers)
    }
}
