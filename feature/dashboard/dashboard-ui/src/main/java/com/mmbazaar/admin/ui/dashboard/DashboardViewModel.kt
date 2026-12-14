package com.mmbazaar.admin.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.AppUser
import com.mmbazaar.admin.data.model.ChatThread
import com.mmbazaar.admin.data.model.DashboardFinancialSummary
import com.mmbazaar.admin.data.model.DashboardStats
import com.mmbazaar.admin.data.model.DashboardStatsMapper
import com.mmbazaar.admin.data.model.Expense
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.model.Supplier
import com.mmbazaar.admin.domain.dashboard.DashboardRepositoryProvider
import com.mmbazaar.admin.domain.dashboard.DashboardRealtimeEventsProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest

/** Dashboard owns its operational and financial snapshots independently of AdminViewModel. */
class DashboardViewModel(app: Application) : AndroidViewModel(app) {
    private val dashboardRepository = (app as? DashboardRepositoryProvider)?.dashboardRepository
        ?: error("Application must provide DashboardRepository")
    private val refreshEvents = (app as? DashboardRealtimeEventsProvider)?.dashboardRealtimeEvents?.events
        ?: error("Application must provide DashboardRealtimeEvents")

    private val _orders = MutableStateFlow(dashboardRepository.readCachedOrders())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    private val _products = MutableStateFlow(dashboardRepository.readCachedProducts())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _suppliers = MutableStateFlow<List<Supplier>>(emptyList())
    val suppliers: StateFlow<List<Supplier>> = _suppliers.asStateFlow()

    private val _users = MutableStateFlow<List<AppUser>>(emptyList())
    val users: StateFlow<List<AppUser>> = _users.asStateFlow()

    private val _chats = MutableStateFlow<List<ChatThread>>(emptyList())
    val chats: StateFlow<List<ChatThread>> = _chats.asStateFlow()

    private val _expenses = MutableStateFlow<List<Expense>>(emptyList())
    val expenses: StateFlow<List<Expense>> = _expenses.asStateFlow()

    private val _finance = MutableStateFlow(DashboardFinancialSummary())

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val dashboardStats: StateFlow<DashboardStats> = combine(
        orders, users, chats, _finance
    ) { orderList, userList, chatList, finance ->
        DashboardStatsMapper.map(orderList, userList, chatList, finance)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, DashboardStats())

    @Volatile
    private var loaded = false

    init {
        viewModelScope.launch {
            refreshEvents
                .debounce(250)
                .collectLatest { table ->
                    if (table in REFRESH_TABLES) refreshAll().join()
                }
        }
    }

    fun ensureLoaded(): Job? = if (loaded) null else refreshAll()

    fun refreshAll(): Job = viewModelScope.launch {
        if (_isRefreshing.value) return@launch
        _isRefreshing.value = true
        try {
            coroutineScope {
                val ordersRequest = async { safeFetch { dashboardRepository.fetchOrders() } }
                val productsRequest = async { safeFetch { dashboardRepository.fetchProducts() } }
                val suppliersRequest = async { safeFetch { dashboardRepository.fetchSuppliers() } }
                val usersRequest = async { safeFetch { dashboardRepository.fetchUsers() } }
                val chatsRequest = async { safeFetch { dashboardRepository.fetchChats() } }
                val expensesRequest = async { safeFetch { dashboardRepository.fetchExpenses() } }
                val financeRequest = async { safeFetch { dashboardRepository.fetchFinancialSummary() } }

                val ordersResult = ordersRequest.await()
                val productsResult = productsRequest.await()
                val suppliersResult = suppliersRequest.await()
                val usersResult = usersRequest.await()
                val chatsResult = chatsRequest.await()
                val expensesResult = expensesRequest.await()
                val financeResult = financeRequest.await()

                ordersResult.onSuccess { _orders.value = it }
                productsResult.onSuccess { _products.value = it }
                suppliersResult.onSuccess { _suppliers.value = it }
                usersResult.onSuccess { _users.value = it }
                chatsResult.onSuccess { _chats.value = it }
                expensesResult.onSuccess { _expenses.value = it }
                financeResult.onSuccess { _finance.value = it }
                loaded = listOf(
                    ordersResult.isSuccess, productsResult.isSuccess, suppliersResult.isSuccess,
                    usersResult.isSuccess, chatsResult.isSuccess, expensesResult.isSuccess,
                    financeResult.isSuccess
                ).all { it }
            }
        } finally {
            _isRefreshing.value = false
        }
    }

    private suspend fun <T> safeFetch(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    companion object {
        private val REFRESH_TABLES = setOf(
            "orders", "products", "suppliers", "users", "chats", "expenses",
            "supplier_cod_settlements", "supplier_remittances",
            "supplier_settlement_adjustments", "own_inventory_purchases",
            "own_inventory_adjustments", "settings"
        )
    }
}
