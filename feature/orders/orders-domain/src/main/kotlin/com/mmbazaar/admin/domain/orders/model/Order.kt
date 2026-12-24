package com.mmbazaar.admin.domain.orders.model

/** Orders-owned pure Kotlin models. No Android, serialization, database or networking dependencies. */
data class OrderItem(
    val id: String = "",
    val title: String = "",
    val price: Double = 0.0,
    val purchasePrice: Double = 0.0,
    val qty: Int = 1,
    val imageUrl: String = "",
    val selectedSize: String = "",
    val selectedColor: String = "",
    val supplierId: String? = null
)

data class StatusHistory(val status: String = "", val at: String = "", val by: String = "")
data class CourierInfo(val service: String = "", val trackingId: String = "", val dispatchedAt: String = "")

data class Order(
    val id: String = "",
    val user_id: String = "guest",
    val source: String? = null,
    val order_source: String? = null,
    val customer_name: String = "",
    val phone: String = "",
    val address: String = "",
    val notes: String = "",
    val delivery_zone: String = "in",
    val delivery_charge: Double = 60.0,
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val tax: Double = 0.0,
    val payable_amount: Double = 0.0,
    val total_amount: Double = 0.0,
    val payment_method: String = "cod",
    val trx_id: String? = null,
    val items: List<OrderItem> = emptyList(),
    val status: String = "pending",
    val stock_deducted: Boolean = false,
    val supplier_billed: Boolean = false,
    val coupon_code: String? = null,
    val status_history: List<StatusHistory> = emptyList(),
    val courier_info: CourierInfo? = null,
    val admin_note: String = "",
    val refund_status: String? = null,
    val refund_reason: String? = null,
    val created_at: String = ""
)
