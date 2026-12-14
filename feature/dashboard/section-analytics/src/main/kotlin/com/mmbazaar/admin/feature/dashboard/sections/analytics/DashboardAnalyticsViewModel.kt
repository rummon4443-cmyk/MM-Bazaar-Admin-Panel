package com.mmbazaar.admin.feature.dashboard.sections.analytics

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardAnalyticsUiState(
    val total: Double = 0.0, val comparison: String = "", val periodDays: Int = 30, val isLoading: Boolean = false, val error: String? = null
)

/** Isolated presentation state owner for the analytics dashboard section. */
class DashboardAnalyticsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardAnalyticsUiState())
    val uiState: StateFlow<DashboardAnalyticsUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardAnalyticsUiState) -> DashboardAnalyticsUiState) {
        _uiState.update(transform)
    }

    fun setRange(days: Int, label: String) = updateState { it.copy(periodDays = days, comparison = label) }
    fun bindTotal(total: Double) = updateState { it.copy(total = total, isLoading = false, error = null) }
}
