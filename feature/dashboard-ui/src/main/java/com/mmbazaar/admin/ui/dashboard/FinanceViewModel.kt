package com.mmbazaar.admin.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.domain.finance.FinanceRepository
import com.mmbazaar.admin.ui.FeatureRepositoryOwner

/** Finance feature command boundary used by dashboard expense controls. */
class FinanceViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: FinanceRepository =
        (app as? FeatureRepositoryOwner)?.financeRepository
            ?: error("Application must provide FinanceRepository")

    suspend fun addExpense(title: String, amount: Double) = repository.addExpense(title, amount)
    suspend fun deleteExpense(id: String) = repository.deleteExpense(id)
}
