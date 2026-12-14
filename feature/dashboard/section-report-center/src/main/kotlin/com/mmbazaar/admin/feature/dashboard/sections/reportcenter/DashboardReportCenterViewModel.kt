package com.mmbazaar.admin.feature.dashboard.sections.reportcenter

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardReportCenterUiState(
    val isExporting: Boolean = false, val lastExportMessage: String? = null, val error: String? = null
)

/** Isolated presentation state owner for the report-center dashboard section. */
class DashboardReportCenterViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardReportCenterUiState())
    val uiState: StateFlow<DashboardReportCenterUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardReportCenterUiState) -> DashboardReportCenterUiState) {
        _uiState.update(transform)
    }

    fun beginExport() = updateState { it.copy(isExporting = true, error = null) }
    fun finishExport(message: String? = null, error: String? = null) = updateState { it.copy(isExporting = false, lastExportMessage = message, error = error) }
}
