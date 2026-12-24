package com.mmbazaar.admin.domain.catalog

import com.mmbazaar.admin.core.model.Category
import com.mmbazaar.admin.core.model.Product

enum class ProductFilter { ALL, LOW_STOCK, OUT_OF_STOCK, OWN }

/** Product catalog filtering and remote relevance ranking. */
object ProductFilterPolicy {
    fun filterProducts(
        products: List<Product>,
        categories: List<Category>,
        query: String,
        filter: ProductFilter,
        rankedIds: List<String>
    ): List<Product> {
        val categoryNames = categories.associateBy({ it.id }, { AdminSearchText.nfc(it.name) })
        val tokens = AdminSearchText.getSmartSearchTokens(query)
        val allowed = products.filter { product ->
            when (filter) {
                ProductFilter.ALL -> true
                ProductFilter.LOW_STOCK -> product.stock in 1..10
                ProductFilter.OUT_OF_STOCK -> product.stock <= 0
                ProductFilter.OWN -> product.supplier_id.isNullOrBlank() || product.supplier_id == "own"
            } && (tokens.isEmpty() || run {
                val searchable = AdminSearchText.nfc(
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
