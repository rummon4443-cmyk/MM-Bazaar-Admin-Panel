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

/** Stock-only state and actions; independent from product-list and editor state. */
class ProductStockViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? CatalogRepositoryProvider)?.catalogRepository
        ?: error("Application must provide CatalogRepository")
    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products = _products.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun refresh() = viewModelScope.launch {
        runCatching { withContext(Dispatchers.IO) { repository.fetchProducts() } }
            .onSuccess { _products.value = it }
            .onFailure { _message.value = "স্টক তালিকা লোড হয়নি: ${it.message}" }
    }

    fun adjust(product: Product, delta: Int) = viewModelScope.launch {
        if (delta < 0 && product.stock <= 0) {
            _message.value = "স্টক শূন্যের নিচে নামানো যাবে না"
            return@launch
        }
        runCatching {
            withContext(Dispatchers.IO) { repository.adjustSimpleStock(product.id, product.stock, delta) }
            withContext(Dispatchers.IO) { repository.fetchProducts() }
        }.onSuccess {
            _products.value = it
            _message.value = "স্টক আপডেট হয়েছে"
        }.onFailure { _message.value = "স্টক আপডেট হয়নি: ${it.message}" }
    }

    fun consumeMessage() { _message.value = null }
}
