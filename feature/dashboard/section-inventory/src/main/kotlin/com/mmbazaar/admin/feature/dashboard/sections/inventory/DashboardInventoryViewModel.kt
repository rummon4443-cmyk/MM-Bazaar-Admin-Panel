package com.mmbazaar.admin.feature.dashboard.sections.inventory

import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.domain.dashboard.DashboardInventorySummaryMapper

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

    fun bind(products: List<Product>) {
        val inventory = DashboardInventorySummaryMapper.map(products)
        val summary = "মোট পণ্য: ${products.size}  •  স্টকে ইউনিট: ${inventory.availableUnits}\n" +
            "স্টক শেষ: ${inventory.outOfStock}  •  কম স্টক (১–৪): ${inventory.lowStock}\n" +
            "জানা ক্রয়মূল্যে স্টক ভ্যালু: ৳${inventory.knownCostValue.toInt()}\n" +
            "ক্রয়মূল্য অনুপস্থিত এমন স্টক পণ্য: ${inventory.missingCost}"
        updateState { it.copy(summary = summary, lowStockCount = inventory.lowStock) }
    }
}
