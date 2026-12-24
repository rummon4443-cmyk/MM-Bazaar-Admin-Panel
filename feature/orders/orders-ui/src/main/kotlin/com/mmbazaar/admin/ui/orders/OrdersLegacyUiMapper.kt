package com.mmbazaar.admin.ui.orders

import com.mmbazaar.admin.domain.orders.model.Order

/** Adapter for shared legacy UI utilities that still consume the app-wide order DTO. */
internal fun Order.toLegacyCoreOrder() = com.mmbazaar.admin.core.model.Order(
    id = id,
    user_id = user_id,
    source = source,
    order_source = order_source,
    customer_name = customer_name,
    phone = phone,
    address = address,
    notes = notes,
    delivery_zone = delivery_zone,
    delivery_charge = delivery_charge,
    subtotal = subtotal,
    discount = discount,
    tax = tax,
    payable_amount = payable_amount,
    total_amount = total_amount,
    payment_method = payment_method,
    trx_id = trx_id,
    items = items.map {
        com.mmbazaar.admin.core.model.OrderItem(
            id = it.id,
            title = it.title,
            price = it.price,
            purchasePrice = it.purchasePrice,
            qty = it.qty,
            imageUrl = it.imageUrl,
            selectedSize = it.selectedSize,
            selectedColor = it.selectedColor,
            supplierId = it.supplierId
        )
    },
    status = status,
    stock_deducted = stock_deducted,
    supplier_billed = supplier_billed,
    coupon_code = coupon_code,
    status_history = status_history.map {
        com.mmbazaar.admin.core.model.StatusHistory(it.status, it.at, it.by)
    },
    courier_info = courier_info?.let {
        com.mmbazaar.admin.core.model.CourierInfo(it.service, it.trackingId, it.dispatchedAt)
    },
    admin_note = admin_note,
    refund_status = refund_status,
    refund_reason = refund_reason,
    created_at = created_at
)
