package com.mmbazaar.admin.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.*
import com.mmbazaar.admin.domain.dashboard.DashboardStatsMapper
import com.mmbazaar.admin.domain.dashboard.DashboardRepositoryProvider
import com.mmbazaar.admin.domain.dashboard.DashboardRealtimeEventsProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

data class DashboardSectionLoadState(val isLoading: Boolean = false, val error: String? = null)

class DashboardViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as? DashboardRepositoryProvider)?.dashboardRepository
        ?: error("Application must provide DashboardRepository")
    private val events = (app as? DashboardRealtimeEventsProvider)?.dashboardRealtimeEvents?.events
        ?: error("Application must provide DashboardRealtimeEvents")

    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()
    private val _products = MutableStateFlow<List<Product>>(emptyList())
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

    private val loaded = ConcurrentHashMap.newKeySet<String>()
    private val refreshMutex = Mutex()
    private val refreshRequested = AtomicBoolean(false)

    init {
        // SharedPreferences reads and JSON decoding can be expensive for large catalogues.
        // Read cached projections off the main thread and never overwrite a successful network load.
        viewModelScope.launch(Dispatchers.IO) {
            val cachedOrders = runCatching { repo.readCachedOrders() }.getOrDefault(emptyList())
            val cachedProducts = runCatching { repo.readCachedProducts() }.getOrDefault(emptyList())
            withContext(Dispatchers.Main.immediate) {
                if ("orders" !in loaded && _orders.value.isEmpty() && cachedOrders.isNotEmpty()) {
                    _orders.value = cachedOrders
                }
                if ("products" !in loaded && _products.value.isEmpty() && cachedProducts.isNotEmpty()) {
                    _products.value = cachedProducts
                }
            }
        }
        val pendingRealtimeTables = linkedSetOf<String>()
        viewModelScope.launch {
            events
                .onEach { table ->
                    synchronized(pendingRealtimeTables) { pendingRealtimeTables.add(table) }
                }
                .debounce(350)
                .collect {
                    val changedTables = synchronized(pendingRealtimeTables) {
                        pendingRealtimeTables.toSet().also { pendingRealtimeTables.clear() }
                    }
                    refreshChangedTables(changedTables)
                }
        }
    }

    fun ensureLoaded(): Job? = if (loaded.containsAll(ALL_SECTIONS)) null else refreshAll()

    fun refreshAll(): Job = viewModelScope.launch {
        refreshRequested.set(true)
        if (!refreshMutex.tryLock()) return@launch

        try {
            _isRefreshing.value = true
            do {
                // Requests arriving during a fetch are coalesced into one follow-up refresh.
                refreshRequested.set(false)
                coroutineScope {
                    launch { load("orders", _ordersState, { repo.fetchOrders() }) { _orders.value = it } }
                    launch { load("products", _productsState, { repo.fetchProducts() }) { _products.value = it } }
                    launch { load("suppliers", _suppliersState, { repo.fetchSuppliers() }) { _suppliers.value = it } }
                    launch { load("users", _usersState, { repo.fetchUsers() }) { _users.value = it } }
                    launch { load("chats", _chatsState, { repo.fetchChats() }) { _chats.value = it } }
                    launch { load("finance", _financeState, { repo.fetchFinancialSummary() }) { _finance.value = it } }
                }
            } while (refreshRequested.get())
        } finally {
            _isRefreshing.value = false
            refreshMutex.unlock()
            // Close the race where a request arrives as the active refresh releases the lock.
            if (refreshRequested.get()) refreshAll()
        }
    }

    /**
     * Realtime events refresh only the affected dashboard projections. A burst of
     * different table events is coalesced, avoiding six full API downloads per event.
     */
    private suspend fun refreshChangedTables(tables: Set<String>) {
        if (tables.none { it in REFRESH_TABLES }) return

        var refreshAllAfterRealtime = false
        refreshMutex.withLock {
            _isRefreshing.value = true
            try {
                coroutineScope {
                    if ("orders" in tables) {
                        launch { load("orders", _ordersState, { repo.fetchOrders() }) { _orders.value = it } }
                    }
                    if ("products" in tables || "categories" in tables) {
                        launch { load("products", _productsState, { repo.fetchProducts() }) { _products.value = it } }
                    }
                    if ("suppliers" in tables || tables.any { it in SUPPLIER_RELATED_TABLES }) {
                        launch { load("suppliers", _suppliersState, { repo.fetchSuppliers() }) { _suppliers.value = it } }
                    }
                    if ("users" in tables) {
                        launch { load("users", _usersState, { repo.fetchUsers() }) { _users.value = it } }
                    }
                    if ("chats" in tables || "chat_messages" in tables) {
                        launch { load("chats", _chatsState, { repo.fetchChats() }) { _chats.value = it } }
                    }
                    if (tables.any { it in FINANCE_RELATED_TABLES }) {
                        launch { load("finance", _financeState, { repo.fetchFinancialSummary() }) { _finance.value = it } }
                    }
                }
            } finally {
                _isRefreshing.value = false
                refreshAllAfterRealtime = refreshRequested.get()
            }
        }
        // Launch only after releasing the mutex, otherwise tryLock() could fail again.
        if (refreshAllAfterRealtime) refreshAll()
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
        private val SUPPLIER_RELATED_TABLES = setOf(
            "supplier_cod_settlements", "supplier_remittances", "supplier_settlement_adjustments"
        )
        private val FINANCE_RELATED_TABLES = SUPPLIER_RELATED_TABLES + setOf(
            "expenses", "own_inventory_purchases", "own_inventory_adjustments", "settings"
        )
        private val REFRESH_TABLES = setOf(
            "orders", "products", "categories", "suppliers", "users", "chats", "chat_messages"
        ) + FINANCE_RELATED_TABLES
    }
}
