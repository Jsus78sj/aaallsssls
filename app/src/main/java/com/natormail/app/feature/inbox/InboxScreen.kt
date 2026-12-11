package com.natormail.app.feature.inbox

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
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
import com.natormail.app.core.designsystem.components.InboxLoadingSkeleton
import com.natormail.app.core.designsystem.components.LtrMonoText
import com.natormail.app.core.designsystem.components.OfflineBanner
import com.natormail.app.core.designsystem.components.TonalTopBar
import com.natormail.app.core.designsystem.components.toUiCopy
import com.natormail.app.core.model.Address
import com.natormail.app.core.model.EmailType
import com.natormail.app.core.model.Message
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
    uiState: InboxUiState,
    onAction: (InboxAction) -> Unit,
    onOpenMessage: (messageId: String, email: String) -> Unit,
    onOpenSettings: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    if (uiState.showCleanConfirmDialog) {
        AlertDialog(
            onDismissRequest = { onAction(InboxAction.DismissCleanDialog) },
            title = { Text(text = stringResource(id = R.string.clean_inbox_dialog_title)) },
            text = { Text(text = stringResource(id = R.string.clean_inbox_dialog_body)) },
            confirmButton = {
                TextButton(onClick = { onAction(InboxAction.ConfirmCleanInbox) }) {
                    Text(text = stringResource(id = R.string.action_clean_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { onAction(InboxAction.DismissCleanDialog) }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TonalTopBar(
                title = stringResource(id = R.string.app_name),
                actions = {
                    if (uiState.activeAddress != null) {
                        IconButton(
                            onClick = { onAction(InboxAction.Refresh) },
                            enabled = !uiState.isRefreshing && uiState.isOnline,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(id = R.string.cd_refresh),
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AnimatedVisibility(visible = !uiState.isOnline) {
                OfflineBanner()
            }

            when {
                uiState.isInitialLoading -> {
                    InboxLoadingSkeleton(modifier = Modifier.fillMaxSize())
                }
                uiState.error != null && uiState.activeAddress == null -> {
                    val copy = uiState.error.toUiCopy()
                    ErrorStateView(
                        title = stringResource(id = copy.titleRes),
                        description = stringResource(id = copy.descriptionRes),
                        onRetry = { onAction(InboxAction.Retry) },
                        secondaryLabel = if (copy.showSettingsAction) {
                            stringResource(id = R.string.action_open_settings)
                        } else {
                            null
                        },
                        onSecondaryAction = if (copy.showSettingsAction) onOpenSettings else null,
                    )
                }
                else -> {
                    PullToRefreshBox(
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = { onAction(InboxAction.Refresh) },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        InboxContentList(
                            uiState = uiState,
                            onAction = onAction,
                            onOpenMessage = onOpenMessage,
                            onOpenSettings = onOpenSettings,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InboxContentList(
    uiState: InboxUiState,
    onAction: (InboxAction) -> Unit,
    onOpenMessage: (messageId: String, email: String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = NatorSpacing.lg,
            end = NatorSpacing.lg,
            top = NatorSpacing.sm,
            bottom = NatorSpacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(NatorSpacing.lg),
    ) {
        item(key = "active_address_card", contentType = "address_hero") {
            ActiveAddressHeroCard(
                address = uiState.activeAddress,
                remainingTtlSec = uiState.remainingTtlSec,
                isGenerating = uiState.isGenerating,
                isExtending = uiState.isExtending,
                isOnline = uiState.isOnline,
                onGenerate = { onAction(InboxAction.GenerateAddress) },
                onCopy = { email -> onAction(InboxAction.CopyAddress(email)) },
                onExtend = { onAction(InboxAction.ExtendTenMinute) },
            )
        }

        item(key = "type_selector_chips", contentType = "type_chips") {
            AddressTypeChipRow(
                selectedOption = uiState.selectedOption,
                onSelect = { onAction(InboxAction.SelectOption(it)) },
            )
        }

        if (uiState.activeAddress != null) {
            item(key = "watch_status_bar", contentType = "watch_bar") {
                LiveWatchBar(
                    isWatchEnabled = uiState.isWatchEnabled,
                    isOnline = uiState.isOnline,
                    pollIntervalSec = uiState.pollIntervalSec,
                    onToggle = { onAction(InboxAction.ToggleWatch) },
                )
            }

            item(key = "messages_section_header", contentType = "section_header") {
                MessagesSectionHeader(
                    count = uiState.messages.size,
                    isCleaning = uiState.isCleaning,
                    canClean = uiState.messages.isNotEmpty() && uiState.isOnline,
                    onClean = { onAction(InboxAction.RequestCleanInbox) },
                )
            }
        }

        when {
            uiState.error != null && uiState.messages.isEmpty() -> {
                item(key = "inline_error", contentType = "error_state") {
                    val copy = uiState.error.toUiCopy()
                    ErrorStateView(
                        title = stringResource(id = copy.titleRes),
                        description = stringResource(id = copy.descriptionRes),
                        onRetry = { onAction(InboxAction.Retry) },
                        secondaryLabel = if (copy.showSettingsAction) {
                            stringResource(id = R.string.action_open_settings)
                        } else {
                            null
                        },
                        onSecondaryAction = if (copy.showSettingsAction) onOpenSettings else null,
                    )
                }
            }
            uiState.activeAddress == null -> {
                item(key = "no_address_empty", contentType = "empty_state") {
                    EmptyStateView(
                        title = stringResource(id = R.string.inbox_no_address_title),
                        description = stringResource(id = R.string.inbox_no_address_description),
                        icon = Icons.Rounded.Inbox,
                        actionLabel = stringResource(id = R.string.action_generate_address),
                        onAction = { onAction(InboxAction.GenerateAddress) },
                    )
                }
            }
            uiState.messages.isEmpty() -> {
                item(key = "inbox_empty", contentType = "empty_state") {
                    EmptyStateView(
                        title = stringResource(id = R.string.inbox_empty_title),
                        description = stringResource(id = R.string.inbox_empty_description),
                        icon = Icons.Rounded.Inbox,
                        actionLabel = stringResource(id = R.string.action_refresh_inbox),
                        onAction = { onAction(InboxAction.Refresh) },
                    )
                }
            }
            else -> {
                items(
                    items = uiState.messages,
                    key = { it.id },
                    contentType = { "message_row" },
                ) { message ->
                    MessageRowCard(
                        message = message,
                        isOffline = !uiState.isOnline,
                        onOpen = { onOpenMessage(message.id, message.email) },
                        onCopyOtp = { code -> onAction(InboxAction.CopyOtp(code)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveAddressHeroCard(
    address: Address?,
    remainingTtlSec: Int?,
    isGenerating: Boolean,
    isExtending: Boolean,
    isOnline: Boolean,
    onGenerate: () -> Unit,
    onCopy: (String) -> Unit,
    onExtend: () -> Unit,
) {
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
            verticalArrangement = Arrangement.spacedBy(NatorSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.inbox_active_address_label),
                    style = MaterialTheme.typography.labelMedium,
                )
                if (address != null) {
                    if (address.isTenMinute && remainingTtlSec != null) {
                        val formattedTtl = remember(remainingTtlSec) {
                            formatCountdown(remainingTtlSec)
                        }
                        Surface(
                            shape = NatorPillShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = NatorSpacing.sm,
                                    vertical = NatorSpacing.xs,
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(NatorSpacing.xs),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(NatorSpacing.iconTiny),
                                )
                                LtrMonoText(
                                    text = formattedTtl,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    } else {
                        val badgeLabel = addressTypeLabel(address)
                        Surface(
                            shape = NatorPillShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(
                                    horizontal = NatorSpacing.sm,
                                    vertical = NatorSpacing.xs,
                                ),
                            )
                        }
                    }
                }
            }

            if (address != null) {
                LtrMonoText(
                    text = address.email,
                    style = NatorMonoEmailStyle,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Text(
                    text = stringResource(id = R.string.inbox_no_address_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NatorSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onGenerate,
                    enabled = !isGenerating,
                    shape = NatorPillShape,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = NatorSpacing.touchTarget),
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(NatorSpacing.iconSmall),
                            strokeWidth = NatorSpacing.xs / 2,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(NatorSpacing.iconSmall),
                        )
                    }
                    Spacer(modifier = Modifier.width(NatorSpacing.sm))
                    Text(
                        text = stringResource(id = R.string.action_generate_address),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (address != null) {
                    FilledTonalButton(
                        onClick = { onCopy(address.email) },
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
                            text = stringResource(id = R.string.action_copy),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    if (address.isTenMinute) {
                        FilledTonalButton(
                            onClick = onExtend,
                            enabled = !isExtending && isOnline,
                            shape = NatorPillShape,
                            modifier = Modifier.heightIn(min = NatorSpacing.touchTarget),
                        ) {
                            Text(
                                text = stringResource(id = R.string.action_extend_ten_min),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddressTypeChipRow(
    selectedOption: AddressGenerationOption,
    onSelect: (AddressGenerationOption) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(NatorSpacing.sm),
    ) {
        AddressGenerationOption.entries.forEach { option ->
            FilterChip(
                selected = option == selectedOption,
                onClick = { onSelect(option) },
                label = {
                    Text(
                        text = optionLabel(option),
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
            )
        }
    }
}

@Composable
private fun LiveWatchBar(
    isWatchEnabled: Boolean,
    isOnline: Boolean,
    pollIntervalSec: Int,
    onToggle: () -> Unit,
) {
    val active = isWatchEnabled && isOnline
    val statusText = if (active) {
        stringResource(id = R.string.watch_status_active, pollIntervalSec)
    } else {
        stringResource(id = R.string.watch_status_paused)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(NatorSpacing.hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NatorSpacing.md, vertical = NatorSpacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NatorSpacing.sm),
            ) {
                Box(
                    modifier = Modifier
                        .size(NatorSpacing.pulseDot)
                        .clip(NatorPillShape)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline,
                        ),
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            FilterChip(
                selected = active,
                enabled = isOnline,
                onClick = onToggle,
                label = {
                    Text(
                        text = stringResource(
                            id = if (active) R.string.action_watch_pause else R.string.action_watch_resume,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
            )
        }
    }
}

@Composable
private fun MessagesSectionHeader(
    count: Int,
    isCleaning: Boolean,
    canClean: Boolean,
    onClean: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(id = R.string.inbox_messages_header, count),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(
            onClick = onClean,
            enabled = canClean && !isCleaning,
            modifier = Modifier.heightIn(min = NatorSpacing.touchTarget),
        ) {
            Icon(
                imageVector = Icons.Rounded.CleaningServices,
                contentDescription = null,
                modifier = Modifier.size(NatorSpacing.iconSmall),
            )
            Spacer(modifier = Modifier.width(NatorSpacing.xs))
            Text(
                text = stringResource(id = R.string.action_clean_inbox),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MessageRowCard(
    message: Message,
    isOffline: Boolean,
    onOpen: () -> Unit,
    onCopyOtp: (String) -> Unit,
) {
    Surface(
        onClick = onOpen,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (message.isLocked) 0.72f else 1f),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(NatorSpacing.hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(NatorSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(NatorSpacing.xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = message.from.ifBlank { stringResource(id = R.string.unknown_sender) },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (message.timeAgo.isNotBlank()) {
                    Spacer(modifier = Modifier.width(NatorSpacing.sm))
                    Text(
                        text = message.timeAgo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = message.subject.ifBlank { stringResource(id = R.string.no_subject) },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            val primaryOtp = message.extractedCodes.firstOrNull()
            if (primaryOtp != null || message.isLocked || (isOffline && message.isBodyCached)) {
                FlowRow(
                    modifier = Modifier.padding(top = NatorSpacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(NatorSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(NatorSpacing.xs),
                ) {
                    if (primaryOtp != null) {
                        Surface(
                            onClick = { onCopyOtp(primaryOtp) },
                            shape = NatorPillShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = NatorSpacing.sm,
                                    vertical = NatorSpacing.xs,
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(NatorSpacing.xs),
                            ) {
                                LtrMonoText(
                                    text = stringResource(id = R.string.tag_otp_prefix, primaryOtp),
                                    style = NatorMonoBodyStyle,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                    }

                    if (message.isLocked) {
                        Surface(
                            shape = NatorPillShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = NatorSpacing.sm,
                                    vertical = NatorSpacing.xs,
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(NatorSpacing.xs),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(NatorSpacing.iconTiny),
                                )
                                Text(
                                    text = stringResource(id = R.string.tag_locked_message),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }

                    if (isOffline && message.isBodyCached) {
                        Surface(
                            shape = NatorPillShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ) {
                            Text(
                                text = stringResource(id = R.string.tag_cached_locally),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(
                                    horizontal = NatorSpacing.sm,
                                    vertical = NatorSpacing.xs,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun optionLabel(option: AddressGenerationOption): String = when (option) {
    AddressGenerationOption.PLUS_GMAIL -> stringResource(id = R.string.type_plus_gmail)
    AddressGenerationOption.DOT_GMAIL -> stringResource(id = R.string.type_dot_gmail)
    AddressGenerationOption.GOOGLEMAIL -> stringResource(id = R.string.type_googlemail)
    AddressGenerationOption.DOMAIN -> stringResource(id = R.string.type_domain)
    AddressGenerationOption.TEN_MINUTE -> stringResource(id = R.string.type_ten_minute)
}

@Composable
private fun addressTypeLabel(address: Address): String = when {
    address.isTenMinute -> stringResource(id = R.string.type_ten_minute)
    address.emailType == EmailType.PLUS_GMAIL -> stringResource(id = R.string.type_plus_gmail)
    address.emailType == EmailType.DOT_GMAIL -> stringResource(id = R.string.type_dot_gmail)
    address.emailType == EmailType.GOOGLEMAIL -> stringResource(id = R.string.type_googlemail)
    address.emailType == EmailType.DOMAIN -> stringResource(id = R.string.type_domain)
    else -> address.type
}

private fun formatCountdown(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

@Preview(name = "InboxScreen Light")
@Preview(name = "InboxScreen Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun InboxScreenPreview() {
    NatorMailTheme {
        InboxScreen(
            uiState = InboxUiState(
                isInitialLoading = false,
                activeAddress = Address(
                    email = "k.r.m.dev+482@gmail.com",
                    emailType = EmailType.PLUS_GMAIL,
                    isActive = true,
                ),
                messages = listOf(
                    Message(
                        id = "1",
                        email = "k.r.m.dev+482@gmail.com",
                        from = "GitHub <noreply@github.com>",
                        subject = "Verification code: 849201",
                        timeAgo = "2m",
                        extractedCodes = listOf("849201"),
                    ),
                    Message(
                        id = "2",
                        email = "k.r.m.dev+482@gmail.com",
                        from = "Digest <news@dev.org>",
                        subject = "Weekly summary",
                        timeAgo = "2d",
                        isLocked = true,
                    ),
                ),
            ),
            onAction = {},
            onOpenMessage = { _, _ -> },
            onOpenSettings = {},
            snackbarHostState = remember { SnackbarHostState() },
        )
    }
}

@Preview(name = "InboxScreen RTL")
@Composable
private fun InboxScreenRtlPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        InboxScreenPreview()
    }
}
