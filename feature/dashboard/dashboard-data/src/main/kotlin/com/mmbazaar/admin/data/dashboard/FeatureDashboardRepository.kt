package com.mmbazaar.admin.data.dashboard

import com.mmbazaar.admin.domain.dashboard.DashboardDataSources
import com.mmbazaar.admin.domain.dashboard.DashboardRepository

/** Dashboard repository backed only by its own data-source contract. */
class FeatureDashboardRepository(
    private val sources: DashboardDataSources
) : DashboardRepository {
    override fun readCachedOrders() = sources.readCachedOrders()
    override fun readCachedProducts() = sources.readCachedProducts()
    override suspend fun fetchOrders() = sources.fetchOrders()
    override suspend fun fetchProducts() = sources.fetchProducts()
    override suspend fun fetchSuppliers() = sources.fetchSuppliers()
    override suspend fun fetchUsers() = sources.fetchUsers()
    override suspend fun fetchChats() = sources.fetchChats()
    override suspend fun fetchExpenses() = sources.fetchExpenses()
    override suspend fun fetchExpensesPage(offset: Int, limit: Int) = sources.fetchExpensesPage(offset, limit)
    override suspend fun fetchActivityLogs() = sources.fetchActivityLogs()
    override suspend fun fetchActivityLogsPage(offset: Int, limit: Int) = sources.fetchActivityLogsPage(offset, limit)
    override suspend fun fetchFinancialSummary() = sources.fetchFinancialSummary()
}
