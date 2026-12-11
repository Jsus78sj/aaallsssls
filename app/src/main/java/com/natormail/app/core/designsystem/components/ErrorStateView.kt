package com.natormail.app.core.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
fun ErrorStateView(
    title: String,
    description: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    retryLabel: String = stringResource(id = R.string.action_retry),
    secondaryLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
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
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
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

        Row(
            modifier = Modifier.padding(top = NatorSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(NatorSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onRetry,
                shape = NatorPillShape,
                modifier = Modifier.heightIn(min = NatorSpacing.touchTarget),
            ) {
                Text(text = retryLabel, style = MaterialTheme.typography.labelLarge)
            }
            if (secondaryLabel != null && onSecondaryAction != null) {
                FilledTonalButton(
                    onClick = onSecondaryAction,
                    shape = NatorPillShape,
                    modifier = Modifier.heightIn(min = NatorSpacing.touchTarget),
                ) {
                    Text(text = secondaryLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Preview(name = "ErrorState Light")
@Preview(name = "ErrorState Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ErrorStatePreview() {
    NatorMailTheme {
        Surface {
            ErrorStateView(
                title = stringResource(id = R.string.error_challenge_title),
                description = stringResource(id = R.string.error_challenge_description),
                onRetry = {},
                secondaryLabel = stringResource(id = R.string.action_open_settings),
                onSecondaryAction = {},
            )
        }
    }
}

@Preview(name = "ErrorState RTL")
@Composable
private fun ErrorStateRtlPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        NatorMailTheme {
            Surface {
                ErrorStateView(
                    title = stringResource(id = R.string.error_challenge_title),
                    description = stringResource(id = R.string.error_challenge_description),
                    onRetry = {},
                )
            }
        }
    }
}
