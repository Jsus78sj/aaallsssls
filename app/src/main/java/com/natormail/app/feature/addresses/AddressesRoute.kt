package com.natormail.app.feature.addresses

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
fun AddressesRoute(
    onSwitchToInbox: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddressesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                AddressesEvent.SwitchedToInbox -> onSwitchToInbox()
                is AddressesEvent.CopyText -> {
                    clipboard.setText(AnnotatedString(event.text))
                    val msg = if (event.count > 1) {
                        context.getString(R.string.snackbar_bulk_copied, event.count)
                    } else {
                        context.getString(R.string.snackbar_address_copied)
                    }
                    snackbarHostState.showSnackbar(msg)
                }
                is AddressesEvent.BulkGenerated -> {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.snackbar_bulk_generated, event.count),
                    )
                }
                AddressesEvent.AddressDeleted -> {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.snackbar_address_deleted),
                    )
                }
                is AddressesEvent.ActionError -> {
                    snackbarHostState.showSnackbar(
                        context.getString(event.error.toUiCopy().titleRes),
                    )
                }
            }
        }
    }

    AddressesScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onOpenSettings = onOpenSettings,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}
