package com.example.vayu.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.LocalSurfaceStyle
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.resolveChipUnselectedFill
import com.example.vayu.core.model.AlbumSortOption
import com.example.vayu.core.model.AlbumSortSpec
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.SortScreen
import com.example.vayu.core.model.TrackFilterState
import com.example.vayu.core.model.TrackSortOption
import com.example.vayu.core.model.TrackSortSpec

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackSortBottomSheet(
    screen: SortScreen,
    currentSort: TrackSortSpec,
    onSelectSort: (TrackSortSpec) -> Unit,
    onDismiss: () -> Unit,
) {
    val options = TrackSortOption.optionsForScreen(screen)
    SortBottomSheetContent(
        title = "Sort by",
        ascending = currentSort.ascending,
        onToggleDirection = { asc ->
            onSelectSort(currentSort.copy(ascending = asc))
        },
        options = options.map { option ->
            SortOptionEntry(
                label = option.label,
                selected = option == currentSort.option,
                onClick = {
                    val nextAsc = if (option == currentSort.option) {
                        currentSort.ascending
                    } else {
                        option.defaultAscending
                    }
                    onSelectSort(TrackSortSpec(option = option, ascending = nextAsc))
                    onDismiss()
                },
            )
        },
        onDismiss = onDismiss,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumSortBottomSheet(
    currentSort: AlbumSortSpec,
    onSelectSort: (AlbumSortSpec) -> Unit,
    onDismiss: () -> Unit,
) {
    SortBottomSheetContent(
        title = "Sort albums",
        ascending = currentSort.ascending,
        onToggleDirection = { asc ->
            onSelectSort(currentSort.copy(ascending = asc))
        },
        options = AlbumSortOption.entries.map { option ->
            SortOptionEntry(
                label = option.label,
                selected = option == currentSort.option,
                onClick = {
                    val nextAsc = if (option == currentSort.option) {
                        currentSort.ascending
                    } else {
                        option.defaultAscending
                    }
                    onSelectSort(AlbumSortSpec(option = option, ascending = nextAsc))
                    onDismiss()
                },
            )
        },
        onDismiss = onDismiss,
    )
}

private data class SortOptionEntry(
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SortBottomSheetContent(
    title: String,
    ascending: Boolean,
    onToggleDirection: (Boolean) -> Unit,
    options: List<SortOptionEntry>,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = title,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = spacing.compact),
        ) {
            Text(
                text = title,
                style = typography.sectionHeading,
                color = colors.primaryText,
                modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
            )
            Spacer(modifier = Modifier.height(spacing.standard))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal),
                horizontalArrangement = Arrangement.spacedBy(spacing.standard),
            ) {
                DirectionButton(
                    label = "Ascending",
                    icon = Icons.Rounded.ArrowUpward,
                    selected = ascending,
                    onClick = { onToggleDirection(true) },
                    modifier = Modifier.weight(1f),
                )
                DirectionButton(
                    label = "Descending",
                    icon = Icons.Rounded.ArrowDownward,
                    selected = !ascending,
                    onClick = { onToggleDirection(false) },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(spacing.standard))
            ActionGroupDivider()

            options.forEach { entry ->
                ActionRow(
                    icon = null,
                    label = entry.label,
                    trailingIcon = if (entry.selected) VayuIcons.Check else null,
                    selected = entry.selected,
                    onClick = entry.onClick,
                )
            }
        }
    }
}

@Composable
private fun DirectionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val surfaceStyle = LocalSurfaceStyle.current
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    val containerColor = if (selected) {
        colors.selectedFill
    } else {
        resolveChipUnselectedFill(colors, surfaceStyle)
    }
    val borderColor = if (selected) colors.accent.copy(alpha = 0.45f) else colors.border
    val contentColor = if (selected) colors.accentText else colors.primaryText

    Box(
        modifier = modifier
            .heightIn(min = spacing.minTouchTarget)
            .pressScale(interactionSource, enabled = true)
            .clip(shapes.pill)
            .background(containerColor)
            .border(1.dp, borderColor, shapes.pill)
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.selected = selected }
            .padding(horizontal = spacing.standard, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.accentText else colors.secondaryText,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(spacing.iconGap))
            Text(
                text = label,
                style = typography.supportingLabel,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TrackFilterBottomSheet(
    filterState: TrackFilterState,
    availableGenres: List<String>,
    availableFolders: List<String>,
    onToggleFormat: (AudioFormat) -> Unit,
    onToggleGenre: (String) -> Unit,
    onToggleFolder: (String) -> Unit,
    onSetFavoritesOnly: (Boolean) -> Unit,
    onSetLosslessOnly: (Boolean) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = "Filters",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = spacing.compact),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Filters",
                    style = typography.sectionHeading,
                    color = colors.primaryText,
                )
                if (filterState.isActive) {
                    TextButton(
                        onClick = onClearAll,
                        modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                    ) {
                        Text("Clear all", style = typography.trackTitle, color = colors.accentText)
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.compact))
            HorizontalDivider(color = colors.divider)

            FilterSwitchRow(
                title = "Favorites only",
                subtitle = "Show tracks marked as favorites",
                checked = filterState.favoritesOnly,
                onCheckedChange = onSetFavoritesOnly,
            )
            HorizontalDivider(color = colors.divider)
            FilterSwitchRow(
                title = "Lossless files",
                subtitle = "Verified FLAC, WAV/PCM, or ALAC only",
                checked = filterState.losslessOnly,
                onCheckedChange = onSetLosslessOnly,
            )
            HorizontalDivider(color = colors.divider)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.standard),
            ) {
                Text(
                    text = "Format",
                    style = typography.trackTitle,
                    color = colors.primaryText,
                )
                Spacer(modifier = Modifier.height(spacing.compact))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.compact),
                    verticalArrangement = Arrangement.spacedBy(spacing.compact),
                ) {
                    AudioFormat.entries.forEach { format ->
                        val selected = format in filterState.formats
                        val label = if (format == AudioFormat.M4A) "M4A / AAC" else format.label
                        VayuFilterChoiceChip(
                            label = label,
                            selected = selected,
                            onClick = { onToggleFormat(format) },
                        )
                    }
                }
            }

            if (availableGenres.isNotEmpty()) {
                HorizontalDivider(color = colors.divider)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal, vertical = spacing.standard),
                ) {
                    Text(
                        text = "Genre",
                        style = typography.trackTitle,
                        color = colors.primaryText,
                    )
                    Spacer(modifier = Modifier.height(spacing.compact))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.compact),
                        verticalArrangement = Arrangement.spacedBy(spacing.compact),
                    ) {
                        availableGenres.forEach { genre ->
                            val selected = filterState.genres.any { it.equals(genre, ignoreCase = true) }
                            VayuFilterChoiceChip(
                                label = genre,
                                selected = selected,
                                onClick = { onToggleGenre(genre) },
                            )
                        }
                    }
                }
            }

            if (availableFolders.isNotEmpty()) {
                HorizontalDivider(color = colors.divider)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal, vertical = spacing.standard),
                ) {
                    Text(
                        text = "Folder",
                        style = typography.trackTitle,
                        color = colors.primaryText,
                    )
                    Spacer(modifier = Modifier.height(spacing.compact))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.compact),
                        verticalArrangement = Arrangement.spacedBy(spacing.compact),
                    ) {
                        availableFolders.forEach { folderPath ->
                            val selected = filterState.folders.any { it.equals(folderPath, ignoreCase = true) }
                            val label = folderPath.ifBlank { "Device root" }
                            VayuFilterChoiceChip(
                                label = label,
                                selected = selected,
                                onClick = { onToggleFolder(folderPath) },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.compact))
            Button(
                onClick = onDismiss,
                shape = shapes.pill,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal)
                    .heightIn(min = spacing.minTouchTarget),
            ) {
                Text("Done", style = typography.trackTitle, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun FilterSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.compact),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = typography.trackTitle, color = colors.primaryText)
            Text(text = subtitle, style = typography.artistMetadata, color = colors.secondaryText)
        }
        Spacer(modifier = Modifier.width(spacing.compact))
        VayuSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
internal fun VayuFilterChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val surfaceStyle = LocalSurfaceStyle.current
    val typography = VayuThemeTokens.typography
    val shapes = VayuThemeTokens.shapes
    val motion = VayuThemeTokens.motion

    val interactionSource = remember { MutableInteractionSource() }
    val unselectedContainer = resolveChipUnselectedFill(colors, surfaceStyle)
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.selectedFill else unselectedContainer,
        animationSpec = motion.shortFade(),
        label = "filterChipContainerColor",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.accentText else colors.primaryText,
        animationSpec = motion.shortFade(),
        label = "filterChipContentColor",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.accent.copy(alpha = 0.45f) else colors.border,
        animationSpec = motion.shortFade(),
        label = "filterChipBorderColor",
    )

    FilterChip(
        selected = selected,
        onClick = onClick,
        interactionSource = interactionSource,
        label = {
            Text(
                text = label,
                style = typography.supportingLabel,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = VayuIcons.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            null
        },
        shape = shapes.pill,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = containerColor,
            labelColor = contentColor,
            selectedContainerColor = containerColor,
            selectedLabelColor = contentColor,
            selectedLeadingIconColor = contentColor,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = borderColor,
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource, enabled = true),
    )
}

@Composable
fun ActiveFilterChipRow(
    filterState: TrackFilterState,
    onRemoveFormat: (AudioFormat) -> Unit,
    onRemoveGenre: (String) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onClearFavorites: () -> Unit,
    onClearLossless: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!filterState.isActive) return

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    val chips = buildList {
        if (filterState.favoritesOnly) {
            add("Favorites" to onClearFavorites)
        }
        if (filterState.losslessOnly) {
            add("Lossless" to onClearLossless)
        }
        filterState.formats.sortedBy { it.ordinal }.forEach { fmt ->
            val fmtLabel = if (fmt == AudioFormat.M4A) "M4A / AAC" else fmt.label
            add("Format: $fmtLabel" to { onRemoveFormat(fmt) })
        }
        filterState.genres.sorted().forEach { genre ->
            add("Genre: $genre" to { onRemoveGenre(genre) })
        }
        filterState.folders.sorted().forEach { folder ->
            val name = folder.substringAfterLast('/').ifBlank { "Device root" }
            add("Folder: $name" to { onRemoveFolder(folder) })
        }
    }

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = spacing.iconGap),
        horizontalArrangement = Arrangement.spacedBy(spacing.compact),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(
            items = chips,
            key = { it.first },
            contentType = { "active_filter_chip" },
        ) { (label, onRemove) ->
            InputChip(
                selected = true,
                onClick = onRemove,
                label = {
                    Text(
                        text = label,
                        style = typography.supportingLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                trailingIcon = {
                    Icon(
                        imageVector = VayuIcons.Close,
                        contentDescription = "Remove $label filter",
                        modifier = Modifier.size(16.dp),
                    )
                },
                shape = shapes.pill,
                colors = InputChipDefaults.inputChipColors(
                    selectedContainerColor = colors.accentContainer,
                    selectedLabelColor = colors.onAccentContainer,
                    selectedTrailingIconColor = colors.onAccentContainer,
                ),
                border = null,
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
        item(key = "clear_all_filters", contentType = "clear_all_action") {
            TextButton(
                onClick = onClearAll,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = "Clear all",
                    style = typography.supportingLabel,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.accentText,
                )
            }
        }
    }
}
