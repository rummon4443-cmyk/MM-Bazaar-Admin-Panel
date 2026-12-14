package com.mmbazaar.admin.feature.dashboard.sections.analytics

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardAnalyticsUiState(
    val total: Double = 0.0, comparison: String = "", periodDays: Int = 30, isLoading: Boolean = false, error: String? = null
)

/** Isolated presentation state owner for the analytics dashboard section. */
class DashboardAnalyticsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardAnalyticsUiState())
    val uiState: StateFlow<DashboardAnalyticsUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardAnalyticsUiState) -> DashboardAnalyticsUiState) {
        _uiState.update(transform)
    }
}
