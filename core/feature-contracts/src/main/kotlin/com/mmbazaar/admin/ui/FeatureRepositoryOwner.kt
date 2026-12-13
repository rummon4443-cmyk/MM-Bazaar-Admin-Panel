package com.mmbazaar.admin.ui

import com.mmbazaar.admin.domain.customer.CustomerRepository
import com.mmbazaar.admin.domain.finance.FinanceRepository
import com.mmbazaar.admin.domain.orders.OrdersRepository

/** Application composition contract for feature-owned repositories. */
interface FeatureRepositoryOwner {
    val ordersRepository: OrdersRepository
    val financeRepository: FinanceRepository
    val customerRepository: CustomerRepository
}
