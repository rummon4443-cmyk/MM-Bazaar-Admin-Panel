package com.mmbazaar.admin.ui.orders

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.domain.orders.OrdersRepositoryProvider
import com.mmbazaar.admin.domain.orders.model.Order
import com.mmbazaar.admin.domain.orders.usecase.GetOrders
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** State and refresh lifecycle owned exclusively by the Orders landing page. */
class OrdersHubViewModel(app: Application) : AndroidViewModel(app) {
    private val repositoryProvider = app as? OrdersRepositoryProvider
        ?: error("Application must provide OrdersRepository")
    private val getOrders = GetOrders(repositoryProvider.ordersRepository)

    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    fun refreshOrdersOnly() = viewModelScope.launch {
        runCatching { getOrders() }.onSuccess { _orders.value = it }
    }
}
