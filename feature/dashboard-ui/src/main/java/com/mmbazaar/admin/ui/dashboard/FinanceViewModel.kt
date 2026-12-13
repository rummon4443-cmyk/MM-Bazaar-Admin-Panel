package com.mmbazaar.admin.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.data.repository.AdminRepository
import com.mmbazaar.admin.data.repository.LegacyFinanceRepository
import com.mmbazaar.admin.data.repository.contracts.FinanceRepository

/** Finance feature command boundary used by dashboard expense controls. */
class FinanceViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: FinanceRepository = LegacyFinanceRepository(
        AdminRepository(SupabaseClient(app))
    )

    suspend fun addExpense(title: String, amount: Double) = repository.addExpense(title, amount)
    suspend fun deleteExpense(id: String) = repository.deleteExpense(id)
}
