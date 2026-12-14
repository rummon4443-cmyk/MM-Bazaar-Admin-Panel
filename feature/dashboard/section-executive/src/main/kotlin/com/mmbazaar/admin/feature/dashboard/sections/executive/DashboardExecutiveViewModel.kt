package com.mmbazaar.admin.feature.dashboard.sections.executive

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardExecutiveUiState(
    orders: Int = 0, revenue: Double = 0.0, averageOrderValue: Double = 0.0, monthLabel: String = ""
)

/** Isolated presentation state owner for the executive dashboard section. */
class DashboardExecutiveViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardExecutiveUiState())
    val uiState: StateFlow<DashboardExecutiveUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardExecutiveUiState) -> DashboardExecutiveUiState) {
        _uiState.update(transform)
    }
}
