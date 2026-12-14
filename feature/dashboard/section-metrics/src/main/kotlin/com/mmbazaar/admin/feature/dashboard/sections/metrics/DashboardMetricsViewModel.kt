package com.mmbazaar.admin.feature.dashboard.sections.metrics

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardMetricsUiState(
    val sales: Double = 0.0, val orders: Int = 0, val profit: Double = 0.0, val pending: Int = 0, val expenses: Double = 0.0, val supplierDue: Double = 0.0, val customers: Int = 0, val blockedUsers: Int = 0
)

/** Isolated presentation state owner for the metrics dashboard section. */
class DashboardMetricsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardMetricsUiState())
    val uiState: StateFlow<DashboardMetricsUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardMetricsUiState) -> DashboardMetricsUiState) {
        _uiState.update(transform)
    }
}
