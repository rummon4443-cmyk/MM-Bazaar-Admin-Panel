package com.mmbazaar.admin.feature.dashboard.sections.metrics

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardMetricsUiState(
    sales: Double = 0.0, orders: Int = 0, profit: Double = 0.0, pending: Int = 0, expenses: Double = 0.0, supplierDue: Double = 0.0, customers: Int = 0, blockedUsers: Int = 0
)

/** Isolated presentation state owner for the metrics dashboard section. */
class DashboardMetricsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardMetricsUiState())
    val uiState: StateFlow<DashboardMetricsUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardMetricsUiState) -> DashboardMetricsUiState) {
        _uiState.update(transform)
    }
}
