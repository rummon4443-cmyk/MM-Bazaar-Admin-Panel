package com.mmbazaar.admin.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

enum class AdminRole(val key: String, val label: String) {
    ADMIN("admin", "SUPER ADMIN"),
    MANAGER("manager", "MANAGER"),
    ORDER_MANAGER("order_manager", "ORDER MANAGER"),
    PRODUCT_MANAGER("product_manager", "PRODUCT MANAGER");

    companion object {
        fun from(v: String?) = entries.find { it.key == v } ?: MANAGER
    }
}

@Serializable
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

@Serializable
data class StatusHistory(
    val status: String = "",
    val at: String = "",
    val by: String = ""
)

@Serializable
data class CourierInfo(
    val service: String = "",
    val trackingId: String = "",
    val dispatchedAt: String = ""
)

@Serializable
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
    val supplier_id: String? = "own",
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

@Serializable
data class SupplierPaymentHistory(
    val amount: Double = 0.0,
    val note: String = "",
    val date: String = ""
)

@Serializable
data class Supplier(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val address: String = "",
    val api_key: String = "",
    val api_endpoint: String = "",
    val profit_percent: Double = 30.0,
    val delivery_cost: Double = 130.0,
    val total_bill: Double = 0.0,
    val total_paid: Double = 0.0,
    val payment_history: List<SupplierPaymentHistory> = emptyList(),
    val created_at: String = ""
)

@Serializable
data class ResellhatSyncRun(
    val id: String = "",
    val supplier_id: String = "",
    val status: String = "queued",
    val started_at: String = "",
    val completed_at: String? = null,
    val total_api: Int = 0,
    val pages_fetched: Int = 0,
    val added: Int = 0,
    val updated: Int = 0,
    val skipped: Int = 0,
    val failed: Int = 0,
    val duplicates: Int = 0,
    val image_errors: Int = 0,
    val message: String = "",
    val triggered_by: String = "admin",
    val created_at: String = ""
)

@Serializable
data class ResellhatSyncEvent(
    val id: Long = 0,
    val run_id: String = "",
    val level: String = "info",
    val event_type: String = "",
    val message: String = "",
    val supplier_product_id: String? = null,
    val product_title: String? = null,
    val created_at: String = ""
)

@Serializable
data class Category(
    val id: String = "",
    val name: String = "",
    val parent_id: String? = null,
    val icon_url: String = "",
    val sort_order: Int = 1,
    val is_active: Boolean = true,
    val created_at: String = ""
)

@Serializable
data class ProductCategoryReview(
    val product_id: String = "",
    val raw_category: String? = null,
    val suggested_category_id: String? = null,
    val previous_category_id: String? = null,
    val confidence: Double? = null,
    val match_type: String? = null,
    val candidates: JsonElement? = null,
    val status: String = "pending",
    val created_at: String = ""
)

@Serializable
data class Banner(
    val id: String = "",
    val title: String = "",
    val image_url: String = "",
    val link_url: String = "",
    val sort_order: Int = 1,
    val is_active: Boolean = true,
    val created_at: String = ""
)

@Serializable
data class AdCampaign(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val badge_text: String = "FEATURED",
    val button_text: String = "এখনই দেখুন",
    val image_url: String = "",
    val link_url: String = "",
    val sort_order: Int = 1,
    val is_active: Boolean = true,
    val created_at: String = ""
)

@Serializable
data class Coupon(
    val id: String = "",
    val code: String = "",
    val type: String = "percent",
    val value: Double = 0.0,
    val min_order: Double = 0.0,
    val max_discount: Double? = null,
    val usage_limit: Int? = null,
    val used_count: Int = 0,
    val expires_at: String? = null,
    val is_active: Boolean = true,
    val created_at: String = ""
)

@Serializable
data class BundleOffer(
    val id: String = "",
    val name: String = "",
    val price: Double = 0.0,
    val products: List<String> = emptyList(),
    val is_active: Boolean = true,
    val created_at: String = ""
)

@Serializable
data class AppUser(
    val id: String = "",
    val email: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val role: String = "customer",
    val loyalty_points: Int = 0,
    val is_blocked: Boolean = false,
    val created_at: String = "",
    val isGuest: Boolean = false
)

@Serializable
data class Review(
    val id: String = "",
    val product_id: String = "",
    val user_id: String = "",
    val user_name: String = "গ্রাহক",
    val rating: Double = 5.0,
    val text: String = "",
    val reply: String? = null,
    val replied_at: String? = null,
    val created_at: String = ""
)

@Serializable
data class ChatThread(
    val id: String = "",
    val user_id: String = "",
    val user_name: String = "Customer",
    val phone: String = "",
    val email: String = "",
    val last_message: String = "",
    val unread_for_admin: Boolean = false,
    val unread_for_user: Boolean = false,
    val welcome_message_sent: Boolean = false,
    val updated_at: String = "",
    val is_archived: Boolean = false,
    val is_muted: Boolean = false,
    val is_pinned: Boolean = false,
    val pinned_message_id: String = ""
)

@Serializable
data class ChatPresence(
    val user_id: String = "",
    val role: String = "",
    val is_online: Boolean = false,
    val typing_until: String? = null,
    val last_seen_at: String? = null
)

@Serializable
data class ChatMessage(
    val id: String = "",
    val chat_id: String = "",
    val sender_id: String = "",
    val text: String = "",
    val timestamp: String = "",
    val message_type: String = "text",
    val attachment_path: String = "",
    val attachment_name: String = "",
    val attachment_mime: String = "",
    val attachment_size: Long = 0L,
    val reply_to_id: String = "",
    val forwarded_from_id: String = "",
    val edited_at: String = "",
    val deleted_at: String = "",
    val delivered_at: String = "",
    val read_at: String = "",
    val is_starred: Boolean = false
)

@Serializable
data class Expense(
    val id: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val by: String = "",
    val created_at: String = ""
)

@Serializable
data class StaffMember(
    val id: String = "",
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "manager",
    val is_active: Boolean = true,
    val created_at: String = ""
)

@Serializable
data class ActivityLog(
    val id: String = "",
    val action: String = "",
    val by: String = "",
    val at: String = ""
)

@Serializable
data class SettingRow(
    val id: String = "",
    val data: JsonObject = JsonObject(emptyMap()),
    val updated_at: String = ""
)

@Serializable
data class GlobalSettings(
    val store_name: String = "",
    val marquee: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val bkash: String = "",
    val nagad: String = "",
    val del_in: Double = 60.0,
    val del_out: Double = 120.0,
    val tax: Double = 0.0,
    val min_order: Double = 0.0,
    val free_delivery_threshold: Double = 0.0,
    val bkash_on: Boolean = true,
    val nagad_on: Boolean = true,
    val cod_on: Boolean = true,
    val maintenance: Boolean = false,
    val loyalty_rate: Double = 1.0,
    val referral_bonus: Double = 0.0,
    val auto_welcome_message: String = "আসসালামু আলাইকুম! MM BAZAAR-এ আপনাকে স্বাগতম।",
    val auto_welcome_enabled: Boolean = true,
    val sms_notify: Boolean = true,
    val abandoned_cart: Boolean = false,
    val otp_on: Boolean = false,
    val sms_api: String = "",
    val courier_api: String = "",
    val seo_title: String = "",
    val seo_desc: String = "",
    val pwa_name: String = "MM BAZAAR",
    val policy_about: String = "",
    val policy_return: String = "",
    val policy_privacy: String = "",
    val offer1_icon: String = "🚚", val offer1_title: String = "ফ্রি ডেলিভারি", val offer1_sub: String = "৳১০০০+ অর্ডারে",
    val offer2_icon: String = "🎁", val offer2_title: String = "১০% ছাড়", val offer2_sub: String = "প্রথম অর্ডারে",
    val offer3_icon: String = "⚡", val offer3_title: String = "ফ্ল্যাশ সেল", val offer3_sub: String = "২ ঘণ্টা বাকি"
)

@Serializable
data class FeatureToggles(
    val f_p_brand: Boolean = true,
    val f_p_size: Boolean = true,
    val f_p_color: Boolean = true,
    val f_p_oldprice: Boolean = true,
    val f_s_flash_sale: Boolean = true,
    val f_s_wishlist: Boolean = true,
    val f_s_hide_out_stock: Boolean = false,
    val f_s_banners: Boolean = true,
    val f_s_marquee_notice: Boolean = true,
    val f_s_guest_checkout: Boolean = true,
    val f_s_wa_checkout: Boolean = true
)

@Serializable
data class DashboardFinancialSummary(
    val own_sales: Double = 0.0,
    val own_cogs: Double = 0.0,
    val supplier_collected: Double = 0.0,
    val supplier_product_cost: Double = 0.0,
    val supplier_delivery_cost: Double = 0.0,
    val supplier_other_deductions: Double = 0.0,
    val supplier_remitted: Double = 0.0,
    val supplier_adjustments: Double = 0.0,
    val supplier_due: Double = 0.0,
    val other_expenses_total: Double = 0.0,
    val total_sales: Double = 0.0,
    val gross_profit: Double = 0.0,
    val total_expenses: Double = 0.0,
    val net_profit: Double = 0.0,
    val total_orders: Int = 0,
    val pending_orders: Int = 0,
    val delivered_orders: Int = 0,
    val cancelled_orders: Int = 0,
    val refunded_orders: Int = 0,
    val today_orders: Int = 0,
    val today_sales: Double = 0.0,
    val month_orders: Int = 0,
    val month_sales: Double = 0.0
)

data class DashboardStats(
    val totalSales: Double = 0.0,
    val totalOrders: Int = 0,
    val netProfit: Double = 0.0,
    val pendingOrders: Int = 0,
    val totalExpenses: Double = 0.0,
    val supplierDue: Double = 0.0,
    val totalCustomers: Int = 0,
    val blockedCustomers: Int = 0,
    val todayOrders: Int = 0,
    val todaySales: Double = 0.0,
    val otherExpensesTotal: Double = 0.0,
    val deliveredOrders: Int = 0,
    val cancelledOrders: Int = 0,
    val refundedOrders: Int = 0,
    val ownSales: Double = 0.0,
    val ownCogs: Double = 0.0,
    val supplierCollected: Double = 0.0,
    val supplierProductCost: Double = 0.0,
    val supplierDeliveryCost: Double = 0.0,
    val supplierOtherDeductions: Double = 0.0,
    val supplierRemitted: Double = 0.0,
    val supplierAdjustments: Double = 0.0,
    val grossProfit: Double = 0.0,
    val monthOrders: Int = 0,
    val monthSales: Double = 0.0
)
