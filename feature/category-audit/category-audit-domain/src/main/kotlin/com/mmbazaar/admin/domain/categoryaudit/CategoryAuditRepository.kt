package com.mmbazaar.admin.domain.categoryaudit

interface CategoryAuditRepository {
    suspend fun runBatch(limit: Int): String
}

interface CategoryAuditRepositoryProvider {
    val categoryAuditRepository: CategoryAuditRepository
}
