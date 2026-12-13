package com.mmbazaar.admin.domain.settings

/** Application composition boundary for the Settings feature and its read model. */
interface SettingsRepositoryProvider {
    val settingsRepository: SettingsRepository
    val settingsControlCenterRepository: SettingsControlCenterRepository
}
