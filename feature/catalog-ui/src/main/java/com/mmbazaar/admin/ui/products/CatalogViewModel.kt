package com.mmbazaar.admin.ui.products

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.model.ProductCategoryReview
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.data.repository.AdminRepository
import com.mmbazaar.admin.data.repository.LegacyCatalogRepository
import com.mmbazaar.admin.data.repository.contracts.CatalogRepository
import kotlinx.serialization.json.JsonObject

/** Catalog feature command/query boundary, isolated from the app-wide state facade. */
class CatalogViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: CatalogRepository = LegacyCatalogRepository(
        AdminRepository(SupabaseClient(app))
    )

    suspend fun adjustSimpleStock(id: String, current: Int, delta: Int) =
        repository.adjustSimpleStock(id, current, delta)
    suspend fun deleteProduct(id: String) = repository.deleteProduct(id)
    suspend fun runCategoryVisionBatch(limit: Int): JsonObject = repository.runCategoryVisionBatch(limit)
    suspend fun fetchCategoryReviews(): List<ProductCategoryReview> = repository.fetchCategoryReviews()
    suspend fun approveCategoryReview(productId: String, categoryId: String) =
        repository.approveCategoryReview(productId, categoryId)
    suspend fun uploadImageToSupabaseStorage(bitmap: Bitmap): Result<String> =
        repository.uploadImageToSupabaseStorage(bitmap)
    suspend fun saveProduct(id: String?, payload: JsonObject) = repository.saveProduct(id, payload)
}
