package com.mmbazaar.admin.data.orders

import com.mmbazaar.admin.core.model.Order as CoreOrder
import com.mmbazaar.admin.domain.orders.model.Order
import com.mmbazaar.admin.domain.orders.model.OrderProduct
import com.mmbazaar.admin.domain.orders.model.OrderStoreSettings
import com.mmbazaar.admin.domain.orders.model.OrderSupplier
import com.mmbazaar.admin.core.model.Product as CoreProduct
import com.mmbazaar.admin.core.model.GlobalSettings as CoreGlobalSettings
import com.mmbazaar.admin.core.model.Supplier as CoreSupplier
import com.mmbazaar.admin.data.model.SettingRow
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.orders.OrdersRepository
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Orders-owned Supabase implementation. RPC names, parameter keys, cache keys,
 * activity-log side effects and supplier fulfillment payloads preserve the
 * legacy AdminRepository contract.
 */
class SupabaseOrdersRepository(
    private val client: SupabaseClient
) : OrdersRepository {
    private val json = client.json

    override fun readCachedOrders(): List<Order> =
        client.readCache("orders")
            ?.let { runCatching { json.decodeFromString<List<CoreOrder>>(it).map { row -> row.toOrdersDomain() } }.getOrNull() }
            ?: emptyList()

    override suspend fun fetchOrders(): List<Order> {
        val rows = fetchAllRows<CoreOrder>("rpc/admin_get_orders?select=*")
        client.saveCache("orders", json.encodeToString(rows))
        return rows.map { it.toOrdersDomain() }
    }

    override suspend fun fetchOrderProducts(): List<OrderProduct> {
        val products = fetchAllRows<CoreProduct>("rpc/admin_get_products")
        client.saveCache("products", json.encodeToString(products))
        return products.map { it.toOrdersDomain() }
    }

    override suspend fun fetchOrderSuppliers(): List<OrderSupplier> =
        fetchAllRows<CoreSupplier>("suppliers?select=*&order=created_at.desc").map { it.toOrdersDomain() }

    override suspend fun fetchOrderSettings(): OrderStoreSettings {
        val rows = json.decodeFromString<List<SettingRow>>(
            client.rpc("admin_get_settings", "{}")
        )
        var settings = CoreGlobalSettings()
        rows.forEach { row ->
            if (row.id == "global_config") {
                runCatching { settings = json.decodeFromJsonElement(row.data) }
            }
        }
        return settings.toOrdersDomain()
    }

    private suspend inline fun <reified T> fetchAllRows(path: String): List<T> {
        val pageSize = 500
        val all = mutableListOf<T>()
        var offset = 0
        while (true) {
            val raw = client.get(path, "$offset-${offset + pageSize - 1}")
            val page = json.decodeFromString<List<T>>(raw)
            all.addAll(page)
            if (page.size < pageSize) break
            offset += pageSize
        }
        return all
    }

    override suspend fun updateOrderStatus(orderId: String, newStatus: String) {
        val params = buildJsonObject {
            put("p_order_id", orderId)
            put("p_new_status", newStatus)
        }.toString()
        client.rpc("admin_update_order_status", params)
        logActivity("অর্ডার #${orderId.take(8)} → $newStatus")
    }

    override suspend fun handleRefund(order: Order, status: String) {
        client.rpc(
            "admin_handle_order_refund",
            buildJsonObject {
                put("p_order_id", order.id)
                put("p_refund_status", status)
            }.toString()
        )
        logActivity("রিফান্ড $status: #${order.id.take(8)}")
    }

    override suspend fun deleteFullOrder(order: Order) {
        client.rpc(
            "admin_delete_order",
            buildJsonObject { put("p_order_id", order.id) }.toString()
        )
        logActivity("অর্ডার ডিলিট: #${order.id.take(8)}")
    }

    override suspend fun saveOrderNote(orderId: String, note: String) {
        client.rpc(
            "admin_save_order_note",
            buildJsonObject {
                put("p_order_id", orderId)
                put("p_note", note)
            }.toString()
        )
    }

    override suspend fun fetchSupplierFulfillment(orderId: String): String {
        val response = client.rpc(
            "admin_get_supplier_fulfillment",
            buildJsonObject { put("p_order_id", orderId) }.toString()
        )
        return response
    }

    override suspend fun saveSupplierFulfillment(
        orderId: String,
        supplierOrderId: String,
        status: String,
        courier: String,
        trackingId: String,
        note: String
    ) {
        client.rpc(
            "admin_save_supplier_fulfillment",
            buildJsonObject {
                put("p_order_id", orderId)
                put("p_supplier_order_id", supplierOrderId)
                put("p_supplier_order_status", status)
                put("p_supplier_courier", courier)
                put("p_supplier_tracking_id", trackingId)
                put("p_supplier_order_note", note)
            }.toString()
        )
        logActivity("সাপ্লায়ার fulfillment $status: #${orderId.take(8)}")
    }

    override suspend fun dispatchCourier(order: Order, service: String, trackingId: String) {
        client.rpc(
            "admin_dispatch_order",
            buildJsonObject {
                put("p_order_id", order.id)
                put("p_service", service)
                put("p_tracking_id", trackingId)
            }.toString()
        )
        logActivity("কুরিয়ার ($service): #${order.id.take(8)} ($trackingId)")
    }

    private suspend fun logActivity(action: String) {
        runCatching {
            client.post(
                "activity_logs",
                buildJsonObject {
                    put("action", action)
                    put("at", ordersNowIso())
                    put("by", client.currentUserEmail ?: "Admin")
                }.toString()
            )
        }
    }
}

private fun ordersNowIso(): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date())
