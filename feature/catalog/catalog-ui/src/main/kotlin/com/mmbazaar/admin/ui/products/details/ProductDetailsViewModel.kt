package com.mmbazaar.admin.ui.products

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.core.model.Category
import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.domain.catalog.CatalogRepositoryProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Product details owns only its read model and destructive action. */
class ProductDetailsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? CatalogRepositoryProvider)?.catalogRepository
        ?: error("Application must provide CatalogRepository")
    var products: List<Product> = emptyList()
        private set
    var categories: List<Category> = emptyList()
        private set

    suspend fun refresh() = withContext(Dispatchers.IO) {
        products = repository.fetchProducts()
        categories = repository.fetchCategories()
    }

    fun productSourceLabel(product: Product): String = when {
        product.supplier_id.isNullOrBlank() || product.supplier_id == "own" -> "নিজস্ব স্টক"
        !product.supplier_product_id.isNullOrBlank() -> "সিঙ্ক প্রোডাক্ট"
        else -> "সাপ্লায়ার"
    }

    suspend fun deleteProduct(id: String) = withContext(Dispatchers.IO) {
        repository.deleteProduct(id)
        products = repository.fetchProducts()
    }
}
