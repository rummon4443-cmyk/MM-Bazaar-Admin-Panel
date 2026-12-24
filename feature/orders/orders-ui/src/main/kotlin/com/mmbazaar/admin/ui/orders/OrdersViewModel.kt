package com.mmbazaar.admin.ui.orders

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.domain.orders.model.Order
import com.mmbazaar.admin.domain.orders.model.OrderProduct
import com.mmbazaar.admin.domain.orders.model.OrderStoreSettings
import com.mmbazaar.admin.domain.orders.model.OrderSupplier
import com.mmbazaar.admin.domain.orders.OrdersRepository
import com.mmbazaar.admin.domain.orders.OrdersRepositoryProvider
import com.mmbazaar.admin.domain.orders.usecase.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull

data class SupplierFulfillmentUiState(
    val status: String = "not_ordered",
    val supplierOrderId: String = "",
    val courier: String = "",
    val trackingId: String = "",
    val updatedAt: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)

class OrdersViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: OrdersRepository =
        (app as? OrdersRepositoryProvider)?.ordersRepository
            ?: error("Application must provide OrdersRepository")

    private val getOrders = GetOrders(repository)
    private val getCachedOrders = GetCachedOrders(repository)
    private val getOrderProducts = GetOrderProducts(repository)
    private val getOrderSuppliers = GetOrderSuppliers(repository)
    private val getOrderStoreSettings = GetOrderStoreSettings(repository)
    private val updateOrderStatusUseCase = UpdateOrderStatus(repository)
    private val processOrderRefund = ProcessOrderRefund(repository)
    private val deleteOrder = DeleteOrder(repository)
    private val saveOrderNoteUseCase = SaveOrderNote(repository)
    private val getSupplierFulfillment = GetSupplierFulfillment(repository)
    private val saveSupplierFulfillmentUseCase = SaveSupplierFulfillment(repository)
    private val dispatchOrderCourier = DispatchOrderCourier(repository)

    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()
    private val orderRefreshMutex = Mutex()
    private val hasLoadedOrdersFromNetwork = AtomicBoolean(false)

    init {
        // SharedPreferences/cache access must not block the main thread. Do not let a
        // late cache read overwrite data that has already arrived from Supabase.
        viewModelScope.launch {
            val cachedOrders = withContext(Dispatchers.IO) { getCachedOrders() }
            if (!hasLoadedOrdersFromNetwork.get() && _orders.value.isEmpty() && cachedOrders.isNotEmpty()) {
                _orders.value = cachedOrders
            }
        }
    }

    private val _products = MutableStateFlow<List<OrderProduct>>(emptyList())
    val products: StateFlow<List<OrderProduct>> = _products.asStateFlow()

    private val _suppliers = MutableStateFlow<List<OrderSupplier>>(emptyList())
    val suppliers: StateFlow<List<OrderSupplier>> = _suppliers.asStateFlow()

    private val _supplierFulfillment = MutableStateFlow<Map<String, SupplierFulfillmentUiState>>(emptyMap())
    val supplierFulfillment: StateFlow<Map<String, SupplierFulfillmentUiState>> =
        _supplierFulfillment.asStateFlow()
    private val supplierFulfillmentRequests = mutableSetOf<String>()
    private val requestedSupplierOrderIds = linkedSetOf<String>()
    private var productsLoaded = false

    private val _settings = MutableStateFlow(OrderStoreSettings())
    val settings: StateFlow<OrderStoreSettings> = _settings.asStateFlow()


    private val _toastEvent = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 1)
    val toastEvent = _toastEvent.asSharedFlow()

    fun refreshOrdersContext() = viewModelScope.launch {
        val ordersRequest = async { safeFetch { fetchOrdersSerialized() } }
        val productsRequest = async { safeFetch { getOrderProducts() } }
        val suppliersRequest = async { safeFetch { getOrderSuppliers() } }
        val settingsRequest = async { safeFetch { getOrderStoreSettings() } }
        val ordersResult = ordersRequest.await()
        ordersResult.onSuccess { _orders.value = it }.onFailure { showMsg("অর্ডার লোড হয়নি: " + (it.message ?: "অজানা সমস্যা"), true) }
        productsRequest.await().onSuccess {
            _products.value = it
            productsLoaded = true
            refreshSupplierFulfillmentFor(_orders.value.filter { order -> order.id in requestedSupplierOrderIds }, true)
        }.onFailure { showMsg("পণ্যের তথ্য লোড হয়নি: " + (it.message ?: "অজানা সমস্যা"), true) }
        suppliersRequest.await().onSuccess { _suppliers.value = it }
            .onFailure { showMsg("সাপ্লায়ারের তথ্য লোড হয়নি: " + (it.message ?: "অজানা সমস্যা"), true) }
        settingsRequest.await().onSuccess { _settings.value = it }
            .onFailure { showMsg("সেটিংস লোড হয়নি: " + (it.message ?: "অজানা সমস্যা"), true) }
    }

    fun refreshOrders() = refreshContextTable("orders")

    /** Lightweight read path for queues that only need order records. */
    fun refreshOrdersOnly() = refreshOrders()

    /** Supplier workflow needs order rows and the product catalogue, not global settings. */
    fun refreshSupplierContext() = viewModelScope.launch {
        refreshOrders().join()
        refreshContextTable("products").join()
    }

    /** Details needs order data plus invoice contact settings only. */
    fun refreshOrderDetailsContext() = viewModelScope.launch {
        refreshOrders().join()
        refreshContextTable("settings").join()
    }

    fun refreshContextTable(table: String) = viewModelScope.launch {
        when (table) {
            "orders" -> safeFetch { fetchOrdersSerialized() }.onSuccess { _orders.value = it }.onFailure { showMsg("অর্ডার রিফ্রেশ ব্যর্থ: " + (it.message ?: "অজানা সমস্যা"), true) }
            "products" -> safeFetch { repository.fetchOrderProducts() }.onSuccess {
                _products.value = it
                productsLoaded = true
                refreshSupplierFulfillmentFor(_orders.value.filter { order -> order.id in requestedSupplierOrderIds }, true)
            }.onFailure { showMsg("পণ্যের তথ্য রিফ্রেশ ব্যর্থ: " + (it.message ?: "অজানা সমস্যা"), true) }
            "suppliers" -> safeFetch { repository.fetchOrderSuppliers() }.onSuccess { _suppliers.value = it }
                .onFailure { showMsg("সাপ্লায়ারের তথ্য রিফ্রেশ ব্যর্থ: " + (it.message ?: "অজানা সমস্যা"), true) }
            "settings" -> safeFetch { repository.fetchOrderSettings() }.onSuccess { _settings.value = it }
                .onFailure { showMsg("সেটিংস রিফ্রেশ ব্যর্থ: " + (it.message ?: "অজানা সমস্যা"), true) }
        }
    }

    fun showMsg(message: String, isError: Boolean = false) = viewModelScope.launch {
        _toastEvent.emit(message to isError)
    }

    fun runTask(
        successMessage: String,
        vararg tablesToRefresh: String,
        block: suspend () -> Unit
    ) = viewModelScope.launch {
        try {
            block()
            tablesToRefresh.filter { it != "orders" }.distinct().forEach {
                refreshContextTable(it).join()
            }
            showMsg(successMessage)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            showMsg("ব্যর্থ: ${error.message}", true)
        }
    }

    suspend fun saveOrderNote(orderId: String, note: String, refresh: Boolean = true) {
        saveOrderNoteUseCase(orderId, note)
        if (refresh) refreshOrders().join()
    }

    suspend fun updateOrderStatus(orderId: String, status: String, refresh: Boolean = true) {
        updateOrderStatusUseCase(orderId, status)
        if (refresh) refreshOrders().join()
    }

    suspend fun deleteFullOrder(order: Order, refresh: Boolean = true) {
        deleteOrder(order)
        if (refresh) refreshOrders().join()
    }

    suspend fun handleRefund(order: Order, status: String, refresh: Boolean = true) {
        processOrderRefund(order, status)
        if (refresh) refreshOrders().join()
    }

    suspend fun fetchSupplierFulfillment(orderId: String): JsonObject =
        kotlinx.serialization.json.Json.parseToJsonElement(getSupplierFulfillment(orderId)).jsonObject

    fun refreshSupplierFulfillment(orderIds: List<String>, forceRefresh: Boolean = false) =
        viewModelScope.launch {
            requestedSupplierOrderIds.clear()
            requestedSupplierOrderIds.addAll(orderIds)
            val requestedIds = orderIds.toSet()
            val selectedOrders = _orders.value.filter { it.id in requestedIds }
            refreshSupplierFulfillmentFor(selectedOrders, forceRefresh)
        }

    private suspend fun refreshSupplierFulfillmentFor(
        orderList: List<Order>,
        forceRefresh: Boolean
    ) {
        orderList.forEach { order ->
            if (!hasSupplierItems(order)) {
                if (productsLoaded) {
                    _supplierFulfillment.value = _supplierFulfillment.value +
                        (order.id to SupplierFulfillmentUiState(status = "not_applicable"))
                }
                return@forEach
            }
            if (!forceRefresh && _supplierFulfillment.value.containsKey(order.id)) return@forEach
            if (!supplierFulfillmentRequests.add(order.id)) return@forEach

            _supplierFulfillment.value = _supplierFulfillment.value +
                (order.id to SupplierFulfillmentUiState(isLoading = true))
            try {
                safeFetch { kotlinx.serialization.json.Json.parseToJsonElement(getSupplierFulfillment(order.id)).jsonObject }
                    .onSuccess { payload ->
                        _supplierFulfillment.value = _supplierFulfillment.value + (
                            order.id to SupplierFulfillmentUiState(
                                status = payload["supplier_order_status"]?.jsonPrimitive?.contentOrNull
                                    ?: "not_ordered",
                                supplierOrderId = payload["supplier_order_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                                courier = payload["supplier_courier"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                                trackingId = payload["supplier_tracking_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                                updatedAt = payload["supplier_order_updated_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
                            )
                        )
                    }
                    .onFailure { error ->
                        _supplierFulfillment.value = _supplierFulfillment.value + (
                            order.id to SupplierFulfillmentUiState(
                                error = error.message ?: "সাপ্লায়ার তথ্য লোড হয়নি"
                            )
                        )
                    }
            } finally {
                supplierFulfillmentRequests.remove(order.id)
            }
        }
    }

    private fun hasSupplierItems(order: Order): Boolean {
        val productsById = _products.value.associateBy { it.id }
        return order.items.any { item ->
            val supplierId = item.supplierId ?: productsById[item.id]?.supplier_id
            !supplierId.isNullOrBlank() && supplierId != "own"
        }
    }

    fun orderSourceLabel(order: Order): String {
        val source = sequenceOf(order.source, order.order_source)
            .filterNotNull()
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            ?.lowercase()
        return when (source) {
            "web", "website", "browser", "storefront" -> "Web"
            "app", "android", "ios", "mobile" -> "App"
            null, "" -> "App"
            else -> if (source.contains("web")) "Web" else "App"
        }
    }

    fun supplierStatusLabel(status: String): String = when (status.lowercase()) {
        "not_ordered" -> "অর্ডার হয়নি"
        "ordered" -> "অর্ডার হয়েছে"
        "processing" -> "প্রসেসিং"
        "shipped" -> "শিপড"
        "delivered" -> "ডেলিভার্ড"
        "cancelled" -> "বাতিল"
        "returned" -> "রিটার্ন"
        "not_applicable" -> "প্রযোজ্য নয়"
        else -> status.ifBlank { "অজানা" }
    }

    suspend fun saveSupplierFulfillment(
        orderId: String,
        supplierOrderId: String,
        status: String,
        courier: String,
        trackingId: String,
        note: String,
        refresh: Boolean = true
    ) {
        saveSupplierFulfillmentUseCase(
            orderId, supplierOrderId, status, courier, trackingId, note
        )
        if (refresh) {
            refreshOrders().join()
            refreshSupplierFulfillment(listOf(orderId), forceRefresh = true).join()
        }
    }

    suspend fun dispatchCourier(
        order: Order,
        service: String,
        trackingId: String,
        refresh: Boolean = true
    ) {
        dispatchOrderCourier(order, service, trackingId)
        if (refresh) refreshOrders().join()
    }

    private suspend fun fetchOrdersSerialized(): List<Order> = orderRefreshMutex.withLock {
        getOrders().also { hasLoadedOrdersFromNetwork.set(true) }
    }

    private suspend fun <T> safeFetch(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }
}
