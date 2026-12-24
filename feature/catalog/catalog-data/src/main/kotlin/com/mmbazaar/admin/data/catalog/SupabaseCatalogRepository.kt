package com.mmbazaar.admin.data.catalog

import android.util.Base64
import com.mmbazaar.admin.data.model.Category
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.model.ProductCategoryReview
import com.mmbazaar.admin.data.model.Supplier
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.catalog.CatalogRepository
import com.mmbazaar.admin.core.contracts.SupplierDirectory
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Catalog-owned Supabase implementation preserving existing product/category contracts. */
class SupabaseCatalogRepository(
    private val client: SupabaseClient,
    private val supplierDirectory: SupplierDirectory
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
        // The catalog is composed from two physically separate ownership stores.
        val own = fetchAllRows<Product>("rpc/admin_get_own_products")
        val supplier = fetchAllRows<Product>("rpc/admin_get_supplier_products")
        val products = own + supplier
        client.saveCache("products", json.encodeToString(products))
        client.saveCache("own_products", json.encodeToString(own))
        client.saveCache("supplier_products", json.encodeToString(supplier))
        return products
    }

    /** Own-product data boundary: supplier-owned and synced rows never enter this result. */
    override suspend fun fetchOwnProducts(): List<Product> {
        val products = fetchAllRows<Product>("rpc/admin_get_own_products")
        client.saveCache("own_products", json.encodeToString(products))
        return products
    }

    override suspend fun fetchCategories(): List<Category> {
        val categories = fetchAllRows<Category>("categories?select=*&order=sort_order.asc")
        client.saveCache("categories", json.encodeToString(categories))
        return categories
    }

    override suspend fun fetchSuppliers(): List<Supplier> = supplierDirectory.fetchSuppliers()


    override suspend fun searchProductIds(query: String): List<String> {
        if (query.isBlank()) return emptyList()
        val payload = buildJsonObject {
            put("p_query", query)
            put("p_limit", 500)
            put("p_offset", 0)
            put("p_category_id", JsonNull)
            put("p_min_price", JsonNull)
            put("p_max_price", JsonNull)
            put("p_in_stock_only", false)
        }.toString()
        return json.decodeFromString<List<JsonObject>>(
            client.rpc("mmb_search_products", payload)
        ).mapNotNull { it["product_id"]?.jsonPrimitive?.contentOrNull }
    }

    private suspend fun ownershipTableFor(id: String): String {
        val own = client.get("own_products?id=eq.$id&select=id", "0-0")
        if (json.decodeFromString<List<JsonObject>>(own).isNotEmpty()) return "own_products"
        val supplier = client.get("supplier_products?id=eq.$id&select=id", "0-0")
        if (json.decodeFromString<List<JsonObject>>(supplier).isNotEmpty()) return "supplier_products"
        throw IllegalArgumentException("প্রোডাক্ট পাওয়া যায়নি: $id")
    }

    override suspend fun adjustSimpleStock(id: String, current: Int, delta: Int) {
        val body = buildJsonObject { put("stock", max(0, current + delta)) }.toString()
        client.patch("${ownershipTableFor(id)}?id=eq.$id", body, returnRepresentation = false)
    }

    override suspend fun adjustVariantStock(product: Product, variantKey: String, delta: Int) {
        val variants = (product.variant_stock ?: return).toMutableMap()
        val oldValue = variants[variantKey] ?: 0
        val newValue = max(0, oldValue + delta)
        val difference = newValue - oldValue
        variants[variantKey] = newValue
        val body = buildJsonObject {
            put("variant_stock", json.encodeToJsonElement(variants))
            put("stock", max(0, product.stock + difference))
        }.toString()
        client.patch("${ownershipTableFor(product.id)}?id=eq.${product.id}", body, returnRepresentation = false)
    }

    override suspend fun saveProduct(id: String?, payload: String) {
        val productPayload = json.parseToJsonElement(payload).jsonObject
        val safePayload = buildJsonObject {
            productPayload.forEach { (key, value) -> put(key, value) }
            if ("category_id" in productPayload) put("category_locked", true)
        }
        val isOwn = productPayload["supplier_id"]?.jsonPrimitive?.contentOrNull.let { it.isNullOrBlank() || it == "own" }
        val table = if (isOwn) "own_products" else "supplier_products"
        if (id == null) {
            client.post(table, safePayload.toString(), returnRepresentation = false)
        } else {
            client.patch("$table?id=eq.$id", safePayload.toString(), returnRepresentation = false)
        }
        logActivity("প্রোডাক্ট সেভ: ${productPayload["title"]?.jsonPrimitive?.contentOrNull ?: ""}")
    }

    override suspend fun deleteProduct(id: String) {
        client.delete("reviews?product_id=eq.$id")
        client.delete("own_products?id=eq.$id")
        client.delete("supplier_products?id=eq.$id")
        // Compatibility cleanup for pre-split supplier rows that may not have mirrored yet.
        client.delete("products?id=eq.$id")
        logActivity("প্রোডাক্ট ডিলিট")
    }

    override suspend fun fetchCategoryReviews(): List<ProductCategoryReview> =
        fetchAllRows("product_category_reviews?select=*&status=eq.pending&order=confidence.asc")

    override suspend fun runCategoryVisionBatch(limit: Int): String {
        val body = buildJsonObject {
            put("action", "batch")
            put("limit", limit.coerceIn(1, 10))
        }.toString()
        return client.invokeFunction("audit-product-categories", body)
    }

    override suspend fun approveCategoryReview(productId: String, categoryId: String) {
        client.rpc(
            "admin_review_product_category",
            buildJsonObject {
                put("p_product_id", productId)
                put("p_category_id", categoryId)
            }.toString()
        )
        logActivity("প্রোডাক্ট ক্যাটাগরি অনুমোদন: #${productId.take(8)}")
    }

    override suspend fun saveCategory(id: String?, name: String, order: Int, active: Boolean) {
        val body = buildJsonObject {
            put("name", name)
            put("icon_url", "")
            put("sort_order", order)
            put("is_active", active)
            if (id == null) put("created_at", catalogNowIso())
        }.toString()
        if (id == null) client.post("categories", body)
        else client.patch("categories?id=eq.$id", body)
    }

    override suspend fun deleteCategory(id: String) {
        client.delete("categories?id=eq.$id")
    }

    override suspend fun uploadImageToSupabaseStorage(imageJpeg: ByteArray): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = buildJsonObject {
                    put("content_type", "image/jpeg")
                    put("image_base64", Base64.encodeToString(imageJpeg, Base64.NO_WRAP))
                }.toString()
                val response = client.invokeFunction("admin-image-upload", payload)
                json.parseToJsonElement(response).jsonObject["public_url"]?.jsonPrimitive?.contentOrNull
                    ?: throw Exception("Supabase Storage URL পাওয়া যায়নি")
            }
        }

    private suspend fun logActivity(action: String) {
        runCatching {
            client.post(
                "activity_logs",
                buildJsonObject {
                    put("action", action)
                    put("at", catalogNowIso())
                    put("by", client.currentUserEmail ?: "Admin")
                }.toString()
            )
        }
    }
}

private fun catalogNowIso(): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date())
