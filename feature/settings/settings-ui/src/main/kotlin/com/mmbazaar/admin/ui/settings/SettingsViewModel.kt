package com.mmbazaar.admin.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.*
import com.mmbazaar.admin.domain.settings.SettingsRepositoryProvider
import com.mmbazaar.admin.domain.settings.SettingsControlCenterRepository
import com.mmbazaar.admin.domain.settings.SettingsControlCenterSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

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
    private val repositories = app as SettingsRepositoryProvider
    private val repository = repositories.settingsRepository
    private val controlCenterRepository: SettingsControlCenterRepository =
        repositories.settingsControlCenterRepository
    private var controlCenterSnapshot = SettingsControlCenterSnapshot()
    private val controlCenterRefreshStarted = AtomicBoolean(false)

    private val _settings = MutableStateFlow(GlobalSettings())
    val settings: StateFlow<GlobalSettings> = _settings.asStateFlow()

    private val _toggles = MutableStateFlow(FeatureToggles())
    val toggles: StateFlow<FeatureToggles> = _toggles.asStateFlow()

    private val _controlCenterData = MutableStateFlow(controlCenterSnapshot.toUiData())
    val controlCenterData: StateFlow<SettingsControlCenterData> = _controlCenterData.asStateFlow()

    private val _messages = MutableSharedFlow<SettingsUiMessage>(extraBufferCapacity = 8)
    val messages: SharedFlow<SettingsUiMessage> = _messages

    init {
        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) { controlCenterRepository.readCachedSnapshot() }
            if (!controlCenterRefreshStarted.get()) {
                controlCenterSnapshot = cached
                _controlCenterData.value = cached.toUiData().copy(settings = _settings.value)
            }
        }
    }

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
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                showMessage(error.message ?: "সেটিংস লোড করা যায়নি।", true)
            }
        }
        refreshControlCenter()
    }

    fun refreshControlCenter() {
        controlCenterRefreshStarted.set(true)
        viewModelScope.launch {
            _controlCenterData.value = _controlCenterData.value.copy(isRefreshing = true)
            try {
                controlCenterSnapshot = controlCenterRepository.refresh(controlCenterSnapshot)
                _controlCenterData.value = controlCenterSnapshot.toUiData().copy(
                    settings = _settings.value,
                    isRefreshing = false
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                showMessage(
                    error.message ?: "কন্ট্রোল সেন্টারের তথ্য লোড করা যায়নি।",
                    true
                )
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

private fun SettingsControlCenterSnapshot.toUiData() = SettingsControlCenterData(
    dashboardStats = dashboardStats,
    products = products,
    orders = orders,
    users = users,
    categories = categories,
    logs = logs
)
