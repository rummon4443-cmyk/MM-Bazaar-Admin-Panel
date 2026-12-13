package com.mmbazaar.admin.domain.orders

/** Application composition boundary for the Orders feature. */
interface OrdersRepositoryProvider {
    val ordersRepository: OrdersRepository
}
