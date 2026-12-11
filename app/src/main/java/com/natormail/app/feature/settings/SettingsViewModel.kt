package com.natormail.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natormail.app.core.model.AppError
import com.natormail.app.core.model.AppResult
import com.natormail.app.core.model.PingResult
import com.natormail.app.core.model.UserPreferences
import com.natormail.app.data.prefs.UserPrefsRepository
import com.natormail.app.data.remote.EmailnatorCookieStore
import com.natormail.app.data.repository.EmailnatorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefsRepo: UserPrefsRepository,
    private val repository: EmailnatorRepository,
    private val cookieStore: EmailnatorCookieStore,
) : ViewModel() {

    private val baseUrlDraft = MutableStateFlow(UserPreferences.DEFAULT_BASE_URL)
    private val pollIntervalDraft = MutableStateFlow(UserPreferences.DEFAULT_POLL_INTERVAL_SEC.toString())
    private val sessionCookieDraft = MutableStateFlow("")
    private val isPingingState = MutableStateFlow(false)
    private val pingResultState = MutableStateFlow<PingResult?>(null)
    private val pingErrorState = MutableStateFlow<AppError?>(null)

    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events: Flow<SettingsEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            val initial = prefsRepo.preferences.first()
            baseUrlDraft.value = initial.baseUrl
            pollIntervalDraft.value = initial.pollIntervalSec.toString()
            sessionCookieDraft.value = initial.sessionCookie
        }
    }

    private val draftsFlow = combine(
        baseUrlDraft,
        pollIntervalDraft,
        sessionCookieDraft,
    ) { url, poll, cookie ->
        NetworkDrafts(url, poll, cookie)
    }

    private val pingFlow = combine(
        isPingingState,
        pingResultState,
        pingErrorState,
    ) { pinging, res, err ->
        PingState(pinging, res, err)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.isOnline,
        prefsRepo.preferences,
        draftsFlow,
        pingFlow,
    ) { isOnline, prefs, drafts, ping ->
        val unsaved = drafts.baseUrl.trim().trimEnd('/') != prefs.baseUrl ||
            (drafts.pollInterval.toIntOrNull()?.coerceIn(3, 120) ?: prefs.pollIntervalSec) != prefs.pollIntervalSec ||
            drafts.sessionCookie.trim() != prefs.sessionCookie

        SettingsUiState(
            isOnline = isOnline,
            baseUrlInput = drafts.baseUrl,
            pollIntervalInput = drafts.pollInterval,
            sessionCookieInput = drafts.sessionCookie,
            hideAds = !prefs.includeAds,
            unlockedOnly = prefs.unlockedOnly,
            preferEmptyInbox = prefs.preferEmptyInbox,
            themeMode = prefs.themeMode,
            dynamicColor = prefs.dynamicColor,
            isPinging = ping.isPinging,
            pingResult = ping.result,
            pingError = ping.error,
            hasUnsavedNetworkEdits = unsaved,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState(),
    )

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.UpdateBaseUrl -> baseUrlDraft.value = action.value
            is SettingsAction.UpdatePollInterval -> {
                pollIntervalDraft.value = action.value.filter { it.isDigit() }.take(3)
            }
            is SettingsAction.UpdateSessionCookie -> sessionCookieDraft.value = action.value
            SettingsAction.SaveNetworkSettings -> saveNetworkSettings()
            SettingsAction.ResetBaseUrl -> {
                baseUrlDraft.value = UserPreferences.DEFAULT_BASE_URL
                saveNetworkSettings()
            }
            is SettingsAction.ToggleHideAds -> viewModelScope.launch {
                prefsRepo.setIncludeAds(!action.hideAds)
            }
            is SettingsAction.ToggleUnlockedOnly -> viewModelScope.launch {
                prefsRepo.setUnlockedOnly(action.unlockedOnly)
            }
            is SettingsAction.TogglePreferEmptyInbox -> viewModelScope.launch {
                prefsRepo.setPreferEmptyInbox(action.preferEmpty)
            }
            is SettingsAction.SelectThemeMode -> viewModelScope.launch {
                prefsRepo.setThemeMode(action.mode)
            }
            is SettingsAction.ToggleDynamicColor -> viewModelScope.launch {
                prefsRepo.setDynamicColor(action.enabled)
            }
            SettingsAction.RunPing -> runPing()
        }
    }

    private fun saveNetworkSettings() {
        viewModelScope.launch {
            val cleanedUrl = baseUrlDraft.value.trim().trimEnd('/')
                .ifBlank { UserPreferences.DEFAULT_BASE_URL }
            val interval = (pollIntervalDraft.value.toIntOrNull()
                ?: UserPreferences.DEFAULT_POLL_INTERVAL_SEC).coerceIn(3, 120)
            val cookie = sessionCookieDraft.value.trim()

            prefsRepo.setBaseUrl(cleanedUrl)
            prefsRepo.setPollIntervalSec(interval)
            prefsRepo.setSessionCookie(cookie)
            cookieStore.clear()

            baseUrlDraft.value = cleanedUrl
            pollIntervalDraft.value = interval.toString()
            sessionCookieDraft.value = cookie
            _events.send(SettingsEvent.SettingsSaved)
        }
    }

    private fun runPing() {
        if (isPingingState.value) return
        viewModelScope.launch {
            if (uiState.value.hasUnsavedNetworkEdits) {
                saveNetworkSettings()
            }
            isPingingState.value = true
            pingErrorState.value = null
            val res = repository.ping()
            isPingingState.value = false
            when (res) {
                is AppResult.Success -> {
                    pingResultState.value = res.data
                    _events.send(SettingsEvent.PingSucceeded(res.data.latencyMs))
                }
                is AppResult.Failure -> {
                    pingResultState.value = null
                    pingErrorState.value = res.error
                    _events.send(SettingsEvent.PingFailed(res.error))
                }
            }
        }
    }

    private data class NetworkDrafts(
        val baseUrl: String,
        val pollInterval: String,
        val sessionCookie: String,
    )

    private data class PingState(
        val isPinging: Boolean,
        val result: PingResult?,
        val error: AppError?,
    )
}
