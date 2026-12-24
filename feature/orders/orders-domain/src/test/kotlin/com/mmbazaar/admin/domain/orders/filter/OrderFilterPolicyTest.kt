package com.mmbazaar.admin.domain.orders.filter

import com.mmbazaar.admin.domain.orders.model.Order
import org.junit.Assert.assertEquals
import org.junit.Test

class OrderFilterPolicyTest {
    @Test
    fun filtersOrdersByStatusAndCustomerSearch() {
        val orders = listOf(
            Order(id = "order-1", customer_name = "Mahadi", status = "pending"),
            Order(id = "order-2", customer_name = "Rahim", status = "delivered"),
            Order(id = "order-3", customer_name = "Mahadi", status = "delivered")
        )
        val result = OrderFilterPolicy.filterOrders(orders, " mahadi ", "delivered")
        assertEquals(listOf("order-3"), result.map { it.id })
    }
}
