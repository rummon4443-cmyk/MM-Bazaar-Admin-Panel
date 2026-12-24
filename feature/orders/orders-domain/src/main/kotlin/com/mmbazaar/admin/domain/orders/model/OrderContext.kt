package com.mmbazaar.admin.domain.orders.model

/** Minimal catalog projection required by order fulfillment workflows. */
data class OrderProduct(
    val id: String = "",
    val title: String = "",
    val purchase_price: Double = 0.0,
    val image_url: String = "",
    val supplier_id: String? = null
)

/** Only the store contact data required to render and share order invoices. */
data class OrderStoreSettings(val phone: String = "")
