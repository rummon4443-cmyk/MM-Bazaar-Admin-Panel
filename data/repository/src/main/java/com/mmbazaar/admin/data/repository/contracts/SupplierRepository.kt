package com.mmbazaar.admin.data.repository.contracts

import android.graphics.Bitmap
import com.mmbazaar.admin.data.model.*
import kotlinx.serialization.json.JsonObject

interface SupplierRepository {
    suspend fun fetchSuppliers(): List<Supplier>
    suspend fun saveSupplier(id: String?, payload: JsonObject)
    suspend fun deleteSupplier(id: String)
    suspend fun fetchSupplierSettlement(supplierId: String): JsonObject
    suspend fun recordSupplierCod(supplierId: String, orderId: String, supplierOrderRef: String, collected: Double, productCost: Double, deliveryCost: Double, otherDeductions: Double, note: String)
    suspend fun recordSupplierAdjustment(supplierId: String, deltaAmount: Double, orderId: String, reason: String)
    suspend fun recordSupplierRemittance(supplierId: String, amount: Double, method: String, transactionRef: String, note: String)
    suspend fun paySupplier(supplier: Supplier, amount: Double, note: String)
    suspend fun resetSupplierBalance(id: String)
    suspend fun fetchResellhatSyncRuns(): List<ResellhatSyncRun>
    suspend fun fetchResellhatSyncEvents(runId: String): List<ResellhatSyncEvent>
    suspend fun triggerResellhatSync(mode: String = "full"): JsonObject
    suspend fun backfillResellhatImageBatch(cursor: String?, limit: Int = 20): JsonObject
}
