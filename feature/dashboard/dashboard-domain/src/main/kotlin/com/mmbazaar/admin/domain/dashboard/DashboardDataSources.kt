package com.mmbazaar.admin.domain.dashboard

import com.mmbazaar.admin.core.model.ActivityLog
import com.mmbazaar.admin.core.model.AppUser
import com.mmbazaar.admin.core.model.ChatThread
import com.mmbazaar.admin.core.model.DashboardFinancialSummary
import com.mmbazaar.admin.core.model.Expense
import com.mmbazaar.admin.core.model.Order
import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.core.model.Supplier

/** Dashboard-owned adapter boundary implemented by the application composition root. */
interface DashboardDataSources {
    fun readCachedOrders(): List<Order>
    fun readCachedProducts(): List<Product>
    suspend fun fetchOrders(): List<Order>
    suspend fun fetchProducts(): List<Product>
    suspend fun fetchSuppliers(): List<Supplier>
    suspend fun fetchUsers(): List<AppUser>
    suspend fun fetchChats(): List<ChatThread>
    suspend fun fetchExpenses(): List<Expense>
    suspend fun fetchExpensesPage(offset: Int, limit: Int): List<Expense>
    suspend fun fetchActivityLogs(): List<ActivityLog>
    suspend fun fetchActivityLogsPage(offset: Int, limit: Int): List<ActivityLog>
    suspend fun fetchFinancialSummary(): DashboardFinancialSummary
}
