package com.mmbazaar.admin.feature.dashboard.sections.recentexpenses

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardRecentExpensesUiState(
    isLoading: Boolean = false, error: String? = null, hasMore: Boolean = false, isLoadingMore: Boolean = false
)

/** Isolated presentation state owner for the recent-expenses dashboard section. */
class DashboardRecentExpensesViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardRecentExpensesUiState())
    val uiState: StateFlow<DashboardRecentExpensesUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardRecentExpensesUiState) -> DashboardRecentExpensesUiState) {
        _uiState.update(transform)
    }
}
