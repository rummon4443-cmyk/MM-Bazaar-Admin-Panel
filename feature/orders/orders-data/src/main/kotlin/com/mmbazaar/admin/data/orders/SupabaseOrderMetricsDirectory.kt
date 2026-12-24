package com.mmbazaar.admin.data.orders

import com.mmbazaar.admin.core.contracts.OrderMetricsDirectory
import com.mmbazaar.admin.core.model.Order
import com.mmbazaar.admin.data.remote.SupabaseClient
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

/**
 * Narrow compatibility adapter for dashboard metrics.
 * The Orders feature owns its own domain model; dashboard receives the legacy
 * shared read model only through this explicit cross-feature contract.
 */
class SupabaseOrderMetricsDirectory(
    private val client: SupabaseClient
) : OrderMetricsDirectory {
    private val json = client.json

    fun readCachedOrders(): List<Order> =
        client.readCache("orders")
            ?.let { runCatching { json.decodeFromString<List<Order>>(it) }.getOrNull() }
            ?: emptyList()

    override suspend fun fetchOrders(): List<Order> {
        val all = mutableListOf<Order>()
        var offset = 0
        val pageSize = 500
        while (true) {
            val raw = client.get("rpc/admin_get_orders?select=*", "$offset-${offset + pageSize - 1}")
            val page = json.decodeFromString<List<Order>>(raw)
            all.addAll(page)
            if (page.size < pageSize) break
            offset += pageSize
        }
        client.saveCache("orders", json.encodeToString(all))
        return all
    }
}
