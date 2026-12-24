package com.mmbazaar.admin.domain.dashboard

import com.mmbazaar.admin.core.model.AppUser
import com.mmbazaar.admin.core.model.ChatThread
import com.mmbazaar.admin.core.model.DashboardFinancialSummary
import com.mmbazaar.admin.core.model.DashboardStats
import com.mmbazaar.admin.core.model.Order

/**
 * Pure dashboard projection. Kept outside Android UI/ViewModel code so it can
 * be tested independently and reused without coupling features together.
 */
object DashboardStatsMapper {

    fun map(
        orders: List<Order>,
        users: List<AppUser>,
        chats: List<ChatThread>,
        finance: DashboardFinancialSummary
    ): DashboardStats {
        val uniqueCustomers = buildSet {
            users.forEach { user ->
                user.id.ifBlank { user.phone }
                    .takeIf { it.isNotBlank() }
                    ?.let(::add)
            }
            orders.forEach { order ->
                if (order.user_id != "guest" && order.user_id.isNotBlank()) {
                    add(order.user_id)
                } else if (order.phone.isNotBlank()) {
                    add(order.phone)
                }
            }
            chats.forEach { chat ->
                val customerKey = chat.user_id.takeIf { it.isNotBlank() && it != "guest" }
                    ?: chat.phone.takeIf { it.isNotBlank() }
                if (customerKey != null) add(customerKey)
            }
        }

        return DashboardStats(
            totalSales = finance.total_sales,
            totalOrders = finance.total_orders,
            netProfit = finance.net_profit,
            pendingOrders = finance.pending_orders,
            totalExpenses = finance.total_expenses,
            supplierDue = finance.supplier_due,
            totalCustomers = uniqueCustomers.size,
            blockedCustomers = users.count { it.is_blocked },
            todayOrders = finance.today_orders,
            todaySales = finance.today_sales,
            otherExpensesTotal = finance.other_expenses_total,
            deliveredOrders = finance.delivered_orders,
            cancelledOrders = finance.cancelled_orders,
            refundedOrders = finance.refunded_orders,
            ownSales = finance.own_sales,
            ownCogs = finance.own_cogs,
            supplierCollected = finance.supplier_collected,
            supplierProductCost = finance.supplier_product_cost,
            supplierDeliveryCost = finance.supplier_delivery_cost,
            supplierOtherDeductions = finance.supplier_other_deductions,
            supplierRemitted = finance.supplier_remitted,
            supplierAdjustments = finance.supplier_adjustments,
            grossProfit = finance.gross_profit,
            monthOrders = finance.month_orders,
            monthSales = finance.month_sales
        )
    }
}
