package com.natormail.app.feature.reader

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
fun ReaderRoute(
    messageId: String,
    email: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReaderViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    LaunchedEffect(messageId, email) {
        viewModel.bindMessage(messageId = messageId, email = email)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ReaderEvent.CopyCodeToClipboard -> {
                    clipboard.setText(AnnotatedString(event.code))
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.snackbar_otp_copied, event.code),
                    )
                }
                ReaderEvent.DeletedNavigateBack -> onNavigateBack()
                is ReaderEvent.DeleteFailed -> {
                    snackbarHostState.showSnackbar(
                        context.getString(event.error.toUiCopy().titleRes),
                    )
                }
            }
        }
    }

    ReaderScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}
