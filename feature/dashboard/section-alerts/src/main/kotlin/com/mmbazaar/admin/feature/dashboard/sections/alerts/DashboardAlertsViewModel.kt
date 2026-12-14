package com.mmbazaar.admin.feature.dashboard.sections.alerts

import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.model.AppUser

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardAlertsUiState(
    val pendingOrders: Int = 0, val lowStock: Int = 0, val supplierDue: Double = 0.0, val blockedUsers: Int = 0
)

/** Isolated presentation state owner for the alerts dashboard section. */
class DashboardAlertsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardAlertsUiState())
    val uiState: StateFlow<DashboardAlertsUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardAlertsUiState) -> DashboardAlertsUiState) {
        _uiState.update(transform)
    }

    fun bind(orders: List<Order>, products: List<Product>, supplierDue: Double, users: List<AppUser>) {
        updateState { it.copy(pendingOrders = orders.count { order -> order.status == "pending" }, lowStock = products.count { product -> product.stock < 5 }, supplierDue = supplierDue, blockedUsers = users.count { user -> user.is_blocked }) }
    }
}
