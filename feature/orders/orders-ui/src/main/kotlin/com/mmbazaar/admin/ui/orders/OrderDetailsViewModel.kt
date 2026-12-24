package com.mmbazaar.admin.ui.orders

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.domain.orders.OrdersRepositoryProvider
import com.mmbazaar.admin.domain.orders.model.Order
import com.mmbazaar.admin.domain.orders.model.OrderStoreSettings
import com.mmbazaar.admin.domain.orders.usecase.GetOrders
import com.mmbazaar.admin.domain.orders.usecase.GetOrderStoreSettings
import com.mmbazaar.admin.domain.orders.usecase.GetOrderProducts
import com.mmbazaar.admin.domain.orders.usecase.GetOrderSuppliers
import com.mmbazaar.admin.domain.orders.usecase.SaveOrderNote
import com.mmbazaar.admin.domain.orders.usecase.UpdateOrderStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

/** Order details owns its invoice context, notes and terminal status actions. */
class OrderDetailsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? OrdersRepositoryProvider)?.ordersRepository
        ?: error("Application must provide OrdersRepository")
    private val getOrders = GetOrders(repository)
    private val getSettings = GetOrderStoreSettings(repository)
    private val getProducts = GetOrderProducts(repository)
    private val getSuppliers = GetOrderSuppliers(repository)
    private val saveNote = SaveOrderNote(repository)
    private val updateStatus = UpdateOrderStatus(repository)

    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders = _orders.asStateFlow()
    private val _settings = MutableStateFlow(OrderStoreSettings())
    val settings = _settings.asStateFlow()
    private val _toastEvent = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 1)
    val toastEvent = _toastEvent.asSharedFlow()

    fun refreshOrderDetailsContext() = viewModelScope.launch {
        try {
            _orders.value = getOrders()
            _settings.value = getSettings()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            emitMessage("অর্ডারের বিস্তারিত লোড হয়নি: ${error.message ?: "অজানা সমস্যা"}", true)
        }
    }

    fun saveOrderNote(orderId: String, note: String) = viewModelScope.launch {
        runAction("অ্যাডমিন নোট সেভ হয়েছে") { saveNote(orderId, note) }
    }

    fun markDelivered(orderId: String) = viewModelScope.launch {
        runAction("অর্ডার ডেলিভার্ড হিসেবে আপডেট হয়েছে") { updateStatus(orderId, "delivered") }
    }

    fun cancelOrder(orderId: String, note: String) = viewModelScope.launch {
        runAction("অর্ডার বাতিল হয়েছে") {
            if (note.isNotBlank()) saveNote(orderId, note)
            updateStatus(orderId, "cancelled")
            runCatching { getProducts() }
            runCatching { getSuppliers() }
        }
    }

    private suspend fun runAction(message: String, action: suspend () -> Unit) {
        try {
            action()
            _orders.value = getOrders()
            emitMessage(message)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            emitMessage("কাজটি সম্পন্ন হয়নি: ${error.message ?: "অজানা সমস্যা"}", true)
        }
    }

    private fun emitMessage(message: String, isError: Boolean = false) {
        _toastEvent.tryEmit(message to isError)
    }
}
