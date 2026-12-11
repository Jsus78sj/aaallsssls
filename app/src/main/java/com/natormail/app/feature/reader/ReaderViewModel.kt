package com.natormail.app.feature.reader

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natormail.app.core.model.AppError
import com.natormail.app.core.model.AppResult
import com.natormail.app.core.model.MessageDetail
import com.natormail.app.data.repository.EmailnatorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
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
class ReaderViewModel @Inject constructor(
    private val repository: EmailnatorRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private var currentMessageId: String = savedStateHandle.get<String>(ARG_MESSAGE_ID).orEmpty()
    private var currentEmail: String = savedStateHandle.get<String>(ARG_EMAIL).orEmpty()
    private var loadJob: Job? = null

    private val isLoadingState = MutableStateFlow(true)
    private val isDeletingState = MutableStateFlow(false)
    private val detailState = MutableStateFlow<MessageDetail?>(null)
    private val errorState = MutableStateFlow<AppError?>(null)
    private val showDeleteDialogState = MutableStateFlow(false)
    private val viewModeState = MutableStateFlow(
        savedStateHandle.get<String>(KEY_VIEW_MODE)
            ?.let { name -> runCatching { ReaderViewMode.valueOf(name) }.getOrNull() }
            ?: ReaderViewMode.CLEAN_TEXT,
    )

    private val _events = Channel<ReaderEvent>(Channel.BUFFERED)
    val events: Flow<ReaderEvent> = _events.receiveAsFlow()

    private val contentFlow = combine(
        isLoadingState,
        isDeletingState,
        detailState,
        viewModeState,
        errorState,
    ) { loading, deleting, detail, mode, error ->
        ReaderContentSnapshot(loading, deleting, detail, mode, error)
    }

    val uiState: StateFlow<ReaderUiState> = combine(
        contentFlow,
        repository.isOnline,
        showDeleteDialogState,
    ) { content, isOnline, showDelete ->
        ReaderUiState(
            isLoading = content.isLoading,
            isDeleting = content.isDeleting,
            isOnline = isOnline,
            detail = content.detail,
            viewMode = content.viewMode,
            error = content.error,
            showDeleteConfirmDialog = showDelete,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ReaderUiState(),
    )

    init {
        if (currentMessageId.isNotBlank()) {
            loadInternal(forceRefresh = false)
        }
    }

    fun bindMessage(messageId: String, email: String) {
        if (messageId.isBlank()) return
        if (messageId == currentMessageId && detailState.value != null) return
        currentMessageId = messageId
        currentEmail = email
        savedStateHandle[ARG_MESSAGE_ID] = messageId
        savedStateHandle[ARG_EMAIL] = email
        loadInternal(forceRefresh = false)
    }

    fun onAction(action: ReaderAction) {
        when (action) {
            is ReaderAction.SelectViewMode -> {
                viewModeState.value = action.mode
                savedStateHandle[KEY_VIEW_MODE] = action.mode.name
            }
            is ReaderAction.CopyCode -> viewModelScope.launch {
                _events.send(ReaderEvent.CopyCodeToClipboard(action.code))
            }
            ReaderAction.Retry -> loadInternal(forceRefresh = true)
            ReaderAction.RequestDelete -> showDeleteDialogState.value = true
            ReaderAction.DismissDeleteDialog -> showDeleteDialogState.value = false
            ReaderAction.ConfirmDelete -> {
                showDeleteDialogState.value = false
                deleteCurrentMessage()
            }
        }
    }

    private fun loadInternal(forceRefresh: Boolean) {
        val messageId = currentMessageId.ifBlank { return }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            isLoadingState.value = true
            errorState.value = null
            when (val res = repository.getMessageDetail(messageId, currentEmail, forceRefresh)) {
                is AppResult.Success -> {
                    detailState.value = res.data
                    errorState.value = null
                }
                is AppResult.Failure -> {
                    errorState.value = res.error
                }
            }
            isLoadingState.value = false
        }
    }

    private fun deleteCurrentMessage() {
        val messageId = currentMessageId.ifBlank { return }
        if (isDeletingState.value) return
        viewModelScope.launch {
            isDeletingState.value = true
            val res = repository.deleteMessage(messageId)
            isDeletingState.value = false
            when (res) {
                is AppResult.Success -> _events.send(ReaderEvent.DeletedNavigateBack)
                is AppResult.Failure -> _events.send(ReaderEvent.DeleteFailed(res.error))
            }
        }
    }

    private data class ReaderContentSnapshot(
        val isLoading: Boolean,
        val isDeleting: Boolean,
        val detail: MessageDetail?,
        val viewMode: ReaderViewMode,
        val error: AppError?,
    )

    companion object {
        const val ARG_MESSAGE_ID = "messageId"
        const val ARG_EMAIL = "email"
        private const val KEY_VIEW_MODE = "reader_view_mode"
    }
}
