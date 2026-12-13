package com.mmbazaar.admin.data.repository.contracts

import android.graphics.Bitmap
import com.mmbazaar.admin.data.model.*
import kotlinx.serialization.json.JsonObject

interface CatalogRepository {
    fun readCachedProducts(): List<Product>
    fun readCachedCategories(): List<Category>
    suspend fun fetchProducts(): List<Product>
    suspend fun fetchCategories(): List<Category>
    suspend fun searchProductIds(query: String): List<String>
    suspend fun adjustSimpleStock(id: String, current: Int, delta: Int)
    suspend fun adjustVariantStock(product: Product, variantKey: String, delta: Int)
    suspend fun saveProduct(id: String?, payload: JsonObject)
    suspend fun deleteProduct(id: String)
    suspend fun fetchCategoryReviews(): List<ProductCategoryReview>
    suspend fun runCategoryVisionBatch(limit: Int = 5): JsonObject
    suspend fun approveCategoryReview(productId: String, categoryId: String)
    suspend fun saveCategory(id: String?, name: String, order: Int, active: Boolean)
    suspend fun deleteCategory(id: String)
    suspend fun uploadImageToSupabaseStorage(bitmap: Bitmap): Result<String>
}
