package com.mmbazaar.admin.data.repository.contracts

import android.graphics.Bitmap
import com.mmbazaar.admin.data.model.*
import kotlinx.serialization.json.JsonObject

interface OrdersRepository {
    fun readCachedOrders(): List<Order>
    suspend fun fetchOrders(): List<Order>
    suspend fun updateOrderStatus(orderId: String, newStatus: String)
    suspend fun handleRefund(order: Order, status: String)
    suspend fun deleteFullOrder(order: Order)
    suspend fun saveOrderNote(orderId: String, note: String)
    suspend fun fetchSupplierFulfillment(orderId: String): JsonObject
    suspend fun saveSupplierFulfillment(orderId: String, supplierOrderId: String, status: String, courier: String, trackingId: String, note: String)
    suspend fun dispatchCourier(order: Order, service: String, trackingId: String)
}
