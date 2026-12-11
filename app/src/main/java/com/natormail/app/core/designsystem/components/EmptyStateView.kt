package com.natormail.app.core.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import com.natormail.app.R
import com.natormail.app.core.designsystem.NatorMailTheme
import com.natormail.app.core.designsystem.NatorPillShape
import com.natormail.app.core.designsystem.NatorSpacing

@Composable
fun EmptyStateView(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = NatorSpacing.xl, vertical = NatorSpacing.xl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            modifier = Modifier.size(NatorSpacing.stateIconBox),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.primary,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(NatorSpacing.iconLarge),
                )
            }
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = NatorSpacing.lg)
                .semantics { heading() },
        )

        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = NatorSpacing.sm),
        )

        if (actionLabel != null && onAction != null) {
            Button(
                onClick = onAction,
                shape = NatorPillShape,
                modifier = Modifier
                    .padding(top = NatorSpacing.lg)
                    .heightIn(min = NatorSpacing.touchTarget),
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Preview(name = "EmptyState Light")
@Preview(name = "EmptyState Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun EmptyStatePreview() {
    NatorMailTheme {
        Surface {
            EmptyStateView(
                title = stringResource(id = R.string.inbox_empty_title),
                description = stringResource(id = R.string.inbox_empty_description),
                actionLabel = stringResource(id = R.string.action_refresh_inbox),
                onAction = {},
            )
        }
    }
}

@Preview(name = "EmptyState RTL")
@Composable
private fun EmptyStateRtlPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        NatorMailTheme {
            Surface {
                EmptyStateView(
                    title = stringResource(id = R.string.inbox_empty_title),
                    description = stringResource(id = R.string.inbox_empty_description),
                    actionLabel = stringResource(id = R.string.action_refresh_inbox),
                    onAction = {},
                )
            }
        }
    }
}
