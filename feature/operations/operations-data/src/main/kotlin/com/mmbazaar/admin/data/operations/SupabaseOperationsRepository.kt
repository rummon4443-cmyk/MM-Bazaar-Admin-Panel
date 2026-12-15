package com.mmbazaar.admin.data.operations

import com.mmbazaar.admin.data.model.ActivityLog
import com.mmbazaar.admin.data.model.StaffMember
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.operations.OperationsRepository
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Operations-owned Supabase implementation preserving existing staff and audit behavior. */
class SupabaseOperationsRepository(
    private val client: SupabaseClient
) : OperationsRepository {
    private val json = client.json

    private suspend inline fun <reified T> fetchAllRows(path: String): List<T> {
        val pageSize = 500
        val all = mutableListOf<T>()
        var offset = 0
        while (true) {
            val raw = client.get(path, "$offset-${offset + pageSize - 1}")
            val page = json.decodeFromString<List<T>>(raw)
            all.addAll(page)
            if (page.size < pageSize) break
            offset += pageSize
        }
        return all
    }

    override suspend fun fetchStaff(): List<StaffMember> =
        fetchAllRows("staff?select=*&order=created_at.desc")

    override suspend fun saveStaff(
        id: String?,
        name: String,
        email: String,
        pass: String,
        role: String
    ) {
        if (id != null) {
            client.patch(
                "staff?id=eq.$id",
                buildJsonObject {
                    put("name", name)
                    put("role", role)
                }.toString()
            )
            return
        }

        val uid = client.signUpSecondary(email, pass, name)
        client.post(
            "staff",
            buildJsonObject {
                put("id", uid)
                put("uid", uid)
                put("name", name)
                put("email", email)
                put("role", role)
                put("is_active", true)
                put("created_at", operationsNowIso())
            }.toString(),
            upsert = true
        )
    }

    override suspend fun toggleBlockStaff(id: String, makeActive: Boolean) {
        client.patch(
            "staff?id=eq.$id",
            buildJsonObject { put("is_active", makeActive) }.toString()
        )
    }

    override suspend fun fetchLogsPage(offset: Int, limit: Int): List<ActivityLog> {
        require(offset >= 0) { "offset must not be negative" }
        require(limit in 1..100) { "limit must be between 1 and 100" }
        return json.decodeFromString(
            client.get("activity_logs?select=*&order=at.desc,id.desc", "$offset-${offset + limit - 1}")
        )
    }

    override suspend fun fetchLogs(): List<ActivityLog> =
        json.decodeFromString(
            client.get("activity_logs?select=*&order=at.desc,id.desc&limit=60")
        )

    override suspend fun logActivity(action: String) {
        runCatching {
            client.post(
                "activity_logs",
                buildJsonObject {
                    put("action", action)
                    put("at", operationsNowIso())
                    put("by", client.currentUserEmail ?: "Admin")
                }.toString()
            )
        }
    }
}

private fun operationsNowIso(): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date())
