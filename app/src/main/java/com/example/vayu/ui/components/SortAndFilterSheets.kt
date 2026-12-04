package com.example.vayu.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuThemeTokens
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

    VayuModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = spacing.section),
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
            HorizontalDivider(color = colors.divider)
            Spacer(modifier = Modifier.height(spacing.compact))

            options.forEach { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = spacing.minTouchTarget)
                        .clickable(onClick = entry.onClick)
                        .padding(horizontal = spacing.screenHorizontal, vertical = spacing.compact),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = entry.selected,
                        onClick = entry.onClick,
                        colors = RadioButtonDefaults.colors(
                            selectedColor = colors.accent,
                            unselectedColor = colors.secondaryText,
                        ),
                    )
                    Spacer(modifier = Modifier.width(spacing.compact))
                    Text(
                        text = entry.label,
                        style = typography.body,
                        fontWeight = if (entry.selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (entry.selected) colors.accent else colors.primaryText,
                    )
                }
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
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    if (selected) {
        Button(
            onClick = onClick,
            shape = shapes.smallButton,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accentContainer,
                contentColor = colors.onAccentContainer,
            ),
            modifier = modifier.heightIn(min = spacing.minTouchTarget),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(spacing.iconGap))
            Text(label, style = typography.supportingLabel, fontWeight = FontWeight.SemiBold)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            shape = shapes.smallButton,
            modifier = modifier.heightIn(min = spacing.minTouchTarget),
        ) {
            Icon(icon, contentDescription = null, tint = colors.secondaryText, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(spacing.iconGap))
            Text(label, style = typography.supportingLabel, color = colors.primaryText)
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

    VayuModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = spacing.section),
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
                        Text("Clear all", style = typography.trackTitle, color = colors.accent)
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
                shape = shapes.smallButton,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal)
                    .heightIn(min = spacing.minTouchTarget),
            ) {
                Text("Done", style = typography.trackTitle)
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
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.secondaryText,
                uncheckedTrackColor = colors.secondarySurface,
                uncheckedBorderColor = colors.divider,
            ),
        )
    }
}

@Composable
private fun VayuFilterChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val shapes = VayuThemeTokens.shapes

    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = typography.supportingLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            null
        },
        shape = shapes.pill,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.secondarySurface,
            labelColor = colors.primaryText,
            selectedContainerColor = colors.accentContainer,
            selectedLabelColor = colors.onAccentContainer,
            selectedLeadingIconColor = colors.onAccentContainer,
        ),
        border = null,
        modifier = Modifier.heightIn(min = 48.dp),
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
        items(chips, key = { it.first }) { (label, onRemove) ->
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
                        imageVector = Icons.Rounded.Close,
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
        item(key = "clear_all_filters") {
            TextButton(
                onClick = onClearAll,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = "Clear all",
                    style = typography.supportingLabel,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.accent,
                )
            }
        }
    }
}
