package com.mmbazaar.admin.ui.products

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.Category
import com.mmbazaar.admin.data.model.Product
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
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

enum class CatalogProductSource(val label: String) {
    OWN("নিজস্ব স্টক"),
    SUPPLIER("সাপ্লায়ার"),
    SYNCED("সিঙ্ক প্রোডাক্ট")
}

/** Product-list-only state: listing, search, filters, source labels and deletion. */
@OptIn(FlowPreview::class)
class ProductListViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: CatalogRepository =
        (app as? CatalogRepositoryProvider)?.catalogRepository
            ?: error("Application must provide CatalogRepository")
    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()
    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories.asStateFlow()
    private val _suppliers = MutableStateFlow<List<Supplier>>(emptyList())
    val suppliers: StateFlow<List<Supplier>> = _suppliers.asStateFlow()
    private val refreshMutex = Mutex()
    private val hasLoadedProducts = AtomicBoolean(false)
    private val hasLoadedCategories = AtomicBoolean(false)
    val productSearchQuery = MutableStateFlow("")
    val productFilter = MutableStateFlow(ProductFilter.ALL)
    private val _toastEvent = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 1)
    val toastEvent = _toastEvent.asSharedFlow()

    init {
        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) {
                repository.readCachedProducts() to repository.readCachedCategories()
            }
            if (!hasLoadedProducts.get() && _products.value.isEmpty() && cached.first.isNotEmpty()) _products.value = cached.first
            if (!hasLoadedCategories.get() && _categories.value.isEmpty() && cached.second.isNotEmpty()) _categories.value = cached.second
        }
    }

    val filteredProducts: StateFlow<List<Product>> = combine(
        products, categories, productSearchQuery.debounce(250), productFilter
    ) { productList, categoryList, query, filter ->
        ProductListFilterInput(productList, categoryList, query, filter)
    }.mapLatest { input ->
        val rankedIds = if (input.query.isBlank()) emptyList() else
            safeFetch { repository.searchProductIds(input.query) }.getOrNull().orEmpty()
        ProductFilterPolicy.filterProducts(input.products, input.categories, input.query, input.filter, rankedIds)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), _products.value)

    fun productSource(product: Product): CatalogProductSource = when {
        product.supplier_id.isNullOrBlank() || product.supplier_id == "own" -> CatalogProductSource.OWN
        !product.supplier_product_id.isNullOrBlank() -> CatalogProductSource.SYNCED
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
            "products" -> safeFetch { refreshMutex.withLock { repository.fetchProducts().also { hasLoadedProducts.set(true) } } }
                .onSuccess { _products.value = it }
                .onFailure { showMsg("প্রোডাক্ট রিফ্রেশ ব্যর্থ: " + (it.message ?: "অজানা সমস্যা"), true) }
            "categories" -> safeFetch { refreshMutex.withLock { repository.fetchCategories().also { hasLoadedCategories.set(true) } } }
                .onSuccess { _categories.value = it }
                .onFailure { showMsg("ক্যাটাগরি রিফ্রেশ ব্যর্থ: " + (it.message ?: "অজানা সমস্যা"), true) }
            "suppliers" -> safeFetch { repository.fetchSuppliers() }
                .onSuccess { _suppliers.value = it }
                .onFailure { showMsg("সাপ্লায়ার রিফ্রেশ ব্যর্থ: " + (it.message ?: "অজানা সমস্যা"), true) }
        }
    }

    fun deleteProduct(id: String) = viewModelScope.launch {
        try {
            repository.deleteProduct(id)
            refreshCatalogTable("products").join()
            showMsg("প্রোডাক্ট ডিলিট হয়েছে")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            showMsg("প্রোডাক্ট ডিলিট হয়নি: ${error.message}", true)
        }
    }

    fun showMsg(message: String, isError: Boolean = false) = viewModelScope.launch {
        _toastEvent.emit(message to isError)
    }

    private suspend fun <T> safeFetch(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }
}

private data class ProductListFilterInput(
    val products: List<Product>,
    val categories: List<Category>,
    val query: String,
    val filter: ProductFilter
)
