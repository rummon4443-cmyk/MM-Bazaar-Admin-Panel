package com.mmbazaar.admin.feature.dashboard.sections.businessheader

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardBusinessHeaderUiState(
    val title: String = "", val subtitle: String = "", val status: String = ""
)

/** Isolated presentation state owner for the business-header dashboard section. */
class DashboardBusinessHeaderViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardBusinessHeaderUiState())
    val uiState: StateFlow<DashboardBusinessHeaderUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardBusinessHeaderUiState) -> DashboardBusinessHeaderUiState) {
        _uiState.update(transform)
    }

    fun bindHeader(title: String, subtitle: String, status: String) = updateState { it.copy(title = title, subtitle = subtitle, status = status) }
}
