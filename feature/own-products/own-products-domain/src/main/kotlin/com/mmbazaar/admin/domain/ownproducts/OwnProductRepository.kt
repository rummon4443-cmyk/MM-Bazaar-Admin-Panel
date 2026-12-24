package com.mmbazaar.admin.domain.ownproducts

import com.mmbazaar.admin.core.model.Product

interface OwnProductRepository {
    suspend fun fetchProducts(): List<Product>
}

interface OwnProductRepositoryProvider {
    val ownProductRepository: OwnProductRepository
}
