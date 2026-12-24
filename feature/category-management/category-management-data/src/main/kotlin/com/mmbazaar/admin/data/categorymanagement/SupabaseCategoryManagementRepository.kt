package com.mmbazaar.admin.data.categorymanagement

import com.mmbazaar.admin.core.model.Category
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.categorymanagement.CategoryManagementRepository
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Category-owned Supabase data source. It writes only the categories table. */
class SupabaseCategoryManagementRepository(
    private val client: SupabaseClient
) : CategoryManagementRepository {
    override suspend fun fetchCategories(): List<Category> {
        val raw = client.get("categories?select=*&order=sort_order.asc")
        return client.json.decodeFromString(raw)
    }

    override suspend fun saveCategory(id: String?, name: String, sortOrder: Int, active: Boolean) {
        val body = buildJsonObject {
            put("name", name.trim())
            put("sort_order", sortOrder)
            put("is_active", active)
            if (id == null) {
                put("icon_url", "")
                put("created_at", categoryNowIso())
            }
        }.toString()
        if (id == null) client.post("categories", body)
        else client.patch("categories?id=eq.$id", body)
    }

    override suspend fun deleteCategory(id: String) {
        client.delete("categories?id=eq.$id")
    }
}

private fun categoryNowIso(): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date())
