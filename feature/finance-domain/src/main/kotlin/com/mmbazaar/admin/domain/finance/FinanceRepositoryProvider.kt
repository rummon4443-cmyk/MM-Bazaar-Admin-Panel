package com.mmbazaar.admin.domain.finance

/** Application composition boundary for the Finance feature. */
interface FinanceRepositoryProvider {
    val financeRepository: FinanceRepository
}
