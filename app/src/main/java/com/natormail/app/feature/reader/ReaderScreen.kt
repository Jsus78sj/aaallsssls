package com.natormail.app.feature.reader

import android.content.res.Configuration
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.viewinterop.AndroidView
import com.natormail.app.R
import com.natormail.app.core.designsystem.NatorMailTheme
import com.natormail.app.core.designsystem.NatorSpacing
import com.natormail.app.core.designsystem.components.ErrorStateView
import com.natormail.app.core.designsystem.components.OfflineBanner
import com.natormail.app.core.designsystem.components.OtpHeroCard
import com.natormail.app.core.designsystem.components.ReaderLoadingSkeleton
import com.natormail.app.core.designsystem.components.TonalTopBar
import com.natormail.app.core.designsystem.components.toUiCopy
import com.natormail.app.core.model.MessageDetail

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    uiState: ReaderUiState,
    onAction: (ReaderAction) -> Unit,
    onNavigateBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    if (uiState.showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { onAction(ReaderAction.DismissDeleteDialog) },
            title = { Text(text = stringResource(id = R.string.delete_message_dialog_title)) },
            text = { Text(text = stringResource(id = R.string.delete_message_dialog_body)) },
            confirmButton = {
                TextButton(onClick = { onAction(ReaderAction.ConfirmDelete) }) {
                    Text(
                        text = stringResource(id = R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { onAction(ReaderAction.DismissDeleteDialog) }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TonalTopBar(
                title = stringResource(id = R.string.reader_title),
                onNavigateBack = onNavigateBack,
                actions = {
                    if (uiState.detail != null) {
                        IconButton(
                            onClick = { onAction(ReaderAction.RequestDelete) },
                            enabled = !uiState.isDeleting && uiState.isOnline,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(id = R.string.cd_delete_message),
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
                uiState.isLoading -> {
                    ReaderLoadingSkeleton(modifier = Modifier.fillMaxSize())
                }
                uiState.error != null && uiState.detail == null -> {
                    val copy = uiState.error.toUiCopy()
                    ErrorStateView(
                        title = stringResource(id = copy.titleRes),
                        description = stringResource(id = copy.descriptionRes),
                        onRetry = { onAction(ReaderAction.Retry) },
                    )
                }
                uiState.detail != null -> {
                    ReaderDetailContent(
                        detail = uiState.detail,
                        viewMode = uiState.viewMode,
                        onSelectViewMode = { onAction(ReaderAction.SelectViewMode(it)) },
                        onCopyCode = { onAction(ReaderAction.CopyCode(it)) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderDetailContent(
    detail: MessageDetail,
    viewMode: ReaderViewMode,
    onSelectViewMode: (ReaderViewMode) -> Unit,
    onCopyCode: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = NatorSpacing.lg, vertical = NatorSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(NatorSpacing.lg),
    ) {
        if (detail.codes.isNotEmpty()) {
            OtpHeroCard(
                codes = detail.codes,
                onCopyCode = onCopyCode,
            )
        }

        // Metadata card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(NatorSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(NatorSpacing.sm),
            ) {
                Text(
                    text = detail.subject.ifBlank { stringResource(id = R.string.no_subject) },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(
                        id = R.string.reader_from_format,
                        detail.from.ifBlank { stringResource(id = R.string.unknown_sender) },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (detail.isFromCache) {
                    Text(
                        text = stringResource(id = R.string.reader_served_from_cache),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Mode toggle: Clean Text vs Sandboxed HTML
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = viewMode == ReaderViewMode.CLEAN_TEXT,
                onClick = { onSelectViewMode(ReaderViewMode.CLEAN_TEXT) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                label = { Text(text = stringResource(id = R.string.reader_mode_clean_text)) },
            )
            SegmentedButton(
                selected = viewMode == ReaderViewMode.SANDBOXED_HTML,
                onClick = { onSelectViewMode(ReaderViewMode.SANDBOXED_HTML) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                label = { Text(text = stringResource(id = R.string.reader_mode_sandboxed_html)) },
            )
        }

        if (viewMode == ReaderViewMode.CLEAN_TEXT) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(NatorSpacing.hairline, MaterialTheme.colorScheme.outlineVariant),
            ) {
                SelectionContainer {
                    Text(
                        text = detail.plainText.ifBlank { stringResource(id = R.string.reader_empty_body) },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(NatorSpacing.lg),
                    )
                }
            }
        } else {
            SandboxedHtmlSection(htmlContent = detail.htmlContent)
        }
    }
}

@Composable
private fun SandboxedHtmlSection(
    htmlContent: String,
    modifier: Modifier = Modifier,
) {
    val wrappedHtml = remember(htmlContent) {
        "<!DOCTYPE html><html><head>" +
            "<meta charset=\"utf-8\"/>" +
            "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\"/>" +
            "<style>body{font-family:sans-serif;line-height:1.6;padding:12px;word-wrap:break-word;color:#161D1C;background:#FFFFFF;}img{max-width:100%;height:auto;}</style>" +
            "</head><body>$htmlContent</body></html>"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(NatorSpacing.hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(NatorSpacing.sm),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = NatorSpacing.lg, end = NatorSpacing.lg, top = NatorSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NatorSpacing.sm),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(NatorSpacing.iconSmall),
                )
                Text(
                    text = stringResource(id = R.string.reader_sandbox_notice),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = NatorSpacing.htmlPreviewMinHeight),
                factory = { context ->
                    WebView(context).apply {
                        settings.apply {
                            javaScriptEnabled = false
                            domStorageEnabled = false
                            databaseEnabled = false
                            allowFileAccess = false
                            allowContentAccess = false
                            blockNetworkLoads = true
                            blockNetworkImage = true
                            cacheMode = WebSettings.LOAD_NO_CACHE
                            setSupportZoom(true)
                            builtInZoomControls = true
                            displayZoomControls = false
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): Boolean = true
                        }
                        loadDataWithBaseURL(null, wrappedHtml, "text/html", "UTF-8", null)
                    }
                },
                update = { webView ->
                    if (webView.tag != wrappedHtml) {
                        webView.tag = wrappedHtml
                        webView.loadDataWithBaseURL(null, wrappedHtml, "text/html", "UTF-8", null)
                    }
                },
                onRelease = { webView ->
                    webView.stopLoading()
                    webView.destroy()
                },
            )
        }
    }
}

@Preview(name = "ReaderScreen Light")
@Preview(name = "ReaderScreen Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ReaderScreenPreview() {
    NatorMailTheme {
        ReaderScreen(
            uiState = ReaderUiState(
                isLoading = false,
                detail = MessageDetail(
                    id = "gp1.1",
                    email = "demo+1@gmail.com",
                    from = "GitHub <noreply@github.com>",
                    subject = "Your verification code",
                    htmlContent = "<p>Enter <b>849201</b> to continue.</p>",
                    plainText = "Hello,\n\nEnter 849201 to continue signing in.\n\nThis code expires in 10 minutes.",
                    codes = listOf("849201"),
                    isFromCache = true,
                ),
            ),
            onAction = {},
            onNavigateBack = {},
            snackbarHostState = remember { SnackbarHostState() },
        )
    }
}

@Preview(name = "ReaderScreen RTL")
@Composable
private fun ReaderScreenRtlPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ReaderScreenPreview()
    }
}
