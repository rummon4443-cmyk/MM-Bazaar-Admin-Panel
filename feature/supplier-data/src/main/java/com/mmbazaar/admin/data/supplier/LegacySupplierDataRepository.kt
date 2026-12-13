package com.mmbazaar.admin.data.supplier

import com.mmbazaar.admin.data.model.ResellhatSyncEvent
import com.mmbazaar.admin.data.model.ResellhatSyncRun
import com.mmbazaar.admin.data.model.Supplier
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.data.repository.AdminRepository
import com.mmbazaar.admin.data.repository.LegacySupplierRepository
import com.mmbazaar.admin.domain.supplier.SupplierRepository
import kotlinx.serialization.json.JsonObject

/** Transitional feature adapter pending direct supplier Supabase extraction. */
class LegacySupplierDataRepository(client: SupabaseClient) : SupplierRepository {
    private val delegate = LegacySupplierRepository(AdminRepository(client))

    override suspend fun fetchSuppliers(): List<Supplier> = delegate.fetchSuppliers()
    override suspend fun saveSupplier(id: String?, payload: JsonObject) = delegate.saveSupplier(id, payload)
    override suspend fun deleteSupplier(id: String) = delegate.deleteSupplier(id)
    override suspend fun fetchSupplierSettlement(supplierId: String): JsonObject =
        delegate.fetchSupplierSettlement(supplierId)
    override suspend fun recordSupplierCod(
        supplierId: String, orderId: String, supplierOrderRef: String,
        collected: Double, productCost: Double, deliveryCost: Double,
        otherDeductions: Double, note: String
    ) = delegate.recordSupplierCod(
        supplierId, orderId, supplierOrderRef, collected, productCost,
        deliveryCost, otherDeductions, note
    )
    override suspend fun recordSupplierAdjustment(
        supplierId: String, deltaAmount: Double, orderId: String, reason: String
    ) = delegate.recordSupplierAdjustment(supplierId, deltaAmount, orderId, reason)
    override suspend fun recordSupplierRemittance(
        supplierId: String, amount: Double, method: String, transactionRef: String, note: String
    ) = delegate.recordSupplierRemittance(supplierId, amount, method, transactionRef, note)
    override suspend fun paySupplier(supplier: Supplier, amount: Double, note: String) =
        delegate.paySupplier(supplier, amount, note)
    override suspend fun resetSupplierBalance(id: String) = delegate.resetSupplierBalance(id)
    override suspend fun fetchResellhatSyncRuns(): List<ResellhatSyncRun> = delegate.fetchResellhatSyncRuns()
    override suspend fun fetchResellhatSyncEvents(runId: String): List<ResellhatSyncEvent> =
        delegate.fetchResellhatSyncEvents(runId)
    override suspend fun triggerResellhatSync(mode: String): JsonObject =
        delegate.triggerResellhatSync(mode)
    override suspend fun backfillResellhatImageBatch(cursor: String?, limit: Int): JsonObject =
        delegate.backfillResellhatImageBatch(cursor, limit)
}
