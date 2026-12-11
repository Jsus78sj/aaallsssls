package com.natormail.app.feature.inbox

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.natormail.app.R
import com.natormail.app.core.designsystem.components.toUiCopy

@Composable
fun InboxRoute(
    onOpenMessage: (messageId: String, email: String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InboxViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val msg = when (event) {
                is InboxEvent.CopyToClipboard -> {
                    clipboard.setText(AnnotatedString(event.text))
                    if (event.isOtp) {
                        context.getString(R.string.snackbar_otp_copied, event.text)
                    } else {
                        context.getString(R.string.snackbar_address_copied)
                    }
                }
                InboxEvent.AddressGenerated -> context.getString(R.string.snackbar_address_generated)
                InboxEvent.AddressExtended -> context.getString(R.string.snackbar_address_extended)
                is InboxEvent.InboxCleaned -> context.getString(
                    R.string.snackbar_inbox_cleaned,
                    event.deletedCount,
                    event.targetCount,
                )
                is InboxEvent.NewOtpDetected -> context.getString(
                    R.string.snackbar_new_otp_arrived,
                    event.code,
                )
                is InboxEvent.ActionError -> context.getString(event.error.toUiCopy().titleRes)
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    InboxScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onOpenMessage = onOpenMessage,
        onOpenSettings = onOpenSettings,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}
