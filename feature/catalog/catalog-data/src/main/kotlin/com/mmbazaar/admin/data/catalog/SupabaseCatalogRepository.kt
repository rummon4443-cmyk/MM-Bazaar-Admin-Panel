package com.mmbazaar.admin.data.catalog

import com.mmbazaar.admin.data.model.Category
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.catalog.CatalogRepository
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

/**
 * Read-only aggregate directory for dashboards and reporting.
 * Mutations are intentionally owned by the own-products and supplier-products features.
 */
class SupabaseCatalogRepository(
    private val client: SupabaseClient
) : CatalogRepository {
    private val json = client.json

    private suspend inline fun <reified T> fetchAllRows(path: String): List<T> {
        val pageSize = 500
        val all = mutableListOf<T>()
        var offset = 0
        while (true) {
            val raw = client.get(path, "$offset-${offset + pageSize - 1}")
            val page = json.decodeFromString<List<T>>(raw)
            all.addAll(page)
            if (page.size < pageSize) break
            offset += pageSize
        }
        return all
    }

    override fun readCachedProducts(): List<Product> =
        client.readCache("products")
            ?.let { runCatching { json.decodeFromString<List<Product>>(it) }.getOrNull() }
            ?: emptyList()

    override fun readCachedCategories(): List<Category> =
        client.readCache("categories")
            ?.let { runCatching { json.decodeFromString<List<Category>>(it) }.getOrNull() }
            ?: emptyList()

    override suspend fun fetchProducts(): List<Product> {
        val own = fetchAllRows<Product>("rpc/admin_get_own_products")
        val supplier = fetchAllRows<Product>("rpc/admin_get_supplier_products")
        val products = own + supplier
        client.saveCache("products", json.encodeToString(products))
        client.saveCache("own_products", json.encodeToString(own))
        client.saveCache("supplier_products", json.encodeToString(supplier))
        return products
    }

    override suspend fun fetchCategories(): List<Category> {
        val categories = fetchAllRows<Category>("categories?select=*&order=sort_order.asc")
        client.saveCache("categories", json.encodeToString(categories))
        return categories
    }
}
