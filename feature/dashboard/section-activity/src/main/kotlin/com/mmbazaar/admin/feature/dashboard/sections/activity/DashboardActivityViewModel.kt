package com.mmbazaar.admin.feature.dashboard.sections.activity

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardActivityUiState(
    val isLoading: Boolean = false, val error: String? = null, val hasMore: Boolean = false, val isLoadingMore: Boolean = false
)

/** Isolated presentation state owner for the activity dashboard section. */
class DashboardActivityViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardActivityUiState())
    val uiState: StateFlow<DashboardActivityUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardActivityUiState) -> DashboardActivityUiState) {
        _uiState.update(transform)
    }

    fun bindProgress(isLoading: Boolean, error: String?, hasMore: Boolean, isLoadingMore: Boolean) = updateState { it.copy(isLoading = isLoading, error = error, hasMore = hasMore, isLoadingMore = isLoadingMore) }
}
