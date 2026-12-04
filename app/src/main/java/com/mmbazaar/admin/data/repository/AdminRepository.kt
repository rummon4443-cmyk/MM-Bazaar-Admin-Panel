package com.mmbazaar.admin.data.repository

import android.graphics.Bitmap
import android.util.Base64
import com.mmbazaar.admin.data.model.*
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.util.AdminUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import kotlin.math.ceil
import kotlin.math.max

class AdminRepository(val client: SupabaseClient) {
    private val j = client.json
    private val imgHttp = OkHttpClient()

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
    suspend fun fetchCategories(): List<Category> {
        val all = fetchAllRows<Category>("categories?select=*&order=sort_order.asc")
        client.saveCache("categories", j.encodeToString(all))
        return all
    }
    suspend fun fetchSuppliers(): List<Supplier> = fetchAllRows("suppliers?select=*&order=created_at.desc")
    suspend fun fetchBanners(): List<Banner> = fetchAllRows("banners?select=*&order=sort_order.asc")
    suspend fun fetchCoupons(): List<Coupon> = fetchAllRows("coupons?select=*&order=created_at.desc")
    suspend fun fetchBundles(): List<BundleOffer> = fetchAllRows("bundles?select=*&order=created_at.desc")
    suspend fun fetchUsers(): List<AppUser> = fetchAllRows("users?select=*&role=eq.customer&order=created_at.desc")
    suspend fun fetchStaff(): List<StaffMember> = fetchAllRows("staff?select=*&order=created_at.desc")
    suspend fun fetchReviews(): List<Review> = fetchAllRows("reviews?select=*&order=created_at.desc")
    suspend fun fetchChats(): List<ChatThread> = fetchAllRows("chats?select=*&order=updated_at.desc")
    suspend fun fetchExpenses(): List<Expense> = fetchAllRows("expenses?select=*&order=created_at.desc")
    suspend fun fetchLogs(): List<ActivityLog> = j.decodeFromString(client.get("activity_logs?select=*&order=at.desc&limit=60"))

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
    suspend fun paySupplier(s: Supplier, amount: Double, note: String) {
        if (amount <= 0 || amount > s.dueAmount) throw Exception("বাকির চেয়ে বেশি পেমেন্ট করা যাবে না")
        val hist = s.payment_history + SupplierPaymentHistory(amount, note, AdminUtils.nowIso())
        val body = buildJsonObject {
            put("total_paid", s.total_paid + amount); put("payment_history", j.encodeToJsonElement(hist))
        }.toString()
        client.patch("suppliers?id=eq.${s.id}", body)
        logActivity("সাপ্লায়ার পেমেন্ট: ${s.name} ৳${amount.toInt()}")
    }
    suspend fun resetSupplierBalance(id: String) {
        client.patch("suppliers?id=eq.$id", """{"total_bill":0,"total_paid":0,"payment_history":[]}""")
    }

    suspend fun syncSupplierProducts(sup: Supplier, categories: List<Category>, existing: List<Product>): Pair<Int, Int> = withContext(Dispatchers.IO) {
        if (sup.api_endpoint.isBlank() || sup.api_key.isBlank()) throw Exception("API Endpoint ও Key দিন")

        // Never match a product owned by another supplier or by the store.
        val bySupId = existing
            .filter { it.supplier_id == sup.id && !it.supplier_product_id.isNullOrBlank() }
            .associateBy { it.supplier_product_id!! }
            .toMutableMap()
        val byTitle = existing
            .filter { it.supplier_id == sup.id }
            .associateBy { it.title.lowercase().replace(Regex("[^a-z0-9\\u0980-\\u09FF]"), "") }
            .toMutableMap()

        var page = 1
        var added = 0
        var updated = 0

        while (page <= 100) {
            val sep = if (sup.api_endpoint.contains("?")) "&" else "?"
            val req = Request.Builder()
                .url("${sup.api_endpoint.trim()}${sep}per_page=100&page=$page")
                .addHeader("Authorization", "Bearer ${sup.api_key.trim()}")
                .addHeader("Accept", "application/json")
                .build()

            val bodyStr = imgHttp.newCall(req).execute().use { res ->
                if (!res.isSuccessful) throw Exception("API Error: ${res.code}")
                res.body?.string() ?: "{}"
            }
            val root = JSONObject(bodyStr)
            val dataObj = root.opt("data")
            val arr = (dataObj as? JSONObject)?.optJSONArray("data")
                ?: root.optJSONArray("data")
                ?: root.optJSONArray("products")

            if (arr == null || arr.length() == 0) break

            fun externalCategory(rh: JSONObject): String {
                val raw = rh.opt("category")
                return when (raw) {
                    is JSONObject -> raw.optString("name").ifBlank { raw.optString("title") }
                    is String -> raw
                    else -> rh.optString("category_name").ifBlank { rh.optString("category_title") }
                }.trim()
            }

            // Resolve all products in one database round-trip per API page.
            val resolverItems = buildJsonArray {
                for (i in 0 until arr.length()) {
                    val rh = arr.optJSONObject(i) ?: continue
                    val title = rh.optString("name").ifBlank { rh.optString("title") }.trim()
                    if (title.isBlank()) continue
                    add(buildJsonObject {
                        put("key", i.toString())
                        put("external_category", externalCategory(rh))
                        put("title", title)
                        put("description", rh.optString("description").take(2000))
                    })
                }
            }
            val resolverResponse = client.rpc(
                "resolve_product_categories",
                buildJsonObject {
                    put("p_supplier_id", sup.id)
                    put("p_products", resolverItems)
                }.toString()
            )
            val resolvedRows = j.decodeFromString<JsonArray>(resolverResponse)
            val resolutionByIndex = resolvedRows.associate { row ->
                val obj = row.jsonObject
                (obj["key"]?.jsonPrimitive?.contentOrNull ?: "") to (obj["result"]?.jsonObject ?: JsonObject(emptyMap()))
            }

            val toInsert = mutableListOf<JsonObject>()
            for (i in 0 until arr.length()) {
                val rh = arr.getJSONObject(i)
                val title = rh.optString("name").ifBlank { rh.optString("title") }.trim()
                if (title.isEmpty()) continue

                val rhId = rh.optString("id")
                val externalCat = externalCategory(rh)
                val clean = title.lowercase().replace(Regex("[^a-z0-9\\u0980-\\u09FF]"), "")
                val match = (if (rhId.isNotBlank()) bySupId[rhId] else null) ?: byTitle[clean]

                val resolution = resolutionByIndex[i.toString()] ?: JsonObject(emptyMap())
                val categoryId = resolution["category_id"]?.jsonPrimitive?.contentOrNull
                val confidence = resolution["confidence"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val isAutoCategory = resolution["status"]?.jsonPrimitive?.contentOrNull == "auto" &&
                    confidence >= 0.90 && !categoryId.isNullOrBlank()
                val matchType = resolution["match_type"]?.jsonPrimitive?.contentOrNull ?: "manual_review"

                val ws = rh.optDouble("wholesale_price", rh.optDouble("purchase_price", rh.optDouble("price", 0.0)))
                val retail = rh.optDouble("retail_price", rh.optDouble("price", 0.0))
                val calcPrice = if (ws > 0) ceil(ws + sup.delivery_cost + (ws * sup.profit_percent / 100.0)) else retail
                val imgUrl = rh.optString("image_url").ifBlank {
                    rh.optString("image").ifBlank { "https://via.placeholder.com/300" }
                }

                if (match != null) {
                    val upd = buildJsonObject {
                        put("supplier_id", sup.id)
                        if (rhId.isNotBlank()) put("supplier_product_id", rhId)
                        if (calcPrice > 0) put("price", calcPrice)
                        if (ws > 0) put("purchase_price", ws)
                        put("supplier_category_raw", externalCat)
                        if (!match.category_locked) {
                            if (isAutoCategory) {
                                put("category_id", categoryId!!)
                                put("category_confidence", confidence)
                                put("category_match_type", matchType)
                                put("category_review_status", "auto")
                            } else {
                                put("category_id", JsonNull)
                                put("category_confidence", confidence)
                                put("category_match_type", matchType)
                                put("category_review_status", "pending")
                            }
                        }
                    }
                    client.patch("products?id=eq.${match.id}", upd.toString(), returnRepresentation = false)
                    updated++
                } else {
                    val np = buildJsonObject {
                        put("title", title)
                        put("price", if (calcPrice > 0) calcPrice else retail)
                        put("purchase_price", ws)
                        put("stock", 50)
                        put("image_url", imgUrl)
                        put("description", rh.optString("description").take(500))
                        put("category_id", if (isAutoCategory) JsonPrimitive(categoryId!!) else JsonNull)
                        put("supplier_id", sup.id)
                        put("supplier_product_id", rhId)
                        put("supplier_category_raw", externalCat)
                        put("category_confidence", confidence)
                        put("category_match_type", matchType)
                        put("category_review_status", if (isAutoCategory) "auto" else "pending")
                        put("is_active", true)
                        put("created_at", AdminUtils.nowIso())
                    }
                    toInsert.add(np)
                    added++
                }
            }

            if (toInsert.isNotEmpty()) {
                toInsert.chunked(25).forEach { chunk ->
                    client.post("products", JsonArray(chunk).toString(), returnRepresentation = false)
                }
            }

            if (arr.length() < 100) break
            page++
        }
        added to updated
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
        val body = buildJsonObject { put("name", name); put("icon_url", ""); put("sort_order", order); put("is_active", active); if (id == null) put("created_at", AdminUtils.nowIso()) }.toString()
        if (id == null) client.post("categories", body) else client.patch("categories?id=eq.$id", body)
    }
    suspend fun deleteCategory(id: String) = client.delete("categories?id=eq.$id")

    suspend fun saveBanner(id: String?, payload: JsonObject) {
        if (id == null) client.post("banners", payload.toString()) else client.patch("banners?id=eq.$id", payload.toString())
    }
    suspend fun deleteBanner(id: String) = client.delete("banners?id=eq.$id")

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
        val body = buildJsonObject { put("title", title); put("amount", amount); put("by", client.currentUserEmail ?: "admin"); put("created_at", AdminUtils.nowIso()) }.toString()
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
        val body = buildJsonObject { put("reply", reply); put("replied_at", AdminUtils.nowIso()); put("replied_by", client.currentUserEmail ?: "admin") }.toString()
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
        val now = AdminUtils.nowIso()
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
        val now = AdminUtils.nowIso()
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
            put("id", uid); put("uid", uid); put("name", name); put("email", email); put("role", role); put("is_active", true); put("created_at", AdminUtils.nowIso())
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

    suspend fun uploadImageToImgBB(bitmap: Bitmap): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val scaled = if (bitmap.width > 800) Bitmap.createScaledBitmap(bitmap, 800, (bitmap.height * (800f / bitmap.width)).toInt(), true) else bitmap
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 72, baos)
            val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            val req = Request.Builder().url("https://api.imgbb.com/1/upload?key=${AdminUtils.IMGBB_API_KEY}")
                .post(FormBody.Builder().add("image", b64).build()).build()
            imgHttp.newCall(req).execute().use { res ->
                val obj = JSONObject(res.body?.string() ?: "{}")
                if (obj.optBoolean("success")) obj.getJSONObject("data").getString("url") else throw Exception("ImgBB আপলোড ব্যর্থ")
            }
        }
    }

    suspend fun logActivity(action: String) {
        runCatching {
            client.post("activity_logs", buildJsonObject { put("action", action); put("at", AdminUtils.nowIso()); put("by", client.currentUserEmail ?: "Admin") }.toString())
        }
    }
}
