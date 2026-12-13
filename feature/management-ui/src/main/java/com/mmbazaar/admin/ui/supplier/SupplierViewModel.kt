package com.mmbazaar.admin.ui.supplier

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.data.repository.AdminRepository
import com.mmbazaar.admin.data.repository.LegacySupplierRepository
import com.mmbazaar.admin.data.repository.contracts.SupplierRepository
import kotlinx.serialization.json.JsonObject

/**
 * Supplier feature's command boundary. Supplier screens can use this ViewModel
 * for supplier-owned backend operations without calling the global repository.
 */
class SupplierViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: SupplierRepository = LegacySupplierRepository(
        AdminRepository(SupabaseClient(app))
    )

    suspend fun triggerSync(): JsonObject = repository.triggerResellhatSync("full")

    suspend fun backfillImages(cursor: String?, limit: Int = 20): JsonObject =
        repository.backfillResellhatImageBatch(cursor, limit)

    suspend fun loadSettlement(supplierId: String): JsonObject = repository.fetchSupplierSettlement(supplierId)
    suspend fun saveSupplier(id: String?, payload: JsonObject) = repository.saveSupplier(id, payload)
    suspend fun deleteSupplier(id: String) = repository.deleteSupplier(id)
    suspend fun resetBalance(id: String) = repository.resetSupplierBalance(id)
    suspend fun recordAdjustment(supplierId: String, deltaAmount: Double, orderId: String, reason: String) =
        repository.recordSupplierAdjustment(supplierId, deltaAmount, orderId, reason)
    suspend fun recordCod(supplierId: String, orderId: String, supplierOrderRef: String, collected: Double, productCost: Double, deliveryCost: Double, otherDeductions: Double, note: String) =
        repository.recordSupplierCod(supplierId, orderId, supplierOrderRef, collected, productCost, deliveryCost, otherDeductions, note)
    suspend fun recordRemittance(supplierId: String, amount: Double, method: String, transactionRef: String, note: String) =
        repository.recordSupplierRemittance(supplierId, amount, method, transactionRef, note)
}
