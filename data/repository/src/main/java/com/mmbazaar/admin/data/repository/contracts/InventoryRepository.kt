package com.mmbazaar.admin.data.repository.contracts

import android.graphics.Bitmap
import com.mmbazaar.admin.data.model.*
import kotlinx.serialization.json.JsonObject

interface InventoryRepository {
    suspend fun fetchOwnInventorySummary(): JsonObject
    suspend fun recordOwnProductPurchase(productId: String, quantity: Int, unitCost: Double, vendorName: String, invoiceRef: String, note: String)
    suspend fun adjustOwnProductStock(productId: String, quantityDelta: Int, reason: String)
}
