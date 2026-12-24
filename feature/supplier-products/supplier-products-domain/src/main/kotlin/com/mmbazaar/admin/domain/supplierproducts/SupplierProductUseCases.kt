package com.mmbazaar.admin.domain.supplierproducts

import com.mmbazaar.admin.domain.supplierproducts.Product

class GetSupplierProductsUseCase(private val repository: SupplierProductsRepository) {
    suspend operator fun invoke(): List<Product> = repository.fetchProducts()
}

class SaveSupplierProductUseCase(private val repository: SupplierProductsRepository) {
    suspend operator fun invoke(product: Product): Product =
        repository.saveProduct(SupplierProductPolicy.normalize(product))
}

class DeleteSupplierProductUseCase(private val repository: SupplierProductsRepository) {
    suspend operator fun invoke(id: String) = repository.deleteProduct(id)
}

class SetSupplierProductStockUseCase(private val repository: SupplierProductsRepository) {
    suspend operator fun invoke(id: String, stock: Int) =
        repository.setStock(id, stock.coerceAtLeast(0))
}
