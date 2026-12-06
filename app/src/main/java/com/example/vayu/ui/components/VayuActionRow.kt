package com.example.vayu.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon

/**
 * Shared menu/sheet action row: >=56dp height, 24dp VayuIcons leading icon, 16sp label,
 * optional trailing status text or glyph, standard ripple press feedback (no pressScale),
 * disabled state, and merged TalkBack semantics.
 */
@Composable
fun ActionRow(
    icon: ImageVector?,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
    trailingIcon: ImageVector? = null,
    isDestructive: Boolean = false,
    accentHighlight: Boolean = false,
    selected: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val typography = VayuThemeTokens.typography
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    val labelStyle = remember(typography.trackTitle) {
        TextStyle(
            fontFamily = typography.trackTitle.fontFamily,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Medium,
        )
    }
    val statusStyle = remember(typography.artistMetadata) {
        TextStyle(
            fontFamily = typography.artistMetadata.fontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    val resolvedAnnouncement = remember(label, trailingText) {
        if (!trailingText.isNullOrBlank()) "$label, $trailingText" else label
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = resolvedAnnouncement
                if (selected) {
                    this.selected = true
                }
            }
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.standard),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            VayuTintedIcon(
                imageVector = icon,
                contentDescription = null,
                tint = {
                    when {
                        isDestructive -> colors.destructive
                        accentHighlight || selected -> colors.accentText
                        else -> colors.primaryText
                    }
                },
                modifier = Modifier.size(24.dp),
            )

            Spacer(modifier = Modifier.width(spacing.component))
        }

        VayuColorText(
            text = label,
            style = labelStyle,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = {
                when {
                    isDestructive -> colors.destructive
                    accentHighlight || selected -> colors.accentText
                    else -> colors.primaryText
                }
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        if (!trailingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(spacing.compact))
            VayuColorText(
                text = trailingText,
                style = statusStyle,
                color = {
                    if (accentHighlight) colors.accentText else colors.secondaryText
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (trailingIcon != null) {
            Spacer(modifier = Modifier.width(spacing.compact))
            VayuTintedIcon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = {
                    if (selected || accentHighlight) colors.accentText else colors.secondaryText
                },
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun ActionGroupDivider(
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    HorizontalDivider(
        color = colors.border,
        thickness = 1.dp,
        modifier = modifier.padding(vertical = 4.dp),
    )
}
