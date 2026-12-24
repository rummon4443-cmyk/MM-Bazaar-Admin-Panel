package com.mmbazaar.admin.ui.products

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.Category
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.model.ProductCategoryReview
import com.mmbazaar.admin.data.model.Supplier
import com.mmbazaar.admin.domain.catalog.ProductFilter
import com.mmbazaar.admin.domain.catalog.ProductFilterPolicy
import com.mmbazaar.admin.domain.catalog.CatalogRepository
import com.mmbazaar.admin.domain.catalog.CatalogRepositoryProvider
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.io.ByteArrayOutputStream

enum class CatalogProductSource(val label: String) {
    OWN("নিজস্ব স্টক"),
    SUPPLIER("সাপ্লায়ার"),
    SYNCED("সিঙ্ক প্রোডাক্ট")
}

@OptIn(FlowPreview::class)
class CatalogViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: CatalogRepository =
        (app as? CatalogRepositoryProvider)?.catalogRepository
            ?: error("Application must provide CatalogRepository")

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()
    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories.asStateFlow()
    private val refreshMutex = Mutex()
    private val hasLoadedProducts = AtomicBoolean(false)
    private val hasLoadedCategories = AtomicBoolean(false)

    init {
        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) {
                repository.readCachedProducts() to repository.readCachedCategories()
            }
            if (!hasLoadedProducts.get() && _products.value.isEmpty() && cached.first.isNotEmpty()) {
                _products.value = cached.first
            }
            if (!hasLoadedCategories.get() && _categories.value.isEmpty() && cached.second.isNotEmpty()) {
                _categories.value = cached.second
            }
        }
    }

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

    fun productSource(product: Product): CatalogProductSource = when {
        product.supplier_id.isNullOrBlank() || product.supplier_id == "own" ->
            CatalogProductSource.OWN
        !product.supplier_product_id.isNullOrBlank() ->
            CatalogProductSource.SYNCED
        else -> CatalogProductSource.SUPPLIER
    }

    fun refreshCatalogData() = viewModelScope.launch {
        val productsRequest = async { safeFetch { refreshMutex.withLock { repository.fetchProducts().also { hasLoadedProducts.set(true) } } } }
        val categoriesRequest = async { safeFetch { refreshMutex.withLock { repository.fetchCategories().also { hasLoadedCategories.set(true) } } } }
        val suppliersRequest = async { safeFetch { repository.fetchSuppliers() } }
        productsRequest.await().onSuccess { _products.value = it }.onFailure { showMsg("প্রোডাক্ট লোড হয়নি: " + (it.message ?: "অজানা সমস্যা"), true) }
        categoriesRequest.await().onSuccess { _categories.value = it }.onFailure { showMsg("ক্যাটাগরি লোড হয়নি: " + (it.message ?: "অজানা সমস্যা"), true) }
        suppliersRequest.await().onSuccess { _suppliers.value = it }.onFailure { showMsg("সাপ্লায়ার লোড হয়নি: " + (it.message ?: "অজানা সমস্যা"), true) }
    }

    fun refreshCatalogTable(table: String) = viewModelScope.launch {
        when (table) {
            "products" -> safeFetch { refreshMutex.withLock { repository.fetchProducts().also { hasLoadedProducts.set(true) } } }.onSuccess { _products.value = it }.onFailure { showMsg("প্রোডাক্ট রিফ্রেশ ব্যর্থ: " + (it.message ?: "অজানা সমস্যা"), true) }
            "categories" -> safeFetch { refreshMutex.withLock { repository.fetchCategories().also { hasLoadedCategories.set(true) } } }.onSuccess { _categories.value = it }.onFailure { showMsg("ক্যাটাগরি রিফ্রেশ ব্যর্থ: " + (it.message ?: "অজানা সমস্যা"), true) }
            "suppliers" -> safeFetch { repository.fetchSuppliers() }.onSuccess { _suppliers.value = it }.onFailure { showMsg("সাপ্লায়ার রিফ্রেশ ব্যর্থ: " + (it.message ?: "অজানা সমস্যা"), true) }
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
    suspend fun runCategoryVisionBatch(limit: Int): JsonObject =
        kotlinx.serialization.json.Json.parseToJsonElement(repository.runCategoryVisionBatch(limit)).jsonObject
    suspend fun fetchCategoryReviews(): List<ProductCategoryReview> = repository.fetchCategoryReviews()
    suspend fun approveCategoryReview(productId: String, categoryId: String) =
        repository.approveCategoryReview(productId, categoryId)
    suspend fun saveProduct(id: String?, payload: JsonObject) = repository.saveProduct(id, payload.toString())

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
