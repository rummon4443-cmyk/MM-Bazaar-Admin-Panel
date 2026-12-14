package com.mmbazaar.admin.feature.dashboard.sections.livereport

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardLiveReportUiState(
    val todayOrders: Int = 0, val delivered: Int = 0, val processing: Int = 0, val todaySales: Double = 0.0
)

/** Isolated presentation state owner for the live-report dashboard section. */
class DashboardLiveReportViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardLiveReportUiState())
    val uiState: StateFlow<DashboardLiveReportUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardLiveReportUiState) -> DashboardLiveReportUiState) {
        _uiState.update(transform)
    }
}
