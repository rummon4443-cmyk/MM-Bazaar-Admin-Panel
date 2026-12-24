package com.mmbazaar.admin.domain.orders

import com.mmbazaar.admin.core.contracts.OrderMetricsDirectory
import com.mmbazaar.admin.core.model.Order
import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.core.model.Supplier
import com.mmbazaar.admin.core.model.GlobalSettings
import kotlinx.serialization.json.JsonObject

/** Feature-owned contract for order queries and order lifecycle operations. */
interface OrdersRepository : OrderMetricsDirectory {
    suspend fun fetchOrderProducts(): List<Product>
    suspend fun fetchOrderSuppliers(): List<Supplier>
    suspend fun fetchOrderSettings(): GlobalSettings
    fun readCachedOrders(): List<Order>
    override suspend fun fetchOrders(): List<Order>
    suspend fun updateOrderStatus(orderId: String, newStatus: String)
    suspend fun handleRefund(order: Order, status: String)
    suspend fun deleteFullOrder(order: Order)
    suspend fun saveOrderNote(orderId: String, note: String)
    suspend fun fetchSupplierFulfillment(orderId: String): JsonObject
    suspend fun saveSupplierFulfillment(orderId: String, supplierOrderId: String, status: String, courier: String, trackingId: String, note: String)
    suspend fun dispatchCourier(order: Order, service: String, trackingId: String)
}
