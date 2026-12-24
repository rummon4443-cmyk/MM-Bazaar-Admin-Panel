package com.mmbazaar.admin.domain.supplier

import com.mmbazaar.admin.core.model.Product

/** Narrow domain contract for the supplier product catalog feature. */
interface SupplierProductsRepository {
    suspend fun fetchProducts(): List<Product>
}

/** App-composition boundary for injecting the supplier product catalog contract. */
interface SupplierProductsRepositoryProvider {
    val supplierProductsRepository: SupplierProductsRepository
}
