package com.mmbazaar.admin.domain.orders

import com.mmbazaar.admin.domain.orders.model.Order
import com.mmbazaar.admin.domain.orders.model.OrderProduct
import com.mmbazaar.admin.domain.orders.model.OrderStoreSettings
import com.mmbazaar.admin.domain.orders.model.OrderSupplier

/** Feature-owned contract for order queries and order lifecycle operations. */
interface OrdersRepository {
    suspend fun fetchOrderProducts(): List<OrderProduct>
    suspend fun fetchOrderSuppliers(): List<OrderSupplier>
    suspend fun fetchOrderSettings(): OrderStoreSettings
    fun readCachedOrders(): List<Order>
    suspend fun fetchOrders(): List<Order>
    suspend fun updateOrderStatus(orderId: String, newStatus: String)
    suspend fun handleRefund(order: Order, status: String)
    suspend fun deleteFullOrder(order: Order)
    suspend fun saveOrderNote(orderId: String, note: String)
    suspend fun fetchSupplierFulfillment(orderId: String): String
    suspend fun saveSupplierFulfillment(orderId: String, supplierOrderId: String, status: String, courier: String, trackingId: String, note: String)
    suspend fun dispatchCourier(order: Order, service: String, trackingId: String)
}
