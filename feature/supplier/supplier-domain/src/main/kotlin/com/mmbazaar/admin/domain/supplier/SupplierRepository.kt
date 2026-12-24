package com.mmbazaar.admin.domain.supplier

import com.mmbazaar.admin.core.contracts.SupplierDirectory
import com.mmbazaar.admin.core.contracts.SupplierSyncDirectory
import com.mmbazaar.admin.core.model.Order
import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.core.model.ResellhatSyncEvent
import com.mmbazaar.admin.core.model.ResellhatSyncRun
import com.mmbazaar.admin.core.model.Supplier

/** Feature-owned supplier, settlement and fulfillment repository contract. */
interface SupplierRepository : SupplierDirectory, SupplierSyncDirectory {
    override suspend fun fetchSuppliers(): List<Supplier>
    suspend fun fetchSupplierProducts(): List<Product>
    suspend fun fetchSupplierOrders(): List<Order>
    suspend fun saveSupplier(id: String?, payload: String)
    suspend fun deleteSupplier(id: String)
    suspend fun fetchSupplierSettlement(supplierId: String): String
    suspend fun recordSupplierCod(supplierId: String, orderId: String, supplierOrderRef: String, collected: Double, productCost: Double, deliveryCost: Double, otherDeductions: Double, note: String)
    suspend fun recordSupplierAdjustment(supplierId: String, deltaAmount: Double, orderId: String, reason: String)
    suspend fun recordSupplierRemittance(supplierId: String, amount: Double, method: String, transactionRef: String, note: String)
    suspend fun paySupplier(supplier: Supplier, amount: Double, note: String)
    suspend fun resetSupplierBalance(id: String)
    override suspend fun fetchResellhatSyncRuns(): List<ResellhatSyncRun>
    suspend fun fetchResellhatSyncEvents(runId: String): List<ResellhatSyncEvent>
    suspend fun triggerResellhatSync(mode: String = "full"): String
    suspend fun backfillResellhatImageBatch(cursor: String?, limit: Int = 20): String
}
