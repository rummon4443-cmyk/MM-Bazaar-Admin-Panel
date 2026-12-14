package com.mmbazaar.admin.data.dashboard

import com.mmbazaar.admin.data.model.ActivityLog
import com.mmbazaar.admin.data.model.AppUser
import com.mmbazaar.admin.data.model.ChatThread
import com.mmbazaar.admin.data.model.DashboardFinancialSummary
import com.mmbazaar.admin.data.model.Expense
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.model.Supplier
import com.mmbazaar.admin.domain.catalog.CatalogRepository
import com.mmbazaar.admin.domain.customer.CustomerRepository
import com.mmbazaar.admin.domain.dashboard.DashboardRepository
import com.mmbazaar.admin.domain.finance.FinanceRepository
import com.mmbazaar.admin.domain.orders.OrdersRepository
import com.mmbazaar.admin.domain.supplier.SupplierRepository
import com.mmbazaar.admin.domain.operations.OperationsRepository

/**
 * Composes the dashboard's read-only aggregate from feature contracts.
 * It depends on domain interfaces only, never on another feature's data module.
 */
class FeatureDashboardRepository(
    private val orders: OrdersRepository,
    private val catalog: CatalogRepository,
    private val suppliers: SupplierRepository,
    private val customers: CustomerRepository,
    private val finance: FinanceRepository,
    private val operations: OperationsRepository
) : DashboardRepository {
    override fun readCachedOrders(): List<Order> = orders.readCachedOrders()
    override fun readCachedProducts(): List<Product> = catalog.readCachedProducts()
    override suspend fun fetchOrders(): List<Order> = orders.fetchOrders()
    override suspend fun fetchProducts(): List<Product> = catalog.fetchProducts()
    override suspend fun fetchSuppliers(): List<Supplier> = suppliers.fetchSuppliers()
    override suspend fun fetchUsers(): List<AppUser> = customers.fetchUsers()
    override suspend fun fetchChats(): List<ChatThread> = customers.fetchChats()
    override suspend fun fetchExpenses(): List<Expense> = finance.fetchExpenses()
    override suspend fun fetchActivityLogs(): List<ActivityLog> = operations.fetchLogs()
    override suspend fun fetchFinancialSummary(): DashboardFinancialSummary =
        finance.fetchDashboardFinancialSummary()
}
