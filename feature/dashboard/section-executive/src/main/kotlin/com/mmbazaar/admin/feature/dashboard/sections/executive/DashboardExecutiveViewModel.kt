package com.mmbazaar.admin.feature.dashboard.sections.executive

import com.mmbazaar.admin.data.model.DashboardStats

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardExecutiveUiState(
    val orders: Int = 0, val revenue: Double = 0.0, val averageOrderValue: Double = 0.0, val monthLabel: String = ""
)

/** Isolated presentation state owner for the executive dashboard section. */
class DashboardExecutiveViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardExecutiveUiState())
    val uiState: StateFlow<DashboardExecutiveUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardExecutiveUiState) -> DashboardExecutiveUiState) {
        _uiState.update(transform)
    }

    fun bind(stats: DashboardStats) {
        val average = if (stats.deliveredOrders == 0) 0.0 else stats.totalSales / stats.deliveredOrders
        updateState { it.copy(orders = stats.todayOrders, revenue = stats.todaySales, averageOrderValue = average, monthLabel = "৳${stats.monthSales.toInt()}") }
    }
}
