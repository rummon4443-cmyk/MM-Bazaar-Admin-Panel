package com.mmbazaar.admin.domain.finance

import com.mmbazaar.admin.data.model.DashboardFinancialSummary
import com.mmbazaar.admin.data.model.Expense

/** Feature-owned contract for Finance operations consumed by presentation. */
interface FinanceRepository {
    suspend fun fetchExpenses(): List<Expense>
    suspend fun fetchExpensesPage(offset: Int, limit: Int): List<Expense>
    suspend fun fetchDashboardFinancialSummary(): DashboardFinancialSummary
    suspend fun fetchOrderSourceRecords(): List<FinanceOrderSourceRecord>
    suspend fun addExpense(title: String, amount: Double)
    suspend fun deleteExpense(id: String)
}
