package com.mmbazaar.admin.ui.customers

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.data.model.ChatThread
import com.mmbazaar.admin.data.model.GlobalSettings
import com.mmbazaar.admin.domain.customer.CustomerRepository
import com.mmbazaar.admin.ui.FeatureRepositoryOwner

class CustomerViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: CustomerRepository =
        (app as? FeatureRepositoryOwner)?.customerRepository
            ?: error("Application must provide CustomerRepository")

    suspend fun toggleBlockUser(id: String, currentlyBlocked: Boolean) =
        repository.toggleBlockUser(id, currentlyBlocked)

    suspend fun replyReview(id: String, reply: String) = repository.replyReview(id, reply)
    suspend fun deleteReview(id: String, productId: String) = repository.deleteReview(id, productId)
    suspend fun markChatRead(chatId: String) = repository.markChatRead(chatId)
    suspend fun fetchChatMessages(chatId: String) = repository.fetchChatMessages(chatId)
    suspend fun sendAdminChat(chatId: String, text: String) = repository.sendAdminChat(chatId, text)
    suspend fun triggerAutoWelcome(chat: ChatThread, settings: GlobalSettings) =
        repository.triggerAutoWelcome(chat, settings)
}
