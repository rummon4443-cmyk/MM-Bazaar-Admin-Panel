package com.mmbazaar.admin.data.finance

/** Pure display metric calculations; authoritative profit figures remain server-ledger values. */
object FinanceMetricsPolicy {
    fun expenseRatePercent(otherExpenses: Double, sales: Double): Double =
        if (sales > 0.0) otherExpenses / sales * 100.0 else 0.0
}
