package com.mmbazaar.admin.domain.inventory

import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.model.Product
import kotlinx.serialization.json.JsonObject

/** Own-inventory purchase ledger and stock adjustment contract. */
interface InventoryRepository {
    fun readCachedProducts(): List<Product>
    suspend fun fetchProducts(): List<Product>
    fun readCachedProducts(): List<Product>
    suspend fun fetchProducts(): List<Product>
    suspend fun fetchOwnInventorySummary(): JsonObject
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
