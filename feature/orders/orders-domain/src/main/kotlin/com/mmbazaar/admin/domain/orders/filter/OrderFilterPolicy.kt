package com.mmbazaar.admin.domain.orders.filter

import com.mmbazaar.admin.core.model.Order

/** Order list filtering, isolated from product catalog search. */
object OrderFilterPolicy {
    fun filterOrders(orders: List<Order>, query: String, status: String): List<Order> {
        val normalizedQuery = query.trim().lowercase()
        return orders.filter { order ->
            (status == "all" || order.status == status) &&
                (normalizedQuery.isEmpty() ||
                    order.customer_name.lowercase().contains(normalizedQuery) ||
                    order.phone.lowercase().contains(normalizedQuery) ||
                    order.address.lowercase().contains(normalizedQuery) ||
                    order.id.lowercase().contains(normalizedQuery))
        }
    }
}
