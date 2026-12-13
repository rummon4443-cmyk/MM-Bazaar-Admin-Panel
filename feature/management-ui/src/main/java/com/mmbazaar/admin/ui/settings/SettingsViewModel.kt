package com.mmbazaar.admin.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.FeatureToggles
import com.mmbazaar.admin.data.model.GlobalSettings
import com.mmbazaar.admin.domain.settings.SettingsRepository
import com.mmbazaar.admin.ui.FeatureRepositoryOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Transitional Settings state/command owner.
 * The control center still consumes cross-feature compatibility state from AdminViewModel.
 */
class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: SettingsRepository =
        (app as FeatureRepositoryOwner).settingsRepository

    private val _settings = MutableStateFlow(GlobalSettings())
    val settings: StateFlow<GlobalSettings> = _settings

    private val _toggles = MutableStateFlow(FeatureToggles())
    val toggles: StateFlow<FeatureToggles> = _toggles

    private val _loadError = MutableStateFlow<String?>(null)
    val loadError: StateFlow<String?> = _loadError

    fun refresh() {
        viewModelScope.launch {
            try {
                val (settings, toggles) = repository.fetchSettings()
                _settings.value = settings
                _toggles.value = toggles
                _loadError.value = null
            } catch (error: Exception) {
                _loadError.value = error.message ?: "সেটিংস লোড করা যায়নি।"
            }
        }
    }

    suspend fun saveSettings(settings: GlobalSettings) {
        repository.saveSettings(settings)
        _settings.value = settings
    }

    suspend fun saveToggles(toggles: FeatureToggles) {
        repository.saveToggles(toggles)
        _toggles.value = toggles
    }
}
