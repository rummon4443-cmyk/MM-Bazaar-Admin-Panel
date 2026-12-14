package com.mmbazaar.admin.feature.dashboard.sections.search

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardSearchUiState(
    val query: String = "", val target: String = "auto", val isLoading: Boolean = false, val error: String? = null
)

/** Isolated presentation state owner for the search dashboard section. */
class DashboardSearchViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardSearchUiState())
    val uiState: StateFlow<DashboardSearchUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardSearchUiState) -> DashboardSearchUiState) {
        _uiState.update(transform)
    }

    fun setQuery(query: String) = updateState { it.copy(query = query) }
    fun setTarget(target: String) = updateState { it.copy(target = target) }
}
