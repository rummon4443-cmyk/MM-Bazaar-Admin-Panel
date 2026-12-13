package com.mmbazaar.admin.ui.customers

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.AppUser
import com.mmbazaar.admin.data.model.ChatMessage
import com.mmbazaar.admin.data.model.ChatThread
import com.mmbazaar.admin.data.model.GlobalSettings
import com.mmbazaar.admin.data.model.Review
import com.mmbazaar.admin.domain.customer.CustomerRepository
import com.mmbazaar.admin.ui.FeatureRepositoryOwner
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Customer feature state and commands. Customer-owned screens consume these
 * flows instead of reaching into the legacy AdminViewModel.
 */
class CustomerViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: CustomerRepository =
        (app as? FeatureRepositoryOwner)?.customerRepository
            ?: error("Application must provide CustomerRepository")

    private val _users = MutableStateFlow<List<AppUser>>(emptyList())
    val users: StateFlow<List<AppUser>> = _users.asStateFlow()

    private val _reviews = MutableStateFlow<List<Review>>(emptyList())
    val reviews: StateFlow<List<Review>> = _reviews.asStateFlow()

    private val _chats = MutableStateFlow<List<ChatThread>>(emptyList())
    val chats: StateFlow<List<ChatThread>> = _chats.asStateFlow()

    fun refreshCustomerData() = viewModelScope.launch {
        val usersRequest = async { repository.fetchUsers() }
        val reviewsRequest = async { repository.fetchReviews() }
        val chatsRequest = async { repository.fetchChats() }
        _users.value = usersRequest.await()
        _reviews.value = reviewsRequest.await()
        _chats.value = chatsRequest.await()
    }

    fun refreshUsers() = viewModelScope.launch {
        _users.value = repository.fetchUsers()
    }

    fun refreshReviews() = viewModelScope.launch {
        _reviews.value = repository.fetchReviews()
    }

    fun refreshChats() = viewModelScope.launch {
        _chats.value = repository.fetchChats()
    }

    suspend fun toggleBlockUser(id: String, currentlyBlocked: Boolean) =
        repository.toggleBlockUser(id, currentlyBlocked)

    suspend fun replyReview(id: String, reply: String) = repository.replyReview(id, reply)
    suspend fun deleteReview(id: String, productId: String) = repository.deleteReview(id, productId)
    suspend fun markChatRead(chatId: String) = repository.markChatRead(chatId)
    suspend fun fetchChatMessages(chatId: String): List<ChatMessage> = repository.fetchChatMessages(chatId)
    suspend fun sendAdminChat(chatId: String, text: String) = repository.sendAdminChat(chatId, text)
    suspend fun triggerAutoWelcome(chat: ChatThread, settings: GlobalSettings) =
        repository.triggerAutoWelcome(chat, settings)
}
