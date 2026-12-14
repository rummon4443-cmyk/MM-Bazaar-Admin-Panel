package com.mmbazaar.admin.feature.dashboard.sections.alerts

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardAlertsUiState(
    val pendingOrders: Int = 0, lowStock: Int = 0, supplierDue: Double = 0.0, blockedUsers: Int = 0
)

/** Isolated presentation state owner for the alerts dashboard section. */
class DashboardAlertsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardAlertsUiState())
    val uiState: StateFlow<DashboardAlertsUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardAlertsUiState) -> DashboardAlertsUiState) {
        _uiState.update(transform)
    }
}
