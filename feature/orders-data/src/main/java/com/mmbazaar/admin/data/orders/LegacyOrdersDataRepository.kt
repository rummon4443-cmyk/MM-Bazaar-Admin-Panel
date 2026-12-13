package com.mmbazaar.admin.data.orders

import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.data.repository.AdminRepository
import com.mmbazaar.admin.data.repository.LegacyOrdersRepository
import com.mmbazaar.admin.domain.orders.OrdersRepository
import kotlinx.serialization.json.JsonObject

/**
 * Transitional feature adapter. It owns the Orders domain boundary while the
 * legacy AdminRepository implementation is being split into focused data sources.
 */
class LegacyOrdersDataRepository(client: SupabaseClient) : OrdersRepository {
    private val delegate = LegacyOrdersRepository(AdminRepository(client))

    override fun readCachedOrders(): List<Order> = delegate.readCachedOrders()
    override suspend fun fetchOrders(): List<Order> = delegate.fetchOrders()
    override suspend fun updateOrderStatus(orderId: String, newStatus: String) =
        delegate.updateOrderStatus(orderId, newStatus)
    override suspend fun handleRefund(order: Order, status: String) =
        delegate.handleRefund(order, status)
    override suspend fun deleteFullOrder(order: Order) = delegate.deleteFullOrder(order)
    override suspend fun saveOrderNote(orderId: String, note: String) =
        delegate.saveOrderNote(orderId, note)
    override suspend fun fetchSupplierFulfillment(orderId: String): JsonObject =
        delegate.fetchSupplierFulfillment(orderId)
    override suspend fun saveSupplierFulfillment(
        orderId: String,
        supplierOrderId: String,
        status: String,
        courier: String,
        trackingId: String,
        note: String
    ) = delegate.saveSupplierFulfillment(
        orderId, supplierOrderId, status, courier, trackingId, note
    )
    override suspend fun dispatchCourier(order: Order, service: String, trackingId: String) =
        delegate.dispatchCourier(order, service, trackingId)
}
