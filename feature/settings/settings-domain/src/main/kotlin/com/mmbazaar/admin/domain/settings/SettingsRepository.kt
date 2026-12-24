package com.mmbazaar.admin.domain.settings

import com.mmbazaar.admin.core.contracts.StoreSettingsDirectory
import com.mmbazaar.admin.data.model.FeatureToggles
import com.mmbazaar.admin.data.model.GlobalSettings

/** Feature-owned contract for persisted store configuration and storefront feature flags. */
interface SettingsRepository : StoreSettingsDirectory {
    suspend fun fetchSettings(): Pair<GlobalSettings, FeatureToggles>
    override suspend fun saveStoreSettings(settings: GlobalSettings) = saveSettings(settings)
    override suspend fun fetchStoreSettings(): GlobalSettings = fetchSettings().first
    suspend fun saveSettings(settings: GlobalSettings)
    suspend fun saveToggles(toggles: FeatureToggles)
}
