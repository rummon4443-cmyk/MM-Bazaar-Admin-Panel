package com.mmbazaar.admin.ui.customers

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import com.mmbazaar.admin.data.model.AppUser
import com.mmbazaar.admin.data.model.ChatPresence
import com.mmbazaar.admin.data.model.ChatMessage
import com.mmbazaar.admin.data.model.ChatThread
import com.mmbazaar.admin.data.model.GlobalSettings
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.model.Review
import com.mmbazaar.admin.domain.customer.CustomerRepository
import com.mmbazaar.admin.domain.customer.CustomerRepositoryProvider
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
        (app as? CustomerRepositoryProvider)?.customerRepository
            ?: error("Application must provide CustomerRepository")

    private val _users = MutableStateFlow<List<AppUser>>(emptyList())
    val users: StateFlow<List<AppUser>> = _users.asStateFlow()

    private val _reviews = MutableStateFlow<List<Review>>(emptyList())
    val reviews: StateFlow<List<Review>> = _reviews.asStateFlow()

    private val _chats = MutableStateFlow<List<ChatThread>>(emptyList())
    val chats: StateFlow<List<ChatThread>> = _chats.asStateFlow()

    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _settings = MutableStateFlow(GlobalSettings())
    val settings: StateFlow<GlobalSettings> = _settings.asStateFlow()

    fun refreshCustomerData() = viewModelScope.launch {
        val usersRequest = async { safeFetch { repository.fetchUsers() } }
        val reviewsRequest = async { safeFetch { repository.fetchReviews() } }
        val chatsRequest = async { safeFetch { repository.fetchChats() } }
        val ordersRequest = async { safeFetch { repository.fetchCustomerOrders() } }
        val productsRequest = async { safeFetch { repository.fetchCustomerProducts() } }
        val settingsRequest = async { safeFetch { repository.fetchCustomerSettings() } }

        usersRequest.await().onSuccess { _users.value = it }
        reviewsRequest.await().onSuccess { _reviews.value = it }
        ordersRequest.await().onSuccess { _orders.value = it }
        productsRequest.await().onSuccess { _products.value = it }

        val chatList = chatsRequest.await().getOrNull()
        val globalSettings = settingsRequest.await().getOrNull()
        if (globalSettings != null) _settings.value = globalSettings
        if (chatList != null) {
            _chats.value = chatList
            globalSettings?.let { triggerWelcomeMessages(chatList, it) }
        }
    }

    fun refreshUsers() = viewModelScope.launch {
        val usersRequest = async { safeFetch { repository.fetchUsers() } }
        val ordersRequest = async { safeFetch { repository.fetchCustomerOrders() } }
        usersRequest.await().onSuccess { _users.value = it }
        ordersRequest.await().onSuccess { _orders.value = it }
    }

    fun refreshReviews() = viewModelScope.launch {
        val reviewsRequest = async { safeFetch { repository.fetchReviews() } }
        val productsRequest = async { safeFetch { repository.fetchCustomerProducts() } }
        reviewsRequest.await().onSuccess { _reviews.value = it }
        productsRequest.await().onSuccess { _products.value = it }
    }

    fun refreshChats() = viewModelScope.launch {
        val chatsRequest = async { safeFetch { repository.fetchChats() } }
        val settingsRequest = async { safeFetch { repository.fetchCustomerSettings() } }
        val chatList = chatsRequest.await().getOrNull()
        val globalSettings = settingsRequest.await().getOrNull()
        if (globalSettings != null) _settings.value = globalSettings
        if (chatList != null) {
            _chats.value = chatList
            globalSettings?.let { triggerWelcomeMessages(chatList, it) }
        }
    }

    private suspend fun <T> safeFetch(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    private suspend fun triggerWelcomeMessages(
        chatList: List<ChatThread>,
        globalSettings: GlobalSettings
    ) {
        chatList.filter { it.unread_for_admin && !it.welcome_message_sent }.forEach { chat ->
            safeFetch { repository.triggerAutoWelcome(chat, globalSettings) }
        }
    }

    suspend fun toggleBlockUser(id: String, currentlyBlocked: Boolean) =
        repository.toggleBlockUser(id, currentlyBlocked)

    suspend fun replyReview(id: String, reply: String) = repository.replyReview(id, reply)
    suspend fun deleteReview(id: String, productId: String) = repository.deleteReview(id, productId)
    suspend fun markChatRead(chatId: String) = repository.markChatRead(chatId)
    suspend fun fetchChatPresence(chatId: String): List<ChatPresence> = repository.fetchChatPresence(chatId)
    suspend fun updateChatPresence(chatId: String, online: Boolean, typing: Boolean = false) = repository.updateChatPresence(chatId, online, typing)
    suspend fun fetchChatMessages(chatId: String): List<ChatMessage> = repository.fetchChatMessages(chatId)
    suspend fun editAdminChatMessage(messageId: String, text: String) = repository.editAdminChatMessage(messageId, text)
    suspend fun deleteAdminChatMessage(messageId: String) = repository.deleteAdminChatMessage(messageId)
    suspend fun sendAdminChat(chatId: String, text: String, replyToId: String? = null) = repository.sendAdminChat(chatId, text, replyToId)
    suspend fun toggleChatReaction(chatId: String, messageId: String, reaction: String) = repository.toggleChatReaction(chatId, messageId, reaction)
    suspend fun toggleChatMessageStar(chatId: String, messageId: String) = repository.toggleChatMessageStar(chatId, messageId)
    suspend fun updateChatPreferences(chatId: String, archived: Boolean? = null, muted: Boolean? = null, pinned: Boolean? = null) = repository.updateChatPreferences(chatId, archived, muted, pinned)
    suspend fun sendAdminChatAttachment(chatId: String, fileName: String, mimeType: String, bytes: ByteArray) =
        repository.sendAdminChatAttachment(chatId, fileName, mimeType, bytes)
    suspend fun createChatAttachmentSignedUrl(path: String) = repository.createChatAttachmentSignedUrl(path)
    suspend fun triggerAutoWelcome(chat: ChatThread, settings: GlobalSettings) =
        repository.triggerAutoWelcome(chat, settings)
}
