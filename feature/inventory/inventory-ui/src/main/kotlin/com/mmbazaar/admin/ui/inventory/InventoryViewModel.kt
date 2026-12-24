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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** Inventory feature owns its product selection and ledger commands. */
class InventoryViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: InventoryRepository =
        (app as? InventoryRepositoryProvider)?.inventoryRepository
            ?: error("Application must provide InventoryRepository")

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()
    private val hasLoadedFromNetwork = AtomicBoolean(false)

    private val _refreshError = MutableStateFlow<String?>(null)
    val refreshError: StateFlow<String?> = _refreshError.asStateFlow()

    init {
        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) { repository.readCachedProducts() }
            if (!hasLoadedFromNetwork.get() && _products.value.isEmpty() && cached.isNotEmpty()) {
                _products.value = cached
            }
        }
    }

    fun refreshProducts() = viewModelScope.launch {
        _refreshError.value = null
        safeFetch { repository.fetchProducts() }
            .onSuccess {
                hasLoadedFromNetwork.set(true)
                _products.value = it
            }
            .onFailure { _refreshError.value = it.message ?: "ইনভেন্টরি পণ্য লোড করা যায়নি।" }
    }

    suspend fun fetchSummary(): JsonObject =
        kotlinx.serialization.json.Json.parseToJsonElement(repository.fetchOwnInventorySummary()).jsonObject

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
