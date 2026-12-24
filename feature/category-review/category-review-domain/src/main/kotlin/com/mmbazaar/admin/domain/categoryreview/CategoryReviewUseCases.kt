package com.mmbazaar.admin.domain.categoryreview

class GetCategoryReviewQueueUseCase(private val repository: CategoryReviewRepository) {
    suspend operator fun invoke(): CategoryReviewQueue = repository.fetchQueue()
}

class ApproveCategoryReviewUseCase(private val repository: CategoryReviewRepository) {
    suspend operator fun invoke(productId: String, categoryId: String): CategoryReviewQueue {
        require(productId.isNotBlank()) { "পণ্যের পরিচয় পাওয়া যায়নি" }
        require(categoryId.isNotBlank()) { "ক্যাটাগরি নির্বাচন করুন" }
        repository.approveReview(productId, categoryId)
        return repository.fetchQueue()
    }
}
