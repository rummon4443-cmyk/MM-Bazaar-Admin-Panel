package com.mmbazaar.admin.domain.catalog

import com.mmbazaar.admin.core.contracts.ProductCatalogDirectory
import com.mmbazaar.admin.core.model.Category
import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.core.model.ProductCategoryReview
import com.mmbazaar.admin.core.model.Supplier

/** Catalog business contract. Serialized payloads are opaque strings at the infrastructure boundary. */
interface CatalogRepository : ProductCatalogDirectory {
    override fun readCachedProducts(): List<Product>
    fun readCachedCategories(): List<Category>
    override suspend fun fetchProducts(): List<Product>
    suspend fun fetchOwnProducts(): List<Product>
    suspend fun fetchCategories(): List<Category>
    suspend fun fetchSuppliers(): List<Supplier>
    suspend fun searchProductIds(query: String): List<String>
    suspend fun adjustSimpleStock(id: String, current: Int, delta: Int)
    suspend fun adjustVariantStock(product: Product, variantKey: String, delta: Int)
    suspend fun saveProduct(id: String?, payload: String)
    suspend fun deleteProduct(id: String)
    suspend fun fetchCategoryReviews(): List<ProductCategoryReview>
    suspend fun runCategoryVisionBatch(limit: Int): String
    suspend fun approveCategoryReview(productId: String, categoryId: String)
    suspend fun saveCategory(id: String?, name: String, order: Int, active: Boolean)
    suspend fun deleteCategory(id: String)
    suspend fun uploadImageToSupabaseStorage(imageJpeg: ByteArray): Result<String>
}
