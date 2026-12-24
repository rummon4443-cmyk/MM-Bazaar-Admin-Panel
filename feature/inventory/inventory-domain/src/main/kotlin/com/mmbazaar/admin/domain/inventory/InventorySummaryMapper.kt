package com.mmbazaar.admin.domain.inventory

import com.mmbazaar.admin.core.model.Product

/** Pure stock summary projection for dashboard presentation. */
object InventorySummaryMapper {
    data class Summary(
        val outOfStock: Int,
        val lowStock: Int,
        val availableUnits: Int,
        val knownCostValue: Double,
        val missingCost: Int
    )

    fun map(products: List<Product>): Summary {
        val knownCostProducts = products.filter { it.purchase_price > 0.0 }
        return Summary(
            outOfStock = products.count { it.stock <= 0 },
            lowStock = products.count { it.stock in 1..4 },
            availableUnits = products.sumOf { it.stock.coerceAtLeast(0) },
            knownCostValue = knownCostProducts.sumOf { it.purchase_price * it.stock.coerceAtLeast(0) },
            missingCost = products.count { it.stock > 0 && it.purchase_price <= 0.0 }
        )
    }
}
