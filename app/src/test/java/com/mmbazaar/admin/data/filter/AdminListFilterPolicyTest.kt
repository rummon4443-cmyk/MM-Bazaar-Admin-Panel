package com.mmbazaar.admin.data.filter

import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.Product
import org.junit.Assert.assertEquals
import org.junit.Test

class AdminListFilterPolicyTest {

    @Test
    fun filtersOrdersByStatusAndCustomerSearch() {
        val orders = listOf(
            Order(id = "order-1", customer_name = "Mahadi", status = "pending"),
            Order(id = "order-2", customer_name = "Rahim", status = "delivered"),
            Order(id = "order-3", customer_name = "Mahadi", status = "delivered")
        )

        val result = AdminListFilterPolicy.filterOrders(orders, " mahadi ", "delivered")

        assertEquals(listOf("order-3"), result.map { it.id })
    }

    @Test
    fun filtersOwnProductsAndPreservesRemoteSearchRanking() {
        val products = listOf(
            Product(id = "own-2", title = "Cotton Shirt", supplier_id = "own"),
            Product(id = "supplier-1", title = "Cotton Shirt", supplier_id = "supplier")
        )

        val ownOnly = AdminListFilterPolicy.filterProducts(
            products, emptyList(), "Cotton", ProductFilter.OWN,
            listOf("supplier-1", "own-2")
        )
        val rankedAll = AdminListFilterPolicy.filterProducts(
            products, emptyList(), "Cotton", ProductFilter.ALL,
            listOf("supplier-1", "own-2")
        )

        assertEquals(listOf("own-2"), ownOnly.map { it.id })
        assertEquals(listOf("supplier-1", "own-2"), rankedAll.map { it.id })
    }
}
