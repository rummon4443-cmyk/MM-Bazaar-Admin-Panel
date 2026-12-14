package com.mmbazaar.admin.feature.dashboard.sections.customers

import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.domain.dashboard.DashboardCustomerInsightsMapper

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

    fun bind(orders: List<Order>, knownCustomerCount: Int, blockedCount: Int) {
        val insights = DashboardCustomerInsightsMapper.map(orders = orders, knownCustomerCount = knownCustomerCount)
        val summary = "মোট পরিচিত কাস্টমার: ${insights.totalCustomers}  •  একাধিক ডেলিভারি ক্রয়: ${insights.repeatCustomers}\n" +
            (insights.topCustomer?.let { "সর্বোচ্চ ক্রয়: ${it.name}  •  ৳${it.spend.toInt()} (${it.orderCount} অর্ডার)" }
                ?: "এখনো যাচাইকৃত ডেলিভারি ক্রয়ের তথ্য নেই")
        updateState { it.copy(summary = summary, total = insights.totalCustomers, blocked = blockedCount) }
    }
}
