package com.mmbazaar.admin.feature.dashboard.sections.inventory

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardInventoryUiState(
    val summary: String = "", val lowStockCount: Int = 0, val isLoading: Boolean = false, val error: String? = null
)

/** Isolated presentation state owner for the inventory dashboard section. */
class DashboardInventoryViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardInventoryUiState())
    val uiState: StateFlow<DashboardInventoryUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardInventoryUiState) -> DashboardInventoryUiState) {
        _uiState.update(transform)
    }
}
