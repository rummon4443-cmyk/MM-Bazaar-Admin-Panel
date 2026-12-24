package com.mmbazaar.admin.domain.productnotifications

data class ProductNotificationsSummary(
    val ownLowStock: Int = 0,
    val ownOutOfStock: Int = 0,
    val supplierLowStock: Int = 0,
    val supplierOutOfStock: Int = 0,
    val pendingCategoryReviews: Int = 0
)

interface ProductNotificationsRepository {
    suspend fun fetchSummary(): ProductNotificationsSummary
}

interface ProductNotificationsRepositoryProvider {
    val productNotificationsRepository: ProductNotificationsRepository
}
