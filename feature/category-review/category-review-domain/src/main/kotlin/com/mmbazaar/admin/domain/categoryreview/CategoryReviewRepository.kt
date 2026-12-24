package com.mmbazaar.admin.domain.categoryreview

import com.mmbazaar.admin.core.model.Category
import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.core.model.ProductCategoryReview

data class CategoryReviewQueue(
    val categories: List<Category>,
    val products: List<Product>,
    val reviews: List<ProductCategoryReview>
)

interface CategoryReviewRepository {
    suspend fun fetchQueue(): CategoryReviewQueue
    suspend fun approveReview(productId: String, categoryId: String)
}

interface CategoryReviewRepositoryProvider {
    val categoryReviewRepository: CategoryReviewRepository
}
