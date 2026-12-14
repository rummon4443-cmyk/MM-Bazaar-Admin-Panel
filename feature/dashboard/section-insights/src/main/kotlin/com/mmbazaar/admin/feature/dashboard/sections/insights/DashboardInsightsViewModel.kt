package com.mmbazaar.admin.feature.dashboard.sections.insights

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardInsightsUiState(
    message: String = "", severity: String = "info", isLoading: Boolean = false, error: String? = null
)

/** Isolated presentation state owner for the insights dashboard section. */
class DashboardInsightsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardInsightsUiState())
    val uiState: StateFlow<DashboardInsightsUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardInsightsUiState) -> DashboardInsightsUiState) {
        _uiState.update(transform)
    }
}
