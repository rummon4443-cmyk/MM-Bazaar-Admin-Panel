package com.mmbazaar.admin.data.repository.contracts

import android.graphics.Bitmap
import com.mmbazaar.admin.data.model.*
import kotlinx.serialization.json.JsonObject

interface FinanceRepository {
    suspend fun fetchExpenses(): List<Expense>
    suspend fun fetchDashboardFinancialSummary(): DashboardFinancialSummary
    suspend fun addExpense(title: String, amount: Double)
    suspend fun deleteExpense(id: String)
}
