package com.mmbazaar.admin.domain.supplierproducts

import com.mmbazaar.admin.domain.supplierproducts.Product

/** Validates and normalizes a product before it crosses the supplier-catalog boundary. */
object SupplierProductPolicy {
    fun normalize(product: Product): Product {
        val supplierId = product.supplier_id?.trim()
        require(!supplierId.isNullOrEmpty() && supplierId != "own") {
            "সাপ্লায়ার পণ্যের জন্য বৈধ supplier_id আবশ্যক"
        }
        return product.copy(supplier_id = supplierId)
    }
}
