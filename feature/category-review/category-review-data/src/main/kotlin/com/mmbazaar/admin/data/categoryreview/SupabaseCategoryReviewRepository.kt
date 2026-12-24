package com.mmbazaar.admin.data.categoryreview

import com.mmbazaar.admin.core.model.Category
import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.core.model.ProductCategoryReview
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.categoryreview.CategoryReviewQueue
import com.mmbazaar.admin.domain.categoryreview.CategoryReviewRepository
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Review-queue data source; it owns review reads and approval writes. */
class SupabaseCategoryReviewRepository(
    private val client: SupabaseClient
) : CategoryReviewRepository {
    override suspend fun fetchQueue(): CategoryReviewQueue {
        val categories = client.json.decodeFromString<List<Category>>(
            client.get("categories?select=*&order=sort_order.asc")
        )
        val reviews = client.json.decodeFromString<List<ProductCategoryReview>>(
            client.get("product_category_reviews?select=*&status=eq.pending&order=confidence.asc")
        )
        val products = fetchAllProducts()
        return CategoryReviewQueue(
            categories = categories.filter(Category::is_active),
            products = products,
            reviews = reviews
        )
    }

    override suspend fun approveReview(productId: String, categoryId: String) {
        client.rpc(
            "admin_review_product_category",
            buildJsonObject {
                put("p_product_id", productId)
                put("p_category_id", categoryId)
            }.toString()
        )
        runCatching {
            client.post(
                "activity_logs",
                buildJsonObject {
                    put("action", "প্রোডাক্ট ক্যাটাগরি অনুমোদন: #${productId.take(8)}")
                    put("at", categoryReviewNowIso())
                    put("by", client.currentUserEmail ?: "Admin")
                }.toString()
            )
        }
    }

    private suspend fun fetchAllProducts(): List<Product> =
        fetchPaged("rpc/admin_get_own_products") + fetchPaged("rpc/admin_get_supplier_products")

    private suspend fun fetchPaged(path: String): List<Product> {
        val pageSize = 500
        val all = mutableListOf<Product>()
        var offset = 0
        while (true) {
            val page = client.json.decodeFromString<List<Product>>(
                client.get(path, "$offset-${offset + pageSize - 1}")
            )
            all.addAll(page)
            if (page.size < pageSize) break
            offset += pageSize
        }
        return all
    }
}

private fun categoryReviewNowIso(): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date())
