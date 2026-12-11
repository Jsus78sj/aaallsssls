package com.natormail.app.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.natormail.app.core.model.ThemeMode
import com.natormail.app.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

interface UserPrefsRepository {
    val preferences: Flow<UserPreferences>

    suspend fun getCurrent(): UserPreferences
    suspend fun setBaseUrl(url: String)
    suspend fun setPollIntervalSec(seconds: Int)
    suspend fun setIncludeAds(include: Boolean)
    suspend fun setUnlockedOnly(unlockedOnly: Boolean)
    suspend fun setPreferEmptyInbox(preferEmpty: Boolean)
    suspend fun setSessionCookie(cookie: String)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDynamicColor(enabled: Boolean)
}

@Singleton
class DataStoreUserPrefsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : UserPrefsRepository {

    override val preferences: Flow<UserPreferences> = dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs ->
            UserPreferences(
                baseUrl = prefs[KEY_BASE_URL]
                    ?.takeIf { it.isNotBlank() }
                    ?: UserPreferences.DEFAULT_BASE_URL,
                pollIntervalSec = (prefs[KEY_POLL_INTERVAL_SEC]
                    ?: UserPreferences.DEFAULT_POLL_INTERVAL_SEC)
                    .coerceIn(3, 120),
                includeAds = prefs[KEY_INCLUDE_ADS] ?: false,
                unlockedOnly = prefs[KEY_UNLOCKED_ONLY] ?: false,
                preferEmptyInbox = prefs[KEY_PREFER_EMPTY_INBOX] ?: true,
                sessionCookie = prefs[KEY_SESSION_COOKIE].orEmpty(),
                themeMode = prefs[KEY_THEME_MODE]
                    ?.let { name -> runCatching { ThemeMode.valueOf(name) }.getOrNull() }
                    ?: ThemeMode.SYSTEM,
                dynamicColor = prefs[KEY_DYNAMIC_COLOR] ?: false,
            )
        }

    override suspend fun getCurrent(): UserPreferences = preferences.first()

    override suspend fun setBaseUrl(url: String) {
        val cleaned = url.trim().trimEnd('/').ifBlank { UserPreferences.DEFAULT_BASE_URL }
        dataStore.edit { it[KEY_BASE_URL] = cleaned }
    }

    override suspend fun setPollIntervalSec(seconds: Int) {
        dataStore.edit { it[KEY_POLL_INTERVAL_SEC] = seconds.coerceIn(3, 120) }
    }

    override suspend fun setIncludeAds(include: Boolean) {
        dataStore.edit { it[KEY_INCLUDE_ADS] = include }
    }

    override suspend fun setUnlockedOnly(unlockedOnly: Boolean) {
        dataStore.edit { it[KEY_UNLOCKED_ONLY] = unlockedOnly }
    }

    override suspend fun setPreferEmptyInbox(preferEmpty: Boolean) {
        dataStore.edit { it[KEY_PREFER_EMPTY_INBOX] = preferEmpty }
    }

    override suspend fun setSessionCookie(cookie: String) {
        dataStore.edit { it[KEY_SESSION_COOKIE] = cookie.trim() }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[KEY_DYNAMIC_COLOR] = enabled }
    }

    companion object {
        const val DATASTORE_FILE_NAME = "natormail_user_prefs"

        private val KEY_BASE_URL = stringPreferencesKey("base_url")
        private val KEY_POLL_INTERVAL_SEC = intPreferencesKey("poll_interval_sec")
        private val KEY_INCLUDE_ADS = booleanPreferencesKey("include_ads")
        private val KEY_UNLOCKED_ONLY = booleanPreferencesKey("unlocked_only")
        private val KEY_PREFER_EMPTY_INBOX = booleanPreferencesKey("prefer_empty_inbox")
        private val KEY_SESSION_COOKIE = stringPreferencesKey("session_cookie")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
    }
}
