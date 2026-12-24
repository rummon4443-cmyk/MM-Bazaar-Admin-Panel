package com.mmbazaar.admin.ui.supplierproducts

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.domain.supplierproducts.SupplierProductsRepository
import com.mmbazaar.admin.domain.supplierproducts.GetSupplierProductsUseCase
import com.mmbazaar.admin.domain.supplierproducts.DeleteSupplierProductUseCase
import com.mmbazaar.admin.domain.supplierproducts.SetSupplierProductStockUseCase
import com.mmbazaar.admin.domain.supplierproducts.SupplierProductsRepositoryProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Isolated state for the supplier product catalog; no supplier-order or settlement state. */
class SupplierProductsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: SupplierProductsRepository = (app as? SupplierProductsRepositoryProvider)?.supplierProductsRepository
        ?: error("Application must provide SupplierProductsRepository")
    private val getProducts = GetSupplierProductsUseCase(repository)
    private val deleteProductUseCase = DeleteSupplierProductUseCase(repository)
    private val setStockUseCase = SetSupplierProductStockUseCase(repository)
    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products = _products.asStateFlow()
    private val _loading = MutableStateFlow(false)
    val loading = _loading.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    fun deleteProduct(id: String) = viewModelScope.launch {
        try {
            deleteProductUseCase(id)
            _products.value = getProducts()
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (error: Exception) { _error.value = error.message ?: "সাপ্লায়ার পণ্য মুছতে পারেনি" }
    }

    fun setStock(id: String, stock: Int) = viewModelScope.launch {
        try {
            setStockUseCase(id, stock)
            _products.value = repository.fetchProducts()
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (error: Exception) { _error.value = error.message ?: "সাপ্লায়ার স্টক আপডেট হয়নি" }
    }

    fun refresh() = viewModelScope.launch {
        _loading.value = true
        _error.value = null
        try { _products.value = repository.fetchProducts() }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (error: Exception) { _error.value = error.message ?: "সাপ্লায়ার পণ্য লোড করা যায়নি" }
        finally { _loading.value = false }
    }
}
