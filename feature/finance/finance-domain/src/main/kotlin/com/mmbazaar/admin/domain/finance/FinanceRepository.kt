package com.mmbazaar.admin.domain.finance

import com.mmbazaar.admin.core.model.DashboardFinancialSummary
import com.mmbazaar.admin.core.model.Expense

/** Feature-owned contract for Finance operations consumed by presentation. */
interface FinanceRepository {
    suspend fun fetchExpenses(): List<Expense>
    suspend fun fetchExpensesPage(offset: Int, limit: Int): List<Expense>
    suspend fun fetchDashboardFinancialSummary(): DashboardFinancialSummary
    suspend fun addExpense(title: String, amount: Double)
    suspend fun deleteExpense(id: String)
}
