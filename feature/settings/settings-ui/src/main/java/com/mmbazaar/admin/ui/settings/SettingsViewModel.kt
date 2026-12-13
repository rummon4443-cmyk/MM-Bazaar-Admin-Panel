package com.mmbazaar.admin.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.*
import com.mmbazaar.admin.ui.FeatureRepositoryOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsControlCenterData(
    val settings: GlobalSettings = GlobalSettings(),
    val dashboardStats: DashboardStats = DashboardStats(),
    val products: List<Product> = emptyList(),
    val orders: List<Order> = emptyList(),
    val users: List<AppUser> = emptyList(),
    val categories: List<Category> = emptyList(),
    val logs: List<ActivityLog> = emptyList(),
    val isRefreshing: Boolean = false
)

data class SettingsUiMessage(val text: String, val isError: Boolean)

class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val repositories = app as FeatureRepositoryOwner
    private val repository = repositories.settingsRepository
    private var lastChats: List<ChatThread> = emptyList()
    private var lastFinance = DashboardFinancialSummary()

    private val _settings = MutableStateFlow(GlobalSettings())
    val settings: StateFlow<GlobalSettings> = _settings.asStateFlow()

    private val _toggles = MutableStateFlow(FeatureToggles())
    val toggles: StateFlow<FeatureToggles> = _toggles.asStateFlow()

    private val _controlCenterData = MutableStateFlow(
        SettingsControlCenterData(
            orders = repositories.ordersRepository.readCachedOrders(),
            products = repositories.catalogRepository.readCachedProducts(),
            categories = repositories.catalogRepository.readCachedCategories()
        )
    )
    val controlCenterData: StateFlow<SettingsControlCenterData> = _controlCenterData.asStateFlow()

    private val _messages = MutableSharedFlow<SettingsUiMessage>(extraBufferCapacity = 8)
    val messages: SharedFlow<SettingsUiMessage> = _messages

    fun showMessage(message: String, isError: Boolean = false) {
        _messages.tryEmit(SettingsUiMessage(message, isError))
    }

    fun runTask(successMessage: String, block: suspend () -> Unit): Job =
        viewModelScope.launch {
            try {
                block()
                showMessage(successMessage)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                showMessage("ব্যর্থ: " + (error.message ?: "অজানা সমস্যা"), true)
            }
        }

    private suspend fun <T> loadOrKeep(current: T, load: suspend () -> T): T {
        return try {
            load()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            current
        }
    }

    fun refresh() {
        viewModelScope.launch {
            try {
                val (loadedSettings, loadedToggles) = repository.fetchSettings()
                _settings.value = loadedSettings
                _toggles.value = loadedToggles
                _controlCenterData.value = _controlCenterData.value.copy(settings = loadedSettings)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                showMessage(error.message ?: "সেটিংস লোড করা যায়নি।", true)
            }
        }
        refreshControlCenter()
    }

    fun refreshControlCenter() {
        viewModelScope.launch {
            _controlCenterData.value = _controlCenterData.value.copy(isRefreshing = true)
            try {
                val snapshot = coroutineScope {
                    val orders = async {
                        loadOrKeep(_controlCenterData.value.orders) { repositories.ordersRepository.fetchOrders() }
                    }
                    val products = async {
                        loadOrKeep(_controlCenterData.value.products) { repositories.catalogRepository.fetchProducts() }
                    }
                    val categories = async {
                        loadOrKeep(_controlCenterData.value.categories) { repositories.catalogRepository.fetchCategories() }
                    }
                    val users = async {
                        loadOrKeep(_controlCenterData.value.users) { repositories.customerRepository.fetchUsers() }
                    }
                    val chats = async {
                        loadOrKeep(lastChats) { repositories.customerRepository.fetchChats().also { lastChats = it } }
                    }
                    val logs = async {
                        loadOrKeep(_controlCenterData.value.logs) { repositories.operationsRepository.fetchLogs() }
                    }
                    val finance = async {
                        loadOrKeep(lastFinance) { repositories.financeRepository.fetchDashboardFinancialSummary().also { lastFinance = it } }
                    }
                    val loadedOrders = orders.await()
                    val loadedUsers = users.await()
                    val loadedFinance = finance.await()
                    SettingsControlCenterData(
                        settings = _settings.value,
                        dashboardStats = DashboardStatsMapper.map(
                            loadedOrders,
                            loadedUsers,
                            chats.await(),
                            loadedFinance
                        ),
                        products = products.await(),
                        orders = loadedOrders,
                        users = loadedUsers,
                        categories = categories.await(),
                        logs = logs.await(),
                        isRefreshing = false
                    )
                }
                _controlCenterData.value = snapshot
            } finally {
                _controlCenterData.value = _controlCenterData.value.copy(isRefreshing = false)
            }
        }
    }

    suspend fun saveSettings(settings: GlobalSettings) {
        repository.saveSettings(settings)
        _settings.value = settings
        _controlCenterData.value = _controlCenterData.value.copy(settings = settings)
    }

    suspend fun saveToggles(toggles: FeatureToggles) {
        repository.saveToggles(toggles)
        _toggles.value = toggles
    }
}
