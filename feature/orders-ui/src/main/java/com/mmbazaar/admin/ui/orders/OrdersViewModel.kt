package com.mmbazaar.admin.ui.orders

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.filter.OrderFilterPolicy
import com.mmbazaar.admin.domain.orders.OrdersRepository
import com.mmbazaar.admin.ui.FeatureRepositoryOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject

@OptIn(FlowPreview::class)
class OrdersViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: OrdersRepository =
        (app as? FeatureRepositoryOwner)?.ordersRepository
            ?: error("Application must provide OrdersRepository")

    private val _orders = MutableStateFlow(repository.readCachedOrders())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    val orderSearchQuery = MutableStateFlow("")
    val orderStatusFilter = MutableStateFlow("all")

    val filteredOrders: StateFlow<List<Order>> = combine(
        orders,
        orderSearchQuery.debounce(200),
        orderStatusFilter
    ) { orderList, query, status ->
        OrderFilterPolicy.filterOrders(orderList, query, status)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), _orders.value)

    fun refreshOrders() = viewModelScope.launch {
        safeFetch { repository.fetchOrders() }.onSuccess { _orders.value = it }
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
