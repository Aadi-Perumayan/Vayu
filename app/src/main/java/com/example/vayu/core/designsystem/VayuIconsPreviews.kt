package com.example.vayu.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.vayu.core.model.ThemeMode

private data class VayuIconPreviewEntry(
    val label: String,
    val icon: ImageVector,
    val note: String? = null,
)

private val VayuIconEntries: List<VayuIconPreviewEntry> by lazy {
    listOf(
        VayuIconPreviewEntry("Home", VayuIcons.Home),
        VayuIconPreviewEntry("Tracks", VayuIcons.Tracks),
        VayuIconPreviewEntry("Albums", VayuIcons.Albums),
        VayuIconPreviewEntry("Stats", VayuIcons.Stats),
        VayuIconPreviewEntry("Folders", VayuIcons.Folders),
        VayuIconPreviewEntry("Playlists*", VayuIcons.Playlists, note = "Spec deviation"),
        VayuIconPreviewEntry("Queue", VayuIcons.Queue),
        VayuIconPreviewEntry("Sort", VayuIcons.Sort),
        VayuIconPreviewEntry("Filters", VayuIcons.Filters),
        VayuIconPreviewEntry("Settings", VayuIcons.Settings),
        VayuIconPreviewEntry("Lyrics", VayuIcons.Lyrics),
        VayuIconPreviewEntry("Modes", VayuIcons.Modes),
        VayuIconPreviewEntry("ChevronUp", VayuIcons.ChevronUp),
        VayuIconPreviewEntry("ChevronDown", VayuIcons.ChevronDown),
        VayuIconPreviewEntry("Expand", VayuIcons.Expand),
        VayuIconPreviewEntry("Moon", VayuIcons.Moon),
        VayuIconPreviewEntry("Search", VayuIcons.Search),
        VayuIconPreviewEntry("Close", VayuIcons.Close),
        VayuIconPreviewEntry("Back", VayuIcons.Back),
        VayuIconPreviewEntry("Check", VayuIcons.Check),
        VayuIconPreviewEntry("Fav Off", VayuIcons.FavoriteOutline),
        VayuIconPreviewEntry("Fav On", VayuIcons.Favorite),
        VayuIconPreviewEntry("Play", VayuIcons.Play),
        VayuIconPreviewEntry("Pause", VayuIcons.Pause),
        VayuIconPreviewEntry("Next", VayuIcons.Next),
        VayuIconPreviewEntry("Prev", VayuIcons.Previous),
        VayuIconPreviewEntry("Rew 10", VayuIcons.Rewind10),
        VayuIconPreviewEntry("Fwd 10", VayuIcons.Forward10),
        VayuIconPreviewEntry("More", VayuIcons.More),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VayuIconsGridShowcase(
    themeMode: ThemeMode,
    iconSize: Dp,
) {
    VayuTheme(
        themeMode = themeMode,
        dynamicArtworkEnabled = false,
    ) {
        val colors = VayuThemeTokens.colors
        val typography = VayuThemeTokens.typography
        val spacing = VayuThemeTokens.spacing

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background)
                .padding(spacing.component),
            verticalArrangement = Arrangement.spacedBy(spacing.standard),
        ) {
            VayuColorText(
                text = "VayuIcons · ${iconSize.value.toInt()}dp · ${if (themeMode == ThemeMode.DARK) "Dark" else "Light"}",
                color = { colors.primaryText },
                style = typography.sectionHeading,
            )
            VayuColorText(
                text = "*Playlists uses a lower-right play cue (spec deviation for nav recognition). Rew 10 / Fwd 10 are preview-only until 7d.",
                color = { colors.secondaryText },
                style = typography.supportingLabel,
            )

            // Side-by-side comparison strip for the 4 line-based icons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.primarySurface)
                    .border(1.dp, colors.divider, RoundedCornerShape(16.dp))
                    .padding(spacing.standard),
                verticalArrangement = Arrangement.spacedBy(spacing.compact),
            ) {
                VayuColorText(
                    text = "Side-by-side comparison (20dp nav/bar & ${iconSize.value.toInt()}dp)",
                    color = { colors.accentText },
                    style = typography.supportingLabel,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    listOf(
                        "Playlists*" to VayuIcons.Playlists,
                        "Queue" to VayuIcons.Queue,
                        "Sort" to VayuIcons.Sort,
                        "Filters" to VayuIcons.Filters,
                    ).forEach { (label, icon) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            VayuTintedIcon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = { colors.primaryText },
                                modifier = Modifier.size(20.dp),
                            )
                            VayuTintedIcon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = { colors.primaryText },
                                modifier = Modifier.size(iconSize),
                            )
                            VayuColorText(
                                text = label,
                                color = { colors.secondaryText },
                                style = typography.supportingLabel.copy(fontSize = 11.sp),
                            )
                        }
                    }
                }
            }

            val tileWidth = (iconSize + 36.dp).coerceAtLeast(80.dp)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.compact),
                verticalArrangement = Arrangement.spacedBy(spacing.compact),
            ) {
                VayuIconEntries.forEach { entry ->
                    Column(
                        modifier = Modifier
                            .size(width = tileWidth, height = iconSize + 44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.primarySurface)
                            .border(1.dp, colors.divider, RoundedCornerShape(14.dp))
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier.size(iconSize),
                            contentAlignment = Alignment.Center,
                        ) {
                            VayuTintedIcon(
                                imageVector = entry.icon,
                                contentDescription = entry.label,
                                tint = {
                                    if (entry.label == "Fav On") colors.accent else colors.primaryText
                                },
                                modifier = Modifier.size(iconSize),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        VayuColorText(
                            text = entry.label,
                            color = { colors.secondaryText },
                            style = typography.supportingLabel.copy(fontSize = 10.sp, lineHeight = 12.sp),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "VayuIcons - 24dp Light", showBackground = true, widthDp = 420)
@Composable
private fun VayuIcons24LightPreview() {
    VayuIconsGridShowcase(themeMode = ThemeMode.LIGHT, iconSize = 24.dp)
}

@Preview(name = "VayuIcons - 24dp Dark", showBackground = true, widthDp = 420)
@Composable
private fun VayuIcons24DarkPreview() {
    VayuIconsGridShowcase(themeMode = ThemeMode.DARK, iconSize = 24.dp)
}

@Preview(name = "VayuIcons - 48dp Light", showBackground = true, widthDp = 520)
@Composable
private fun VayuIcons48LightPreview() {
    VayuIconsGridShowcase(themeMode = ThemeMode.LIGHT, iconSize = 48.dp)
}

@Preview(name = "VayuIcons - 48dp Dark", showBackground = true, widthDp = 520)
@Composable
private fun VayuIcons48DarkPreview() {
    VayuIconsGridShowcase(themeMode = ThemeMode.DARK, iconSize = 48.dp)
}

@Preview(name = "VayuIcons - 96dp Light", showBackground = true, widthDp = 760)
@Composable
private fun VayuIcons96LightPreview() {
    VayuIconsGridShowcase(themeMode = ThemeMode.LIGHT, iconSize = 96.dp)
}

@Preview(name = "VayuIcons - 96dp Dark", showBackground = true, widthDp = 760)
@Composable
private fun VayuIcons96DarkPreview() {
    VayuIconsGridShowcase(themeMode = ThemeMode.DARK, iconSize = 96.dp)
}
