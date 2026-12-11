package com.natormail.app.feature.settings

import androidx.compose.runtime.Immutable
import com.natormail.app.core.model.AppError
import com.natormail.app.core.model.PingResult
import com.natormail.app.core.model.ThemeMode
import com.natormail.app.core.model.UserPreferences

@Immutable
data class SettingsUiState(
    val isOnline: Boolean = true,
    val baseUrlInput: String = UserPreferences.DEFAULT_BASE_URL,
    val pollIntervalInput: String = UserPreferences.DEFAULT_POLL_INTERVAL_SEC.toString(),
    val sessionCookieInput: String = "",
    val hideAds: Boolean = true,
    val unlockedOnly: Boolean = false,
    val preferEmptyInbox: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val isPinging: Boolean = false,
    val pingResult: PingResult? = null,
    val pingError: AppError? = null,
    val hasUnsavedNetworkEdits: Boolean = false,
)

sealed interface SettingsAction {
    data class UpdateBaseUrl(val value: String) : SettingsAction
    data class UpdatePollInterval(val value: String) : SettingsAction
    data class UpdateSessionCookie(val value: String) : SettingsAction
    data object SaveNetworkSettings : SettingsAction
    data object ResetBaseUrl : SettingsAction
    data class ToggleHideAds(val hideAds: Boolean) : SettingsAction
    data class ToggleUnlockedOnly(val unlockedOnly: Boolean) : SettingsAction
    data class TogglePreferEmptyInbox(val preferEmpty: Boolean) : SettingsAction
    data class SelectThemeMode(val mode: ThemeMode) : SettingsAction
    data class ToggleDynamicColor(val enabled: Boolean) : SettingsAction
    data object RunPing : SettingsAction
}

sealed interface SettingsEvent {
    data object SettingsSaved : SettingsEvent
    data class PingSucceeded(val latencyMs: Long) : SettingsEvent
    data class PingFailed(val error: AppError) : SettingsEvent
}
