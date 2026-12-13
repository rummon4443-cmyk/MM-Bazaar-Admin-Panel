package com.mmbazaar.admin.ui.products

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.Category
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.model.ProductCategoryReview
import com.mmbazaar.admin.data.model.Supplier
import com.mmbazaar.admin.data.filter.ProductFilter
import com.mmbazaar.admin.data.filter.ProductFilterPolicy
import com.mmbazaar.admin.domain.catalog.CatalogRepository
import com.mmbazaar.admin.domain.supplier.SupplierRepository
import com.mmbazaar.admin.ui.FeatureRepositoryOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import java.io.ByteArrayOutputStream

@OptIn(FlowPreview::class)
class CatalogViewModel(app: Application) : AndroidViewModel(app) {
    private val owner = app as? FeatureRepositoryOwner
        ?: error("Application must provide feature repositories")
    private val repository: CatalogRepository = owner.catalogRepository
    private val supplierRepository: SupplierRepository = owner.supplierRepository

    private val _products = MutableStateFlow(repository.readCachedProducts())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _categories = MutableStateFlow(repository.readCachedCategories())
    val categories: StateFlow<List<Category>> = _categories.asStateFlow()

    private val _suppliers = MutableStateFlow<List<Supplier>>(emptyList())
    val suppliers: StateFlow<List<Supplier>> = _suppliers.asStateFlow()

    val productSearchQuery = MutableStateFlow("")
    val productFilter = MutableStateFlow(ProductFilter.ALL)

    private val _toastEvent = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 1)
    val toastEvent = _toastEvent.asSharedFlow()

    val filteredProducts: StateFlow<List<Product>> = combine(
        products, categories, productSearchQuery.debounce(250), productFilter
    ) { productList, categoryList, query, filter ->
        CatalogFilterInput(productList, categoryList, query, filter)
    }.mapLatest { input ->
        val rankedIds = if (input.query.isBlank()) emptyList() else
            safeFetch { repository.searchProductIds(input.query) }.getOrNull().orEmpty()
        ProductFilterPolicy.filterProducts(
            input.products, input.categories, input.query, input.filter, rankedIds
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), _products.value)

    fun refreshCatalogData() = viewModelScope.launch {
        val productsRequest = async { safeFetch { repository.fetchProducts() } }
        val categoriesRequest = async { safeFetch { repository.fetchCategories() } }
        val suppliersRequest = async { safeFetch { supplierRepository.fetchSuppliers() } }
        productsRequest.await().onSuccess { _products.value = it }
        categoriesRequest.await().onSuccess { _categories.value = it }
        suppliersRequest.await().onSuccess { _suppliers.value = it }
    }

    fun refreshCatalogTable(table: String) = viewModelScope.launch {
        when (table) {
            "products" -> safeFetch { repository.fetchProducts() }.onSuccess { _products.value = it }
            "categories" -> safeFetch { repository.fetchCategories() }.onSuccess { _categories.value = it }
            "suppliers" -> safeFetch { supplierRepository.fetchSuppliers() }.onSuccess { _suppliers.value = it }
        }
    }

    fun showMsg(message: String, isError: Boolean = false) = viewModelScope.launch {
        _toastEvent.emit(message to isError)
    }

    fun runTask(
        successMessage: String,
        vararg tablesToRefresh: String,
        block: suspend () -> Unit
    ) = viewModelScope.launch {
        try {
            block()
            tablesToRefresh.distinct().forEach { refreshCatalogTable(it).join() }
            showMsg(successMessage)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            showMsg("ব্যর্থ: ${error.message}", true)
        }
    }

    suspend fun saveCategory(id: String?, name: String, order: Int, active: Boolean) =
        repository.saveCategory(id, name, order, active)
    suspend fun deleteCategory(id: String) = repository.deleteCategory(id)

    suspend fun adjustSimpleStock(id: String, current: Int, delta: Int) =
        repository.adjustSimpleStock(id, current, delta)
    suspend fun deleteProduct(id: String) = repository.deleteProduct(id)
    suspend fun runCategoryVisionBatch(limit: Int): JsonObject = repository.runCategoryVisionBatch(limit)
    suspend fun fetchCategoryReviews(): List<ProductCategoryReview> = repository.fetchCategoryReviews()
    suspend fun approveCategoryReview(productId: String, categoryId: String) =
        repository.approveCategoryReview(productId, categoryId)
    suspend fun saveProduct(id: String?, payload: JsonObject) = repository.saveProduct(id, payload)

    suspend fun uploadImageToSupabaseStorage(bitmap: Bitmap): Result<String> =
        withContext(Dispatchers.IO) {
            try {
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
                    repository.uploadImageToSupabaseStorage(output.toByteArray())
                } finally {
                    if (scaled !== bitmap && !scaled.isRecycled) scaled.recycle()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Result.failure(error)
            }
        }

    private suspend fun <T> safeFetch(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }
}

private data class CatalogFilterInput(
    val products: List<Product>,
    val categories: List<Category>,
    val query: String,
    val filter: ProductFilter
)
