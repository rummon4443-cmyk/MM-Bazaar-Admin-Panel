package com.mmbazaar.admin.ui.inventory

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.data.repository.AdminRepository
import com.mmbazaar.admin.data.repository.LegacyInventoryRepository
import com.mmbazaar.admin.data.repository.contracts.InventoryRepository
import kotlinx.serialization.json.JsonObject

/**
 * Own-inventory presentation state boundary.
 *
 * The legacy adapter keeps backend behavior unchanged while this feature is migrated
 * away from the application-wide AdminViewModel and AdminRepository.
 */
class InventoryViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: InventoryRepository = LegacyInventoryRepository(
        AdminRepository(SupabaseClient(app))
    )

    suspend fun fetchSummary(): JsonObject = repository.fetchOwnInventorySummary()

    suspend fun recordPurchase(
        productId: String,
        quantity: Int,
        unitCost: Double,
        vendorName: String,
        invoiceRef: String,
        note: String
    ) = repository.recordOwnProductPurchase(
        productId, quantity, unitCost, vendorName, invoiceRef, note
    )

    suspend fun adjustStock(productId: String, quantityDelta: Int, reason: String) =
        repository.adjustOwnProductStock(productId, quantityDelta, reason)
}
