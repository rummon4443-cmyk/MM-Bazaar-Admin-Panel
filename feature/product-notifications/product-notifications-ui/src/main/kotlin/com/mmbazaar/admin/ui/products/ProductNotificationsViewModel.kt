package com.mmbazaar.admin.ui.products

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.domain.productnotifications.GetProductNotificationsUseCase
import com.mmbazaar.admin.domain.productnotifications.ProductNotificationsRepositoryProvider
import com.mmbazaar.admin.domain.productnotifications.ProductNotificationsSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProductNotificationsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? ProductNotificationsRepositoryProvider)?.productNotificationsRepository
        ?: error("Application must provide ProductNotificationsRepository")
    private val getSummary = GetProductNotificationsUseCase(repository)
    private val _summary = MutableStateFlow(ProductNotificationsSummary())
    val summary = _summary.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun refresh() = viewModelScope.launch {
        try {
            _summary.value = withContext(Dispatchers.IO) { getSummary() }
            _message.value = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            _message.value = "নোটিফিকেশন লোড হয়নি: ${error.message}"
        }
    }
}
