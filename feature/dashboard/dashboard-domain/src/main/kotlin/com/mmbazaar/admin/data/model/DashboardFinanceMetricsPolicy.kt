package com.mmbazaar.admin.data.model

/** Presentation-only ratio. Finance remains the owner of all ledger and profit calculations. */
object DashboardFinanceMetricsPolicy {
    fun expenseRatePercent(otherExpenses: Double, sales: Double): Double {
        if (!sales.isFinite() || sales <= 0.0 || !otherExpenses.isFinite()) return 0.0
        return (otherExpenses.coerceAtLeast(0.0) / sales) * 100.0
    }
}
