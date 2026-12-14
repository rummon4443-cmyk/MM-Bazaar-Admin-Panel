package com.mmbazaar.admin.feature.dashboard.sections.customers

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardCustomersUiState(
    val summary: String = "", val total: Int = 0, val blocked: Int = 0, val isLoading: Boolean = false, val error: String? = null
)

/** Isolated presentation state owner for the customers dashboard section. */
class DashboardCustomersViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardCustomersUiState())
    val uiState: StateFlow<DashboardCustomersUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardCustomersUiState) -> DashboardCustomersUiState) {
        _uiState.update(transform)
    }
}
