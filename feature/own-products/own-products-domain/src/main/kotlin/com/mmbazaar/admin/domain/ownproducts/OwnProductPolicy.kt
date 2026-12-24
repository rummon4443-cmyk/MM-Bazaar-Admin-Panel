package com.mmbazaar.admin.domain.ownproducts

import com.mmbazaar.admin.domain.ownproducts.Product

/** Validates and normalizes a product before it crosses the own-catalog boundary. */
object OwnProductPolicy {
    fun normalize(product: Product): Product {
        val owner = product.supplier_id?.trim()
        require(owner.isNullOrEmpty() || owner == "own") {
            "নিজস্ব পণ্যে supplier_id অবশ্যই own হতে হবে"
        }
        return product.copy(supplier_id = "own", supplier_product_id = null)
    }
}
