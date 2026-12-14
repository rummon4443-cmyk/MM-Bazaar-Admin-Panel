package com.mmbazaar.admin.ui.finance

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.Expense
import com.mmbazaar.admin.domain.finance.FinanceRepository
import com.mmbazaar.admin.domain.finance.FinanceRepositoryProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Finance feature state and commands used by finance-owned presentation surfaces. */
class FinanceViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: FinanceRepository =
        (app as? FinanceRepositoryProvider)?.financeRepository
            ?: error("Application must provide FinanceRepository")

    private val _expenses = MutableStateFlow<List<Expense>>(emptyList())
    val expenses: StateFlow<List<Expense>> = _expenses.asStateFlow()

    private val _refreshError = MutableStateFlow<String?>(null)
    val refreshError: StateFlow<String?> = _refreshError.asStateFlow()

    fun refreshExpenses() = viewModelScope.launch {
        _refreshError.value = null
        safeFetch { repository.fetchExpenses() }
            .onSuccess { _expenses.value = it }
            .onFailure { error ->
                _refreshError.value = error.message ?: "খরচের তালিকা লোড করা যায়নি।"
            }
    }

    suspend fun addExpense(title: String, amount: Double) {
        repository.addExpense(title, amount)
        refreshExpensesNow()
    }

    suspend fun deleteExpense(id: String) {
        repository.deleteExpense(id)
        refreshExpensesNow()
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
