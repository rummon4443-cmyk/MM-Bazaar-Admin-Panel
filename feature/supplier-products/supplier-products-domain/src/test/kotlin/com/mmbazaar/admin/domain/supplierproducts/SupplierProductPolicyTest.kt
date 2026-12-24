package com.mmbazaar.admin.domain.supplierproducts

import com.mmbazaar.admin.domain.supplierproducts.Product
import org.junit.Assert.assertEquals
import org.junit.Test

class SupplierProductPolicyTest {
    @Test fun trimsAndPreservesSupplierId() {
        val result = SupplierProductPolicy.normalize(Product(supplier_id = " supplier-123 "))
        assertEquals("supplier-123", result.supplier_id)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOwnProduct() {
        SupplierProductPolicy.normalize(Product(supplier_id = "own"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMissingSupplierId() {
        SupplierProductPolicy.normalize(Product(supplier_id = null))
    }
}
