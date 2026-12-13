package com.mmbazaar.admin.ui.customers

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.data.model.ChatThread
import com.mmbazaar.admin.data.model.GlobalSettings
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.data.repository.AdminRepository
import com.mmbazaar.admin.data.repository.LegacyCustomerRepository
import com.mmbazaar.admin.domain.customer.CustomerRepository

class CustomerViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: CustomerRepository =
        LegacyCustomerRepository(AdminRepository(SupabaseClient(app)))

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
