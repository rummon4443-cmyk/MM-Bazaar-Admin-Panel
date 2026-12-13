package com.mmbazaar.admin.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.*
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.data.repository.AdminRepository
import com.mmbazaar.admin.util.AdminUtils
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class ProductFilter { ALL, OUT_OF_STOCK, OWN }

@OptIn(FlowPreview::class)
class AdminViewModel(app: Application) : AndroidViewModel(app) {

    val client = SupabaseClient(app)
    val repo = AdminRepository(client)

    val adminName = MutableStateFlow("Admin")
    val adminRole = MutableStateFlow(AdminRole.ADMIN)
    val toastEvent = MutableSharedFlow<Pair<String, Boolean>>()

    val productSearchQuery = MutableStateFlow("")
    val productFilter = MutableStateFlow(ProductFilter.ALL)
    val orderSearchQuery = MutableStateFlow("")
    val orderStatusFilter = MutableStateFlow("all")

    val orders = MutableStateFlow<List<Order>>(emptyList())
    val products = MutableStateFlow<List<Product>>(emptyList())
    val suppliers = MutableStateFlow<List<Supplier>>(emptyList())
    val resellhatSyncRuns = MutableStateFlow<List<ResellhatSyncRun>>(emptyList())
    val resellhatSyncEvents = MutableStateFlow<List<ResellhatSyncEvent>>(emptyList())
    val selectedResellhatRunId = MutableStateFlow("")
    val categories = MutableStateFlow<List<Category>>(emptyList())
    val banners = MutableStateFlow<List<Banner>>(emptyList())
    val ads = MutableStateFlow<List<AdCampaign>>(emptyList())
    val coupons = MutableStateFlow<List<Coupon>>(emptyList())
    val bundles = MutableStateFlow<List<BundleOffer>>(emptyList())
    val users = MutableStateFlow<List<AppUser>>(emptyList())
    val reviews = MutableStateFlow<List<Review>>(emptyList())
    val chats = MutableStateFlow<List<ChatThread>>(emptyList())
    val expenses = MutableStateFlow<List<Expense>>(emptyList())
    val dashboardFinance = MutableStateFlow(DashboardFinancialSummary())
    val staff = MutableStateFlow<List<StaffMember>>(emptyList())
    val logs = MutableStateFlow<List<ActivityLog>>(emptyList())
    val settings = MutableStateFlow(GlobalSettings())
    val toggles = MutableStateFlow(FeatureToggles())
    val isRefreshing = MutableStateFlow(false)

    private val rtJobs = mutableMapOf<String, Job>()
    private var loadedOnce = false

    val filteredProducts: StateFlow<List<Product>> = combine(
        products, categories, productSearchQuery.debounce(250), productFilter
    ) { prodList, catList, query, filter -> Triple(prodList, catList, query to filter) }
        .mapLatest { (prodList, catList, queryAndFilter) ->
            val (query, filter) = queryAndFilter
            val catMap = catList.associateBy({ it.id }, { AdminUtils.nfc(it.name) })
            val tokens = AdminUtils.getSmartSearchTokens(query)
            val allowed = prodList.filter { p ->
                when (filter) {
                    ProductFilter.ALL -> true
                    ProductFilter.OUT_OF_STOCK -> p.stock <= 0
                    ProductFilter.OWN -> p.supplier_id.isNullOrBlank() || p.supplier_id == "own"
                } && (tokens.isEmpty() || run {
                    val hay = AdminUtils.nfc("${p.title} ${p.brand} ${p.description} ${p.category_id?.let { catMap[it] }.orEmpty()} ${p.price.toInt()}")
                    tokens.any { hay.contains(it) }
                })
            }
            if (query.isBlank()) allowed else {
                val rankedIds = runCatching { repo.searchProductIds(query) }.getOrNull()
                if (rankedIds.isNullOrEmpty()) allowed else {
                    val rank = rankedIds.withIndex().associate { it.value to it.index }
                    allowed.sortedBy { rank[it.id] ?: Int.MAX_VALUE }
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredOrders: StateFlow<List<Order>> = combine(
        orders, orderSearchQuery.debounce(200), orderStatusFilter
    ) { orderList, query, status ->
        val q = query.trim().lowercase()
        orderList.filter { o ->
            (status == "all" || o.status == status) &&
                (q.isEmpty() || o.customer_name.lowercase().contains(q) || o.phone.lowercase().contains(q) || o.address.lowercase().contains(q) || o.id.lowercase().contains(q))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardStats: StateFlow<DashboardStats> = combine(
        orders, users, chats, dashboardFinance
    ) { orderList, userList, chatList, finance ->
        val unique = buildSet {
            userList.forEach { add(it.id.ifBlank { it.phone }) }
            orderList.forEach {
                if (it.user_id != "guest" && it.user_id.isNotBlank()) add(it.user_id)
                else if (it.phone.isNotBlank()) add(it.phone)
            }
            chatList.forEach { chat ->
                val customerKey = chat.user_id.takeIf { it.isNotBlank() && it != "guest" }
                    ?: chat.phone.takeIf { it.isNotBlank() }
                if (customerKey != null) add(customerKey)
            }
        }
        DashboardStats(
            totalSales = finance.total_sales,
            totalOrders = finance.total_orders,
            netProfit = finance.net_profit,
            pendingOrders = finance.pending_orders,
            totalExpenses = finance.total_expenses,
            supplierDue = finance.supplier_due,
            totalCustomers = unique.size,
            blockedCustomers = userList.count { it.is_blocked },
            todayOrders = finance.today_orders,
            todaySales = finance.today_sales,
            otherExpensesTotal = finance.other_expenses_total,
            deliveredOrders = finance.delivered_orders,
            cancelledOrders = finance.cancelled_orders,
            refundedOrders = finance.refunded_orders,
            ownSales = finance.own_sales,
            ownCogs = finance.own_cogs,
            supplierCollected = finance.supplier_collected,
            supplierProductCost = finance.supplier_product_cost,
            supplierDeliveryCost = finance.supplier_delivery_cost,
            supplierOtherDeductions = finance.supplier_other_deductions,
            supplierRemitted = finance.supplier_remitted,
            supplierAdjustments = finance.supplier_adjustments,
            grossProfit = finance.gross_profit,
            monthOrders = finance.month_orders,
            monthSales = finance.month_sales
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    fun startAllSync() {
        if (loadedOnce) return
        loadedOnce = true
        orders.value = repo.readCachedOrders()
        products.value = repo.readCachedProducts()
        categories.value = repo.readCachedCategories()
        refreshAll()
        client.connectRealtime(viewModelScope) { table ->
            rtJobs[table]?.cancel()
            rtJobs[table] = viewModelScope.launch {
                delay(200)
                refreshTable(table)
            }
        }
    }

    fun refreshAll() = viewModelScope.launch {
        if (isRefreshing.value) return@launch

        isRefreshing.value = true
        try {
            coroutineScope {
                // প্রথমে Dashboard-এর প্রয়োজনীয় ডেটা
                listOf("orders", "products", "categories").map { table ->
                    async {
                        runCatching { refreshTable(table) }
                    }
                }.awaitAll()

                // এরপর বাকি ডেটা, সর্বোচ্চ ৩টি Request একসঙ্গে
                val remaining = listOf(
                    "suppliers", "expenses", "chats", "settings",
                    "banners", "ads", "coupons", "users", "reviews",
                    "bundles", "staff", "activity_logs"
                )
                val semaphore = Semaphore(3)

                remaining.map { table ->
                    async {
                        semaphore.withPermit {
                            runCatching { refreshTable(table) }
                        }
                    }
                }.awaitAll()
            }
            runCatching { dashboardFinance.value = repo.fetchDashboardFinancialSummary() }
        } finally {
            isRefreshing.value = false
        }
    }

    suspend fun refreshTable(table: String) = withContext(Dispatchers.Default) {
        when (table) {
            "orders" -> orders.value = repo.fetchOrders()
            "products" -> products.value = repo.fetchProducts()
            "categories" -> categories.value = repo.fetchCategories()
            "suppliers" -> suppliers.value = repo.fetchSuppliers()
            "resellhat_sync_runs" -> {
                resellhatSyncRuns.value = repo.fetchResellhatSyncRuns()
                val latestId = resellhatSyncRuns.value.firstOrNull()?.id.orEmpty()
                if (selectedResellhatRunId.value.isBlank()) selectedResellhatRunId.value = latestId
                if (selectedResellhatRunId.value.isNotBlank()) {
                    resellhatSyncEvents.value = repo.fetchResellhatSyncEvents(selectedResellhatRunId.value)
                }
            }
            "resellhat_sync_events" -> {
                if (selectedResellhatRunId.value.isNotBlank()) {
                    resellhatSyncEvents.value = repo.fetchResellhatSyncEvents(selectedResellhatRunId.value)
                }
            }
            "banners" -> banners.value = repo.fetchBanners()
            "ads" -> ads.value = repo.fetchAds()
            "coupons" -> coupons.value = repo.fetchCoupons()
            "bundles" -> bundles.value = repo.fetchBundles()
            "users" -> users.value = repo.fetchUsers()
            "staff" -> staff.value = repo.fetchStaff()
            "reviews" -> reviews.value = repo.fetchReviews()
            "expenses" -> expenses.value = repo.fetchExpenses()
            "activity_logs" -> logs.value = repo.fetchLogs()
            "settings" -> repo.fetchSettings().let { (gs, ft) ->
                settings.value = gs
                toggles.value = ft
            }
            "chats" -> {
                val cList = repo.fetchChats()
                chats.value = cList
                cList.filter { it.unread_for_admin && !it.welcome_message_sent }.forEach {
                    runCatching { repo.triggerAutoWelcome(it, settings.value) }
                }
            }
        }
        if (!isRefreshing.value && table in setOf(
                "orders", "products", "expenses", "suppliers",
                "supplier_cod_settlements", "supplier_remittances",
                "supplier_settlement_adjustments", "own_inventory_purchases",
                "own_inventory_adjustments"
            )) {
            runCatching { dashboardFinance.value = repo.fetchDashboardFinancialSummary() }
        }
    }

    fun isSectionAllowed(key: String) = when (adminRole.value) {
        AdminRole.ADMIN -> true
        AdminRole.MANAGER -> key !in listOf("activity", "settings", "staff")
        AdminRole.ORDER_MANAGER -> key in listOf("orders", "refunds", "users", "reviews", "chats")
        AdminRole.PRODUCT_MANAGER -> key in listOf("dropship", "ownproducts", "products", "bundles", "categories", "banners", "ads", "coupons")
    }

    fun showMsg(msg: String, isError: Boolean = false) = viewModelScope.launch { toastEvent.emit(msg to isError) }

    fun runTask(successMsg: String, vararg tablesToRefresh: String, block: suspend () -> Unit) = viewModelScope.launch {
        runCatching { block() }
            .onSuccess {
                tablesToRefresh.forEach { t -> launch { runCatching { refreshTable(t) } } }
                showMsg(successMsg, false)
            }
            .onFailure { showMsg("ব্যর্থ: ${it.message}", true) }
    }

    override fun onCleared() {
        client.disconnectRealtime()
        super.onCleared()
    }
}
