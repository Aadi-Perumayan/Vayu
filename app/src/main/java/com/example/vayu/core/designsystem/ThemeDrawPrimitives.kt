package com.example.vayu.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Draw-phase text primitive backed by [BasicText] and [ColorProducer].
 * Reading [color] inside [ColorProducer] defers snapshot reads to the Draw phase,
 * avoiding recomposition of lists and rows during theme color animations.
 */
@Composable
fun VayuColorText(
    text: String,
    color: () -> Color,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    minLines: Int = 1,
    maxLines: Int = Int.MAX_VALUE,
    softWrap: Boolean = true,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val baseStyle = LocalTextStyle.current.merge(style)
    val resolvedStyle = if (
        (fontWeight != null && fontWeight != baseStyle.fontWeight) ||
        (textAlign != null && textAlign != baseStyle.textAlign)
    ) {
        baseStyle.copy(
            fontWeight = fontWeight ?: baseStyle.fontWeight,
            textAlign = textAlign ?: baseStyle.textAlign,
        )
    } else {
        baseStyle
    }
    BasicText(
        text = text,
        modifier = modifier,
        style = resolvedStyle,
        color = ColorProducer { color() },
        minLines = minLines,
        maxLines = maxLines,
        softWrap = softWrap,
        overflow = overflow,
    )
}

/**
 * Draw-phase vector icon primitive that reads [tint] inside [Modifier.drawBehind],
 * avoiding recomposition of rows or bars during theme color animations.
 */
@Composable
fun VayuTintedIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    tint: () -> Color,
    modifier: Modifier = Modifier,
) {
    val painter = rememberVectorPainter(imageVector)
    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .then(semanticsModifier)
            .size(24.dp)
            .drawBehind {
                with(painter) {
                    draw(size = size, colorFilter = ColorFilter.tint(tint()))
                }
            },
    )
}
