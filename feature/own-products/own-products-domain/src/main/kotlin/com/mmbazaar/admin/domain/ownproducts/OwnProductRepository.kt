package com.mmbazaar.admin.domain.ownproducts

import com.mmbazaar.admin.domain.ownproducts.Product

/** Own-catalog contract. Every operation is scoped to own_products only. */
interface OwnProductRepository {
    suspend fun fetchProducts(): List<Product>
    suspend fun saveProduct(product: Product): Product
    suspend fun deleteProduct(id: String)
    suspend fun setStock(id: String, stock: Int)
    suspend fun uploadImage(imageJpeg: ByteArray): String
}

interface OwnProductRepositoryProvider {
    val ownProductRepository: OwnProductRepository
}
