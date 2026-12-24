package com.mmbazaar.admin.domain.inventory

import com.mmbazaar.admin.core.model.Product

/** Own-inventory purchase ledger and stock adjustment contract. */
interface InventoryRepository {
    fun readCachedProducts(): List<Product>
    suspend fun fetchProducts(): List<Product>
    suspend fun fetchOwnInventorySummary(): String
    suspend fun recordOwnProductPurchase(
        productId: String,
        quantity: Int,
        unitCost: Double,
        vendorName: String,
        invoiceRef: String,
        note: String
    )
    suspend fun adjustOwnProductStock(productId: String, quantityDelta: Int, reason: String)
}
