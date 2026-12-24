package com.mmbazaar.admin.data.orders

import com.mmbazaar.admin.core.model.Order as CoreOrder
import com.mmbazaar.admin.core.model.OrderItem as CoreOrderItem
import com.mmbazaar.admin.core.model.StatusHistory as CoreStatusHistory
import com.mmbazaar.admin.core.model.CourierInfo as CoreCourierInfo
import com.mmbazaar.admin.domain.orders.model.Order
import com.mmbazaar.admin.domain.orders.model.OrderItem
import com.mmbazaar.admin.domain.orders.model.StatusHistory
import com.mmbazaar.admin.domain.orders.model.CourierInfo

/** Maps the legacy Supabase DTO into the Orders feature's private domain vocabulary. */
internal fun CoreOrder.toOrdersDomain() = Order(
    id, user_id, source, order_source, customer_name, phone, address, notes,
    delivery_zone, delivery_charge, subtotal, discount, tax, payable_amount, total_amount,
    payment_method, trx_id, items.map { it.toOrdersDomain() }, status, stock_deducted,
    supplier_billed, coupon_code, status_history.map { it.toOrdersDomain() },
    courier_info?.toOrdersDomain(), admin_note, refund_status, refund_reason, created_at
)

private fun CoreOrderItem.toOrdersDomain() = OrderItem(
    id, title, price, purchasePrice, qty, imageUrl, selectedSize, selectedColor, supplierId
)
private fun CoreStatusHistory.toOrdersDomain() = StatusHistory(status, at, by)
private fun CoreCourierInfo.toOrdersDomain() = CourierInfo(service, trackingId, dispatchedAt)

internal fun com.mmbazaar.admin.core.model.Product.toOrdersDomain() =
    com.mmbazaar.admin.domain.orders.model.OrderProduct(
        id = id,
        title = title,
        purchase_price = purchase_price,
        image_url = image_url,
        supplier_id = supplier_id
    )

internal fun com.mmbazaar.admin.core.model.GlobalSettings.toOrdersDomain() =
    com.mmbazaar.admin.domain.orders.model.OrderStoreSettings(phone = phone)

internal fun com.mmbazaar.admin.core.model.Supplier.toOrdersDomain() =
    com.mmbazaar.admin.domain.orders.model.OrderSupplier(
        id = id,
        name = name,
        whatsapp = whatsapp
    )
