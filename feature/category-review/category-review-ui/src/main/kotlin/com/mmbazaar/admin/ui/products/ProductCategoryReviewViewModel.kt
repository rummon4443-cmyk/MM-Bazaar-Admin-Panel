package com.mmbazaar.admin.ui.products

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.core.model.Category
import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.core.model.ProductCategoryReview
import com.mmbazaar.admin.domain.categoryreview.ApproveCategoryReviewUseCase
import com.mmbazaar.admin.domain.categoryreview.CategoryReviewQueue
import com.mmbazaar.admin.domain.categoryreview.CategoryReviewRepositoryProvider
import com.mmbazaar.admin.domain.categoryreview.GetCategoryReviewQueueUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProductCategoryReviewViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? CategoryReviewRepositoryProvider)?.categoryReviewRepository
        ?: error("Application must provide CategoryReviewRepository")
    private val getQueue = GetCategoryReviewQueueUseCase(repository)
    private val approveReview = ApproveCategoryReviewUseCase(repository)
    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories = _categories.asStateFlow()
    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products = _products.asStateFlow()
    private val _reviews = MutableStateFlow<List<ProductCategoryReview>>(emptyList())
    val reviews = _reviews.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun refresh() = viewModelScope.launch {
        try {
            applyQueue(withContext(Dispatchers.IO) { getQueue() })
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            _message.value = "রিভিউ লোড হয়নি: ${error.message}"
        }
    }

    fun approve(productId: String, categoryId: String) = viewModelScope.launch {
        try {
            applyQueue(withContext(Dispatchers.IO) { approveReview(productId, categoryId) })
            _message.value = "ক্যাটাগরি রিভিউ সম্পন্ন"
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            _message.value = "ক্যাটাগরি সেভ হয়নি: ${error.message}"
        }
    }

    fun consumeMessage() { _message.value = null }

    private fun applyQueue(queue: CategoryReviewQueue) {
        _categories.value = queue.categories
        _products.value = queue.products
        _reviews.value = queue.reviews
    }
}
