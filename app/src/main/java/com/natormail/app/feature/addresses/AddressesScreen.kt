package com.natormail.app.feature.addresses

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import com.natormail.app.R
import com.natormail.app.core.designsystem.NatorMailTheme
import com.natormail.app.core.designsystem.NatorMonoBodyStyle
import com.natormail.app.core.designsystem.NatorMonoEmailStyle
import com.natormail.app.core.designsystem.NatorPillShape
import com.natormail.app.core.designsystem.NatorSpacing
import com.natormail.app.core.designsystem.components.EmptyStateView
import com.natormail.app.core.designsystem.components.ErrorStateView
import com.natormail.app.core.designsystem.components.LtrMonoText
import com.natormail.app.core.designsystem.components.OfflineBanner
import com.natormail.app.core.designsystem.components.TonalTopBar
import com.natormail.app.core.designsystem.components.toUiCopy
import com.natormail.app.core.model.Address
import com.natormail.app.core.model.EmailType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressesScreen(
    uiState: AddressesUiState,
    onAction: (AddressesAction) -> Unit,
    onOpenSettings: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    if (uiState.pendingDeleteEmail != null) {
        AlertDialog(
            onDismissRequest = { onAction(AddressesAction.DismissDeleteDialog) },
            title = { Text(text = stringResource(id = R.string.delete_address_dialog_title)) },
            text = { Text(text = stringResource(id = R.string.delete_address_dialog_body)) },
            confirmButton = {
                TextButton(onClick = { onAction(AddressesAction.ConfirmDeleteAddress) }) {
                    Text(
                        text = stringResource(id = R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { onAction(AddressesAction.DismissDeleteDialog) }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TonalTopBar(title = stringResource(id = R.string.addresses_title))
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

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NatorSpacing.lg, vertical = NatorSpacing.sm),
            ) {
                SegmentedButton(
                    selected = uiState.selectedTab == AddressesTab.HISTORY,
                    onClick = { onAction(AddressesAction.SelectTab(AddressesTab.HISTORY)) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    label = { Text(text = stringResource(id = R.string.addresses_tab_history)) },
                )
                SegmentedButton(
                    selected = uiState.selectedTab == AddressesTab.BULK,
                    onClick = { onAction(AddressesAction.SelectTab(AddressesTab.BULK)) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    label = { Text(text = stringResource(id = R.string.addresses_tab_bulk)) },
                )
            }

            if (uiState.selectedTab == AddressesTab.HISTORY) {
                SavedHistoryTab(
                    savedAddresses = uiState.savedAddresses,
                    onSelectAddress = { onAction(AddressesAction.SelectAddress(it)) },
                    onCopy = { onAction(AddressesAction.CopySingle(it)) },
                    onDelete = { onAction(AddressesAction.RequestDeleteAddress(it)) },
                )
            } else {
                BulkGeneratorTab(
                    uiState = uiState,
                    onAction = onAction,
                    onOpenSettings = onOpenSettings,
                )
            }
        }
    }
}

@Composable
private fun SavedHistoryTab(
    savedAddresses: List<Address>,
    onSelectAddress: (String) -> Unit,
    onCopy: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    if (savedAddresses.isEmpty()) {
        EmptyStateView(
            title = stringResource(id = R.string.addresses_empty_title),
            description = stringResource(id = R.string.addresses_empty_description),
            icon = Icons.Rounded.AlternateEmail,
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = NatorSpacing.lg,
            end = NatorSpacing.lg,
            top = NatorSpacing.sm,
            bottom = NatorSpacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(NatorSpacing.sm),
    ) {
        items(
            items = savedAddresses,
            key = { it.email },
            contentType = { "saved_address_row" },
        ) { address ->
            SavedAddressRow(
                address = address,
                onSelect = { onSelectAddress(address.email) },
                onCopy = { onCopy(address.email) },
                onDelete = { onDelete(address.email) },
            )
        }
    }
}

@Composable
private fun SavedAddressRow(
    address: Address,
    onSelect: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
) {
    val borderColor = if (address.isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (address.isActive) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(NatorSpacing.hairline, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(NatorSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(NatorSpacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = NatorPillShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Text(
                        text = savedAddressTypeLabel(address),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(
                            horizontal = NatorSpacing.sm,
                            vertical = NatorSpacing.xs,
                        ),
                    )
                }

                if (address.isActive) {
                    Text(
                        text = stringResource(id = R.string.addresses_active_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NatorSpacing.xs),
            ) {
                LtrMonoText(
                    text = address.email,
                    style = NatorMonoEmailStyle,
                    color = if (address.isActive) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(id = R.string.cd_copy_address),
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(id = R.string.cd_delete_address),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BulkGeneratorTab(
    uiState: AddressesUiState,
    onAction: (AddressesAction) -> Unit,
    onOpenSettings: () -> Unit,
) {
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
                OutlinedTextField(
                    value = uiState.bulkCountInput,
                    onValueChange = { onAction(AddressesAction.UpdateBulkCount(it)) },
                    label = { Text(text = stringResource(id = R.string.bulk_count_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = NatorMonoEmailStyle,
                    modifier = Modifier.fillMaxWidth(),
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(NatorSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(NatorSpacing.xs),
                ) {
                    AddressesUiState.QUICK_COUNTS.forEach { preset ->
                        FilterChip(
                            selected = uiState.parsedBulkCount == preset,
                            onClick = { onAction(AddressesAction.UpdateBulkCount(preset.toString())) },
                            label = { Text(text = preset.toString()) },
                        )
                    }
                }

                Text(
                    text = stringResource(id = R.string.bulk_types_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(NatorSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(NatorSpacing.xs),
                ) {
                    EmailType.ALL.forEach { type ->
                        FilterChip(
                            selected = type in uiState.selectedBulkTypes,
                            onClick = { onAction(AddressesAction.ToggleBulkType(type)) },
                            label = { Text(text = emailTypeLabel(type)) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NatorSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = { onAction(AddressesAction.GenerateBulk) },
                        enabled = uiState.isOnline && !uiState.isGeneratingBulk,
                        shape = NatorPillShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = NatorSpacing.touchTarget),
                    ) {
                        if (uiState.isGeneratingBulk) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(NatorSpacing.iconSmall),
                                strokeWidth = NatorSpacing.xs / 2,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = null,
                                modifier = Modifier.size(NatorSpacing.iconSmall),
                            )
                        }
                        Spacer(modifier = Modifier.width(NatorSpacing.sm))
                        Text(
                            text = stringResource(
                                id = R.string.action_generate_bulk_count,
                                uiState.parsedBulkCount,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    if (uiState.generatedBulk.isNotEmpty()) {
                        FilledTonalButton(
                            onClick = { onAction(AddressesAction.CopyAllBulk) },
                            shape = NatorPillShape,
                            modifier = Modifier.heightIn(min = NatorSpacing.touchTarget),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(NatorSpacing.iconSmall),
                            )
                            Spacer(modifier = Modifier.width(NatorSpacing.xs))
                            Text(
                                text = stringResource(id = R.string.action_copy_all),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }

        if (uiState.bulkError != null && uiState.generatedBulk.isEmpty()) {
            val copy = uiState.bulkError.toUiCopy()
            ErrorStateView(
                title = stringResource(id = copy.titleRes),
                description = stringResource(id = copy.descriptionRes),
                onRetry = { onAction(AddressesAction.GenerateBulk) },
                secondaryLabel = if (copy.showSettingsAction) {
                    stringResource(id = R.string.action_open_settings)
                } else {
                    null
                },
                onSecondaryAction = if (copy.showSettingsAction) onOpenSettings else null,
            )
        } else if (uiState.generatedBulk.isNotEmpty()) {
            val bulkText = remember(uiState.generatedBulk) {
                uiState.generatedBulk.joinToString(separator = "\n") { it.email }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(NatorSpacing.hairline, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(NatorSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(NatorSpacing.sm),
                ) {
                    Text(
                        text = stringResource(
                            id = R.string.bulk_results_header,
                            uiState.generatedBulk.size,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SelectionContainer {
                        LtrMonoText(
                            text = bulkText,
                            style = NatorMonoBodyStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun savedAddressTypeLabel(address: Address): String = when {
    address.isTenMinute -> stringResource(id = R.string.type_ten_minute)
    address.emailType != null -> emailTypeLabel(address.emailType)
    else -> address.type
}

@Composable
private fun emailTypeLabel(type: EmailType): String = when (type) {
    EmailType.PLUS_GMAIL -> stringResource(id = R.string.type_plus_gmail)
    EmailType.DOT_GMAIL -> stringResource(id = R.string.type_dot_gmail)
    EmailType.GOOGLEMAIL -> stringResource(id = R.string.type_googlemail)
    EmailType.DOMAIN -> stringResource(id = R.string.type_domain)
}

@Preview(name = "AddressesScreen Light")
@Preview(name = "AddressesScreen Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AddressesScreenPreview() {
    NatorMailTheme {
        AddressesScreen(
            uiState = AddressesUiState(
                savedAddresses = listOf(
                    Address(email = "k.r.m.dev+482@gmail.com", emailType = EmailType.PLUS_GMAIL, isActive = true),
                    Address(email = "v9k2x7p4q1@tmpnator.live", isTenMinute = true, isActive = false),
                ),
            ),
            onAction = {},
            onOpenSettings = {},
            snackbarHostState = remember { SnackbarHostState() },
        )
    }
}

@Preview(name = "AddressesScreen RTL")
@Composable
private fun AddressesScreenRtlPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AddressesScreenPreview()
    }
}
