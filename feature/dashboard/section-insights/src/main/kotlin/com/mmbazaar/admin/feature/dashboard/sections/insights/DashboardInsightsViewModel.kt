package com.mmbazaar.admin.feature.dashboard.sections.insights

import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.Product

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardInsightsUiState(
    val message: String = "", val severity: String = "info", val isLoading: Boolean = false, val error: String? = null
)

/** Isolated presentation state owner for the insights dashboard section. */
class DashboardInsightsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardInsightsUiState())
    val uiState: StateFlow<DashboardInsightsUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardInsightsUiState) -> DashboardInsightsUiState) {
        _uiState.update(transform)
    }

    fun bind(orders: List<Order>, products: List<Product>, supplierDue: Double, otherExpenses: Double) {
        val productMap = products.associateBy { it.id }
        val quantities = mutableMapOf<String, Int>()
        orders.filter { it.status in listOf("delivered", "completed") && it.refund_status != "approved" }
            .forEach { order -> order.items.forEach { item -> quantities[item.id] = (quantities[item.id] ?: 0) + item.qty } }
        val topProduct = quantities.maxByOrNull { it.value }?.let { (id, qty) -> productMap[id]?.let { "${it.title} ($qty টি)" } }
        val lowStockCount = products.count { it.stock < 5 }
        val pendingCount = orders.count { it.status == "pending" }
        val primary = when {
            pendingCount >= 10 -> "$pendingCount টি অর্ডার Pending আছে। আগে অর্ডারগুলো প্রসেস করুন।"
            lowStockCount > 0 -> "$lowStockCount টি পণ্যের স্টক ৫-এর নিচে। রিস্টক যাচাই করুন।"
            supplierDue > 0 -> "সাপ্লায়ার বকেয়া ৳${supplierDue.toInt()}। পেমেন্টের হিসাব মিলিয়ে নিন।"
            topProduct != null -> "সবচেয়ে বেশি ডেলিভারি হওয়া পণ্য: $topProduct।"
            else -> "নতুন ডেলিভারি ও COD হিসাব এলে এখানে ব্যবসার গুরুত্বপূর্ণ পরামর্শ দেখানো হবে।"
        }
        val message = "$primary\nমোট রেকর্ডকৃত অন্যান্য খরচ: ৳${otherExpenses.toInt()}।"
        updateState { it.copy(message = message, severity = if (pendingCount >= 10 || lowStockCount > 0) "warning" else "info") }
    }
}
