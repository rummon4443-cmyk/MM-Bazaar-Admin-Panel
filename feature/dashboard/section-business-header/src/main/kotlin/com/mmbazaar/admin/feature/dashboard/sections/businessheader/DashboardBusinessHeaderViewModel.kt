package com.mmbazaar.admin.feature.dashboard.sections.businessheader

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardBusinessHeaderUiState(
    title: String = "", subtitle: String = "", status: String = ""
)

/** Isolated presentation state owner for the business-header dashboard section. */
class DashboardBusinessHeaderViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardBusinessHeaderUiState())
    val uiState: StateFlow<DashboardBusinessHeaderUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardBusinessHeaderUiState) -> DashboardBusinessHeaderUiState) {
        _uiState.update(transform)
    }
}
