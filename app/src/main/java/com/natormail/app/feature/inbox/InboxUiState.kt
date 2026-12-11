package com.natormail.app.feature.inbox

import androidx.compose.runtime.Immutable
import com.natormail.app.core.model.Address
import com.natormail.app.core.model.AppError
import com.natormail.app.core.model.EmailType
import com.natormail.app.core.model.Message

enum class AddressGenerationOption(val emailType: EmailType?) {
    PLUS_GMAIL(EmailType.PLUS_GMAIL),
    DOT_GMAIL(EmailType.DOT_GMAIL),
    GOOGLEMAIL(EmailType.GOOGLEMAIL),
    DOMAIN(EmailType.DOMAIN),
    TEN_MINUTE(null),
}

@Immutable
data class InboxUiState(
    val isInitialLoading: Boolean = true,
    val isGenerating: Boolean = false,
    val isRefreshing: Boolean = false,
    val isCleaning: Boolean = false,
    val isExtending: Boolean = false,
    val isOnline: Boolean = true,
    val activeAddress: Address? = null,
    val selectedOption: AddressGenerationOption = AddressGenerationOption.PLUS_GMAIL,
    val messages: List<Message> = emptyList(),
    val isWatchEnabled: Boolean = true,
    val pollIntervalSec: Int = 10,
    val remainingTtlSec: Int? = null,
    val error: AppError? = null,
    val showCleanConfirmDialog: Boolean = false,
)

sealed interface InboxAction {
    data class SelectOption(val option: AddressGenerationOption) : InboxAction
    data object GenerateAddress : InboxAction
    data object Refresh : InboxAction
    data object ToggleWatch : InboxAction
    data object ExtendTenMinute : InboxAction
    data object RequestCleanInbox : InboxAction
    data object DismissCleanDialog : InboxAction
    data object ConfirmCleanInbox : InboxAction
    data object Retry : InboxAction
    data class CopyAddress(val email: String) : InboxAction
    data class CopyOtp(val code: String) : InboxAction
}

sealed interface InboxEvent {
    data class CopyToClipboard(val text: String, val isOtp: Boolean) : InboxEvent
    data object AddressGenerated : InboxEvent
    data object AddressExtended : InboxEvent
    data class InboxCleaned(val deletedCount: Int, val targetCount: Int) : InboxEvent
    data class NewOtpDetected(val code: String, val sender: String) : InboxEvent
    data class ActionError(val error: AppError) : InboxEvent
}
