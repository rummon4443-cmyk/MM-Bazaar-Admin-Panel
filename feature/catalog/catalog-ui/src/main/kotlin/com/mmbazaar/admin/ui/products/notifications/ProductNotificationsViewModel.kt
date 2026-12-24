package com.mmbazaar.admin.ui.products

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.domain.catalog.CatalogRepositoryProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Product alert counts are computed and refreshed independently of the product list. */
class ProductNotificationsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? CatalogRepositoryProvider)?.catalogRepository
        ?: error("Application must provide CatalogRepository")
    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products = _products.asStateFlow()
    private val _reviewCount = MutableStateFlow(0)
    val reviewCount = _reviewCount.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun refresh() = viewModelScope.launch {
        runCatching {
            withContext(Dispatchers.IO) {
                repository.fetchProducts() to repository.fetchCategoryReviews().size
            }
        }.onSuccess {
            _products.value = it.first
            _reviewCount.value = it.second
        }.onFailure { _message.value = "নোটিফিকেশন লোড হয়নি: ${it.message}" }
    }
}
