package com.natormail.app.feature.addresses

import androidx.compose.runtime.Immutable
import com.natormail.app.core.model.Address
import com.natormail.app.core.model.AppError
import com.natormail.app.core.model.EmailType

enum class AddressesTab {
    HISTORY,
    BULK,
}

@Immutable
data class AddressesUiState(
    val selectedTab: AddressesTab = AddressesTab.HISTORY,
    val isOnline: Boolean = true,
    val savedAddresses: List<Address> = emptyList(),
    val bulkCountInput: String = DEFAULT_BULK_COUNT.toString(),
    val selectedBulkTypes: Set<EmailType> = setOf(EmailType.DOMAIN),
    val isGeneratingBulk: Boolean = false,
    val generatedBulk: List<Address> = emptyList(),
    val bulkError: AppError? = null,
    val pendingDeleteEmail: String? = null,
) {
    val parsedBulkCount: Int
        get() = bulkCountInput.toIntOrNull()?.coerceIn(1, 100) ?: DEFAULT_BULK_COUNT

    companion object {
        const val DEFAULT_BULK_COUNT = 10
        val QUICK_COUNTS: List<Int> = listOf(5, 10, 25, 50)
    }
}

sealed interface AddressesAction {
    data class SelectTab(val tab: AddressesTab) : AddressesAction
    data class SelectAddress(val email: String) : AddressesAction
    data class CopySingle(val email: String) : AddressesAction
    data class RequestDeleteAddress(val email: String) : AddressesAction
    data object DismissDeleteDialog : AddressesAction
    data object ConfirmDeleteAddress : AddressesAction
    data class UpdateBulkCount(val input: String) : AddressesAction
    data class ToggleBulkType(val type: EmailType) : AddressesAction
    data object GenerateBulk : AddressesAction
    data object CopyAllBulk : AddressesAction
}

sealed interface AddressesEvent {
    data object SwitchedToInbox : AddressesEvent
    data class CopyText(val text: String, val count: Int = 1) : AddressesEvent
    data class BulkGenerated(val count: Int) : AddressesEvent
    data object AddressDeleted : AddressesEvent
    data class ActionError(val error: AppError) : AddressesEvent
}
