package com.mmbazaar.admin.ui.ownproducts

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.core.contracts.CategoryDirectoryProvider
import com.mmbazaar.admin.core.model.Category
import com.mmbazaar.admin.core.model.Product as ProductDto
import com.mmbazaar.admin.domain.ownproducts.Product
import com.mmbazaar.admin.domain.ownproducts.GetOwnProductCategoriesUseCase
import com.mmbazaar.admin.domain.ownproducts.GetOwnProductsUseCase
import com.mmbazaar.admin.domain.ownproducts.OwnProductRepositoryProvider
import com.mmbazaar.admin.domain.ownproducts.SaveOwnProductUseCase
import com.mmbazaar.admin.domain.ownproducts.UploadOwnProductImageUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import java.io.ByteArrayOutputStream

/** Full own-product editor state; it can never select or write a supplier owner. */
class OwnProductEditorViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? OwnProductRepositoryProvider)?.ownProductRepository
        ?: error("Application must provide OwnProductRepository")
    private val categoryDirectory = (app as? CategoryDirectoryProvider)?.categoryDirectory
        ?: error("Application must provide CategoryDirectory")
    private val getProducts = GetOwnProductsUseCase(repository)
    private val getCategories = GetOwnProductCategoriesUseCase(categoryDirectory)
    private val saveProductUseCase = SaveOwnProductUseCase(repository)
    private val uploadImageUseCase = UploadOwnProductImageUseCase(repository)

    var products: List<Product> = emptyList()
        private set
    var categories: List<Category> = emptyList()
        private set

    suspend fun refresh() = withContext(Dispatchers.IO) {
        products = getProducts()
        categories = getCategories()
    }

    suspend fun uploadImage(bitmap: Bitmap): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val scaled = if (bitmap.width > 800) {
                Bitmap.createScaledBitmap(bitmap, 800, (bitmap.height * (800f / bitmap.width)).toInt(), true)
            } else bitmap
            try {
                val output = ByteArrayOutputStream()
                if (!scaled.compress(Bitmap.CompressFormat.JPEG, 78, output)) {
                    throw IllegalStateException("ছবি JPEG-এ রূপান্তর করা যায়নি")
                }
                uploadImageUseCase(output.toByteArray())
            } finally {
                if (scaled !== bitmap && !scaled.isRecycled) scaled.recycle()
            }
        }
    }

    suspend fun saveProduct(id: String?, payload: JsonObject) = withContext(Dispatchers.IO) {
        val dto = Json.decodeFromJsonElement<ProductDto>(payload)
        val edited = Product(
            title = dto.title,
            brand = dto.brand,
            description = dto.description,
            price = dto.price,
            old_price = dto.old_price,
            purchase_price = dto.purchase_price,
            stock = dto.stock,
            category_id = dto.category_id,
            sizes = dto.sizes,
            colors = dto.colors,
            image_gallery = dto.image_gallery,
            variant_stock = dto.variant_stock,
            is_flash_sale = dto.is_flash_sale,
            flash_ends_at = dto.flash_ends_at,
            image_url = dto.image_url,
            is_active = dto.is_active
        )
        val existing = products.firstOrNull { it.id == id }
        val product = (existing ?: Product()).copy(
            id = id.orEmpty(),
            title = edited.title,
            brand = edited.brand,
            description = edited.description,
            price = edited.price,
            old_price = edited.old_price,
            purchase_price = edited.purchase_price,
            stock = edited.stock,
            category_id = edited.category_id,
            supplier_id = "own",
            supplier_product_id = null,
            sizes = edited.sizes,
            colors = edited.colors,
            image_gallery = edited.image_gallery,
            variant_stock = edited.variant_stock,
            is_flash_sale = edited.is_flash_sale,
            flash_ends_at = edited.flash_ends_at,
            image_url = edited.image_url,
            is_active = edited.is_active,
            category_locked = true
        )
        saveProductUseCase(product)
        products = getProducts()
    }
}
