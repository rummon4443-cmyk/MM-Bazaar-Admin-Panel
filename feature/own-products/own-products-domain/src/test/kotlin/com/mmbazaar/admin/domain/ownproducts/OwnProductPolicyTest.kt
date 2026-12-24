package com.mmbazaar.admin.domain.ownproducts

import com.mmbazaar.admin.domain.ownproducts.Product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OwnProductPolicyTest {
    @Test fun normalizesMissingOwnerToOwnAndClearsSupplierProductId() {
        val result = OwnProductPolicy.normalize(Product(supplier_id = null, supplier_product_id = "external"))
        assertEquals("own", result.supplier_id)
        assertNull(result.supplier_product_id)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsSupplierOwnedProduct() {
        OwnProductPolicy.normalize(Product(supplier_id = "supplier-123"))
    }
}
