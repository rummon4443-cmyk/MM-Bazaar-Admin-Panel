package com.mmbazaar.admin.data.supplier

import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.domain.supplier.SupplierProductsRepository
import com.mmbazaar.admin.domain.supplier.SupplierRepository

/** Keeps supplier product reads behind a product-only repository contract. */
class SupplierProductsRepositoryAdapter(
    private val supplierRepository: SupplierRepository
) : SupplierProductsRepository {
    override suspend fun fetchProducts(): List<Product> = supplierRepository.fetchSupplierProducts()
}
