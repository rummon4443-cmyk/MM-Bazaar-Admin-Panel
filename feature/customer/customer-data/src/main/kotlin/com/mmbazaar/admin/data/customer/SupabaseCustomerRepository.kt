package com.mmbazaar.admin.data.customer

import com.mmbazaar.admin.data.model.*
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.customer.CustomerRepository
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Customer-owned Supabase implementation. The REST paths, RPC signatures,
 * payload keys, cache writes and chat side effects preserve AdminRepository behavior.
 */
class SupabaseCustomerRepository(
    private val client: SupabaseClient
) : CustomerRepository {
    private val json = client.json

    private suspend inline fun <reified T> fetchAllRows(path: String): List<T> {
        val pageSize = 500
        val all = mutableListOf<T>()
        var offset = 0
        while (true) {
            val raw = client.get(path, "$offset-${offset + pageSize - 1}")
            val page = json.decodeFromString<List<T>>(raw)
            all.addAll(page)
            if (page.size < pageSize) break
            offset += pageSize
        }
        return all
    }

    override suspend fun fetchCustomerOrders(): List<Order> {
        val all = fetchAllRows<Order>("rpc/admin_get_orders?select=*")
        client.saveCache("orders", json.encodeToString(all))
        return all
    }

    override suspend fun fetchCustomerProducts(): List<Product> {
        val all = fetchAllRows<Product>("rpc/admin_get_products")
        client.saveCache("products", json.encodeToString(all))
        return all
    }

    override suspend fun fetchCustomerSettings(): GlobalSettings {
        val rows = json.decodeFromString<List<SettingRow>>(
            client.rpc("admin_get_settings", "{}")
        )
        var globalSettings = GlobalSettings()
        rows.forEach { row ->
            if (row.id == "global_config") {
                runCatching { globalSettings = json.decodeFromJsonElement(row.data) }
            }
        }
        return globalSettings
    }

    override suspend fun fetchUsers(): List<AppUser> =
        fetchAllRows("users?select=*&role=eq.customer&order=created_at.desc")

    override suspend fun toggleBlockUser(id: String, currentlyBlocked: Boolean) {
        val params = buildJsonObject {
            put("p_user_id", id)
            put("p_is_blocked", !currentlyBlocked)
        }.toString()
        client.rpc("admin_set_user_blocked", params)
    }

    override suspend fun fetchReviews(): List<Review> =
        fetchAllRows("reviews?select=*&order=created_at.desc")

    override suspend fun replyReview(id: String, reply: String) {
        val body = buildJsonObject {
            put("reply", reply)
            put("replied_at", customerNowIso())
            put("replied_by", client.currentUserEmail ?: "admin")
        }.toString()
        client.patch("reviews?id=eq.$id", body)
    }

    override suspend fun deleteReview(id: String, productId: String) {
        client.delete("reviews?id=eq.$id")
        val remaining = json.decodeFromString<List<Review>>(
            client.get("reviews?select=rating&product_id=eq.$productId")
        )
        val average = if (remaining.isEmpty()) 0.0 else remaining.sumOf { it.rating.toDouble() } / remaining.size
        client.patch(
            "products?id=eq.$productId",
            buildJsonObject {
                put("avg_rating", average)
                put("review_count", remaining.size)
            }.toString(),
            returnRepresentation = false
        )
    }

    override suspend fun fetchChats(): List<ChatThread> =
        fetchAllRows("chats?select=*&order=updated_at.desc")

    override suspend fun fetchChatPresence(chatId: String): List<ChatPresence> =
        json.decodeFromString(client.get("chat_presence?select=user_id,role,is_online,typing_until,last_seen_at&chat_id=eq.$chatId"))

    override suspend fun updateChatPresence(chatId: String, online: Boolean, typing: Boolean) {
        val now = System.currentTimeMillis()
        client.post("chat_presence?on_conflict=chat_id,user_id", buildJsonObject {
            put("chat_id", chatId)
            put("user_id", client.currentUserId.orEmpty())
            put("role", "staff")
            put("is_online", online)
            if (online && typing) put("typing_until", customerNowIso(now + 5_000L)) else put("typing_until", JsonNull)
            if (online) put("last_seen_at", JsonNull) else put("last_seen_at", customerNowIso(now))
            put("updated_at", customerNowIso(now))
        }.toString(), upsert = true)
    }

    override suspend fun fetchChatMessages(chatId: String): List<ChatMessage> {
        val messages = json.decodeFromString<List<ChatMessage>>(
            client.get("chat_messages?select=*&chat_id=eq.$chatId&order=timestamp.asc")
        )
        val userId = client.currentUserId.orEmpty()
        if (userId.isBlank() || messages.isEmpty()) return messages
        val starredRows = json.decodeFromString<List<JsonObject>>(
            client.get("chat_message_stars?select=message_id&chat_id=eq.$chatId&user_id=eq.$userId")
        )
        val starredIds = starredRows.mapNotNull { it["message_id"]?.jsonPrimitive?.contentOrNull }.toSet()
        return messages.map { it.copy(is_starred = it.id in starredIds) }
    }

    override suspend fun markChatRead(chatId: String) {
        val now = customerNowIso()
        client.patch("chats?id=eq.$chatId", """{"unread_for_admin":false}""")
        client.patch(
            "chat_messages?chat_id=eq.$chatId&sender_id=neq.admin&read_at=is.null",
            buildJsonObject { put("read_at", now) }.toString()
        )
    }

    override suspend fun sendAdminChat(chatId: String, text: String, replyToId: String?) {
        val now = customerNowIso()
        // Persist the message first. If this insert fails, do not update the
        // thread preview to a message that does not exist.
        client.post(
            "chat_messages",
            buildJsonObject {
                put("chat_id", chatId)
                put("sender_id", "admin")
                put("text", text)
                if (!replyToId.isNullOrBlank()) put("reply_to_id", replyToId)
                put("timestamp", now)
            }.toString()
        )
        client.patch(
            "chats?id=eq.$chatId",
            buildJsonObject {
                put("last_message", text)
                put("updated_at", now)
                put("unread_for_user", true)
                put("unread_for_admin", false)
            }.toString()
        )
    }

    override suspend fun toggleChatReaction(chatId: String, messageId: String, reaction: String) {
        val rows = json.decodeFromString<List<JsonObject>>(
            client.get("chat_message_reactions?select=id&chat_id=eq.$chatId&message_id=eq.$messageId&user_id=eq.${client.currentUserId}&reaction=eq.${java.net.URLEncoder.encode(reaction, "UTF-8")}&limit=1")
        )
        val existingId = rows.firstOrNull()?.get("id")?.jsonPrimitive?.contentOrNull
        if (!existingId.isNullOrBlank()) {
            client.delete("chat_message_reactions?id=eq.$existingId")
        } else {
            client.post("chat_message_reactions", buildJsonObject {
                put("chat_id", chatId); put("message_id", messageId)
                put("user_id", client.currentUserId.orEmpty()); put("reaction", reaction)
            }.toString())
        }
    }

    override suspend fun toggleChatMessageStar(chatId: String, messageId: String) {
        val userId = client.currentUserId.orEmpty()
        require(userId.isNotBlank()) { "স্টার্ড মেসেজ সংরক্ষণে লগইন প্রয়োজন" }
        val rows = json.decodeFromString<List<JsonObject>>(
            client.get("chat_message_stars?select=id&chat_id=eq.$chatId&message_id=eq.$messageId&user_id=eq.$userId&limit=1")
        )
        val existingId = rows.firstOrNull()?.get("id")?.jsonPrimitive?.contentOrNull
        if (!existingId.isNullOrBlank()) {
            client.delete("chat_message_stars?id=eq.$existingId")
        } else {
            client.post("chat_message_stars", buildJsonObject {
                put("chat_id", chatId)
                put("message_id", messageId)
                put("user_id", userId)
            }.toString())
        }
    }

    override suspend fun updateChatPreferences(chatId: String, archived: Boolean?, muted: Boolean?, pinned: Boolean?) {
        val body = buildJsonObject {
            archived?.let { put("is_archived", it) }
            muted?.let { put("is_muted", it) }
            pinned?.let { put("is_pinned", it) }
        }
        if (body.isNotEmpty()) client.patch("chats?id=eq.$chatId", body.toString())
    }

    override suspend fun editAdminChatMessage(messageId: String, text: String) {
        require(text.isNotBlank()) { "খালি মেসেজ পাঠানো যাবে না" }
        client.patch("chat_messages?id=eq.$messageId&sender_id=eq.admin", buildJsonObject {
            put("text", text.trim())
            put("edited_at", customerNowIso())
        }.toString())
    }

    override suspend fun deleteAdminChatMessage(messageId: String) {
        client.patch("chat_messages?id=eq.$messageId&sender_id=eq.admin", buildJsonObject {
            put("text", "এই মেসেজটি মুছে ফেলা হয়েছে")
            put("deleted_at", customerNowIso())
            put("attachment_path", "")
            put("attachment_name", "")
        }.toString())
    }

    override suspend fun sendAdminChatAttachment(
        chatId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ) {
        val path = client.uploadChatAttachment(chatId, fileName, mimeType, bytes)
        val type = when {
            mimeType.startsWith("image/") -> "image"
            mimeType.startsWith("video/") -> "video"
            mimeType.startsWith("audio/") -> "audio"
            else -> "document"
        }
        val now = customerNowIso()
        client.post(
            "chat_messages",
            buildJsonObject {
                put("chat_id", chatId)
                put("sender_id", "admin")
                put("text", "")
                put("message_type", type)
                put("attachment_path", path)
                put("attachment_name", fileName)
                put("attachment_mime", mimeType)
                put("attachment_size", bytes.size)
                put("timestamp", now)
            }.toString()
        )
        client.patch(
            "chats?id=eq.$chatId",
            buildJsonObject {
                put("last_message", "📎 $fileName")
                put("updated_at", now)
                put("unread_for_user", true)
                put("unread_for_admin", false)
            }.toString()
        )
    }

    override suspend fun createChatAttachmentSignedUrl(path: String): String =
        client.createChatAttachmentSignedUrl(path)

    override suspend fun triggerAutoWelcome(chat: ChatThread, settings: GlobalSettings) {
        if (!settings.auto_welcome_enabled || !chat.unread_for_admin || chat.welcome_message_sent) return
        val text = settings.auto_welcome_message
            .replace("[নাম]", chat.user_name.ifBlank { "কাস্টমার" })
            .replace("{name}", chat.user_name.ifBlank { "কাস্টমার" })
        val now = customerNowIso()
        val response = client.patch(
            "chats?id=eq.${chat.id}&welcome_message_sent=eq.false",
            buildJsonObject {
                put("welcome_message_sent", true)
                put("last_message", text)
                put("updated_at", now)
                put("unread_for_user", true)
                put("unread_for_admin", false)
            }.toString()
        )
        val updated = runCatching {
            json.decodeFromString<List<ChatThread>>(response)
        }.getOrDefault(emptyList())
        if (updated.isNotEmpty()) {
            client.post(
                "chat_messages",
                buildJsonObject {
                    put("chat_id", chat.id)
                    put("sender_id", "admin")
                    put("text", text)
                    put("timestamp", now)
                }.toString()
            )
        }
    }
}

private fun customerNowIso(timeMillis: Long = System.currentTimeMillis()): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date(timeMillis))
