package com.mmbazaar.admin.data.settings

import com.mmbazaar.admin.data.model.FeatureToggles
import com.mmbazaar.admin.data.model.GlobalSettings
import com.mmbazaar.admin.data.model.SettingRow
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.settings.SettingsRepository
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Settings-owned Supabase implementation.
 * RPC names, argument keys, setting IDs and activity-log behavior intentionally
 * match the former AdminRepository implementation.
 */
class SupabaseSettingsRepository(
    private val client: SupabaseClient
) : SettingsRepository {
    private val json = client.json

    override suspend fun fetchSettings(): Pair<GlobalSettings, FeatureToggles> {
        val rows = json.decodeFromString<List<SettingRow>>(
            client.rpc("admin_get_settings", "{}")
        )
        var settings = GlobalSettings()
        var toggles = FeatureToggles()
        rows.forEach { row ->
            if (row.id == "global_config") {
                runCatching { settings = json.decodeFromJsonElement(row.data) }
            }
            if (row.id == "feature_toggles") {
                runCatching { toggles = json.decodeFromJsonElement(row.data) }
            }
        }
        return settings to toggles
    }

    override suspend fun saveSettings(settings: GlobalSettings) {
        val params = buildJsonObject {
            put("p_id", "global_config")
            put("p_data", json.encodeToJsonElement(settings))
        }.toString()
        client.rpc("admin_save_settings", params)

        // Preserve the former best-effort activity log side effect.
        runCatching {
            client.post(
                "activity_logs",
                buildJsonObject {
                    put("action", "গ্লোবাল সেটিংস আপডেট")
                    put("at", settingsNowIso())
                    put("by", client.currentUserEmail ?: "Admin")
                }.toString()
            )
        }
    }

    override suspend fun saveToggles(toggles: FeatureToggles) {
        val params = buildJsonObject {
            put("p_id", "feature_toggles")
            put("p_data", json.encodeToJsonElement(toggles))
        }.toString()
        client.rpc("admin_save_settings", params)
    }
}

private fun settingsNowIso(): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date())
