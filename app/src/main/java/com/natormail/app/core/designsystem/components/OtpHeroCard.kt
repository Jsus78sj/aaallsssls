package com.natormail.app.core.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import com.natormail.app.R
import com.natormail.app.core.designsystem.NatorMailTheme
import com.natormail.app.core.designsystem.NatorMonoBodyStyle
import com.natormail.app.core.designsystem.NatorOtpHeroStyle
import com.natormail.app.core.designsystem.NatorPillShape
import com.natormail.app.core.designsystem.NatorSpacing

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OtpHeroCard(
    codes: List<String>,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryCode = codes.firstOrNull() ?: return
    val secondaryCodes = codes.drop(1)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = false) {},
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NatorSpacing.lg, vertical = NatorSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NatorSpacing.md),
        ) {
            Text(
                text = stringResource(id = R.string.otp_detected_label),
                style = MaterialTheme.typography.labelMedium,
            )

            LtrMonoText(
                text = primaryCode,
                style = NatorOtpHeroStyle,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                textAlign = TextAlign.Center,
            )

            Button(
                onClick = { onCopyCode(primaryCode) },
                shape = NatorPillShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = NatorSpacing.touchTarget),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(NatorSpacing.iconSmall),
                )
                Spacer(modifier = Modifier.width(NatorSpacing.sm))
                Text(
                    text = stringResource(id = R.string.action_copy_otp),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            if (secondaryCodes.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(NatorSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(NatorSpacing.xs),
                ) {
                    secondaryCodes.forEach { extraCode ->
                        AssistChip(
                            onClick = { onCopyCode(extraCode) },
                            label = {
                                LtrMonoText(
                                    text = extraCode,
                                    style = NatorMonoBodyStyle,
                                    textAlign = TextAlign.Center,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(NatorSpacing.iconSmall),
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "OtpHeroCard Light")
@Preview(name = "OtpHeroCard Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OtpHeroCardPreview() {
    NatorMailTheme {
        Surface {
            OtpHeroCard(
                codes = listOf("849201", "5390"),
                onCopyCode = {},
                modifier = Modifier.padding(NatorSpacing.lg),
            )
        }
    }
}

@Preview(name = "OtpHeroCard RTL")
@Composable
private fun OtpHeroCardRtlPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        NatorMailTheme {
            Surface {
                OtpHeroCard(
                    codes = listOf("849201"),
                    onCopyCode = {},
                    modifier = Modifier.padding(NatorSpacing.lg),
                )
            }
        }
    }
}
