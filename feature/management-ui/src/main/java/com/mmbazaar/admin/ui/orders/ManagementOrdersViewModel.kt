package com.mmbazaar.admin.ui.orders

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.domain.orders.OrdersRepository
import com.mmbazaar.admin.ui.FeatureRepositoryOwner

/** Compatibility command entry point for refund dialogs, backed by OrdersRepository. */
class ManagementOrdersViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: OrdersRepository =
        (app as? FeatureRepositoryOwner)?.ordersRepository
            ?: error("Application must provide OrdersRepository")

    suspend fun handleRefund(order: Order, status: String) =
        repository.handleRefund(order, status)
}
