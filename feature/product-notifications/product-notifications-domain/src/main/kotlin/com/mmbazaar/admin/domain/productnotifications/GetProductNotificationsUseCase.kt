package com.mmbazaar.admin.domain.productnotifications

class GetProductNotificationsUseCase(
    private val repository: ProductNotificationsRepository
) {
    suspend operator fun invoke(): ProductNotificationsSummary = repository.fetchSummary()
}
