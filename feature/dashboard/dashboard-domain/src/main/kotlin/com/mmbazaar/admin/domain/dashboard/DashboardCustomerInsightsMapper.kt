package com.mmbazaar.admin.domain.dashboard

import com.mmbazaar.admin.data.model.Order

data class DashboardTopCustomer(
    val name: String,
    val spend: Double,
    val orderCount: Int
)

data class DashboardCustomerInsights(
    val totalCustomers: Int,
    val repeatCustomers: Int,
    val topCustomer: DashboardTopCustomer?
)

/** Read-only customer insights based on delivered, non-approved-refund orders only. */
object DashboardCustomerInsightsMapper {
    private data class CustomerSpend(val name: String, val spend: Double, val orderCount: Int)

    fun map(orders: List<Order>, knownCustomerCount: Int): DashboardCustomerInsights {
        val deliveredOrders = orders.filter {
            it.status in setOf("delivered", "completed") && it.refund_status != "approved"
        }
        val grouped = deliveredOrders.mapNotNull { order ->
            val key = order.user_id
                .takeIf { it.isNotBlank() && it != "guest" }
                ?: order.phone.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            key to order
        }.groupBy({ it.first }, { it.second })

        val customers = grouped.map { (_, customerOrders) ->
            CustomerSpend(
                name = customerOrders.firstNotNullOfOrNull { it.customer_name.takeIf(String::isNotBlank) }
                    ?: "Customer",
                spend = customerOrders.sumOf { it.total_amount.coerceAtLeast(0.0) },
                orderCount = customerOrders.size
            )
        }
        val top = customers.maxWithOrNull(
            compareBy<CustomerSpend> { it.spend }.thenBy { it.orderCount }.thenBy { it.name }
        )
        return DashboardCustomerInsights(
            totalCustomers = knownCustomerCount.coerceAtLeast(grouped.size),
            repeatCustomers = customers.count { it.orderCount > 1 },
            topCustomer = top?.let { DashboardTopCustomer(it.name, it.spend, it.orderCount) }
        )
    }
}
