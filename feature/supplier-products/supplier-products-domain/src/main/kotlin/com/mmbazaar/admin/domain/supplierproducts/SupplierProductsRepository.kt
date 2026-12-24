package com.mmbazaar.admin.domain.supplierproducts

import com.mmbazaar.admin.core.model.Product

interface SupplierProductsRepository {
    suspend fun fetchProducts(): List<Product>
}

interface SupplierProductsRepositoryProvider {
    val supplierProductsRepository: SupplierProductsRepository
}
