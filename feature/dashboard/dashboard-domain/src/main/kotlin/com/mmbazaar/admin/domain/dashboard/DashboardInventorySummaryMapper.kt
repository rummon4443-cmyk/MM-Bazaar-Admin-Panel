package com.mmbazaar.admin.domain.dashboard

import com.mmbazaar.admin.core.model.Product

data class DashboardInventorySummary(
    val outOfStock: Int,
    val lowStock: Int,
    val availableUnits: Int,
    val knownCostValue: Double,
    val missingCost: Int
)

/** Dashboard-only inventory display projection. Does not mutate stock or inventory ledgers. */
object DashboardInventorySummaryMapper {
    fun map(products: List<Product>): DashboardInventorySummary {
        return DashboardInventorySummary(
            outOfStock = products.count { it.stock <= 0 },
            lowStock = products.count { it.stock in 1..4 },
            availableUnits = products.sumOf { it.stock.coerceAtLeast(0) },
            knownCostValue = products.sumOf {
                it.stock.coerceAtLeast(0) * it.purchase_price.coerceAtLeast(0.0)
            },
            missingCost = products.count { it.stock > 0 && it.purchase_price <= 0.0 }
        )
    }
}
