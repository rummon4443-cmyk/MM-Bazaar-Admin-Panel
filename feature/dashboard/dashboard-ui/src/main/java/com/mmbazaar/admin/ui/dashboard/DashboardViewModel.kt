package com.mmbazaar.admin.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.*
import com.mmbazaar.admin.domain.dashboard.DashboardStatsMapper
import com.mmbazaar.admin.domain.dashboard.DashboardRepositoryProvider
import com.mmbazaar.admin.domain.dashboard.DashboardRealtimeEventsProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class DashboardSectionLoadState(val isLoading: Boolean = false, val error: String? = null)

class DashboardViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as? DashboardRepositoryProvider)?.dashboardRepository
        ?: error("Application must provide DashboardRepository")
    private val events = (app as? DashboardRealtimeEventsProvider)?.dashboardRealtimeEvents?.events
        ?: error("Application must provide DashboardRealtimeEvents")

    private val _orders = MutableStateFlow(repo.readCachedOrders())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()
    private val _products = MutableStateFlow(repo.readCachedProducts())
    val products: StateFlow<List<Product>> = _products.asStateFlow()
    private val _suppliers = MutableStateFlow<List<Supplier>>(emptyList())
    val suppliers: StateFlow<List<Supplier>> = _suppliers.asStateFlow()
    private val _users = MutableStateFlow<List<AppUser>>(emptyList())
    val users: StateFlow<List<AppUser>> = _users.asStateFlow()
    private val _chats = MutableStateFlow<List<ChatThread>>(emptyList())
    val chats: StateFlow<List<ChatThread>> = _chats.asStateFlow()
    private val _finance = MutableStateFlow(DashboardFinancialSummary())

    private val _ordersState = MutableStateFlow(DashboardSectionLoadState())
    val ordersState = _ordersState.asStateFlow()
    private val _productsState = MutableStateFlow(DashboardSectionLoadState())
    val productsState = _productsState.asStateFlow()
    private val _suppliersState = MutableStateFlow(DashboardSectionLoadState())
    val suppliersState = _suppliersState.asStateFlow()
    private val _usersState = MutableStateFlow(DashboardSectionLoadState())
    val usersState = _usersState.asStateFlow()
    private val _chatsState = MutableStateFlow(DashboardSectionLoadState())
    val chatsState = _chatsState.asStateFlow()
    private val _financeState = MutableStateFlow(DashboardSectionLoadState())
    val financeState = _financeState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()
    val dashboardStats: StateFlow<DashboardStats> = combine(orders, users, chats, _finance) { o, u, c, f ->
        DashboardStatsMapper.map(o, u, c, f)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, DashboardStats())

    private val loaded = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            events.debounce(250).collectLatest {
                if (it in REFRESH_TABLES) refreshAll().join()
            }
        }
    }

    fun ensureLoaded(): Job? = if (loaded.containsAll(ALL_SECTIONS)) null else refreshAll()

    fun refreshAll(): Job = viewModelScope.launch {
        if (_isRefreshing.value) return@launch
        _isRefreshing.value = true
        try {
            coroutineScope {
                launch { load("orders", _ordersState, { repo.fetchOrders() }) { _orders.value = it } }
                launch { load("products", _productsState, { repo.fetchProducts() }) { _products.value = it } }
                launch { load("suppliers", _suppliersState, { repo.fetchSuppliers() }) { _suppliers.value = it } }
                launch { load("users", _usersState, { repo.fetchUsers() }) { _users.value = it } }
                launch { load("chats", _chatsState, { repo.fetchChats() }) { _chats.value = it } }
                launch { load("finance", _financeState, { repo.fetchFinancialSummary() }) { _finance.value = it } }
            }
        } finally {
            _isRefreshing.value = false
        }
    }

    private suspend fun <T> load(
        key: String,
        state: MutableStateFlow<DashboardSectionLoadState>,
        fetch: suspend () -> T,
        publish: (T) -> Unit
    ) {
        state.value = DashboardSectionLoadState(isLoading = true)
        try {
            publish(fetch())
            loaded += key
            state.value = DashboardSectionLoadState()
        } catch (cancelled: CancellationException) {
            state.value = DashboardSectionLoadState()
            throw cancelled
        } catch (error: Exception) {
            state.value = DashboardSectionLoadState(error = error.message ?: "Unable to load section")
        }
    }

    companion object {
        private val ALL_SECTIONS = setOf("orders", "products", "suppliers", "users", "chats", "finance")
        private val REFRESH_TABLES = setOf(
            "orders", "products", "suppliers", "users", "chats", "expenses",
            "supplier_cod_settlements", "supplier_remittances", "supplier_settlement_adjustments",
            "own_inventory_purchases", "own_inventory_adjustments", "settings"
        )
    }
}
