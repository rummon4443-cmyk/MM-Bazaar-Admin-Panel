package com.mmbazaar.admin.feature.dashboard.sections.livereport

import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.model.AppUser

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DashboardLiveReportUiState(
    val todayOrders: Int = 0, val delivered: Int = 0, val processing: Int = 0, val todaySales: Double = 0.0, val message: String = ""
)

/** Isolated presentation state owner for the live-report dashboard section. */
class DashboardLiveReportViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardLiveReportUiState())
    val uiState: StateFlow<DashboardLiveReportUiState> = _uiState.asStateFlow()

    fun updateState(transform: (DashboardLiveReportUiState) -> DashboardLiveReportUiState) {
        _uiState.update(transform)
    }

    fun bind(todayOrders: Int, todaySales: Double, orders: List<Order>, products: List<Product>, users: List<AppUser>, processing: Int) {
        val productSales = mutableMapOf<String, Int>()
        val userSpend = mutableMapOf<String, Double>()
        orders.forEach { order ->
            if (order.status in listOf("delivered", "completed") && order.refund_status != "approved") {
                order.items.forEach { productSales[it.id] = (productSales[it.id] ?: 0) + it.qty }
                if (order.user_id != "guest") userSpend[order.user_id] = (userSpend[order.user_id] ?: 0.0) + order.total_amount
            }
        }
        val productMap = products.associateBy { it.id }
        val userMap = users.associateBy { it.id }
        val topProducts = productSales.entries.sortedByDescending { it.value }.take(3)
            .mapNotNull { (id, qty) -> productMap[id]?.let { "• ${it.title} ($qty টি)" } }.joinToString("\n").ifEmpty { "ডেটা নেই" }
        val vipUsers = userSpend.entries.sortedByDescending { it.value }.take(3)
            .mapNotNull { (id, amount) -> userMap[id]?.let { "• ${it.name} (৳${amount.toInt()})" } }.joinToString("\n").ifEmpty { "ডেটা নেই" }
        val lowStock = products.filter { it.stock < 5 }.take(4)
            .joinToString("\n") { "• ${it.title} (স্টক: ${it.stock})" }.ifEmpty { "সব প্রোডাক্টের স্টক ঠিক আছে" }
        val message = "আজকের অর্ডার: $todayOrders টি | আজকের বিক্রয়: ৳${todaySales.toInt()}\n\n🔥 টপ সেলিং:\n$topProducts\n\n👑 VIP কাস্টমার:\n$vipUsers\n\n⚠️ লো স্টক:\n$lowStock"
        updateState { it.copy(todayOrders = todayOrders, delivered = todayOrders, processing = processing, todaySales = todaySales, message = message) }
    }
}
