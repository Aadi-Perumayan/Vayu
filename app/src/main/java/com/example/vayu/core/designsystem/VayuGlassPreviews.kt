package com.example.vayu.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels

@Composable
private fun GlassStylesShowcase(
    themeMode: ThemeMode,
    dynamicArtworkEnabled: Boolean,
    samplePalette: CoverPalette?,
) {
    VayuTheme(
        themeMode = themeMode,
        dynamicPalette = samplePalette,
        dynamicArtworkEnabled = dynamicArtworkEnabled,
    ) {
        val colors = VayuThemeTokens.colors
        val typography = VayuThemeTokens.typography
        val spacing = VayuThemeTokens.spacing

        Box(modifier = Modifier.fillMaxSize()) {
            if (dynamicArtworkEnabled && samplePalette != null) {
                VayuMeshBackground(
                    isDynamicMeshActive = true,
                    isDarkAppearance = themeMode == ThemeMode.DARK,
                    dynamicArtworkEnabled = true,
                    isBedsideVisible = false,
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.section),
                verticalArrangement = Arrangement.spacedBy(spacing.component),
            ) {
                VayuColorText(
                    text = if (dynamicArtworkEnabled) "Dynamic Mesh Glass" else "Default Solid Glass",
                    color = { colors.primaryText },
                    style = typography.sectionHeading,
                )

                // 1. Floating (mini player / nav bar) with optional ambient glow
                GlassSurface(
                    style = GlassStyle.Floating,
                    ambientGlow = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = spacing.component),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            VayuColorText(
                                text = "Floating Glass",
                                color = { colors.primaryText },
                                style = typography.trackTitle,
                            )
                            VayuColorText(
                                text = "Mini player & navigation dock",
                                color = { colors.secondaryText },
                                style = typography.artistMetadata,
                            )
                        }
                        VayuTintedIcon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play",
                            tint = { colors.primaryText },
                        )
                    }
                }

                // 2. Capsule (lyrics dock)
                GlassSurface(
                    style = GlassStyle.Capsule,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = spacing.component),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            VayuColorText(
                                text = "Capsule Glass",
                                color = { colors.primaryText },
                                style = typography.trackTitle,
                            )
                            VayuColorText(
                                text = "Lyrics dock & active line",
                                color = { colors.accentText },
                                style = typography.artistMetadata,
                            )
                        }
                        VayuColorText(
                            text = "Synced",
                            color = { colors.secondaryText },
                            style = typography.supportingLabel,
                        )
                    }
                }

                // 3. Button (round player-header buttons)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.standard),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassSurface(
                        style = GlassStyle.Button,
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        VayuTintedIcon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Favorite",
                            tint = { colors.accent },
                        )
                    }
                    GlassSurface(
                        style = GlassStyle.Button,
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        VayuTintedIcon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More",
                            tint = { colors.primaryText },
                        )
                    }
                    VayuColorText(
                        text = "Button Glass (48dp)",
                        color = { colors.secondaryText },
                        style = typography.artistMetadata,
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // 4. Sheet (top-rounded 32dp)
                GlassSurface(
                    style = GlassStyle.Sheet,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(spacing.component),
                        verticalArrangement = Arrangement.spacedBy(spacing.compact),
                    ) {
                        VayuColorText(
                            text = "Sheet Glass (32dp top)",
                            color = { colors.primaryText },
                            style = typography.sectionHeading,
                        )
                        VayuColorText(
                            text = "Bottom sheet surface over mesh or solid background",
                            color = { colors.secondaryText },
                            style = typography.body,
                        )
                    }
                }
            }
        }
    }
}

private fun samplePreviewPalette(appearance: CoverAppearance): CoverPalette {
    val pixels = IntArray(16) { index ->
        when (index) {
            0, 1, 4, 5 -> 0xFFC26A27.toInt() // warm amber TL
            2, 3, 6, 7 -> 0xFF3E6C96.toInt() // dusk blue TR
            8, 9, 12, 13 -> 0xFF7B3B48.toInt() // muted plum BL
            else -> 0xFF285E58.toInt() // deep teal BR
        }
    }
    return CoverPalette.extract(CoverPixels(4, 4, pixels), appearance)
}

@Preview(name = "Glass Dark - Mesh", showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun VayuGlassDarkMeshPreview() {
    GlassStylesShowcase(
        themeMode = ThemeMode.DARK,
        dynamicArtworkEnabled = true,
        samplePalette = samplePreviewPalette(CoverAppearance.DARK),
    )
}

@Preview(name = "Glass Light - Mesh", showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun VayuGlassLightMeshPreview() {
    GlassStylesShowcase(
        themeMode = ThemeMode.LIGHT,
        dynamicArtworkEnabled = true,
        samplePalette = samplePreviewPalette(CoverAppearance.LIGHT),
    )
}

@Preview(name = "Glass Dark - Solid Default", showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun VayuGlassDarkSolidPreview() {
    GlassStylesShowcase(
        themeMode = ThemeMode.DARK,
        dynamicArtworkEnabled = false,
        samplePalette = null,
    )
}

@Preview(name = "Glass Light - Solid Default", showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun VayuGlassLightSolidPreview() {
    GlassStylesShowcase(
        themeMode = ThemeMode.LIGHT,
        dynamicArtworkEnabled = false,
        samplePalette = null,
    )
}
