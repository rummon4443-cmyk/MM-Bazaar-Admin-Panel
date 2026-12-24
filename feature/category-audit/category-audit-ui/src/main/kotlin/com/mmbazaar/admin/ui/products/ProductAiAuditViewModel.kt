package com.mmbazaar.admin.ui.products

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.domain.categoryaudit.CategoryAuditRepositoryProvider
import com.mmbazaar.admin.domain.categoryaudit.RunCategoryAuditBatchUseCase
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

class ProductAiAuditViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? CategoryAuditRepositoryProvider)?.categoryAuditRepository
        ?: error("Application must provide CategoryAuditRepository")
    private val runBatchUseCase = RunCategoryAuditBatchUseCase(repository)

    suspend fun runBatch(limit: Int): JsonObject =
        Json.parseToJsonElement(runBatchUseCase(limit)).jsonObject
}
