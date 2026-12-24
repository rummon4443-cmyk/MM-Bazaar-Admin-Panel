package com.mmbazaar.admin.domain.orders.usecase

import com.mmbazaar.admin.domain.orders.OrdersRepository
import com.mmbazaar.admin.domain.orders.model.Order

class GetOrders(private val repository: OrdersRepository) {
    suspend operator fun invoke(): List<Order> = repository.fetchOrders()
}
class GetCachedOrders(private val repository: OrdersRepository) {
    operator fun invoke(): List<Order> = repository.readCachedOrders()
}
class GetOrderProducts(private val repository: OrdersRepository) {
    suspend operator fun invoke() = repository.fetchOrderProducts()
}
class GetOrderSuppliers(private val repository: OrdersRepository) {
    suspend operator fun invoke() = repository.fetchOrderSuppliers()
}
class GetOrderStoreSettings(private val repository: OrdersRepository) {
    suspend operator fun invoke() = repository.fetchOrderSettings()
}
class UpdateOrderStatus(private val repository: OrdersRepository) {
    suspend operator fun invoke(orderId: String, status: String) = repository.updateOrderStatus(orderId, status)
}
class ProcessOrderRefund(private val repository: OrdersRepository) {
    suspend operator fun invoke(order: Order, status: String) = repository.handleRefund(order, status)
}
class DeleteOrder(private val repository: OrdersRepository) {
    suspend operator fun invoke(order: Order) = repository.deleteFullOrder(order)
}
class SaveOrderNote(private val repository: OrdersRepository) {
    suspend operator fun invoke(orderId: String, note: String) = repository.saveOrderNote(orderId, note)
}
class GetSupplierFulfillment(private val repository: OrdersRepository) {
    suspend operator fun invoke(orderId: String) = repository.fetchSupplierFulfillment(orderId)
}
class SaveSupplierFulfillment(private val repository: OrdersRepository) {
    suspend operator fun invoke(
        orderId: String, supplierOrderId: String, status: String,
        courier: String, trackingId: String, note: String
    ) = repository.saveSupplierFulfillment(orderId, supplierOrderId, status, courier, trackingId, note)
}
class DispatchOrderCourier(private val repository: OrdersRepository) {
    suspend operator fun invoke(order: Order, service: String, trackingId: String) =
        repository.dispatchCourier(order, service, trackingId)
}
