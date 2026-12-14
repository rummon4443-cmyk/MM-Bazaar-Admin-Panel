package com.mmbazaar.admin.feature.dashboard.sections.finance

import com.mmbazaar.admin.data.model.DashboardStats
import com.mmbazaar.admin.domain.dashboard.DashboardFinanceMetricsPolicy
import java.util.Locale

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardFinanceUiState(
    val summary: String = "", val revenue: Double = 0.0, val expenses: Double = 0.0, val profit: Double = 0.0, val isLoading: Boolean = false, val error: String? = null
)

/** Isolated presentation state owner for the finance dashboard section. */
class DashboardFinanceViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardFinanceUiState())
    val uiState: StateFlow<DashboardFinanceUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardFinanceUiState) -> DashboardFinanceUiState) {
        _uiState.update(transform)
    }

    fun bind(stats: DashboardStats) {
        val expenseRate = DashboardFinanceMetricsPolicy.expenseRatePercent(otherExpenses = stats.otherExpensesTotal, sales = stats.totalSales)
        val summary = "মোট নিশ্চিত বিক্রি: ৳${stats.totalSales.toInt()}  •  গ্রস লাভ: ৳${stats.grossProfit.toInt()}\n" +
            "নিজস্ব পণ্য: বিক্রি ৳${stats.ownSales.toInt()} − ক্রয় ৳${stats.ownCogs.toInt()}\n" +
            "সাপ্লায়ার COD: আদায় ৳${stats.supplierCollected.toInt()} − পণ্য ৳${stats.supplierProductCost.toInt()} − ডেলিভারি ৳${stats.supplierDeliveryCost.toInt()} − কর্তন ৳${stats.supplierOtherDeductions.toInt()}\n" +
            "সাপ্লায়ার পাঠিয়েছে: ৳${stats.supplierRemitted.toInt()}  •  এখনো পাওনা: ৳${stats.supplierDue.toInt()}\n" +
            "অন্যান্য খরচ: ৳${stats.otherExpensesTotal.toInt()}  •  আনুমানিক নেট লাভ: ৳${stats.netProfit.toInt()}\n" +
            "বিক্রির তুলনায় অন্যান্য খরচ: ${String.format(Locale.US, "%.1f", expenseRate)}%"
        updateState { it.copy(summary = summary, revenue = stats.totalSales, expenses = stats.totalExpenses, profit = stats.netProfit) }
    }
}
