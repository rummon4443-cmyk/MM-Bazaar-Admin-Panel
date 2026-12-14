package com.mmbazaar.admin.data.dashboard

object DashboardFinanceMetricsPolicy {
    fun expenseRatePercent(otherExpenses: Double, sales: Double): Double = if (sales > 0.0) otherExpenses / sales * 100.0 else 0.0
}
