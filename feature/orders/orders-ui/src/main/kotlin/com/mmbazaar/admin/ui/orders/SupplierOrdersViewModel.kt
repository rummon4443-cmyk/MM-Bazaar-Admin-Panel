package com.mmbazaar.admin.ui.orders

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.domain.orders.OrdersRepositoryProvider
import com.mmbazaar.admin.domain.orders.model.Order
import com.mmbazaar.admin.domain.orders.model.OrderProduct
import com.mmbazaar.admin.domain.orders.usecase.GetOrders
import com.mmbazaar.admin.domain.orders.usecase.GetOrderProducts
import com.mmbazaar.admin.domain.orders.usecase.GetSupplierFulfillment
import com.mmbazaar.admin.domain.orders.usecase.SaveSupplierFulfillment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** Supplier fulfillment screen owns its order/product context and mutation lifecycle. */
class SupplierOrdersViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? OrdersRepositoryProvider)?.ordersRepository
        ?: error("Application must provide OrdersRepository")
    private val getOrders = GetOrders(repository)
    private val getProducts = GetOrderProducts(repository)
    private val getFulfillment = GetSupplierFulfillment(repository)
    private val saveFulfillment = SaveSupplierFulfillment(repository)

    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders = _orders.asStateFlow()
    private val _products = MutableStateFlow<List<OrderProduct>>(emptyList())
    val products = _products.asStateFlow()
    private val _toastEvent = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 1)
    val toastEvent = _toastEvent.asSharedFlow()

    fun refreshSupplierContext() = viewModelScope.launch {
        try {
            val orderRows = getOrders()
            val productRows = getProducts()
            _orders.value = orderRows
            _products.value = productRows
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            emitMessage("সাপ্লায়ার অর্ডার লোড হয়নি: ${error.message ?: "অজানা সমস্যা"}", true)
        }
    }

    suspend fun fetchSupplierFulfillment(orderId: String): JsonObject =
        Json.parseToJsonElement(getFulfillment(orderId)).jsonObject

    fun saveSupplierFulfillment(
        orderId: String,
        supplierOrderId: String,
        status: String,
        courier: String,
        trackingId: String,
        note: String
    ) = viewModelScope.launch {
        try {
            saveFulfillment(orderId, supplierOrderId, status, courier, trackingId, note)
            refreshSupplierContext().join()
            emitMessage("সাপ্লায়ার fulfillment তথ্য সেভ হয়েছে")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            emitMessage("সাপ্লায়ার fulfillment সেভ হয়নি: ${error.message ?: "অজানা সমস্যা"}", true)
        }
    }

    private fun emitMessage(message: String, isError: Boolean = false) {
        _toastEvent.tryEmit(message to isError)
    }
}
