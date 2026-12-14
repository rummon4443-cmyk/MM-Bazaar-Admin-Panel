package com.mmbazaar.admin.domain.supplier

import org.junit.Assert.assertEquals
import org.junit.Test

class SupplierBalancePolicyTest {
    @Test
    fun calculatesOutstandingBalance() {
        assertEquals(750.0, SupplierBalancePolicy.dueAmount(1000.0, 250.0), 0.0)
    }

    @Test
    fun returnsZeroWhenFullyPaid() {
        assertEquals(0.0, SupplierBalancePolicy.dueAmount(1000.0, 1000.0), 0.0)
    }

    @Test
    fun preservesCreditWhenPaidExceedsBill() {
        assertEquals(-100.0, SupplierBalancePolicy.dueAmount(900.0, 1000.0), 0.0)
    }
}
