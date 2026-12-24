package com.mmbazaar.admin.domain.orders.filter

import com.mmbazaar.admin.domain.orders.model.Order
import java.util.Locale

/** Order list filtering, isolated from product catalog search. */
object OrderFilterPolicy {
    fun filterOrders(orders: List<Order>, query: String, status: String): List<Order> {
        val normalizedQuery = query.trim().lowercase(Locale.ROOT)
        val normalizedStatus = status.trim().lowercase(Locale.ROOT)
        return orders.filter { order ->
            (normalizedStatus == "all" || order.status.trim().lowercase(Locale.ROOT) == normalizedStatus) &&
                (normalizedQuery.isEmpty() ||
                    order.customer_name.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                    order.phone.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                    order.address.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                    order.id.lowercase(Locale.ROOT).contains(normalizedQuery))
        }
    }
}
