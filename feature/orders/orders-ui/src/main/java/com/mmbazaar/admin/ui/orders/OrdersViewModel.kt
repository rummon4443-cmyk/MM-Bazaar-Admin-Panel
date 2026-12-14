package com.mmbazaar.admin.ui.orders

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.GlobalSettings
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.model.Supplier
import com.mmbazaar.admin.data.filter.OrderFilterPolicy
import com.mmbazaar.admin.domain.orders.OrdersRepository
import com.mmbazaar.admin.domain.orders.OrdersRepositoryProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject

@OptIn(FlowPreview::class)
class OrdersViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: OrdersRepository =
        (app as? OrdersRepositoryProvider)?.ordersRepository
            ?: error("Application must provide OrdersRepository")

    private val _orders = MutableStateFlow(repository.readCachedOrders())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _suppliers = MutableStateFlow<List<Supplier>>(emptyList())
    val suppliers: StateFlow<List<Supplier>> = _suppliers.asStateFlow()

    private val _settings = MutableStateFlow(GlobalSettings())
    val settings: StateFlow<GlobalSettings> = _settings.asStateFlow()

    val orderSearchQuery = MutableStateFlow("")
    val orderStatusFilter = MutableStateFlow("all")

    private val _toastEvent = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 1)
    val toastEvent = _toastEvent.asSharedFlow()

    val filteredOrders: StateFlow<List<Order>> = combine(
        orders,
        orderSearchQuery.debounce(200),
        orderStatusFilter
    ) { orderList, query, status ->
        OrderFilterPolicy.filterOrders(orderList, query, status)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), _orders.value)

    fun refreshOrdersContext() = viewModelScope.launch {
        val ordersRequest = async { safeFetch { repository.fetchOrders() } }
        val productsRequest = async { safeFetch { repository.fetchOrderProducts() } }
        val suppliersRequest = async { safeFetch { repository.fetchOrderSuppliers() } }
        val settingsRequest = async { safeFetch { repository.fetchOrderSettings() } }
        ordersRequest.await().onSuccess { _orders.value = it }
        productsRequest.await().onSuccess { _products.value = it }
        suppliersRequest.await().onSuccess { _suppliers.value = it }
        settingsRequest.await().onSuccess { _settings.value = it }
    }

    fun refreshOrders() = refreshContextTable("orders")

    fun refreshContextTable(table: String) = viewModelScope.launch {
        when (table) {
            "orders" -> safeFetch { repository.fetchOrders() }.onSuccess { _orders.value = it }
            "products" -> safeFetch { repository.fetchOrderProducts() }.onSuccess { _products.value = it }
            "suppliers" -> safeFetch { repository.fetchOrderSuppliers() }.onSuccess { _suppliers.value = it }
            "settings" -> safeFetch { repository.fetchOrderSettings() }.onSuccess { _settings.value = it }
        }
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
            tablesToRefresh.filter { it != "orders" }.distinct().forEach {
                refreshContextTable(it).join()
            }
            showMsg(successMessage)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            showMsg("ব্যর্থ: ${error.message}", true)
        }
    }

    suspend fun saveOrderNote(orderId: String, note: String, refresh: Boolean = true) {
        repository.saveOrderNote(orderId, note)
        if (refresh) refreshOrders().join()
    }

    suspend fun updateOrderStatus(orderId: String, status: String, refresh: Boolean = true) {
        repository.updateOrderStatus(orderId, status)
        if (refresh) refreshOrders().join()
    }

    suspend fun deleteFullOrder(order: Order, refresh: Boolean = true) {
        repository.deleteFullOrder(order)
        if (refresh) refreshOrders().join()
    }

    suspend fun handleRefund(order: Order, status: String, refresh: Boolean = true) {
        repository.handleRefund(order, status)
        if (refresh) refreshOrders().join()
    }

    suspend fun fetchSupplierFulfillment(orderId: String): JsonObject =
        repository.fetchSupplierFulfillment(orderId)

    suspend fun saveSupplierFulfillment(
        orderId: String,
        supplierOrderId: String,
        status: String,
        courier: String,
        trackingId: String,
        note: String,
        refresh: Boolean = true
    ) {
        repository.saveSupplierFulfillment(
            orderId, supplierOrderId, status, courier, trackingId, note
        )
        if (refresh) refreshOrders().join()
    }

    suspend fun dispatchCourier(
        order: Order,
        service: String,
        trackingId: String,
        refresh: Boolean = true
    ) {
        repository.dispatchCourier(order, service, trackingId)
        if (refresh) refreshOrders().join()
    }

    private suspend fun <T> safeFetch(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }
}
