package com.mmbazaar.admin.ui.products

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.domain.catalog.CatalogRepositoryProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** AI category audit state is owned by this workflow only. */
class ProductAiAuditViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? CatalogRepositoryProvider)?.catalogRepository
        ?: error("Application must provide CatalogRepository")

    suspend fun runBatch(limit: Int): JsonObject = withContext(Dispatchers.IO) {
        Json.parseToJsonElement(repository.runCategoryVisionBatch(limit)).jsonObject
    }

    suspend fun refreshProducts() = withContext(Dispatchers.IO) { repository.fetchProducts() }
}
