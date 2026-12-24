package com.mmbazaar.admin.ui.products

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.core.model.Category
import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.core.model.Supplier
import com.mmbazaar.admin.domain.catalog.CatalogRepositoryProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import java.io.ByteArrayOutputStream

/** Product editor owns its form data, upload and save operations. */
class ProductEditorViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? CatalogRepositoryProvider)?.catalogRepository
        ?: error("Application must provide CatalogRepository")
    var products: List<Product> = emptyList()
        private set
    var categories: List<Category> = emptyList()
        private set
    var suppliers: List<Supplier> = emptyList()
        private set

    suspend fun refresh() = withContext(Dispatchers.IO) {
        val productsResult = repository.fetchProducts()
        val categoriesResult = repository.fetchCategories()
        val suppliersResult = repository.fetchSuppliers()
        products = productsResult
        categories = categoriesResult
        suppliers = suppliersResult
    }

    suspend fun uploadImage(bitmap: Bitmap): Result<String> = withContext(Dispatchers.IO) {
        try {
            val scaled = if (bitmap.width > 800) {
                Bitmap.createScaledBitmap(bitmap, 800, (bitmap.height * (800f / bitmap.width)).toInt(), true)
            } else bitmap
            try {
                val output = ByteArrayOutputStream()
                if (!scaled.compress(Bitmap.CompressFormat.JPEG, 78, output)) {
                    throw IllegalStateException("ছবি JPEG-এ রূপান্তর করা যায়নি")
                }
                repository.uploadImageToSupabaseStorage(output.toByteArray())
            } finally {
                if (scaled !== bitmap && !scaled.isRecycled) scaled.recycle()
            }
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    suspend fun saveProduct(id: String?, payload: JsonObject) = withContext(Dispatchers.IO) {
        repository.saveProduct(id, payload.toString())
        products = repository.fetchProducts()
    }
}
