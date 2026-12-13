package com.mmbazaar.admin.domain.settings

import com.mmbazaar.admin.data.model.FeatureToggles
import com.mmbazaar.admin.data.model.GlobalSettings

/** Feature-owned contract for persisted store configuration and storefront feature flags. */
interface SettingsRepository {
    suspend fun fetchSettings(): Pair<GlobalSettings, FeatureToggles>
    suspend fun saveSettings(settings: GlobalSettings)
    suspend fun saveToggles(toggles: FeatureToggles)
}
