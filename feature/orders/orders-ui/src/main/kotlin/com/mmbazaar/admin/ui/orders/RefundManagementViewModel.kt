package com.mmbazaar.admin.ui.orders

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.domain.orders.OrdersRepositoryProvider
import com.mmbazaar.admin.domain.orders.model.Order
import com.mmbazaar.admin.domain.orders.usecase.GetOrders
import com.mmbazaar.admin.domain.orders.usecase.GetOrderProducts
import com.mmbazaar.admin.domain.orders.usecase.GetOrderSuppliers
import com.mmbazaar.admin.domain.orders.usecase.ProcessOrderRefund
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Refund queue owns its own order state, refresh and refund lifecycle. */
class RefundManagementViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? OrdersRepositoryProvider)?.ordersRepository
        ?: error("Application must provide OrdersRepository")
    private val getOrders = GetOrders(repository)
    private val getProducts = GetOrderProducts(repository)
    private val getSuppliers = GetOrderSuppliers(repository)
    private val processRefund = ProcessOrderRefund(repository)

    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders = _orders.asStateFlow()
    private val _toastEvent = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 1)
    val toastEvent = _toastEvent.asSharedFlow()

    fun refreshOrdersOnly() = viewModelScope.launch {
        runCatching { getOrders() }
            .onSuccess { _orders.value = it }
            .onFailure { emitMessage("রিফান্ড অর্ডার লোড হয়নি: ${it.message ?: "অজানা সমস্যা"}", true) }
    }

    fun processRefund(order: Order, status: String) = viewModelScope.launch {
        try {
            processRefund.invoke(order, status)
            if (status == "approved") {
                // Keep the shared cache warm for inventory and supplier accounting consumers.
                runCatching { getProducts() }
                runCatching { getSuppliers() }
            }
            _orders.value = getOrders()
            emitMessage(if (status == "approved") "রিফান্ড অ্যাপ্রুভ হয়েছে" else "রিফান্ড রিজেক্ট হয়েছে")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            emitMessage("রিফান্ড প্রসেস করা যায়নি: ${error.message ?: "অজানা সমস্যা"}", true)
        }
    }

    private fun emitMessage(message: String, isError: Boolean = false) {
        _toastEvent.tryEmit(message to isError)
    }
}
