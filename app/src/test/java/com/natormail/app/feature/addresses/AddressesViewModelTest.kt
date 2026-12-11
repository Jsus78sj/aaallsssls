package com.natormail.app.feature.addresses

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.natormail.app.core.model.Address
import com.natormail.app.core.model.AppResult
import com.natormail.app.core.model.EmailType
import com.natormail.app.testutil.FakeEmailnatorRepository
import com.natormail.app.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddressesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun selectAddress_activatesTargetAndEmitsSwitchedToInbox() = runTest {
        val repo = FakeEmailnatorRepository().apply {
            addressesFlow.value = listOf(
                Address("a@gmail.com", isActive = true),
                Address("b@gmail.com", isActive = false),
            )
        }
        val vm = AddressesViewModel(repo, SavedStateHandle())
        val collectJob = launch { vm.uiState.collect {} }

        vm.events.test {
            vm.onAction(AddressesAction.SelectAddress("b@gmail.com"))
            advanceUntilIdle()
            assertThat(awaitItem()).isEqualTo(AddressesEvent.SwitchedToInbox)
            assertThat(repo.addressesFlow.value.first { it.isActive }.email).isEqualTo("b@gmail.com")
        }
        collectJob.cancel()
    }

    @Test
    fun generateBulk_populatesListAndCopyAllEmitsJoinedText() = runTest {
        val repo = FakeEmailnatorRepository().apply {
            nextBulkResult = AppResult.Success(
                listOf(
                    Address("one@smartnator.com", emailType = EmailType.DOMAIN),
                    Address("two@smartnator.com", emailType = EmailType.DOMAIN),
                ),
            )
        }
        val vm = AddressesViewModel(repo, SavedStateHandle())
        val collectJob = launch { vm.uiState.collect {} }

        vm.onAction(AddressesAction.SelectTab(AddressesTab.BULK))
        vm.onAction(AddressesAction.UpdateBulkCount("2"))
        vm.events.test {
            vm.onAction(AddressesAction.GenerateBulk)
            advanceUntilIdle()
            assertThat(awaitItem()).isEqualTo(AddressesEvent.BulkGenerated(2))
            assertThat(vm.uiState.value.generatedBulk).hasSize(2)

            vm.onAction(AddressesAction.CopyAllBulk)
            advanceUntilIdle()
            assertThat(awaitItem()).isEqualTo(
                AddressesEvent.CopyText("one@smartnator.com\ntwo@smartnator.com", count = 2),
            )
        }
        collectJob.cancel()
    }
}
