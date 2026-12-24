package com.mmbazaar.admin.domain.categoryaudit

class RunCategoryAuditBatchUseCase(private val repository: CategoryAuditRepository) {
    suspend operator fun invoke(limit: Int): String {
        require(limit > 0) { "অডিট ব্যাচের সীমা শূন্যের বেশি হতে হবে" }
        return repository.runBatch(limit.coerceAtMost(10))
    }
}
