package com.mmbazaar.admin.domain.inventory

import com.mmbazaar.admin.core.model.Product
import org.junit.Assert.assertEquals
import org.junit.Test

class InventorySummaryMapperTest {
    @Test fun summarizesStockAndKnownCostWithoutNegativeStockInflation() {
        val result = InventorySummaryMapper.map(
            listOf(
                Product(id = "1", stock = 3, purchase_price = 20.0),
                Product(id = "2", stock = 0, purchase_price = 10.0),
                Product(id = "3", stock = -4, purchase_price = 30.0),
                Product(id = "4", stock = 5, purchase_price = 0.0)
            )
        )
        assertEquals(2, result.outOfStock)
        assertEquals(1, result.lowStock)
        assertEquals(8, result.availableUnits)
        assertEquals(60.0, result.knownCostValue, 0.0)
        assertEquals(1, result.missingCost)
    }
}
