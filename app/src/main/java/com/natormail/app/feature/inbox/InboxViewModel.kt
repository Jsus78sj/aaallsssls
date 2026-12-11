package com.natormail.app.feature.inbox

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natormail.app.core.common.Clock
import com.natormail.app.core.model.Address
import com.natormail.app.core.model.AppError
import com.natormail.app.core.model.AppResult
import com.natormail.app.data.repository.EmailnatorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class InboxViewModel @Inject constructor(
    private val repository: EmailnatorRepository,
    private val clock: Clock,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val selectedOptionState = MutableStateFlow(
        savedStateHandle.get<String>(KEY_SELECTED_OPTION)
            ?.let { name -> runCatching { AddressGenerationOption.valueOf(name) }.getOrNull() }
            ?: AddressGenerationOption.PLUS_GMAIL,
    )

    private val watchEnabledState = MutableStateFlow(
        savedStateHandle.get<Boolean>(KEY_WATCH_ENABLED) ?: true,
    )

    private val isGeneratingState = MutableStateFlow(false)
    private val isRefreshingState = MutableStateFlow(false)
    private val isCleaningState = MutableStateFlow(false)
    private val isExtendingState = MutableStateFlow(false)
    private val errorState = MutableStateFlow<AppError?>(null)
    private val showCleanDialogState = MutableStateFlow(false)
    private val activeAddressLoaded = MutableStateFlow(false)

    private val _events = Channel<InboxEvent>(Channel.BUFFERED)
    val events: Flow<InboxEvent> = _events.receiveAsFlow()

    private val activeAddressFlow: StateFlow<Address?> = repository.observeActiveAddress()
        .map { addr ->
            activeAddressLoaded.value = true
            addr
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null,
        )

    private val messagesFlow = activeAddressFlow.flatMapLatest { address ->
        if (address == null) {
            flowOf(emptyList())
        } else {
            repository.observeMessages(address.email)
        }
    }

    private val ttlFlow: Flow<Int?> = activeAddressFlow
        .map { addr -> if (addr?.isTenMinute == true) addr.expiresAtEpochMs else null }
        .distinctUntilChanged()
        .flatMapLatest { expiresAt ->
            if (expiresAt == null) {
                flowOf(null)
            } else {
                flow {
                    while (currentCoroutineContext().isActive) {
                        val remainingMs = expiresAt - clock.nowEpochMs()
                        val remainingSec = (remainingMs / 1_000L).toInt().coerceAtLeast(0)
                        emit(remainingSec)
                        if (remainingSec == 0) break
                        delay(1_000L)
                    }
                }
            }
        }

    private val coreDataFlow = combine(
        activeAddressFlow,
        messagesFlow,
        repository.isOnline,
        repository.preferences,
        ttlFlow,
    ) { address, messages, isOnline, prefs, ttlSec ->
        CoreSnapshot(
            address = address,
            messages = messages,
            isOnline = isOnline,
            pollIntervalSec = prefs.pollIntervalSec,
            remainingTtlSec = ttlSec,
        )
    }

    private val transientFlagsFlow = combine(
        selectedOptionState,
        watchEnabledState,
        isGeneratingState,
        isRefreshingState,
        isCleaningState,
    ) { option, watch, gen, ref, clean ->
        TransientFlags(option, watch, gen, ref, clean)
    }

    val uiState: StateFlow<InboxUiState> = combine(
        coreDataFlow,
        transientFlagsFlow,
        isExtendingState,
        errorState,
        showCleanDialogState,
    ) { core, flags, extending, error, showClean ->
        InboxUiState(
            isInitialLoading = !activeAddressLoaded.value,
            isGenerating = flags.isGenerating,
            isRefreshing = flags.isRefreshing,
            isCleaning = flags.isCleaning,
            isExtending = extending,
            isOnline = core.isOnline,
            activeAddress = core.address,
            selectedOption = flags.selectedOption,
            messages = core.messages,
            isWatchEnabled = flags.isWatchEnabled,
            pollIntervalSec = core.pollIntervalSec,
            remainingTtlSec = core.remainingTtlSec,
            error = error,
            showCleanConfirmDialog = showClean,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = InboxUiState(),
    )

    init {
        startLiveWatchObserver()
    }

    private fun startLiveWatchObserver() {
        viewModelScope.launch {
            combine(
                activeAddressFlow.map { it?.email }.distinctUntilChanged(),
                watchEnabledState,
                repository.isOnline,
                repository.preferences.map { it.pollIntervalSec }.distinctUntilChanged(),
            ) { email, watchEnabled, isOnline, intervalSec ->
                WatchConfig(email, watchEnabled && isOnline, intervalSec)
            }
                .distinctUntilChanged()
                .flatMapLatest { config ->
                    if (config.email.isNullOrBlank() || !config.shouldWatch) {
                        emptyFlow()
                    } else {
                        repository.watchInbox(config.email, config.intervalSec)
                    }
                }
                .collect { poll ->
                    if (poll.error != null) {
                        if (uiState.value.messages.isEmpty()) {
                            errorState.value = poll.error
                        }
                    } else {
                        errorState.value = null
                        val freshWithOtp = poll.newMessages.firstOrNull { it.extractedCodes.isNotEmpty() }
                        if (freshWithOtp != null) {
                            _events.send(
                                InboxEvent.NewOtpDetected(
                                    code = freshWithOtp.extractedCodes.first(),
                                    sender = freshWithOtp.from,
                                ),
                            )
                        }
                    }
                }
        }
    }

    fun onAction(action: InboxAction) {
        when (action) {
            is InboxAction.SelectOption -> {
                selectedOptionState.value = action.option
                savedStateHandle[KEY_SELECTED_OPTION] = action.option.name
            }
            InboxAction.GenerateAddress -> generateAddress()
            InboxAction.Refresh -> refreshInbox()
            InboxAction.ToggleWatch -> {
                val next = !watchEnabledState.value
                watchEnabledState.value = next
                savedStateHandle[KEY_WATCH_ENABLED] = next
            }
            InboxAction.ExtendTenMinute -> extendActiveAddress()
            InboxAction.RequestCleanInbox -> showCleanDialogState.value = true
            InboxAction.DismissCleanDialog -> showCleanDialogState.value = false
            InboxAction.ConfirmCleanInbox -> {
                showCleanDialogState.value = false
                cleanActiveInbox()
            }
            InboxAction.Retry -> {
                errorState.value = null
                val email = activeAddressFlow.value?.email
                if (email == null) generateAddress() else refreshInbox()
            }
            is InboxAction.CopyAddress -> viewModelScope.launch {
                _events.send(InboxEvent.CopyToClipboard(action.email, isOtp = false))
            }
            is InboxAction.CopyOtp -> viewModelScope.launch {
                _events.send(InboxEvent.CopyToClipboard(action.code, isOtp = true))
            }
        }
    }

    private fun generateAddress() {
        if (isGeneratingState.value) return
        viewModelScope.launch {
            isGeneratingState.value = true
            errorState.value = null
            val option = selectedOptionState.value
            val result = if (option == AddressGenerationOption.TEN_MINUTE) {
                repository.createTenMinuteAddress(localPart = null, extend = true)
            } else {
                val type = option.emailType ?: return@launch
                repository.generateAddress(types = listOf(type))
            }
            isGeneratingState.value = false

            when (result) {
                is AppResult.Success -> {
                    _events.send(InboxEvent.AddressGenerated)
                    refreshInbox(targetEmail = result.data.email)
                }
                is AppResult.Failure -> {
                    if (activeAddressFlow.value == null) {
                        errorState.value = result.error
                    } else {
                        _events.send(InboxEvent.ActionError(result.error))
                    }
                }
            }
        }
    }

    private fun refreshInbox(targetEmail: String? = null) {
        val email = targetEmail ?: activeAddressFlow.value?.email ?: return
        if (isRefreshingState.value) return
        viewModelScope.launch {
            isRefreshingState.value = true
            val result = repository.refreshMessages(email = email)
            isRefreshingState.value = false

            when (result) {
                is AppResult.Success -> errorState.value = null
                is AppResult.Failure -> {
                    if (uiState.value.messages.isEmpty()) {
                        errorState.value = result.error
                    } else {
                        _events.send(InboxEvent.ActionError(result.error))
                    }
                }
            }
        }
    }

    private fun extendActiveAddress() {
        val email = activeAddressFlow.value?.email ?: return
        if (isExtendingState.value) return
        viewModelScope.launch {
            isExtendingState.value = true
            val result = repository.extendAddress(email)
            isExtendingState.value = false
            when (result) {
                is AppResult.Success -> _events.send(InboxEvent.AddressExtended)
                is AppResult.Failure -> _events.send(InboxEvent.ActionError(result.error))
            }
        }
    }

    private fun cleanActiveInbox() {
        val email = activeAddressFlow.value?.email ?: return
        if (isCleaningState.value) return
        viewModelScope.launch {
            isCleaningState.value = true
            val result = repository.cleanInbox(email = email, unlockedOnly = true)
            isCleaningState.value = false
            when (result) {
                is AppResult.Success -> _events.send(
                    InboxEvent.InboxCleaned(
                        deletedCount = result.data.deletedCount,
                        targetCount = result.data.targetCount,
                    ),
                )
                is AppResult.Failure -> _events.send(InboxEvent.ActionError(result.error))
            }
        }
    }

    private data class CoreSnapshot(
        val address: Address?,
        val messages: List<Message>,
        val isOnline: Boolean,
        val pollIntervalSec: Int,
        val remainingTtlSec: Int?,
    )

    private data class TransientFlags(
        val selectedOption: AddressGenerationOption,
        val isWatchEnabled: Boolean,
        val isGenerating: Boolean,
        val isRefreshing: Boolean,
        val isCleaning: Boolean,
    )

    private data class WatchConfig(
        val email: String?,
        val shouldWatch: Boolean,
        val intervalSec: Int,
    )

    companion object {
        private const val KEY_SELECTED_OPTION = "inbox_selected_option"
        private const val KEY_WATCH_ENABLED = "inbox_watch_enabled"
    }
}
