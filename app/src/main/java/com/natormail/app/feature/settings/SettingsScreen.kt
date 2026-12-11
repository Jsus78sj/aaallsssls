package com.natormail.app.feature.settings

import android.content.res.Configuration
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import com.natormail.app.R
import com.natormail.app.core.designsystem.NatorMailTheme
import com.natormail.app.core.designsystem.NatorMonoBodyStyle
import com.natormail.app.core.designsystem.NatorPillShape
import com.natormail.app.core.designsystem.NatorSpacing
import com.natormail.app.core.designsystem.components.LtrMonoText
import com.natormail.app.core.designsystem.components.OfflineBanner
import com.natormail.app.core.designsystem.components.TonalTopBar
import com.natormail.app.core.designsystem.components.toUiCopy
import com.natormail.app.core.model.PingResult
import com.natormail.app.core.model.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TonalTopBar(title = stringResource(id = R.string.settings_title))
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
        ) {
            AnimatedVisibility(visible = !uiState.isOnline) {
                OfflineBanner()
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = NatorSpacing.lg,
                        end = NatorSpacing.lg,
                        top = NatorSpacing.sm,
                        bottom = NatorSpacing.xl,
                    ),
                verticalArrangement = Arrangement.spacedBy(NatorSpacing.lg),
            ) {
                // Panel 1: API & Session Configuration
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(NatorSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(NatorSpacing.md),
                    ) {
                        Text(
                            text = stringResource(id = R.string.settings_section_api),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = uiState.baseUrlInput,
                                onValueChange = { onAction(SettingsAction.UpdateBaseUrl(it)) },
                                label = { Text(text = stringResource(id = R.string.settings_base_url_label)) },
                                singleLine = true,
                                textStyle = NatorMonoBodyStyle,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            OutlinedTextField(
                                value = uiState.pollIntervalInput,
                                onValueChange = { onAction(SettingsAction.UpdatePollInterval(it)) },
                                label = { Text(text = stringResource(id = R.string.settings_poll_interval_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = NatorMonoBodyStyle,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            OutlinedTextField(
                                value = uiState.sessionCookieInput,
                                onValueChange = { onAction(SettingsAction.UpdateSessionCookie(it)) },
                                label = { Text(text = stringResource(id = R.string.settings_cookie_label)) },
                                placeholder = { Text(text = stringResource(id = R.string.settings_cookie_placeholder)) },
                                maxLines = 3,
                                textStyle = NatorMonoBodyStyle,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NatorSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilledTonalButton(
                                onClick = { onAction(SettingsAction.SaveNetworkSettings) },
                                enabled = uiState.hasUnsavedNetworkEdits,
                                shape = NatorPillShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = NatorSpacing.touchTarget),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(NatorSpacing.iconSmall),
                                )
                                Spacer(modifier = Modifier.width(NatorSpacing.sm))
                                Text(
                                    text = stringResource(id = R.string.action_save_settings),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }

                            TextButton(
                                onClick = { onAction(SettingsAction.ResetBaseUrl) },
                                modifier = Modifier.heightIn(min = NatorSpacing.touchTarget),
                            ) {
                                Text(text = stringResource(id = R.string.action_reset_default))
                            }
                        }
                    }
                }

                // Panel 2: Inbox Behavior Toggles
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = NatorSpacing.lg, vertical = NatorSpacing.sm),
                    ) {
                        SettingsSwitchRow(
                            title = stringResource(id = R.string.settings_hide_ads_title),
                            subtitle = stringResource(id = R.string.settings_hide_ads_subtitle),
                            checked = uiState.hideAds,
                            onCheckedChange = { onAction(SettingsAction.ToggleHideAds(it)) },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSwitchRow(
                            title = stringResource(id = R.string.settings_empty_inbox_title),
                            subtitle = stringResource(id = R.string.settings_empty_inbox_subtitle),
                            checked = uiState.preferEmptyInbox,
                            onCheckedChange = { onAction(SettingsAction.TogglePreferEmptyInbox(it)) },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsSwitchRow(
                            title = stringResource(id = R.string.settings_unlocked_only_title),
                            subtitle = stringResource(id = R.string.settings_unlocked_only_subtitle),
                            checked = uiState.unlockedOnly,
                            onCheckedChange = { onAction(SettingsAction.ToggleUnlockedOnly(it)) },
                        )
                    }
                }

                // Panel 3: Appearance (Theme + Optional Android 12+ Dynamic Color)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(NatorSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(NatorSpacing.md),
                    ) {
                        Text(
                            text = stringResource(id = R.string.settings_section_appearance),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            val modes = ThemeMode.entries
                            modes.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = uiState.themeMode == mode,
                                    onClick = { onAction(SettingsAction.SelectThemeMode(mode)) },
                                    shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                                    label = { Text(text = themeModeLabel(mode)) },
                                )
                            }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsSwitchRow(
                                title = stringResource(id = R.string.settings_dynamic_color_title),
                                subtitle = stringResource(id = R.string.settings_dynamic_color_subtitle),
                                checked = uiState.dynamicColor,
                                onCheckedChange = { onAction(SettingsAction.ToggleDynamicColor(it)) },
                            )
                        }
                    }
                }

                // Primary CTA: Run Ping Diagnostics
                Button(
                    onClick = { onAction(SettingsAction.RunPing) },
                    enabled = uiState.isOnline && !uiState.isPinging,
                    shape = NatorPillShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = NatorSpacing.touchTarget),
                ) {
                    if (uiState.isPinging) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(NatorSpacing.iconSmall),
                            strokeWidth = NatorSpacing.xs / 2,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.NetworkCheck,
                            contentDescription = null,
                            modifier = Modifier.size(NatorSpacing.iconSmall),
                        )
                    }
                    Spacer(modifier = Modifier.width(NatorSpacing.sm))
                    Text(
                        text = stringResource(id = R.string.action_run_ping),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                val pingResult = uiState.pingResult
                if (pingResult != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(NatorSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(NatorSpacing.xs),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = stringResource(
                                    id = R.string.settings_ping_success_summary,
                                    pingResult.latencyMs,
                                    pingResult.sampleInboxSize,
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.Center,
                            )
                            LtrMonoText(
                                text = pingResult.sampleAddress,
                                style = NatorMonoBodyStyle,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else if (uiState.pingError != null) {
                    val copy = uiState.pingError.toUiCopy()
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(NatorSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(NatorSpacing.xs),
                        ) {
                            Text(
                                text = stringResource(id = copy.titleRes),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = stringResource(id = copy.descriptionRes),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NatorSpacing.touchTarget)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = NatorSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NatorSpacing.md),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
        )
    }
}

@Composable
private fun themeModeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> stringResource(id = R.string.theme_mode_system)
    ThemeMode.LIGHT -> stringResource(id = R.string.theme_mode_light)
    ThemeMode.DARK -> stringResource(id = R.string.theme_mode_dark)
}

@Preview(name = "SettingsScreen Light")
@Preview(name = "SettingsScreen Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsScreenPreview() {
    NatorMailTheme {
        SettingsScreen(
            uiState = SettingsUiState(
                pingResult = PingResult(
                    baseUrl = "https://www.emailnator.com",
                    latencyMs = 184L,
                    sampleAddress = "probe+12@gmail.com",
                    sampleInboxSize = 0,
                ),
            ),
            onAction = {},
            snackbarHostState = remember { SnackbarHostState() },
        )
    }
}

@Preview(name = "SettingsScreen RTL")
@Composable
private fun SettingsScreenRtlPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        SettingsScreenPreview()
    }
}
