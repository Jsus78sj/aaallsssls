package com.natormail.app.core.designsystem.components

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.natormail.app.core.designsystem.NatorMonoEmailStyle

/**
 * Renders technical LTR tokens (email addresses, OTPs, URLs, latency)
 * with bidi isolation so Arabic RTL layouts never reorder characters.
 */
@Composable
fun LtrMonoText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = NatorMonoEmailStyle,
    color: Color = LocalContentColor.current,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
) {
    val parentDirection = LocalLayoutDirection.current
    val resolvedAlign = textAlign ?: if (parentDirection == LayoutDirection.Rtl) {
        TextAlign.Right
    } else {
        TextAlign.Left
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = text,
            modifier = modifier,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = overflow,
            textAlign = resolvedAlign,
        )
    }
}
