package com.mmbazaar.admin.composition.settings

import com.mmbazaar.admin.data.model.*
import com.mmbazaar.admin.domain.catalog.CatalogRepository
import com.mmbazaar.admin.domain.customer.CustomerRepository
import com.mmbazaar.admin.domain.finance.FinanceRepository
import com.mmbazaar.admin.domain.dashboard.DashboardStatsMapper
import com.mmbazaar.admin.domain.operations.OperationsRepository
import com.mmbazaar.admin.data.orders.SupabaseOrderMetricsDirectory
import com.mmbazaar.admin.domain.settings.SettingsControlCenterRepository
import com.mmbazaar.admin.domain.settings.SettingsControlCenterSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** Composes the Settings overview from feature contracts at the data boundary. */
class FeatureSettingsControlCenterRepository(
    private val ordersRepository: SupabaseOrderMetricsDirectory,
    private val catalogRepository: CatalogRepository,
    private val customerRepository: CustomerRepository,
    private val operationsRepository: OperationsRepository,
    private val financeRepository: FinanceRepository
) : SettingsControlCenterRepository {

    override fun readCachedSnapshot(): SettingsControlCenterSnapshot =
        SettingsControlCenterSnapshot(
            orders = ordersRepository.readCachedOrders(),
            products = catalogRepository.readCachedProducts(),
            categories = catalogRepository.readCachedCategories()
        )

    override suspend fun refresh(current: SettingsControlCenterSnapshot): SettingsControlCenterSnapshot =
        coroutineScope {
            val orders = async { loadOrKeep(current.orders) { ordersRepository.fetchOrders() } }
            val products = async { loadOrKeep(current.products) { catalogRepository.fetchProducts() } }
            val categories = async { loadOrKeep(current.categories) { catalogRepository.fetchCategories() } }
            val users = async { loadOrKeep(current.users) { customerRepository.fetchUsers() } }
            val chats = async { loadOrKeep(current.chats) { customerRepository.fetchChats() } }
            val logs = async { loadOrKeep(current.logs) { operationsRepository.fetchLogs() } }
            val finance = async { loadOrKeep(current.finance) { financeRepository.fetchDashboardFinancialSummary() } }

            val loadedOrders = orders.await()
            val loadedUsers = users.await()
            val loadedChats = chats.await()
            val loadedFinance = finance.await()
            SettingsControlCenterSnapshot(
                dashboardStats = DashboardStatsMapper.map(loadedOrders, loadedUsers, loadedChats, loadedFinance),
                products = products.await(),
                orders = loadedOrders,
                users = loadedUsers,
                categories = categories.await(),
                logs = logs.await(),
                chats = loadedChats,
                finance = loadedFinance
            )
        }

    private suspend fun <T> loadOrKeep(current: T, load: suspend () -> T): T = try {
        load()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        current
    }
}
