package com.mmbazaar.admin.domain.orders.model

/** Supplier contact projection used only by order fulfillment. */
data class OrderSupplier(
    val id: String = "",
    val name: String = "",
    val whatsapp: String = ""
)
