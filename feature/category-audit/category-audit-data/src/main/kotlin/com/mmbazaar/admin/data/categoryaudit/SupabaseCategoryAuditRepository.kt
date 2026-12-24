package com.mmbazaar.admin.data.categoryaudit

import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.categoryaudit.CategoryAuditRepository
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Runs the category-audit Edge Function without depending on catalog feature internals. */
class SupabaseCategoryAuditRepository(
    private val client: SupabaseClient
) : CategoryAuditRepository {
    override suspend fun runBatch(limit: Int): String {
        val payload = buildJsonObject {
            put("action", "batch")
            put("limit", limit.coerceIn(1, 10))
        }.toString()
        return client.invokeFunction("audit-product-categories", payload)
    }
}
