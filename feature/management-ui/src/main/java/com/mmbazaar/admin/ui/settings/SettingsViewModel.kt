package com.mmbazaar.admin.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.data.model.FeatureToggles
import com.mmbazaar.admin.data.model.GlobalSettings
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.data.repository.AdminRepository
import com.mmbazaar.admin.data.repository.LegacySettingsRepository
import com.mmbazaar.admin.data.repository.contracts.SettingsRepository

/**
 * Settings feature command boundary. The shared AdminViewModel continues to expose
 * settings state to legacy consumers while the settings screens migrate to this API.
 */
class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: SettingsRepository = LegacySettingsRepository(
        AdminRepository(SupabaseClient(app))
    )

    suspend fun saveSettings(settings: GlobalSettings) = repository.saveSettings(settings)

    suspend fun saveToggles(toggles: FeatureToggles) = repository.saveToggles(toggles)
}
