package com.mmbazaar.admin.data.finance

import com.mmbazaar.admin.data.model.DashboardFinancialSummary
import com.mmbazaar.admin.data.model.Expense
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.finance.FinanceRepository
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Finance-owned Supabase implementation. Existing expense query paths, pagination,
 * RPC name, insert payload and activity-log side effect are preserved.
 */
class SupabaseFinanceRepository(
    private val client: SupabaseClient
) : FinanceRepository {
    private val json = client.json

    override suspend fun fetchExpensesPage(offset: Int, limit: Int): List<Expense> {
        require(offset >= 0) { "offset must not be negative" }
        require(limit in 1..100) { "limit must be between 1 and 100" }
        val raw = client.get(
            "expenses?select=*&order=created_at.desc,id.desc",
            "$offset-${offset + limit - 1}"
        )
        return json.decodeFromString(raw)
    }

    override suspend fun fetchExpenses(): List<Expense> {
        val pageSize = 500
        val all = mutableListOf<Expense>()
        var offset = 0
        while (true) {
            val raw = client.get(
                "expenses?select=*&order=created_at.desc,id.desc",
                "$offset-${offset + pageSize - 1}"
            )
            val page = json.decodeFromString<List<Expense>>(raw)
            all.addAll(page)
            if (page.size < pageSize) break
            offset += pageSize
        }
        return all
    }

    override suspend fun fetchDashboardFinancialSummary(): DashboardFinancialSummary =
        json.decodeFromString(
            client.rpc("admin_get_dashboard_financial_summary", "{}")
        )

    override suspend fun addExpense(title: String, amount: Double) {
        require(title.isNotBlank()) { "খরচের বিবরণ লিখুন" }
        require(amount.isFinite() && amount > 0.0) { "খরচের পরিমাণ শূন্যের বেশি হতে হবে" }
        val body = buildJsonObject {
            put("title", title)
            put("amount", amount)
            put("by", client.currentUserEmail ?: "admin")
            put("created_at", financeNowIso())
        }.toString()
        client.post("expenses", body)

        // Preserve AdminRepository.logActivity's best-effort side effect.
        runCatching {
            client.post(
                "activity_logs",
                buildJsonObject {
                    put("action", "নতুন খরচ: $title ৳${amount.toInt()}")
                    put("at", financeNowIso())
                    put("by", client.currentUserEmail ?: "Admin")
                }.toString()
            )
        }
    }

    override suspend fun deleteExpense(id: String) {
        client.delete("expenses?id=eq.$id")
    }
}

private fun financeNowIso(): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date())
