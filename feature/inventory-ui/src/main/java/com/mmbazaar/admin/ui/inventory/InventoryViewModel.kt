package com.mmbazaar.admin.ui.inventory

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.domain.inventory.InventoryRepository
import com.mmbazaar.admin.domain.inventory.InventoryRepositoryProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject

/** Inventory feature owns its product selection and ledger commands. */
class InventoryViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: InventoryRepository =
        (app as? InventoryRepositoryProvider)?.inventoryRepository
            ?: error("Application must provide InventoryRepository")

    private val _products = MutableStateFlow(repository.readCachedProducts())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    fun refreshProducts() = viewModelScope.launch {
        safeFetch { repository.fetchProducts() }.onSuccess { _products.value = it }
    }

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

    private suspend fun <T> safeFetch(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }
}
