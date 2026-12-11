package com.natormail.app.core.designsystem.components

import android.content.res.Configuration
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.natormail.app.R
import com.natormail.app.core.designsystem.NatorMailTheme
import com.natormail.app.core.designsystem.NatorSpacing
import com.natormail.app.core.designsystem.rememberReducedMotionEnabled

private const val SHIMMER_DURATION_MS = 1200

@Composable
fun rememberSkeletonBrush(): Brush {
    val base = MaterialTheme.colorScheme.surfaceContainer
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest
    if (rememberReducedMotionEnabled()) {
        return SolidColor(base)
    }

    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val translateX by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = SHIMMER_DURATION_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_x",
    )

    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(x = translateX - 300f, y = 0f),
        end = Offset(x = translateX, y = 120f),
    )
}

@Composable
fun SkeletonBlock(
    height: Dp,
    modifier: Modifier = Modifier,
    brush: Brush = rememberSkeletonBrush(),
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(MaterialTheme.shapes.medium)
            .background(brush),
    )
}

@Composable
fun InboxLoadingSkeleton(modifier: Modifier = Modifier) {
    val loadingLabel = stringResource(id = R.string.state_loading_description)
    val brush = rememberSkeletonBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = NatorSpacing.lg, vertical = NatorSpacing.sm)
            .semantics { contentDescription = loadingLabel },
        verticalArrangement = Arrangement.spacedBy(NatorSpacing.lg),
    ) {
        SkeletonBlock(height = NatorSpacing.skeletonHeroHeight, brush = brush)
        SkeletonBlock(height = NatorSpacing.skeletonBarHeight, brush = brush)
        Column(verticalArrangement = Arrangement.spacedBy(NatorSpacing.sm)) {
            SkeletonBlock(height = NatorSpacing.skeletonRowHeight, brush = brush)
            SkeletonBlock(height = NatorSpacing.skeletonRowHeight, brush = brush)
            SkeletonBlock(height = NatorSpacing.skeletonRowHeight, brush = brush)
        }
    }
}

@Composable
fun ReaderLoadingSkeleton(modifier: Modifier = Modifier) {
    val loadingLabel = stringResource(id = R.string.state_loading_description)
    val brush = rememberSkeletonBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = NatorSpacing.lg, vertical = NatorSpacing.sm)
            .semantics { contentDescription = loadingLabel },
        verticalArrangement = Arrangement.spacedBy(NatorSpacing.lg),
    ) {
        SkeletonBlock(height = NatorSpacing.skeletonRowHeight, brush = brush)
        SkeletonBlock(height = NatorSpacing.skeletonHeroHeight, brush = brush)
        SkeletonBlock(height = NatorSpacing.skeletonHeroHeight, brush = brush)
    }
}

@Preview(name = "LoadingSkeleton Light")
@Preview(name = "LoadingSkeleton Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun InboxLoadingSkeletonPreview() {
    NatorMailTheme {
        Surface {
            InboxLoadingSkeleton()
        }
    }
}
