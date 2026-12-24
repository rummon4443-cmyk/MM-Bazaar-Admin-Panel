package com.mmbazaar.admin.ui.products

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.core.model.Category
import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.core.model.ProductCategoryReview
import com.mmbazaar.admin.domain.catalog.CatalogRepositoryProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Human category-review queue state and approval actions. */
class ProductCategoryReviewViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? CatalogRepositoryProvider)?.catalogRepository
        ?: error("Application must provide CatalogRepository")
    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories = _categories.asStateFlow()
    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products = _products.asStateFlow()
    private val _reviews = MutableStateFlow<List<ProductCategoryReview>>(emptyList())
    val reviews = _reviews.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun refresh() = viewModelScope.launch {
        runCatching {
            withContext(Dispatchers.IO) {
                Triple(repository.fetchCategories(), repository.fetchProducts(), repository.fetchCategoryReviews())
            }
        }.onSuccess {
            _categories.value = it.first.filter(Category::is_active)
            _products.value = it.second
            _reviews.value = it.third
        }.onFailure { _message.value = "রিভিউ লোড হয়নি: ${it.message}" }
    }

    fun approve(productId: String, categoryId: String) = viewModelScope.launch {
        runCatching {
            withContext(Dispatchers.IO) {
                repository.approveCategoryReview(productId, categoryId)
                Triple(repository.fetchCategories(), repository.fetchProducts(), repository.fetchCategoryReviews())
            }
        }.onSuccess {
            _categories.value = it.first.filter(Category::is_active)
            _products.value = it.second
            _reviews.value = it.third
            _message.value = "ক্যাটাগরি রিভিউ সম্পন্ন"
        }.onFailure { _message.value = "ক্যাটাগরি সেভ হয়নি: ${it.message}" }
    }

    fun consumeMessage() { _message.value = null }
}
