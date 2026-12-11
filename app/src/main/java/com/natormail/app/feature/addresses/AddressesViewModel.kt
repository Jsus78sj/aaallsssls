package com.natormail.app.feature.addresses

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natormail.app.core.model.Address
import com.natormail.app.core.model.AppError
import com.natormail.app.core.model.AppResult
import com.natormail.app.core.model.EmailType
import com.natormail.app.data.repository.EmailnatorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddressesViewModel @Inject constructor(
    private val repository: EmailnatorRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val selectedTabState = MutableStateFlow(
        savedStateHandle.get<String>(KEY_SELECTED_TAB)
            ?.let { runCatching { AddressesTab.valueOf(it) }.getOrNull() }
            ?: AddressesTab.HISTORY,
    )
    private val bulkCountInputState = MutableStateFlow(
        savedStateHandle.get<String>(KEY_BULK_COUNT)
            ?: AddressesUiState.DEFAULT_BULK_COUNT.toString(),
    )
    private val selectedBulkTypesState = MutableStateFlow(setOf(EmailType.DOMAIN))
    private val isGeneratingBulkState = MutableStateFlow(false)
    private val generatedBulkState = MutableStateFlow<List<Address>>(emptyList())
    private val bulkErrorState = MutableStateFlow<AppError?>(null)
    private val pendingDeleteEmailState = MutableStateFlow<String?>(null)

    private val _events = Channel<AddressesEvent>(Channel.BUFFERED)
    val events: Flow<AddressesEvent> = _events.receiveAsFlow()

    private val bulkFlow = combine(
        bulkCountInputState,
        selectedBulkTypesState,
        isGeneratingBulkState,
        generatedBulkState,
        bulkErrorState,
    ) { countInput, types, generating, generated, err ->
        BulkSnapshot(countInput, types, generating, generated, err)
    }

    val uiState: StateFlow<AddressesUiState> = combine(
        selectedTabState,
        repository.isOnline,
        repository.observeSavedAddresses(),
        bulkFlow,
        pendingDeleteEmailState,
    ) { tab, isOnline, saved, bulk, pendingDelete ->
        AddressesUiState(
            selectedTab = tab,
            isOnline = isOnline,
            savedAddresses = saved,
            bulkCountInput = bulk.countInput,
            selectedBulkTypes = bulk.selectedTypes,
            isGeneratingBulk = bulk.isGenerating,
            generatedBulk = bulk.generated,
            bulkError = bulk.error,
            pendingDeleteEmail = pendingDelete,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AddressesUiState(),
    )

    fun onAction(action: AddressesAction) {
        when (action) {
            is AddressesAction.SelectTab -> {
                selectedTabState.value = action.tab
                savedStateHandle[KEY_SELECTED_TAB] = action.tab.name
            }
            is AddressesAction.SelectAddress -> viewModelScope.launch {
                repository.selectActiveAddress(action.email)
                _events.send(AddressesEvent.SwitchedToInbox)
            }
            is AddressesAction.CopySingle -> viewModelScope.launch {
                _events.send(AddressesEvent.CopyText(action.email, count = 1))
            }
            is AddressesAction.RequestDeleteAddress -> {
                pendingDeleteEmailState.value = action.email
            }
            AddressesAction.DismissDeleteDialog -> {
                pendingDeleteEmailState.value = null
            }
            AddressesAction.ConfirmDeleteAddress -> {
                val target = pendingDeleteEmailState.value ?: return
                pendingDeleteEmailState.value = null
                viewModelScope.launch {
                    repository.deleteSavedAddress(target)
                    _events.send(AddressesEvent.AddressDeleted)
                }
            }
            is AddressesAction.UpdateBulkCount -> {
                val digitsOnly = action.input.filter { it.isDigit() }.take(3)
                bulkCountInputState.value = digitsOnly
                savedStateHandle[KEY_BULK_COUNT] = digitsOnly
            }
            is AddressesAction.ToggleBulkType -> {
                val current = selectedBulkTypesState.value
                val next = if (action.type in current) {
                    if (current.size > 1) current - action.type else current
                } else {
                    current + action.type
                }
                selectedBulkTypesState.value = next
            }
            AddressesAction.GenerateBulk -> generateBulk()
            AddressesAction.CopyAllBulk -> {
                val list = generatedBulkState.value
                if (list.isNotEmpty()) {
                    val joined = list.joinToString(separator = "\n") { it.email }
                    viewModelScope.launch {
                        _events.send(AddressesEvent.CopyText(joined, count = list.size))
                    }
                }
            }
        }
    }

    private fun generateBulk() {
        if (isGeneratingBulkState.value) return
        val count = uiState.value.parsedBulkCount
        val types = selectedBulkTypesState.value.toList().ifEmpty { listOf(EmailType.DOMAIN) }

        viewModelScope.launch {
            isGeneratingBulkState.value = true
            bulkErrorState.value = null
            val result = repository.generateBulk(count = count, types = types)
            isGeneratingBulkState.value = false

            when (result) {
                is AppResult.Success -> {
                    generatedBulkState.value = result.data
                    _events.send(AddressesEvent.BulkGenerated(result.data.size))
                }
                is AppResult.Failure -> {
                    bulkErrorState.value = result.error
                    _events.send(AddressesEvent.ActionError(result.error))
                }
            }
        }
    }

    private data class BulkSnapshot(
        val countInput: String,
        val selectedTypes: Set<EmailType>,
        val isGenerating: Boolean,
        val generated: List<Address>,
        val error: AppError?,
    )

    companion object {
        private const val KEY_SELECTED_TAB = "addresses_selected_tab"
        private const val KEY_BULK_COUNT = "addresses_bulk_count"
    }
}
