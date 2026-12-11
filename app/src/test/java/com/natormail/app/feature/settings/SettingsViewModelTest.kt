package com.natormail.app.feature.settings

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.natormail.app.core.model.AppError
import com.natormail.app.core.model.AppResult
import com.natormail.app.core.model.PingResult
import com.natormail.app.core.model.ThemeMode
import com.natormail.app.core.model.UserPreferences
import com.natormail.app.data.prefs.UserPrefsRepository
import com.natormail.app.data.remote.EmailnatorCookieStore
import com.natormail.app.testutil.FakeEmailnatorRepository
import com.natormail.app.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun saveNetworkSettings_persistsTrimmedValuesAndEmitsSaved() = runTest {
        val prefs = InMemoryUserPrefs()
        val repo = FakeEmailnatorRepository()
        val vm = SettingsViewModel(prefs, repo, EmailnatorCookieStore())
        val collectJob = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        vm.onAction(SettingsAction.UpdateBaseUrl("https://mirror.example.com/"))
        vm.onAction(SettingsAction.UpdatePollInterval("15"))
        vm.onAction(SettingsAction.UpdateSessionCookie("XSRF-TOKEN=xyz"))
        advanceUntilIdle()
        assertThat(vm.uiState.value.hasUnsavedNetworkEdits).isTrue()

        vm.events.test {
            vm.onAction(SettingsAction.SaveNetworkSettings)
            advanceUntilIdle()
            assertThat(awaitItem()).isEqualTo(SettingsEvent.SettingsSaved)
            assertThat(prefs.getCurrent().baseUrl).isEqualTo("https://mirror.example.com")
            assertThat(prefs.getCurrent().pollIntervalSec).isEqualTo(15)
            assertThat(prefs.getCurrent().sessionCookie).isEqualTo("XSRF-TOKEN=xyz")
            assertThat(vm.uiState.value.hasUnsavedNetworkEdits).isFalse()
        }
        collectJob.cancel()
    }

    @Test
    fun runPing_handlesSuccessAndFailureStates() = runTest {
        val prefs = InMemoryUserPrefs()
        val repo = FakeEmailnatorRepository().apply {
            nextPingResult = AppResult.Success(
                PingResult("https://www.emailnator.com", 142L, "probe@gmail.com", 0),
            )
        }
        val vm = SettingsViewModel(prefs, repo, EmailnatorCookieStore())
        val collectJob = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(SettingsAction.RunPing)
            advanceUntilIdle()
            assertThat(awaitItem()).isEqualTo(SettingsEvent.PingSucceeded(142L))
            assertThat(vm.uiState.value.pingResult?.latencyMs).isEqualTo(142L)
            assertThat(vm.uiState.value.pingError).isNull()

            repo.nextPingResult = AppResult.Failure(AppError.RateLimited("429"))
            vm.onAction(SettingsAction.RunPing)
            advanceUntilIdle()
            val errEvent = awaitItem()
            assertThat(errEvent).isInstanceOf(SettingsEvent.PingFailed::class.java)
            assertThat(vm.uiState.value.pingError).isInstanceOf(AppError.RateLimited::class.java)
        }
        collectJob.cancel()
    }

    private class InMemoryUserPrefs : UserPrefsRepository {
        private val flow = MutableStateFlow(UserPreferences())
        override val preferences: Flow<UserPreferences> = flow
        override suspend fun getCurrent(): UserPreferences = flow.value
        override suspend fun setBaseUrl(url: String) { flow.value = flow.value.copy(baseUrl = url) }
        override suspend fun setPollIntervalSec(seconds: Int) { flow.value = flow.value.copy(pollIntervalSec = seconds) }
        override suspend fun setIncludeAds(include: Boolean) { flow.value = flow.value.copy(includeAds = include) }
        override suspend fun setUnlockedOnly(unlockedOnly: Boolean) { flow.value = flow.value.copy(unlockedOnly = unlockedOnly) }
        override suspend fun setPreferEmptyInbox(preferEmpty: Boolean) { flow.value = flow.value.copy(preferEmptyInbox = preferEmpty) }
        override suspend fun setSessionCookie(cookie: String) { flow.value = flow.value.copy(sessionCookie = cookie) }
        override suspend fun setThemeMode(mode: ThemeMode) { flow.value = flow.value.copy(themeMode = mode) }
        override suspend fun setDynamicColor(enabled: Boolean) { flow.value = flow.value.copy(dynamicColor = enabled) }
    }
}
