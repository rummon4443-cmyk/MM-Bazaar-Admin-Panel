package com.mmbazaar.admin.data.repository

import android.graphics.Bitmap
import android.util.Base64
import com.mmbazaar.admin.data.model.*
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.data.supplier.SupplierBalancePolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import java.io.ByteArrayOutputStream
import kotlin.math.ceil
import kotlin.math.max
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class AdminRepository(val client: SupabaseClient) :
    AuthRepository,
    OrdersRepository,
    CatalogRepository,
    SupplierRepository,
    InventoryRepository,
    FinanceRepository,
    CustomerRepository,
    MarketingRepository,
    SettingsRepository,
    OperationsRepository {
    private val j = client.json

    private suspend inline fun <reified T> fetchAllRows(path: String): List<T> {
        val pageSize = 500
        val all = mutableListOf<T>()
        var offset = 0
        while (true) {
            val raw = client.get(path, "$offset-${offset + pageSize - 1}")
            val page = j.decodeFromString<List<T>>(raw)
            all.addAll(page)
            if (page.size < pageSize) break
            offset += pageSize
        }
        return all
    }

    suspend fun verifySessionOrLogin(email: String?, pass: String?): Result<Pair<String, AdminRole>> = runCatching {
        if (!email.isNullOrBlank() && !pass.isNullOrBlank()) client.signIn(email, pass)
        val uid = client.currentUserId ?: throw Exception("সেশন নেই")
        val uList = j.decodeFromString<List<AppUser>>(client.get("users?select=*&id=eq.$uid"))
        val uRow = uList.firstOrNull()
        if (uRow != null && uRow.role == "admin") return@runCatching uRow.name.ifBlank { "Super Admin" } to AdminRole.ADMIN

        val sList = j.decodeFromString<List<StaffMember>>(client.get("staff?select=*&id=eq.$uid"))
        val sRow = sList.firstOrNull()
        if (sRow != null) {
            if (!sRow.is_active) { client.signOut(); throw Exception("আপনার স্টাফ অ্যাকাউন্ট ব্লক করা হয়েছে") }
            return@runCatching sRow.name.ifBlank { "Staff" } to AdminRole.from(sRow.role)
        }
        client.signOut()
        throw Exception("অননুমোদিত অ্যাকাউন্ট!")
    }

    fun readCachedOrders() = client.readCache("orders")?.let { runCatching { j.decodeFromString<List<Order>>(it) }.getOrNull() } ?: emptyList()
    fun readCachedProducts() = client.readCache("products")?.let { runCatching { j.decodeFromString<List<Product>>(it) }.getOrNull() } ?: emptyList()
    fun readCachedCategories() = client.readCache("categories")?.let { runCatching { j.decodeFromString<List<Category>>(it) }.getOrNull() } ?: emptyList()

    suspend fun fetchOrders(): List<Order> {
        val all = fetchAllRows<Order>("rpc/admin_get_orders?select=*")
        client.saveCache("orders", j.encodeToString(all))
        return all
    }
    suspend fun fetchProducts(): List<Product> {
        val all = fetchAllRows<Product>("rpc/admin_get_products")
        client.saveCache("products", j.encodeToString(all))
        return all
    }
    suspend fun searchProductIds(query: String): List<String> {
        if (query.isBlank()) return emptyList()
        val payload = buildJsonObject {
            put("p_query", query); put("p_limit", 500); put("p_offset", 0)
            put("p_category_id", JsonNull); put("p_min_price", JsonNull)
            put("p_max_price", JsonNull); put("p_in_stock_only", false)
        }.toString()
        return j.decodeFromString<List<JsonObject>>(client.rpc("mmb_search_products", payload))
            .mapNotNull { it["product_id"]?.jsonPrimitive?.contentOrNull }
    }

    suspend fun fetchCategories(): List<Category> {
        val all = fetchAllRows<Category>("categories?select=*&order=sort_order.asc")
        client.saveCache("categories", j.encodeToString(all))
        return all
    }
    suspend fun fetchSuppliers(): List<Supplier> = fetchAllRows("suppliers?select=*&order=created_at.desc")
    suspend fun fetchBanners(): List<Banner> = fetchAllRows("banners?select=*&order=sort_order.asc")
    suspend fun fetchAds(): List<AdCampaign> = fetchAllRows("ads?select=*&order=sort_order.asc,created_at.desc")
    suspend fun fetchCoupons(): List<Coupon> = fetchAllRows("coupons?select=*&order=created_at.desc")
    suspend fun fetchBundles(): List<BundleOffer> = fetchAllRows("bundles?select=*&order=created_at.desc")
    suspend fun fetchUsers(): List<AppUser> = fetchAllRows("users?select=*&role=eq.customer&order=created_at.desc")
    suspend fun fetchStaff(): List<StaffMember> = fetchAllRows("staff?select=*&order=created_at.desc")
    suspend fun fetchReviews(): List<Review> = fetchAllRows("reviews?select=*&order=created_at.desc")
    suspend fun fetchChats(): List<ChatThread> = fetchAllRows("chats?select=*&order=updated_at.desc")
    suspend fun fetchExpenses(): List<Expense> = fetchAllRows("expenses?select=*&order=created_at.desc")
    suspend fun fetchLogs(): List<ActivityLog> = j.decodeFromString(client.get("activity_logs?select=*&order=at.desc&limit=60"))

    suspend fun fetchDashboardFinancialSummary(): DashboardFinancialSummary =
        j.decodeFromString(client.rpc("admin_get_dashboard_financial_summary", "{}"))

    suspend fun fetchSettings(): Pair<GlobalSettings, FeatureToggles> {
        val rows = j.decodeFromString<List<SettingRow>>(client.rpc("admin_get_settings", "{}"))
        var gs = GlobalSettings(); var ft = FeatureToggles()
        rows.forEach { r ->
            if (r.id == "global_config") runCatching { gs = j.decodeFromJsonElement(r.data) }
            if (r.id == "feature_toggles") runCatching { ft = j.decodeFromJsonElement(r.data) }
        }
        return gs to ft
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: String) {
        val params = buildJsonObject { put("p_order_id", orderId); put("p_new_status", newStatus) }.toString()
        client.rpc("admin_update_order_status", params)
        logActivity("অর্ডার #${orderId.take(8)} → $newStatus")
    }

    suspend fun handleRefund(order: Order, status: String) {
        client.rpc("admin_handle_order_refund", buildJsonObject {
            put("p_order_id", order.id); put("p_refund_status", status)
        }.toString())
        logActivity("রিফান্ড $status: #${order.id.take(8)}")
    }

    suspend fun deleteFullOrder(order: Order) {
        client.rpc("admin_delete_order", buildJsonObject { put("p_order_id", order.id) }.toString())
        logActivity("অর্ডার ডিলিট: #${order.id.take(8)}")
    }

    suspend fun saveOrderNote(orderId: String, note: String) {
        client.rpc("admin_save_order_note", buildJsonObject {
            put("p_order_id", orderId); put("p_note", note)
        }.toString())
    }


    suspend fun fetchSupplierFulfillment(orderId: String): JsonObject {
        val response = client.rpc("admin_get_supplier_fulfillment", buildJsonObject {
            put("p_order_id", orderId)
        }.toString())
        return j.parseToJsonElement(response).jsonObject
    }

    suspend fun saveSupplierFulfillment(
        orderId: String, supplierOrderId: String, status: String,
        courier: String, trackingId: String, note: String
    ) {
        client.rpc("admin_save_supplier_fulfillment", buildJsonObject {
            put("p_order_id", orderId)
            put("p_supplier_order_id", supplierOrderId)
            put("p_supplier_order_status", status)
            put("p_supplier_courier", courier)
            put("p_supplier_tracking_id", trackingId)
            put("p_supplier_order_note", note)
        }.toString())
        logActivity("সাপ্লায়ার fulfillment $status: #${orderId.take(8)}")
    }

    suspend fun dispatchCourier(order: Order, service: String, trackingId: String) {
        client.rpc("admin_dispatch_order", buildJsonObject {
            put("p_order_id", order.id); put("p_service", service); put("p_tracking_id", trackingId)
        }.toString())
        logActivity("কুরিয়ার ($service): #${order.id.take(8)} ($trackingId)")
    }

    suspend fun adjustSimpleStock(id: String, current: Int, delta: Int) {
        client.patch("products?id=eq.$id", buildJsonObject { put("stock", max(0, current + delta)) }.toString(), returnRepresentation = false)
    }

    suspend fun adjustVariantStock(p: Product, variantKey: String, delta: Int) {
        val vs = (p.variant_stock ?: return).toMutableMap()
        val oldVal = vs[variantKey] ?: 0
        val newVal = max(0, oldVal + delta)
        val diff = newVal - oldVal
        vs[variantKey] = newVal
        val body = buildJsonObject {
            put("variant_stock", j.encodeToJsonElement(vs))
            put("stock", max(0, p.stock + diff))
        }.toString()
        client.patch("products?id=eq.${p.id}", body, returnRepresentation = false)
    }

    suspend fun saveProduct(id: String?, payload: JsonObject) {
        // A category chosen by an admin is authoritative and must not be overwritten by supplier sync.
        val safePayload = buildJsonObject {
            payload.forEach { (key, value) -> put(key, value) }
            if ("category_id" in payload) put("category_locked", true)
        }
        if (id == null) client.post("products", safePayload.toString(), returnRepresentation = false)
        else client.patch("products?id=eq.$id", safePayload.toString(), returnRepresentation = false)
        logActivity("প্রোডাক্ট সেভ: ${payload["title"]?.jsonPrimitive?.contentOrNull ?: ""}")
    }

    suspend fun deleteProduct(id: String) {
        client.delete("reviews?product_id=eq.$id")
        client.delete("products?id=eq.$id")
        logActivity("প্রোডাক্ট ডিলিট")
    }

    suspend fun saveSupplier(id: String?, payload: JsonObject) {
        if (id == null) client.post("suppliers", payload.toString()) else client.patch("suppliers?id=eq.$id", payload.toString())
    }
    suspend fun deleteSupplier(id: String) {
        client.rpc("admin_detach_supplier_products", buildJsonObject { put("p_supplier_id", id) }.toString())
        client.delete("suppliers?id=eq.$id")
    }
    suspend fun fetchOwnInventorySummary(): JsonObject {
        return j.parseToJsonElement(client.rpc("admin_get_own_inventory_summary", "{}")).jsonObject
    }

    suspend fun recordOwnProductPurchase(
        productId: String, quantity: Int, unitCost: Double,
        vendorName: String, invoiceRef: String, note: String
    ) {
        client.rpc("admin_record_own_product_purchase", buildJsonObject {
            put("p_product_id", productId)
            put("p_quantity", quantity)
            put("p_unit_cost", unitCost)
            put("p_vendor_name", vendorName.trim())
            put("p_invoice_ref", invoiceRef.trim())
            put("p_note", note.trim())
        }.toString())
    }

    suspend fun adjustOwnProductStock(productId: String, quantityDelta: Int, reason: String) {
        client.rpc("admin_adjust_own_product_stock", buildJsonObject {
            put("p_product_id", productId)
            put("p_quantity_delta", quantityDelta)
            put("p_reason", reason.trim())
        }.toString())
    }

    suspend fun fetchSupplierSettlement(supplierId: String): JsonObject {
        val raw = client.rpc("admin_get_supplier_settlement", buildJsonObject {
            put("p_supplier_id", supplierId)
        }.toString())
        return j.parseToJsonElement(raw).jsonObject
    }

    suspend fun recordSupplierCod(
        supplierId: String, orderId: String, supplierOrderRef: String,
        collected: Double, productCost: Double, deliveryCost: Double,
        otherDeductions: Double, note: String
    ) {
        client.rpc("admin_record_supplier_cod", buildJsonObject {
            put("p_supplier_id", supplierId)
            put("p_order_id", orderId.trim())
            put("p_supplier_order_ref", supplierOrderRef.trim())
            put("p_collected_amount", collected)
            put("p_product_cost", productCost)
            put("p_delivery_cost", deliveryCost)
            put("p_other_deductions", otherDeductions)
            put("p_note", note.trim())
        }.toString())
        logActivity("সাপ্লায়ার COD হিসাব: #${orderId.take(8)} ৳${collected.toInt()}")
    }

    suspend fun recordSupplierAdjustment(supplierId: String, deltaAmount: Double, orderId: String, reason: String) {
        client.rpc("admin_record_supplier_adjustment", buildJsonObject {
            put("p_supplier_id", supplierId)
            put("p_delta_amount", deltaAmount)
            if (orderId.isBlank()) put("p_order_id", JsonNull) else put("p_order_id", orderId.trim())
            put("p_reason", reason.trim())
        }.toString())
        logActivity("সাপ্লায়ার হিসাব সমন্বয়: ${deltaAmount.toInt()} ৳")
    }

    suspend fun recordSupplierRemittance(
        supplierId: String, amount: Double, method: String, transactionRef: String, note: String
    ) {
        client.rpc("admin_record_supplier_remittance", buildJsonObject {
            put("p_supplier_id", supplierId)
            put("p_amount", amount)
            put("p_method", method)
            put("p_transaction_ref", transactionRef.trim())
            put("p_note", note.trim())
        }.toString())
        logActivity("সাপ্লায়ার থেকে টাকা গ্রহণ: ৳${amount.toInt()} ($method)")
    }

    suspend fun paySupplier(s: Supplier, amount: Double, note: String) {
        if (amount <= 0 || amount > SupplierBalancePolicy.dueAmount(s.total_bill, s.total_paid)) throw Exception("বাকির চেয়ে বেশি পেমেন্ট করা যাবে না")
        val hist = s.payment_history + SupplierPaymentHistory(amount, note, repositoryNowIso())
        val body = buildJsonObject {
            put("total_paid", s.total_paid + amount); put("payment_history", j.encodeToJsonElement(hist))
        }.toString()
        client.patch("suppliers?id=eq.${s.id}", body)
        logActivity("সাপ্লায়ার পেমেন্ট: ${s.name} ৳${amount.toInt()}")
    }
    suspend fun resetSupplierBalance(id: String) {
        client.patch("suppliers?id=eq.$id", """{"total_bill":0,"total_paid":0,"payment_history":[]}""")
    }

    suspend fun fetchResellhatSyncRuns(): List<ResellhatSyncRun> =
        fetchAllRows("resellhat_sync_runs?select=*&order=started_at.desc&limit=30")

    suspend fun fetchResellhatSyncEvents(runId: String): List<ResellhatSyncEvent> =
        fetchAllRows("resellhat_sync_events?select=*&run_id=eq.$runId&order=created_at.desc&limit=100")

    suspend fun triggerResellhatSync(mode: String = "full"): JsonObject {
        val response = client.invokeFunction("resellhat-sync", """{"action":"sync","mode":"$mode"}""")
        return j.parseToJsonElement(response).jsonObject
    }

    suspend fun backfillResellhatImageBatch(cursor: String?, limit: Int = 20): JsonObject {
        val payload = buildJsonObject {
            if (cursor.isNullOrBlank()) put("cursor", JsonNull) else put("cursor", cursor)
            put("limit", limit.coerceIn(1, 20))
        }.toString()
        val response = client.invokeFunction("resellhat-image-backfill", payload)
        return j.parseToJsonElement(response).jsonObject
    }

    suspend fun fetchCategoryReviews(): List<ProductCategoryReview> =
        fetchAllRows("product_category_reviews?select=*&status=eq.pending&order=confidence.asc")

    suspend fun runCategoryVisionBatch(limit: Int = 5): JsonObject {
        val body = buildJsonObject {
            put("action", "batch")
            put("limit", limit.coerceIn(1, 10))
        }.toString()
        return j.parseToJsonElement(
            client.invokeFunction("audit-product-categories", body)
        ).jsonObject
    }

    suspend fun approveCategoryReview(productId: String, categoryId: String) {
        client.rpc("admin_review_product_category", buildJsonObject {
            put("p_product_id", productId)
            put("p_category_id", categoryId)
        }.toString())
        logActivity("প্রোডাক্ট ক্যাটাগরি অনুমোদন: #${productId.take(8)}")
    }

    suspend fun saveCategory(id: String?, name: String, order: Int, active: Boolean) {
        val body = buildJsonObject { put("name", name); put("icon_url", ""); put("sort_order", order); put("is_active", active); if (id == null) put("created_at", repositoryNowIso()) }.toString()
        if (id == null) client.post("categories", body) else client.patch("categories?id=eq.$id", body)
    }
    suspend fun deleteCategory(id: String) = client.delete("categories?id=eq.$id")

    suspend fun saveBanner(id: String?, payload: JsonObject) {
        if (id == null) client.post("banners", payload.toString()) else client.patch("banners?id=eq.$id", payload.toString())
    }
    suspend fun deleteBanner(id: String) = client.delete("banners?id=eq.$id")
    suspend fun saveAd(id: String?, payload: JsonObject) {
        if (id == null) client.post("ads", payload.toString()) else client.patch("ads?id=eq.$id", payload.toString())
    }
    suspend fun deleteAd(id: String) = client.delete("ads?id=eq.$id")

    suspend fun saveCoupon(id: String?, code: String, payload: JsonObject) {
        if (id == null) {
            val ex = j.decodeFromString<List<Coupon>>(client.get("coupons?select=id&code=eq.$code"))
            if (ex.isNotEmpty()) throw Exception("এই কোডে কুপন আগেই আছে")
            client.post("coupons", payload.toString())
        } else client.patch("coupons?id=eq.$id", payload.toString())
    }
    suspend fun deleteCoupon(id: String) = client.delete("coupons?id=eq.$id")

    suspend fun saveBundle(id: String?, payload: JsonObject) {
        if (id == null) client.post("bundles", payload.toString()) else client.patch("bundles?id=eq.$id", payload.toString())
    }
    suspend fun deleteBundle(id: String) = client.delete("bundles?id=eq.$id")

    suspend fun addExpense(title: String, amount: Double) {
        val body = buildJsonObject { put("title", title); put("amount", amount); put("by", client.currentUserEmail ?: "admin"); put("created_at", repositoryNowIso()) }.toString()
        client.post("expenses", body)
        logActivity("নতুন খরচ: $title ৳${amount.toInt()}")
    }
    suspend fun deleteExpense(id: String) = client.delete("expenses?id=eq.$id")

    suspend fun toggleBlockUser(id: String, currentlyBlocked: Boolean) {
        val params = buildJsonObject {
            put("p_user_id", id)
            put("p_is_blocked", !currentlyBlocked)
        }.toString()
        client.rpc("admin_set_user_blocked", params)
    }

    suspend fun replyReview(id: String, reply: String) {
        val body = buildJsonObject { put("reply", reply); put("replied_at", repositoryNowIso()); put("replied_by", client.currentUserEmail ?: "admin") }.toString()
        client.patch("reviews?id=eq.$id", body)
    }
    suspend fun deleteReview(id: String, productId: String) {
        client.delete("reviews?id=eq.$id")
        val rem = j.decodeFromString<List<Review>>(client.get("reviews?select=rating&product_id=eq.$productId"))
        val avg = if (rem.isEmpty()) 0.0 else rem.sumOf { it.rating } / rem.size
        client.patch("products?id=eq.$productId", buildJsonObject { put("avg_rating", avg); put("review_count", rem.size) }.toString(), returnRepresentation = false)
    }

    suspend fun fetchChatMessages(chatId: String): List<ChatMessage> =
        j.decodeFromString(client.get("chat_messages?select=*&chat_id=eq.$chatId&order=timestamp.asc"))

    suspend fun markChatRead(chatId: String) {
        client.patch("chats?id=eq.$chatId", """{"unread_for_admin":false}""")
    }

    suspend fun sendAdminChat(chatId: String, text: String) {
        val now = repositoryNowIso()
        client.patch("chats?id=eq.$chatId", buildJsonObject {
            put("last_message", text); put("updated_at", now); put("unread_for_user", true); put("unread_for_admin", false)
        }.toString())
        client.post("chat_messages", buildJsonObject {
            put("chat_id", chatId); put("sender_id", "admin"); put("text", text); put("timestamp", now)
        }.toString())
    }

    suspend fun triggerAutoWelcome(chat: ChatThread, settings: GlobalSettings) {
        if (!settings.auto_welcome_enabled || !chat.unread_for_admin || chat.welcome_message_sent) return
        val txt = settings.auto_welcome_message.replace("[নাম]", chat.user_name.ifBlank { "কাস্টমার" }).replace("{name}", chat.user_name.ifBlank { "কাস্টমার" })
        val now = repositoryNowIso()
        val res = client.patch("chats?id=eq.${chat.id}&welcome_message_sent=eq.false", buildJsonObject {
            put("welcome_message_sent", true); put("last_message", txt); put("updated_at", now); put("unread_for_user", true); put("unread_for_admin", false)
        }.toString())
        val updated = runCatching { j.decodeFromString<List<ChatThread>>(res) }.getOrDefault(emptyList())
        if (updated.isNotEmpty()) {
            client.post("chat_messages", buildJsonObject { put("chat_id", chat.id); put("sender_id", "admin"); put("text", txt); put("timestamp", now) }.toString())
        }
    }

    suspend fun saveStaff(id: String?, name: String, email: String, pass: String, role: String) {
        if (id != null) {
            client.patch("staff?id=eq.$id", buildJsonObject { put("name", name); put("role", role) }.toString())
            return
        }
        val uid = client.signUpSecondary(email, pass, name)
        client.post("staff", buildJsonObject {
            put("id", uid); put("uid", uid); put("name", name); put("email", email); put("role", role); put("is_active", true); put("created_at", repositoryNowIso())
        }.toString(), upsert = true)
    }
    suspend fun toggleBlockStaff(id: String, makeActive: Boolean) {
        client.patch("staff?id=eq.$id", buildJsonObject { put("is_active", makeActive) }.toString())
    }

    suspend fun saveSettings(gs: GlobalSettings) {
        val params = buildJsonObject {
            put("p_id", "global_config")
            put("p_data", j.encodeToJsonElement(gs))
        }.toString()
        client.rpc("admin_save_settings", params)
        logActivity("গ্লোবাল সেটিংস আপডেট")
    }

    suspend fun saveToggles(ft: FeatureToggles) {
        val params = buildJsonObject {
            put("p_id", "feature_toggles")
            put("p_data", j.encodeToJsonElement(ft))
        }.toString()
        client.rpc("admin_save_settings", params)
    }

    suspend fun uploadImageToSupabaseStorage(bitmap: Bitmap): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val scaled = if (bitmap.width > 800) {
                Bitmap.createScaledBitmap(bitmap, 800, (bitmap.height * (800f / bitmap.width)).toInt(), true)
            } else bitmap
            try {
                val baos = ByteArrayOutputStream()
                if (!scaled.compress(Bitmap.CompressFormat.JPEG, 78, baos)) {
                    throw Exception("ছবি JPEG-এ রূপান্তর করা যায়নি")
                }
                val imageBase64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                val payload = buildJsonObject {
                    put("content_type", "image/jpeg")
                    put("image_base64", imageBase64)
                }.toString()
                val response = client.invokeFunction("admin-image-upload", payload)
                val result = j.parseToJsonElement(response).jsonObject
                result["public_url"]?.jsonPrimitive?.contentOrNull
                    ?: throw Exception("Supabase Storage URL পাওয়া যায়নি")
            } finally {
                if (scaled !== bitmap && !scaled.isRecycled) scaled.recycle()
            }
        }
    }

    suspend fun logActivity(action: String) {
        runCatching {
            client.post("activity_logs", buildJsonObject { put("action", action); put("at", repositoryNowIso()); put("by", client.currentUserEmail ?: "Admin") }.toString())
        }
    }
}

private fun repositoryNowIso(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    .apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date())
