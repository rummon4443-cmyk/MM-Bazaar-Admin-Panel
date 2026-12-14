package com.mmbazaar.admin.data.model

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        encodeDefaults = true
    }

    @Test
    fun globalSettingsRoundTripPreservesValuesAndDefaults() {
        val expected = GlobalSettings(
            store_name = "MM Bazaar Test",
            phone = "01000000000",
            del_in = 75.0,
            del_out = 140.0,
            tax = 5.0,
            maintenance = true,
            auto_welcome_enabled = false,
            seo_title = "Test Store"
        )

        val encoded = json.encodeToString(expected)
        val actual = json.decodeFromString<GlobalSettings>(encoded)

        assertEquals(expected, actual)
        assertEquals("MM Bazaar Test", actual.store_name)
        assertEquals(75.0, actual.del_in, 0.0)
        assertTrue(actual.maintenance)
        assertFalse(actual.auto_welcome_enabled)
    }

    @Test
    fun featureTogglesRoundTripPreservesDisabledFlags() {
        val expected = FeatureToggles(
            f_p_brand = false,
            f_s_flash_sale = false,
            f_s_hide_out_stock = true,
            f_s_guest_checkout = false
        )

        val actual = json.decodeFromString<FeatureToggles>(json.encodeToString(expected))

        assertEquals(expected, actual)
        assertFalse(actual.f_p_brand)
        assertFalse(actual.f_s_flash_sale)
        assertTrue(actual.f_s_hide_out_stock)
        assertFalse(actual.f_s_guest_checkout)
    }

    @Test
    fun settingsRowsDecodeGlobalAndFeatureConfiguration() {
        val payload = """
            [
              {
                "id": "global_config",
                "data": {
                  "store_name": "Staging Shop",
                  "del_in": 80.0,
                  "maintenance": true,
                  "unknown_future_field": "ignored"
                }
              },
              {
                "id": "feature_toggles",
                "data": {
                  "f_s_flash_sale": false,
                  "f_s_guest_checkout": false
                }
              }
            ]
        """.trimIndent()

        val rows = json.decodeFromString<List<SettingRow>>(payload)
        val global = json.decodeFromJsonElement<GlobalSettings>(
            rows.single { it.id == "global_config" }.data
        )
        val toggles = json.decodeFromJsonElement<FeatureToggles>(
            rows.single { it.id == "feature_toggles" }.data
        )

        assertEquals("Staging Shop", global.store_name)
        assertEquals(80.0, global.del_in, 0.0)
        assertTrue(global.maintenance)
        assertFalse(toggles.f_s_flash_sale)
        assertFalse(toggles.f_s_guest_checkout)
    }
}
