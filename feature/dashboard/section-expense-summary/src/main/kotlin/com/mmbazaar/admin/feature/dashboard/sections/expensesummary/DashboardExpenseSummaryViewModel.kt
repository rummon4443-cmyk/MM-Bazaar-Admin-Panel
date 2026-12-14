package com.mmbazaar.admin.feature.dashboard.sections.expensesummary

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardExpenseSummaryUiState(
    total: Double = 0.0, count: Int = 0, categories: Int = 0, isLoading: Boolean = false, error: String? = null
)

/** Isolated presentation state owner for the expense-summary dashboard section. */
class DashboardExpenseSummaryViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardExpenseSummaryUiState())
    val uiState: StateFlow<DashboardExpenseSummaryUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardExpenseSummaryUiState) -> DashboardExpenseSummaryUiState) {
        _uiState.update(transform)
    }
}
