package com.natormail.app.core.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WifiOff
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import com.natormail.app.R
import com.natormail.app.core.designsystem.NatorMailTheme
import com.natormail.app.core.designsystem.NatorSpacing

@Composable
fun OfflineBanner(
    modifier: Modifier = Modifier,
    message: String = stringResource(id = R.string.offline_banner_message),
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NatorSpacing.lg, vertical = NatorSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NatorSpacing.sm),
        ) {
            Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = null,
                modifier = Modifier.size(NatorSpacing.iconSmall),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Preview(name = "OfflineBanner Light")
@Preview(name = "OfflineBanner Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OfflineBannerPreview() {
    NatorMailTheme {
        OfflineBanner()
    }
}

@Preview(name = "OfflineBanner RTL")
@Composable
private fun OfflineBannerRtlPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        NatorMailTheme {
            OfflineBanner()
        }
    }
}
