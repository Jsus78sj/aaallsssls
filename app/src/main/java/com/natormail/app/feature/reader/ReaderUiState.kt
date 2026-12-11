package com.natormail.app.feature.reader

import androidx.compose.runtime.Immutable
import com.natormail.app.core.model.AppError
import com.natormail.app.core.model.MessageDetail

enum class ReaderViewMode {
    CLEAN_TEXT,
    SANDBOXED_HTML,
}

@Immutable
data class ReaderUiState(
    val isLoading: Boolean = true,
    val isDeleting: Boolean = false,
    val isOnline: Boolean = true,
    val detail: MessageDetail? = null,
    val viewMode: ReaderViewMode = ReaderViewMode.CLEAN_TEXT,
    val error: AppError? = null,
    val showDeleteConfirmDialog: Boolean = false,
)

sealed interface ReaderAction {
    data class SelectViewMode(val mode: ReaderViewMode) : ReaderAction
    data class CopyCode(val code: String) : ReaderAction
    data object Retry : ReaderAction
    data object RequestDelete : ReaderAction
    data object DismissDeleteDialog : ReaderAction
    data object ConfirmDelete : ReaderAction
}

sealed interface ReaderEvent {
    data class CopyCodeToClipboard(val code: String) : ReaderEvent
    data object DeletedNavigateBack : ReaderEvent
    data class DeleteFailed(val error: AppError) : ReaderEvent
}
