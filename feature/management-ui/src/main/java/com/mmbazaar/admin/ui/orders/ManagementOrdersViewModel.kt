package com.mmbazaar.admin.ui.orders
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.data.repository.AdminRepository
import com.mmbazaar.admin.data.repository.LegacyOrdersRepository
import com.mmbazaar.admin.data.repository.contracts.OrdersRepository

class ManagementOrdersViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: OrdersRepository = LegacyOrdersRepository(AdminRepository(SupabaseClient(app)))
    suspend fun handleRefund(order: Order, status: String) = repository.handleRefund(order, status)
}
