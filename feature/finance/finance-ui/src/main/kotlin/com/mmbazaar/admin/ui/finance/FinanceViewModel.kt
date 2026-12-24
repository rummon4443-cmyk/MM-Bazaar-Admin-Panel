package com.mmbazaar.admin.ui.finance

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.DashboardFinancialSummary
import com.mmbazaar.admin.data.model.Expense
import com.mmbazaar.admin.data.model.ResellhatSyncRun
import com.mmbazaar.admin.domain.finance.FinanceMetricsPolicy
import com.mmbazaar.admin.domain.finance.FinanceRepository
import com.mmbazaar.admin.domain.finance.FinanceRepositoryProvider
import com.mmbazaar.admin.domain.finance.FinanceSourceMetrics
import com.mmbazaar.admin.domain.finance.OwnProductLedgerMetrics
import com.mmbazaar.admin.domain.finance.ExpenseLedgerMetrics
import com.mmbazaar.admin.domain.finance.SupplierLedgerMetrics
import com.mmbazaar.admin.core.contracts.OrderMetricsDirectoryProvider
import com.mmbazaar.admin.core.contracts.SupplierSyncDirectoryProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FinanceMetricsUiState(
    val ownProductLedger: OwnProductLedgerMetrics = OwnProductLedgerMetrics(),
    val supplierLedger: SupplierLedgerMetrics = SupplierLedgerMetrics(),
    val expenseLedger: ExpenseLedgerMetrics = ExpenseLedgerMetrics(),
    val source: FinanceSourceMetrics = FinanceSourceMetrics(),
    val totalSales: Double = 0.0,
    val grossProfit: Double = 0.0,
    val netProfit: Double = 0.0,
    val supplierSyncStatus: String = "লোড হয়নি",
    val supplierSyncMessage: String = "",
    val supplierSyncAt: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)

class FinanceViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: FinanceRepository =
        (app as? FinanceRepositoryProvider)?.financeRepository
            ?: error("Application must provide FinanceRepository")

    private val ordersRepository =
        (app as? OrderMetricsDirectoryProvider)?.orderMetricsDirectory
            ?: error("Application must provide OrdersRepository")

    private val supplierRepository =
        (app as? SupplierSyncDirectoryProvider)?.supplierSyncDirectory

    private val _expenses = MutableStateFlow<List<Expense>>(emptyList())
    val expenses: StateFlow<List<Expense>> = _expenses.asStateFlow()

    private val _refreshError = MutableStateFlow<String?>(null)
    val refreshError: StateFlow<String?> = _refreshError.asStateFlow()

    private val _metrics = MutableStateFlow(FinanceMetricsUiState())
    val metrics: StateFlow<FinanceMetricsUiState> = _metrics.asStateFlow()

    fun refreshExpenses() = viewModelScope.launch {
        _refreshError.value = null
        safeFetch { repository.fetchExpenses() }
            .onSuccess { _expenses.value = it }
            .onFailure { error ->
                _refreshError.value = error.message ?: "খরচের তালিকা লোড করা যায়নি।"
            }
    }

    fun refreshMetrics() = viewModelScope.launch {
        _metrics.value = _metrics.value.copy(isLoading = true, error = null)
        coroutineScope {
            val summaryRequest = async { safeFetch { repository.fetchDashboardFinancialSummary() } }
            val sourceRequest = async { safeFetch { ordersRepository.fetchOrders() } }
            val syncRequest = supplierRepository?.let {
                async { safeFetch { it.fetchResellhatSyncRuns().firstOrNull() } }
            }

            val summaryResult = summaryRequest.await()
            val sourceResult = sourceRequest.await()
            val syncResult = syncRequest?.await()

            var next = _metrics.value
            val errors = mutableListOf<String>()

            summaryResult.onSuccess { summary ->
                next = next.withLedgerSummary(summary)
            }.onFailure { errors += it.message ?: "আর্থিক লেজার লোড হয়নি" }

            sourceResult.onSuccess { records ->
                next = next.copy(source = FinanceMetricsPolicy.sourceMetrics(records))
            }.onFailure { errors += it.message ?: "App/Web অর্ডার হিসাব লোড হয়নি" }

            when {
                supplierRepository == null -> next = next.copy(
                    supplierSyncStatus = "সিঙ্ক তথ্য অনুপলব্ধ",
                    supplierSyncMessage = "",
                    supplierSyncAt = ""
                )
                syncResult == null -> Unit
                syncResult.isSuccess -> next = next.withSyncRun(syncResult.getOrNull())
                else -> next = next.copy(
                    supplierSyncStatus = "সিঙ্ক তথ্য লোড হয়নি",
                    supplierSyncMessage = syncResult.exceptionOrNull()?.message.orEmpty()
                )
            }

            _metrics.value = next.copy(
                isLoading = false,
                error = errors.takeIf { it.isNotEmpty() }?.joinToString(" • ")
            )
        }
    }

    suspend fun addExpense(title: String, amount: Double) {
        repository.addExpense(title, amount)
        refreshExpensesNow()
        refreshMetrics().join()
    }

    suspend fun deleteExpense(id: String) {
        repository.deleteExpense(id)
        refreshExpensesNow()
        refreshMetrics().join()
    }

    private fun FinanceMetricsUiState.withLedgerSummary(
        summary: DashboardFinancialSummary
    ) = copy(
        ownProductLedger = FinanceMetricsPolicy.ownProductLedger(summary),
        supplierLedger = FinanceMetricsPolicy.supplierLedger(summary),
        expenseLedger = FinanceMetricsPolicy.expenseLedger(summary),
        totalSales = summary.total_sales,
        grossProfit = summary.gross_profit,
        netProfit = summary.net_profit
    )

    private fun FinanceMetricsUiState.withSyncRun(run: ResellhatSyncRun?) = copy(
        supplierSyncStatus = run?.status?.let(::syncStatusLabel) ?: "কোনো সিঙ্ক রেকর্ড নেই",
        supplierSyncMessage = run?.message.orEmpty(),
        supplierSyncAt = run?.completed_at?.takeIf { it.isNotBlank() }
            ?: run?.started_at.orEmpty()
    )

    private fun syncStatusLabel(status: String): String = when (status.trim().lowercase()) {
        "completed", "success", "succeeded" -> "সফল"
        "running", "processing" -> "চলমান"
        "queued", "pending" -> "অপেক্ষমাণ"
        "failed", "error" -> "ব্যর্থ"
        "cancelled", "canceled" -> "বাতিল"
        else -> status.ifBlank { "অজানা" }
    }

    private suspend fun refreshExpensesNow() {
        safeFetch { repository.fetchExpenses() }.onSuccess { _expenses.value = it }
    }

    private suspend fun <T> safeFetch(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }
}
