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

    fun refresh() {
        viewModelScope.launch {
            try {
                val (loadedSettings, loadedToggles) = repository.fetchSettings()
                _settings.value = loadedSettings
                _toggles.value = loadedToggles
                _controlCenterData.value = _controlCenterData.value.copy(settings = loadedSettings)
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
                        runCatching { repositories.ordersRepository.fetchOrders() }
                            .getOrDefault(_controlCenterData.value.orders)
                    }
                    val products = async {
                        runCatching { repositories.catalogRepository.fetchProducts() }
                            .getOrDefault(_controlCenterData.value.products)
                    }
                    val categories = async {
                        runCatching { repositories.catalogRepository.fetchCategories() }
                            .getOrDefault(_controlCenterData.value.categories)
                    }
                    val users = async {
                        runCatching { repositories.customerRepository.fetchUsers() }
                            .getOrDefault(_controlCenterData.value.users)
                    }
                    val chats = async {
                        runCatching { repositories.customerRepository.fetchChats() }
                            .getOrDefault(emptyList())
                    }
                    val logs = async {
                        runCatching { repositories.operationsRepository.fetchLogs() }
                            .getOrDefault(_controlCenterData.value.logs)
                    }
                    val finance = async {
                        runCatching { repositories.financeRepository.fetchDashboardFinancialSummary() }
                            .getOrDefault(DashboardFinancialSummary())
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
