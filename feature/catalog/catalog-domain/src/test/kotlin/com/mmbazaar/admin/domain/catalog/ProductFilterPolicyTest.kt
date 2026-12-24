package com.mmbazaar.admin.domain.catalog

import com.mmbazaar.admin.core.model.Product
import org.junit.Assert.assertEquals
import org.junit.Test

class ProductFilterPolicyTest {
    @Test
    fun filtersOwnProductsAndPreservesRemoteSearchRanking() {
        val products = listOf(
            Product(id = "own-2", title = "Cotton Shirt", supplier_id = "own"),
            Product(id = "supplier-1", title = "Cotton Shirt", supplier_id = "supplier")
        )
        val ownOnly = ProductFilterPolicy.filterProducts(
            products, emptyList(), "Cotton", ProductFilter.OWN,
            listOf("supplier-1", "own-2")
        )
        val rankedAll = ProductFilterPolicy.filterProducts(
            products, emptyList(), "Cotton", ProductFilter.ALL,
            listOf("supplier-1", "own-2")
        )
        assertEquals(listOf("own-2"), ownOnly.map { it.id })
        assertEquals(listOf("supplier-1", "own-2"), rankedAll.map { it.id })
    }
}
