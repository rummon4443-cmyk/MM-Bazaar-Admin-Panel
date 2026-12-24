package com.mmbazaar.admin.ui.ownproducts

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.domain.ownproducts.OwnProductRepository
import com.mmbazaar.admin.domain.ownproducts.OwnProductRepositoryProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Own-catalog state holder; it never reads the supplier repository or shared product-list state. */
class OwnProductsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: OwnProductRepository = (app as? OwnProductRepositoryProvider)?.ownProductRepository
        ?: error("Application must provide OwnProductRepository")
    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products = _products.asStateFlow()
    private val _loading = MutableStateFlow(false)
    val loading = _loading.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    fun refresh() = viewModelScope.launch {
        _loading.value = true
        _error.value = null
        try { _products.value = repository.fetchProducts() }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (error: Exception) { _error.value = error.message ?: "নিজস্ব পণ্য লোড করা যায়নি" }
        finally { _loading.value = false }
    }
}
