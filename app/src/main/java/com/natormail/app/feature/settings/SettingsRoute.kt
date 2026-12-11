package com.natormail.app.feature.settings

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.natormail.app.R
import com.natormail.app.core.designsystem.components.toUiCopy

@Composable
fun SettingsRoute(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val msg = when (event) {
                SettingsEvent.SettingsSaved -> context.getString(R.string.snackbar_settings_saved)
                is SettingsEvent.PingSucceeded -> context.getString(
                    R.string.snackbar_ping_ok,
                    event.latencyMs,
                )
                is SettingsEvent.PingFailed -> context.getString(event.error.toUiCopy().titleRes)
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    SettingsScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}
