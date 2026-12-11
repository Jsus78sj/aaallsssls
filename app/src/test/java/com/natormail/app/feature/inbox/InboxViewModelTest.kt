package com.natormail.app.feature.inbox

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.natormail.app.core.common.Clock
import com.natormail.app.core.model.Address
import com.natormail.app.core.model.AppError
import com.natormail.app.core.model.AppResult
import com.natormail.app.core.model.CleanInboxResult
import com.natormail.app.core.model.EmailType
import com.natormail.app.core.model.Message
import com.natormail.app.testutil.FakeEmailnatorRepository
import com.natormail.app.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InboxViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun generateAddress_populatesActiveAddressAndMessages() = runTest {
        val repo = FakeEmailnatorRepository().apply {
            nextGenerateResult = AppResult.Success(
                Address(email = "fresh+99@gmail.com", emailType = EmailType.PLUS_GMAIL, isActive = true),
            )
            nextRefreshResult = AppResult.Success(
                listOf(
                    Message(
                        id = "gp1.1",
                        email = "fresh+99@gmail.com",
                        from = "GitHub",
                        subject = "Code 849201",
                        extractedCodes = listOf("849201"),
                    ),
                ),
            )
        }
        val vm = InboxViewModel(repo, Clock { 0L }, SavedStateHandle())
        val collectJob = launch { vm.uiState.collect {} }

        vm.onAction(InboxAction.ToggleWatch) // pause live polling for deterministic test
        vm.onAction(InboxAction.GenerateAddress)
        advanceUntilIdle()

        assertThat(vm.uiState.value.activeAddress?.email).isEqualTo("fresh+99@gmail.com")
        assertThat(vm.uiState.value.messages).hasSize(1)
        assertThat(vm.uiState.value.messages.first().extractedCodes).containsExactly("849201")
        assertThat(vm.uiState.value.error).isNull()
        collectJob.cancel()
    }

    @Test
    fun generateAddress_errorSetsErrorStateAndRetryRecovers() = runTest {
        val repo = FakeEmailnatorRepository().apply {
            nextGenerateResult = AppResult.Failure(AppError.ChallengeOrNonJson("Blocked"))
        }
        val vm = InboxViewModel(repo, Clock { 0L }, SavedStateHandle())
        val collectJob = launch { vm.uiState.collect {} }

        vm.onAction(InboxAction.ToggleWatch)
        vm.onAction(InboxAction.GenerateAddress)
        advanceUntilIdle()
        assertThat(vm.uiState.value.error).isInstanceOf(AppError.ChallengeOrNonJson::class.java)

        repo.nextGenerateResult = AppResult.Success(
            Address(email = "recovered@gmail.com", emailType = EmailType.PLUS_GMAIL, isActive = true),
        )
        vm.onAction(InboxAction.Retry)
        advanceUntilIdle()

        assertThat(vm.uiState.value.error).isNull()
        assertThat(vm.uiState.value.activeAddress?.email).isEqualTo("recovered@gmail.com")
        collectJob.cancel()
    }

    @Test
    fun confirmCleanInbox_emitsCleanedEventAndClearsMessages() = runTest {
        val repo = FakeEmailnatorRepository().apply {
            addressesFlow.value = listOf(Address(email = "box@gmail.com", isActive = true))
            messagesByEmailFlow.value = mapOf(
                "box@gmail.com" to listOf(Message(id = "m1", email = "box@gmail.com", from = "A", subject = "B")),
            )
            nextCleanResult = AppResult.Success(CleanInboxResult(deletedCount = 1, targetCount = 1))
        }
        val vm = InboxViewModel(repo, Clock { 0L }, SavedStateHandle())
        val collectJob = launch { vm.uiState.collect {} }

        vm.onAction(InboxAction.ToggleWatch)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(InboxAction.RequestCleanInbox)
            assertThat(vm.uiState.value.showCleanConfirmDialog).isTrue()
            vm.onAction(InboxAction.ConfirmCleanInbox)
            advanceUntilIdle()

            assertThat(awaitItem()).isEqualTo(InboxEvent.InboxCleaned(1, 1))
            assertThat(vm.uiState.value.messages).isEmpty()
            assertThat(vm.uiState.value.showCleanConfirmDialog).isFalse()
        }
        collectJob.cancel()
    }
}
