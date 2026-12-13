package com.mmbazaar.admin.domain.supplier

/** Application composition boundary for the Supplier feature. */
interface SupplierRepositoryProvider {
    val supplierRepository: SupplierRepository
}
