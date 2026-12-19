package com.mmbazaar.admin.domain.customer

import com.mmbazaar.admin.data.model.AppUser
import com.mmbazaar.admin.data.model.ChatPresence
import com.mmbazaar.admin.data.model.ChatMessage
import com.mmbazaar.admin.data.model.ChatThread
import com.mmbazaar.admin.data.model.GlobalSettings
import com.mmbazaar.admin.data.model.Review
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.Product

/** Feature-owned contract for customer, review and communication operations. */
interface CustomerRepository {
    suspend fun fetchCustomerOrders(): List<Order>
    suspend fun fetchCustomerProducts(): List<Product>
    suspend fun fetchCustomerSettings(): GlobalSettings
    suspend fun fetchUsers(): List<AppUser>
    suspend fun toggleBlockUser(id: String, currentlyBlocked: Boolean)
    suspend fun fetchReviews(): List<Review>
    suspend fun replyReview(id: String, reply: String)
    suspend fun deleteReview(id: String, productId: String)
    suspend fun fetchChats(): List<ChatThread>
    suspend fun fetchChatPresence(chatId: String): List<ChatPresence>
    suspend fun updateChatPresence(chatId: String, online: Boolean, typing: Boolean = false)
    suspend fun fetchChatMessages(chatId: String): List<ChatMessage>
    suspend fun markChatRead(chatId: String)
    suspend fun editAdminChatMessage(messageId: String, text: String)
    suspend fun deleteAdminChatMessage(messageId: String)
    suspend fun sendAdminChat(chatId: String, text: String, replyToId: String? = null)
    suspend fun toggleChatReaction(chatId: String, messageId: String, reaction: String)
    suspend fun toggleChatMessageStar(chatId: String, messageId: String)
    suspend fun updateChatPreferences(chatId: String, archived: Boolean? = null, muted: Boolean? = null, pinned: Boolean? = null)
    suspend fun sendAdminChatAttachment(chatId: String, fileName: String, mimeType: String, bytes: ByteArray)
    suspend fun createChatAttachmentSignedUrl(path: String): String
    suspend fun triggerAutoWelcome(chat: ChatThread, settings: GlobalSettings)
}
