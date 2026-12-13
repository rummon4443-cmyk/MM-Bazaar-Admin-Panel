package com.mmbazaar.admin.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.data.model.FeatureToggles
import com.mmbazaar.admin.data.model.GlobalSettings
import com.mmbazaar.admin.domain.settings.SettingsRepository
import com.mmbazaar.admin.ui.FeatureRepositoryOwner

/**
 * Settings command boundary. The legacy AdminViewModel still owns screen state
 * until SettingsFragment and the control-center data are migrated.
 */
class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: SettingsRepository =
        (app as FeatureRepositoryOwner).settingsRepository

    suspend fun saveSettings(settings: GlobalSettings) = repository.saveSettings(settings)

    suspend fun saveToggles(toggles: FeatureToggles) = repository.saveToggles(toggles)
}
