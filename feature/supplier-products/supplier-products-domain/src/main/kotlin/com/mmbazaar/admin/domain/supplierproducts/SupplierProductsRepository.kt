package com.mmbazaar.admin.domain.supplierproducts

import com.mmbazaar.admin.core.model.Product

/** Supplier-catalog contract. Every operation is scoped to supplier_products only. */
interface SupplierProductsRepository {
    suspend fun fetchProducts(): List<Product>
    suspend fun saveProduct(product: Product): Product
    suspend fun deleteProduct(id: String)
    suspend fun setStock(id: String, stock: Int)
}

interface SupplierProductsRepositoryProvider {
    val supplierProductsRepository: SupplierProductsRepository
}
