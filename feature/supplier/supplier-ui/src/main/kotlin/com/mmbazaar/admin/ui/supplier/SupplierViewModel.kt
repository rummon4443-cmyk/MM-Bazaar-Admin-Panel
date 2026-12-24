package com.mmbazaar.admin.ui.supplier

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.model.ResellhatSyncEvent
import com.mmbazaar.admin.data.model.ResellhatSyncRun
import com.mmbazaar.admin.data.model.Supplier
import com.mmbazaar.admin.domain.supplier.SupplierRepository
import com.mmbazaar.admin.domain.supplier.SupplierRepositoryProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.jsonObject

/** Supplier feature state and commands; no shared AdminViewModel dependency. */
class SupplierViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: SupplierRepository =
        (app as? SupplierRepositoryProvider)?.supplierRepository
            ?: error("Application must provide SupplierRepository")

    private val _suppliers = MutableStateFlow<List<Supplier>>(emptyList())
    val suppliers: StateFlow<List<Supplier>> = _suppliers.asStateFlow()

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    private val _syncRuns = MutableStateFlow<List<ResellhatSyncRun>>(emptyList())
    val syncRuns: StateFlow<List<ResellhatSyncRun>> = _syncRuns.asStateFlow()

    private val _syncEvents = MutableStateFlow<List<ResellhatSyncEvent>>(emptyList())
    val syncEvents: StateFlow<List<ResellhatSyncEvent>> = _syncEvents.asStateFlow()

    val selectedRunId = MutableStateFlow("")

    private val _toastEvent = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 1)
    val toastEvent = _toastEvent.asSharedFlow()

    fun refreshSupplierList() = viewModelScope.launch {
        safeFetch { repository.fetchSuppliers() }.onSuccess { _suppliers.value = it }
    }

    /** Loads only supplier-owned catalog rows; does not refresh orders or settlement data. */
    fun refreshSupplierProducts() = viewModelScope.launch {
        safeFetch { repository.fetchSupplierProducts() }
            .onSuccess { _products.value = it }
            .onFailure { showMsg("সাপ্লায়ার পণ্য লোড হয়নি: ${it.message}", true) }
    }

    fun refreshSupplierDashboard() = viewModelScope.launch {
        val suppliersRequest = async { safeFetch { repository.fetchSuppliers() } }
        val productsRequest = async { safeFetch { repository.fetchSupplierProducts() } }
        val ordersRequest = async { safeFetch { repository.fetchSupplierOrders() } }
        val runsRequest = async { safeFetch { repository.fetchResellhatSyncRuns() } }

        suppliersRequest.await().onSuccess { _suppliers.value = it }
        productsRequest.await().onSuccess { _products.value = it }
        ordersRequest.await().onSuccess { _orders.value = it }
        runsRequest.await().onSuccess { runs ->
            _syncRuns.value = runs
            if (selectedRunId.value.isBlank()) selectedRunId.value = runs.firstOrNull()?.id.orEmpty()
            if (selectedRunId.value.isNotBlank()) refreshSyncEvents().join()
        }
    }

    fun refreshSyncEvents() = viewModelScope.launch {
        val runId = selectedRunId.value
        if (runId.isBlank()) {
            _syncEvents.value = emptyList()
            return@launch
        }
        safeFetch { repository.fetchResellhatSyncEvents(runId) }
            .onSuccess { _syncEvents.value = it }
    }

    fun showMsg(message: String, isError: Boolean = false) = viewModelScope.launch {
        _toastEvent.emit(message to isError)
    }

    fun runTask(
        successMessage: String,
        vararg tablesToRefresh: String,
        block: suspend () -> Unit
    ) = viewModelScope.launch {
        try {
            block()
            if (tablesToRefresh.isNotEmpty()) refreshSupplierDashboard().join()
            showMsg(successMessage)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            showMsg("ব্যর্থ: ${error.message}", true)
        }
    }

    suspend fun triggerSync(): kotlinx.serialization.json.JsonObject =
        kotlinx.serialization.json.Json.parseToJsonElement(repository.triggerResellhatSync("full")).jsonObject

    suspend fun backfillImages(cursor: String?, limit: Int = 20): kotlinx.serialization.json.JsonObject =
        kotlinx.serialization.json.Json.parseToJsonElement(repository.backfillResellhatImageBatch(cursor, limit)).jsonObject

    suspend fun loadSettlement(supplierId: String): kotlinx.serialization.json.JsonObject =
        kotlinx.serialization.json.Json.parseToJsonElement(repository.fetchSupplierSettlement(supplierId)).jsonObject

    suspend fun saveSupplier(id: String?, payload: kotlinx.serialization.json.JsonObject) =
        repository.saveSupplier(id, payload.toString())

    suspend fun deleteSupplier(id: String) = repository.deleteSupplier(id)
    suspend fun resetBalance(id: String) = repository.resetSupplierBalance(id)
    suspend fun recordAdjustment(supplierId: String, deltaAmount: Double, orderId: String, reason: String) =
        repository.recordSupplierAdjustment(supplierId, deltaAmount, orderId, reason)

    suspend fun recordCod(
        supplierId: String, orderId: String, supplierOrderRef: String,
        collected: Double, productCost: Double, deliveryCost: Double,
        otherDeductions: Double, note: String
    ) = repository.recordSupplierCod(
        supplierId, orderId, supplierOrderRef, collected, productCost,
        deliveryCost, otherDeductions, note
    )

    suspend fun recordRemittance(
        supplierId: String, amount: Double, method: String, transactionRef: String, note: String
    ) = repository.recordSupplierRemittance(supplierId, amount, method, transactionRef, note)

    private suspend fun <T> safeFetch(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }
}
