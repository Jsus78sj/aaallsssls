package com.natormail.app.feature.reader

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.natormail.app.core.model.AppError
import com.natormail.app.core.model.AppResult
import com.natormail.app.core.model.MessageDetail
import com.natormail.app.testutil.FakeEmailnatorRepository
import com.natormail.app.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReaderViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun bindMessage_transitionsLoadingToContentWithOtpCodes() = runTest {
        val repo = FakeEmailnatorRepository().apply {
            nextDetailResult = AppResult.Success(
                MessageDetail(
                    id = "gp1.99",
                    email = "demo@gmail.com",
                    from = "GitHub",
                    subject = "Code",
                    htmlContent = "<p>539012</p>",
                    plainText = "539012",
                    codes = listOf("539012"),
                ),
            )
        }
        val vm = ReaderViewModel(repo, SavedStateHandle())
        val collectJob = launch { vm.uiState.collect {} }

        vm.bindMessage(messageId = "gp1.99", email = "demo@gmail.com")
        advanceUntilIdle()

        assertThat(vm.uiState.value.isLoading).isFalse()
        assertThat(vm.uiState.value.error).isNull()
        assertThat(vm.uiState.value.detail?.codes).containsExactly("539012")
        collectJob.cancel()
    }

    @Test
    fun errorThenRetry_recoversAndSwitchesViewMode() = runTest {
        val repo = FakeEmailnatorRepository().apply {
            nextDetailResult = AppResult.Failure(AppError.NetworkError("Timeout"))
        }
        val savedState = SavedStateHandle(
            mapOf(
                ReaderViewModel.ARG_MESSAGE_ID to "gp1.2",
                ReaderViewModel.ARG_EMAIL to "demo@gmail.com",
            ),
        )
        val vm = ReaderViewModel(repo, savedState)
        val collectJob = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        assertThat(vm.uiState.value.error).isInstanceOf(AppError.NetworkError::class.java)

        repo.nextDetailResult = AppResult.Success(
            MessageDetail(
                id = "gp1.2",
                email = "demo@gmail.com",
                from = "Service",
                subject = "Hello",
                htmlContent = "<b>Hi</b>",
                plainText = "Hi",
            ),
        )
        vm.onAction(ReaderAction.Retry)
        vm.onAction(ReaderAction.SelectViewMode(ReaderViewMode.SANDBOXED_HTML))
        advanceUntilIdle()

        assertThat(vm.uiState.value.error).isNull()
        assertThat(vm.uiState.value.detail?.plainText).isEqualTo("Hi")
        assertThat(vm.uiState.value.viewMode).isEqualTo(ReaderViewMode.SANDBOXED_HTML)
        collectJob.cancel()
    }

    @Test
    fun confirmDelete_emitsDeletedNavigateBackEvent() = runTest {
        val repo = FakeEmailnatorRepository().apply {
            nextDetailResult = AppResult.Success(
                MessageDetail("gp1.3", "demo@gmail.com", "A", "B", null, "<p>x</p>", "x"),
            )
            nextDeleteResult = AppResult.Success(true)
        }
        val vm = ReaderViewModel(repo, SavedStateHandle())
        val collectJob = launch { vm.uiState.collect {} }

        vm.bindMessage("gp1.3", "demo@gmail.com")
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(ReaderAction.RequestDelete)
            assertThat(vm.uiState.value.showDeleteConfirmDialog).isTrue()
            vm.onAction(ReaderAction.ConfirmDelete)
            advanceUntilIdle()
            assertThat(awaitItem()).isEqualTo(ReaderEvent.DeletedNavigateBack)
        }
        collectJob.cancel()
    }
}
