package com.mmbazaar.admin.data.repository.contracts

import android.graphics.Bitmap
import com.mmbazaar.admin.data.model.*
import kotlinx.serialization.json.JsonObject

interface SettingsRepository {
    suspend fun fetchSettings(): Pair<GlobalSettings, FeatureToggles>
    suspend fun saveSettings(settings: GlobalSettings)
    suspend fun saveToggles(toggles: FeatureToggles)
}
