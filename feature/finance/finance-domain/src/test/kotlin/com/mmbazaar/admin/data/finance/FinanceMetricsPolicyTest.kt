package com.mmbazaar.admin.data.finance

import org.junit.Assert.assertEquals
import org.junit.Test

class FinanceMetricsPolicyTest {
    @Test fun calculatesExpenseRate() {
        assertEquals(12.5, FinanceMetricsPolicy.expenseRatePercent(250.0, 2000.0), 0.0001)
    }
    @Test fun returnsZeroWhenSalesAreZero() {
        assertEquals(0.0, FinanceMetricsPolicy.expenseRatePercent(250.0, 0.0), 0.0)
    }
    @Test fun returnsZeroWhenSalesAreNegative() {
        assertEquals(0.0, FinanceMetricsPolicy.expenseRatePercent(250.0, -1.0), 0.0)
    }
}
