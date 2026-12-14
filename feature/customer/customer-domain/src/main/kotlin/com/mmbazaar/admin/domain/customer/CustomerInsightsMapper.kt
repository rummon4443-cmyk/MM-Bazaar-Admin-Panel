package com.mmbazaar.admin.domain.customer

import com.mmbazaar.admin.data.model.Order

/** Builds customer intelligence from delivered, non-approved-refund orders. */
object CustomerInsightsMapper {
    data class TopCustomer(val name: String, val spend: Double, val orderCount: Int)
    data class Insights(val totalCustomers: Int, val repeatCustomers: Int, val topCustomer: TopCustomer?)

    fun map(orders: List<Order>, knownCustomerCount: Int): Insights {
        val customerOrders = orders.filter {
            it.status in listOf("delivered", "completed") && it.refund_status != "approved"
        }.groupBy { order ->
            order.user_id.takeIf { it.isNotBlank() && it != "guest" }
                ?: order.phone.takeIf { it.isNotBlank() }
                ?: "order-${order.id}"
        }
        val repeatCustomers = customerOrders.values.count { it.size > 1 }
        val topCustomer = customerOrders.values.map { customerOrderList ->
            val first = customerOrderList.first()
            TopCustomer(
                name = first.customer_name.ifBlank { "কাস্টমার" },
                spend = customerOrderList.sumOf { it.total_amount },
                orderCount = customerOrderList.size
            )
        }.filter { it.spend > 0.0 }.maxByOrNull { it.spend }

        return Insights(
            totalCustomers = maxOf(knownCustomerCount, customerOrders.size),
            repeatCustomers = repeatCustomers,
            topCustomer = topCustomer
        )
    }
}
