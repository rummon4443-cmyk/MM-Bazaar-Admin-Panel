package com.mmbazaar.admin.core.contracts

import com.mmbazaar.admin.core.model.Supplier

/** Minimal cross-feature public contract for read-only supplier lookup. */
interface SupplierDirectory {
    suspend fun fetchSuppliers(): List<Supplier>
}
