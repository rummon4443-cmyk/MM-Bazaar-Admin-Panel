package com.mmbazaar.admin.ui.orders

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.domain.orders.OrdersRepository
import com.mmbazaar.admin.ui.FeatureRepositoryOwner
import kotlinx.serialization.json.JsonObject

/** Orders feature command/query boundary, isolated from the app-wide state facade. */
class OrdersViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: OrdersRepository =
        (app as? FeatureRepositoryOwner)?.ordersRepository
            ?: error("Application must provide OrdersRepository")

    suspend fun saveOrderNote(orderId: String, note: String) = repository.saveOrderNote(orderId, note)
    suspend fun updateOrderStatus(orderId: String, status: String) = repository.updateOrderStatus(orderId, status)
    suspend fun deleteFullOrder(order: Order) = repository.deleteFullOrder(order)
    suspend fun fetchSupplierFulfillment(orderId: String): JsonObject = repository.fetchSupplierFulfillment(orderId)
    suspend fun saveSupplierFulfillment(orderId: String, supplierOrderId: String, status: String, courier: String, trackingId: String, note: String) =
        repository.saveSupplierFulfillment(orderId, supplierOrderId, status, courier, trackingId, note)
    suspend fun dispatchCourier(order: Order, service: String, trackingId: String) =
        repository.dispatchCourier(order, service, trackingId)
}
