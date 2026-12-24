package com.mmbazaar.admin.ui.orders

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.domain.orders.OrdersRepositoryProvider
import com.mmbazaar.admin.domain.orders.model.Order
import com.mmbazaar.admin.domain.orders.usecase.DispatchOrderCourier
import com.mmbazaar.admin.domain.orders.usecase.GetOrders
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

/** Courier queue owns its refresh and dispatch state independently. */
class CourierOrdersViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? OrdersRepositoryProvider)?.ordersRepository
        ?: error("Application must provide OrdersRepository")
    private val getOrders = GetOrders(repository)
    private val dispatchCourier = DispatchOrderCourier(repository)

    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders = _orders.asStateFlow()
    private val _toastEvent = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 1)
    val toastEvent = _toastEvent.asSharedFlow()

    fun refreshOrdersOnly() = viewModelScope.launch {
        runCatching { getOrders() }
            .onSuccess { _orders.value = it }
            .onFailure { emitMessage("কুরিয়ার অর্ডার লোড হয়নি: ${it.message ?: "অজানা সমস্যা"}", true) }
    }

    fun dispatch(order: Order, service: String, trackingId: String) = viewModelScope.launch {
        try {
            dispatchCourier(order, service, trackingId)
            _orders.value = getOrders()
            emitMessage("কুরিয়ার ট্র্যাকিং তথ্য সেভ হয়েছে")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            emitMessage("কুরিয়ার তথ্য সেভ হয়নি: ${error.message ?: "অজানা সমস্যা"}", true)
        }
    }

    private fun emitMessage(message: String, isError: Boolean = false) {
        _toastEvent.tryEmit(message to isError)
    }
}
