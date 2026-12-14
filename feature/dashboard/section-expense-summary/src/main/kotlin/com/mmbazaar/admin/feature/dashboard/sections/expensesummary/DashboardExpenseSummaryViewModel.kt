package com.mmbazaar.admin.feature.dashboard.sections.expensesummary

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardExpenseSummaryUiState(
    val total: Double = 0.0, val count: Int = 0, val categories: Int = 0, val isLoading: Boolean = false, val error: String? = null
)

/** Isolated presentation state owner for the expense-summary dashboard section. */
class DashboardExpenseSummaryViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardExpenseSummaryUiState())
    val uiState: StateFlow<DashboardExpenseSummaryUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardExpenseSummaryUiState) -> DashboardExpenseSummaryUiState) {
        _uiState.update(transform)
    }

    fun bindSummary(total: Double, count: Int) = updateState { it.copy(total = total, count = count) }
}
