package com.mmbazaar.admin.domain.supplierproducts

import kotlinx.serialization.Serializable

/** Supplier-catalog domain model. Deliberately independent from shared/core product models. */
@Serializable
data class Product(
    val id: String = "",
    val title: String = "",
    val price: Double = 0.0,
    val old_price: Double? = null,
    val purchase_price: Double = 0.0,
    val brand: String = "",
    val description: String = "",
    val category_id: String? = null,
    val category_locked: Boolean = false,
    val category_confidence: Double? = null,
    val category_match_type: String? = null,
    val category_review_status: String = "unreviewed",
    val supplier_category_raw: String? = null,
    val supplier_id: String? = null,
    val supplier_product_id: String? = null,
    val stock: Int = 0,
    val image_url: String = "",
    val image_gallery: List<String> = emptyList(),
    val sizes: List<String> = emptyList(),
    val colors: List<String> = emptyList(),
    val variant_stock: Map<String, Int>? = null,
    val is_flash_sale: Boolean = false,
    val flash_ends_at: String? = null,
    val avg_rating: Double = 0.0,
    val review_count: Int = 0,
    val is_active: Boolean = true,
    val created_at: String = ""
)
