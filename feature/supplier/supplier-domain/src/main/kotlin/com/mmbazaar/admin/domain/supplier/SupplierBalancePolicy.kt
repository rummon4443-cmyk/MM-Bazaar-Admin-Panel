package com.mmbazaar.admin.domain.supplier

/** Pure supplier balance calculations, independent from Android and Supabase. */
object SupplierBalancePolicy {
    /** Preserves the existing supplier ledger display semantics: billed minus paid. */
    fun dueAmount(totalBill: Double, totalPaid: Double): Double = totalBill - totalPaid
}
