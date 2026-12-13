package com.mmbazaar.admin.data.repository.contracts

import android.graphics.Bitmap
import com.mmbazaar.admin.data.model.*
import kotlinx.serialization.json.JsonObject

interface CustomerRepository {
    suspend fun fetchUsers(): List<AppUser>
    suspend fun toggleBlockUser(id: String, currentlyBlocked: Boolean)
    suspend fun fetchReviews(): List<Review>
    suspend fun replyReview(id: String, reply: String)
    suspend fun deleteReview(id: String, productId: String)
    suspend fun fetchChats(): List<ChatThread>
    suspend fun fetchChatMessages(chatId: String): List<ChatMessage>
    suspend fun markChatRead(chatId: String)
    suspend fun sendAdminChat(chatId: String, text: String)
    suspend fun triggerAutoWelcome(chat: ChatThread, settings: GlobalSettings)
}
