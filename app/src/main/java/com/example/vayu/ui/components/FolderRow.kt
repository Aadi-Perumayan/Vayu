package com.example.vayu.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuMeshBackground
import com.example.vayu.core.designsystem.VayuTheme
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.FolderItem
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import kotlin.math.max

/**
 * Shared folder list row per UI_SPEC Section 9.4:
 * full-width pill (`RoundedCornerShape(32.dp)` so it stays a true pill at 64dp and grows cleanly
 * at 200% font scale), flat translucent `glassSurface` fill, 1px border, title + track count
 * subtitle, and trailing chevron. Uses draw-phase rendering (no `GlassSurface` or blur).
 */
@Composable
fun FolderRow(
    folder: FolderItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val listDensity = VayuThemeTokens.listDensity

    val isLargeFontScale = LocalDensity.current.fontScale >= FOLDER_ROW_LARGE_FONT_SCALE_THRESHOLD
    val titleMaxLines = if (isLargeFontScale) 2 else 1

    val titleStyle = remember(typography.trackTitle) {
        typography.trackTitle.copy(
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val subtitleStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
        )
    }
    val countLabel = remember(folder.trackCount) {
        if (folder.trackCount == 1) "1 audio file" else "${folder.trackCount} audio files"
    }

    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.iconGap)
            .heightIn(min = listDensity.folderRowMinHeight)
            .pressScale(interactionSource)
            .clip(FolderRowShape)
            .drawWithCache {
                val strokePx = max(1f, 1.dp.toPx())
                val halfStroke = strokePx * 0.5f
                val outerRadiusPx = FOLDER_ROW_CORNER_RADIUS.toPx()
                val innerRadiusPx = (outerRadiusPx - halfStroke).coerceAtLeast(0f)
                val borderCorner = CornerRadius(innerRadiusPx, innerRadiusPx)
                val borderTopLeft = Offset(halfStroke, halfStroke)
                val borderSize = Size(
                    width = (size.width - strokePx).coerceAtLeast(0f),
                    height = (size.height - strokePx).coerceAtLeast(0f),
                )
                val stroke = Stroke(width = strokePx)
                onDrawBehind {
                    drawRect(colors.glassSurface)
                    drawRoundRect(
                        color = colors.border,
                        topLeft = borderTopLeft,
                        size = borderSize,
                        cornerRadius = borderCorner,
                        style = stroke,
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {}
            .padding(
                horizontal = spacing.screenHorizontal,
                vertical = listDensity.folderRowVerticalPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            VayuColorText(
                text = folder.name,
                style = titleStyle,
                color = { colors.primaryText },
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
            VayuColorText(
                text = countLabel,
                style = subtitleStyle,
                color = { colors.secondaryText },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(spacing.standard))

        VayuTintedIcon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = { colors.secondaryText },
            modifier = Modifier.size(20.dp),
        )
    }
}

private val FOLDER_ROW_MIN_HEIGHT = 64.dp
private val FOLDER_ROW_CORNER_RADIUS = 32.dp
private val FolderRowShape = RoundedCornerShape(FOLDER_ROW_CORNER_RADIUS)
private const val FOLDER_ROW_LARGE_FONT_SCALE_THRESHOLD = 1.5f

// --- Previews ---

private fun folderPreviewPalette(appearance: CoverAppearance): CoverPalette {
    val pixels = IntArray(16) { index ->
        when (index) {
            0, 1, 4, 5 -> 0xFFC26A27.toInt()
            2, 3, 6, 7 -> 0xFF3E6C96.toInt()
            8, 9, 12, 13 -> 0xFF7B3B48.toInt()
            else -> 0xFF285E58.toInt()
        }
    }
    return CoverPalette.extract(CoverPixels(4, 4, pixels), appearance)
}

@Composable
private fun FolderRowPreviewHost(
    themeMode: ThemeMode,
    dynamicArtworkEnabled: Boolean,
    useMeshBackdrop: Boolean,
) {
    val appearance = if (themeMode == ThemeMode.DARK) CoverAppearance.DARK else CoverAppearance.LIGHT
    val palette = if (dynamicArtworkEnabled) folderPreviewPalette(appearance) else null
    VayuTheme(
        themeMode = themeMode,
        dynamicPalette = palette,
        dynamicArtworkEnabled = dynamicArtworkEnabled,
    ) {
        val colors = VayuThemeTokens.colors
        Box(modifier = Modifier.fillMaxWidth()) {
            if (useMeshBackdrop && palette != null) {
                VayuMeshBackground(
                    isDynamicMeshActive = true,
                    isDarkAppearance = themeMode == ThemeMode.DARK,
                    dynamicArtworkEnabled = true,
                    isBedsideVisible = false,
                    modifier = Modifier.matchParentSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(colors.background),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                FolderRow(
                    folder = FolderItem(path = "Music/FLAC", name = "FLAC Lossless Masters", trackCount = 142),
                    onClick = {},
                )
                FolderRow(
                    folder = FolderItem(
                        path = "Music/VeryLongFolderName",
                        name = "Live Concert Recordings & Uncompressed Archives (24-bit / 96 kHz)",
                        trackCount = 1,
                    ),
                    onClick = {},
                )
            }
        }
    }
}

@Preview(name = "FolderRow - Default Light", showBackground = true, widthDp = 412)
@Composable
private fun FolderRowDefaultLightPreview() {
    FolderRowPreviewHost(
        themeMode = ThemeMode.LIGHT,
        dynamicArtworkEnabled = false,
        useMeshBackdrop = false,
    )
}

@Preview(name = "FolderRow - Default Dark", showBackground = true, widthDp = 412)
@Composable
private fun FolderRowDefaultDarkPreview() {
    FolderRowPreviewHost(
        themeMode = ThemeMode.DARK,
        dynamicArtworkEnabled = false,
        useMeshBackdrop = false,
    )
}

@Preview(name = "FolderRow - Dynamic Light Mesh", showBackground = true, widthDp = 412)
@Composable
private fun FolderRowDynamicLightMeshPreview() {
    FolderRowPreviewHost(
        themeMode = ThemeMode.LIGHT,
        dynamicArtworkEnabled = true,
        useMeshBackdrop = true,
    )
}

@Preview(name = "FolderRow - Dynamic Dark Mesh", showBackground = true, widthDp = 412)
@Composable
private fun FolderRowDynamicDarkMeshPreview() {
    FolderRowPreviewHost(
        themeMode = ThemeMode.DARK,
        dynamicArtworkEnabled = true,
        useMeshBackdrop = true,
    )
}

@Preview(name = "FolderRow - 200% Font Scale", showBackground = true, widthDp = 412, fontScale = 2.0f)
@Composable
private fun FolderRowLargeFontPreview() {
    FolderRowPreviewHost(
        themeMode = ThemeMode.DARK,
        dynamicArtworkEnabled = true,
        useMeshBackdrop = true,
    )
}
