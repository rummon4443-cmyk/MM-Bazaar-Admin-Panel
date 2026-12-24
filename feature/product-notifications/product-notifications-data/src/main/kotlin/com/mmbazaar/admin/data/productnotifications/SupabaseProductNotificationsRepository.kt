package com.mmbazaar.admin.data.productnotifications

import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.core.model.ProductCategoryReview
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.productnotifications.ProductNotificationsRepository
import com.mmbazaar.admin.domain.productnotifications.ProductNotificationsSummary
import kotlinx.serialization.decodeFromString

/** Reads own/supplier stock and pending review counts without importing their features. */
class SupabaseProductNotificationsRepository(
    private val client: SupabaseClient
) : ProductNotificationsRepository {
    override suspend fun fetchSummary(): ProductNotificationsSummary {
        val own = fetchProducts("rpc/admin_get_own_products")
        val supplier = fetchProducts("rpc/admin_get_supplier_products")
        val reviews = client.json.decodeFromString<List<ProductCategoryReview>>(
            client.get("product_category_reviews?select=*&status=eq.pending")
        )
        return ProductNotificationsSummary(
            ownLowStock = own.count { it.stock in 1..10 },
            ownOutOfStock = own.count { it.stock <= 0 },
            supplierLowStock = supplier.count { it.stock in 1..10 },
            supplierOutOfStock = supplier.count { it.stock <= 0 },
            pendingCategoryReviews = reviews.size
        )
    }

    private suspend fun fetchProducts(path: String): List<Product> {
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
