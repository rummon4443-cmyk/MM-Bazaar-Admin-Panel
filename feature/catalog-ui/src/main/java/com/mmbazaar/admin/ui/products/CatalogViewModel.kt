package com.mmbazaar.admin.ui.products

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.model.ProductCategoryReview
import com.mmbazaar.admin.domain.catalog.CatalogRepository
import com.mmbazaar.admin.ui.FeatureRepositoryOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlinx.serialization.json.JsonObject

/** Catalog feature command/query boundary, isolated from the app-wide state facade. */
class CatalogViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: CatalogRepository =
        (app as? FeatureRepositoryOwner)?.catalogRepository
            ?: error("Application must provide CatalogRepository")

    suspend fun adjustSimpleStock(id: String, current: Int, delta: Int) =
        repository.adjustSimpleStock(id, current, delta)
    suspend fun deleteProduct(id: String) = repository.deleteProduct(id)
    suspend fun runCategoryVisionBatch(limit: Int): JsonObject = repository.runCategoryVisionBatch(limit)
    suspend fun fetchCategoryReviews(): List<ProductCategoryReview> = repository.fetchCategoryReviews()
    suspend fun approveCategoryReview(productId: String, categoryId: String) =
        repository.approveCategoryReview(productId, categoryId)
    suspend fun uploadImageToSupabaseStorage(bitmap: Bitmap): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val scaled = if (bitmap.width > 800) {
                Bitmap.createScaledBitmap(
                    bitmap, 800, (bitmap.height * (800f / bitmap.width)).toInt(), true
                )
            } else bitmap
            try {
                val output = ByteArrayOutputStream()
                if (!scaled.compress(Bitmap.CompressFormat.JPEG, 78, output)) {
                    throw Exception("ছবি JPEG-এ রূপান্তর করা যায়নি")
                }
                repository.uploadImageToSupabaseStorage(output.toByteArray()).getOrThrow()
            } finally {
                if (scaled !== bitmap && !scaled.isRecycled) scaled.recycle()
            }
        }
    }
    suspend fun saveProduct(id: String?, payload: JsonObject) = repository.saveProduct(id, payload)
}
