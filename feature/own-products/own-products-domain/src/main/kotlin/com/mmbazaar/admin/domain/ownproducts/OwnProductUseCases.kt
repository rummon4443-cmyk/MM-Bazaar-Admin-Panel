package com.mmbazaar.admin.domain.ownproducts

import com.mmbazaar.admin.domain.ownproducts.Product

class GetOwnProductsUseCase(private val repository: OwnProductRepository) {
    suspend operator fun invoke(): List<Product> = repository.fetchProducts()
}

class SaveOwnProductUseCase(private val repository: OwnProductRepository) {
    suspend operator fun invoke(product: Product): Product =
        repository.saveProduct(OwnProductPolicy.normalize(product))
}

class DeleteOwnProductUseCase(private val repository: OwnProductRepository) {
    suspend operator fun invoke(id: String) = repository.deleteProduct(id)
}

class SetOwnProductStockUseCase(private val repository: OwnProductRepository) {
    suspend operator fun invoke(id: String, stock: Int) =
        repository.setStock(id, stock.coerceAtLeast(0))
}
