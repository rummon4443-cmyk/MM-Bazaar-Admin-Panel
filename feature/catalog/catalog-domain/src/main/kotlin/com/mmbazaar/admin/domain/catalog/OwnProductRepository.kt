package com.mmbazaar.admin.domain.catalog

import com.mmbazaar.admin.core.model.Product

/** Narrow domain contract for the MM BAZAAR-owned product catalog. */
interface OwnProductRepository {
    suspend fun fetchProducts(): List<Product>
}

/** App-composition boundary for the own-product catalog. */
interface OwnProductRepositoryProvider {
    val ownProductRepository: OwnProductRepository
}
