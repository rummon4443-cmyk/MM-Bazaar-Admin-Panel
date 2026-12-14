package com.mmbazaar.admin.feature.dashboard.sections.finance

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardFinanceUiState(
    val summary: String = "", val revenue: Double = 0.0, val expenses: Double = 0.0, val profit: Double = 0.0, val isLoading: Boolean = false, val error: String? = null
)

/** Isolated presentation state owner for the finance dashboard section. */
class DashboardFinanceViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardFinanceUiState())
    val uiState: StateFlow<DashboardFinanceUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardFinanceUiState) -> DashboardFinanceUiState) {
        _uiState.update(transform)
    }
}
