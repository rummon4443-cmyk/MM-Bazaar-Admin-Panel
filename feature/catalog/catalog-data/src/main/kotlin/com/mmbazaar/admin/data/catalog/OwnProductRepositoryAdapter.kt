package com.mmbazaar.admin.data.catalog

import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.domain.catalog.CatalogRepository
import com.mmbazaar.admin.domain.catalog.OwnProductRepository

/** Preserves the existing Supabase own-product query while exposing a narrow feature contract. */
class OwnProductRepositoryAdapter(
    private val catalogRepository: CatalogRepository
) : OwnProductRepository {
    override suspend fun fetchProducts(): List<Product> = catalogRepository.fetchOwnProducts()
}
