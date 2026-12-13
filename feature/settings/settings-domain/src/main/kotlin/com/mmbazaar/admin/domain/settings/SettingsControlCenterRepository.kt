package com.mmbazaar.admin.domain.settings

import com.mmbazaar.admin.data.model.ActivityLog
import com.mmbazaar.admin.data.model.AppUser
import com.mmbazaar.admin.data.model.Category
import com.mmbazaar.admin.data.model.ChatThread
import com.mmbazaar.admin.data.model.DashboardFinancialSummary
import com.mmbazaar.admin.data.model.DashboardStats
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.Product

/** Immutable data snapshot used by the Settings control center. */
data class SettingsControlCenterSnapshot(
    val dashboardStats: DashboardStats = DashboardStats(),
    val products: List<Product> = emptyList(),
    val orders: List<Order> = emptyList(),
    val users: List<AppUser> = emptyList(),
    val categories: List<Category> = emptyList(),
    val logs: List<ActivityLog> = emptyList(),
    val chats: List<ChatThread> = emptyList(),
    val finance: DashboardFinancialSummary = DashboardFinancialSummary()
)

/** Cross-feature read model composed behind the Settings feature boundary. */
interface SettingsControlCenterRepository {
    fun readCachedSnapshot(): SettingsControlCenterSnapshot
    suspend fun refresh(current: SettingsControlCenterSnapshot): SettingsControlCenterSnapshot
}
