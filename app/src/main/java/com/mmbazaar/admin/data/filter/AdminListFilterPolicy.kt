package com.mmbazaar.admin.data.filter

import com.mmbazaar.admin.data.model.Category
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.util.AdminUtils

enum class ProductFilter { ALL, OUT_OF_STOCK, OWN }

/**
 * Pure list filtering rules shared by feature state flows.
 * Remote search ranking is supplied by the caller; this class does not access
 * repositories, Android views, or backend services.
 */
object AdminListFilterPolicy {

    fun filterOrders(orders: List<Order>, query: String, status: String): List<Order> {
        val normalizedQuery = query.trim().lowercase()
        return orders.filter { order ->
            (status == "all" || order.status == status) &&
                (normalizedQuery.isEmpty() ||
                    order.customer_name.lowercase().contains(normalizedQuery) ||
                    order.phone.lowercase().contains(normalizedQuery) ||
                    order.address.lowercase().contains(normalizedQuery) ||
                    order.id.lowercase().contains(normalizedQuery))
        }
    }

    fun filterProducts(
        products: List<Product>,
        categories: List<Category>,
        query: String,
        filter: ProductFilter,
        rankedIds: List<String>
    ): List<Product> {
        val categoryNames = categories.associateBy({ it.id }, { AdminUtils.nfc(it.name) })
        val tokens = AdminUtils.getSmartSearchTokens(query)
        val allowed = products.filter { product ->
            when (filter) {
                ProductFilter.ALL -> true
                ProductFilter.OUT_OF_STOCK -> product.stock <= 0
                ProductFilter.OWN -> product.supplier_id.isNullOrBlank() || product.supplier_id == "own"
            } && (tokens.isEmpty() || run {
                val searchable = AdminUtils.nfc(
                    "${product.title} ${product.brand} ${product.description} ${product.category_id?.let { categoryNames[it] }.orEmpty()} ${product.price.toInt()}"
                )
                tokens.any { searchable.contains(it) }
            })
        }
        if (query.isBlank() || rankedIds.isEmpty()) return allowed
        val rank = rankedIds.withIndex().associate { it.value to it.index }
        return allowed.sortedBy { rank[it.id] ?: Int.MAX_VALUE }
    }
}
