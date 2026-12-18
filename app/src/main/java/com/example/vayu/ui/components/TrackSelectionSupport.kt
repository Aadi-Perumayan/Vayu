package com.example.vayu.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.LocalSurfaceStyle
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.vayuSurface
import com.example.vayu.core.model.SurfaceStyle

@Stable
class TrackSelectionState(
    initialIds: Set<Long> = emptySet(),
) {
    var selectedIds by mutableStateOf(initialIds)
        private set

    val isActive: Boolean
        get() = selectedIds.isNotEmpty()

    val count: Int
        get() = selectedIds.size

    fun isSelected(id: Long): Boolean = id in selectedIds

    fun enter(id: Long) {
        selectedIds = selectedIds + id
    }

    fun toggle(id: Long) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    fun selectAll(ids: Collection<Long>) {
        if (ids.isEmpty()) return
        selectedIds = ids.toSet()
    }

    fun toggleSelectAll(ids: Collection<Long>) {
        val targetSet = ids.toSet()
        if (targetSet.isEmpty()) return
        selectedIds = if (targetSet.all { it in selectedIds }) {
            emptySet()
        } else {
            targetSet
        }
    }

    fun retainValid(validIds: Set<Long>) {
        if (selectedIds.isEmpty()) return
        val filtered = selectedIds.intersect(validIds)
        if (filtered.size != selectedIds.size) {
            selectedIds = filtered
        }
    }

    fun clear() {
        if (selectedIds.isNotEmpty()) {
            selectedIds = emptySet()
        }
    }

    companion object {
        val Saver: Saver<TrackSelectionState, LongArray> = Saver(
            save = { state -> state.selectedIds.toLongArray() },
            restore = { array -> TrackSelectionState(array.toSet()) },
        )
    }
}

@Composable
fun rememberTrackSelectionState(): TrackSelectionState =
    rememberSaveable(saver = TrackSelectionState.Saver) { TrackSelectionState() }

@Composable
fun SelectionTopBar(
    selectedCount: Int,
    allSelected: Boolean,
    onExitSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = spacing.compact,
                end = spacing.compact,
                top = spacing.compact,
                bottom = spacing.compact,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val exitInteractionSource = remember { MutableInteractionSource() }
        IconButton(
            onClick = onExitSelection,
            interactionSource = exitInteractionSource,
            modifier = Modifier
                .size(spacing.minTouchTarget)
                .pressScale(exitInteractionSource),
        ) {
            Icon(
                imageVector = VayuIcons.Close,
                contentDescription = "Exit selection",
                tint = colors.primaryText,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(spacing.compact))
        Text(
            text = "$selectedCount selected",
            style = typography.sectionHeading,
            color = colors.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        TextButton(
            onClick = onToggleSelectAll,
            modifier = Modifier.heightIn(min = spacing.minTouchTarget),
        ) {
            Icon(
                imageVector = Icons.Rounded.SelectAll,
                contentDescription = null,
                tint = colors.accentText,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(spacing.iconGap))
            Text(
                text = if (allSelected) "Deselect all" else "Select all",
                style = typography.supportingLabel,
                fontWeight = FontWeight.SemiBold,
                color = colors.accentText,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SelectionActionBar(
    allSelectedFavorited: Boolean,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDeleteFromDevice: () -> Unit,
    modifier: Modifier = Modifier,
    removeLabel: String? = null,
    onRemoveFromContainer: (() -> Unit)? = null,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    var overflowExpanded by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .vayuSurface(
                shape = VayuThemeTokens.shapes.smallCard,
                isFloatingOrControl = true,
            ),
    ) {
        Column {
            HorizontalDivider(color = colors.divider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.compact, vertical = spacing.iconGap),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SelectionActionIcon(
                    icon = VayuIcons.Play,
                    label = "Play",
                    onClick = onPlay,
                )
                SelectionActionIcon(
                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    label = "Play next",
                    onClick = onPlayNext,
                )
                SelectionActionIcon(
                    icon = VayuIcons.Queue,
                    label = "Queue",
                    onClick = onAddToQueue,
                )
                SelectionActionIcon(
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    label = "Playlist",
                    onClick = onAddToPlaylist,
                )
                SelectionActionIcon(
                    icon = if (allSelectedFavorited) VayuIcons.Favorite else VayuIcons.FavoriteOutline,
                    label = if (allSelectedFavorited) "Unfavorite" else "Favorite",
                    tint = if (allSelectedFavorited) colors.accent else colors.primaryText,
                    onClick = onToggleFavorite,
                )

                Box {
                    IconButton(
                        onClick = { overflowExpanded = true },
                        modifier = Modifier.size(spacing.minTouchTarget),
                    ) {
                        Icon(
                            imageVector = VayuIcons.More,
                            contentDescription = "More selection actions",
                            tint = colors.primaryText,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    val surfaceStyle = LocalSurfaceStyle.current
                    DropdownMenu(
                        expanded = overflowExpanded,
                        onDismissRequest = { overflowExpanded = false },
                        containerColor = colors.primarySurface,
                        shape = VayuThemeTokens.shapes.smallCard,
                        tonalElevation = 0.dp,
                        shadowElevation = if (surfaceStyle == SurfaceStyle.FLAT) 0.dp else 3.dp,
                        border = if (surfaceStyle == SurfaceStyle.FLAT) BorderStroke(1.dp, colors.border) else null,
                    ) {
                        if (removeLabel != null && onRemoveFromContainer != null) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.RemoveCircleOutline,
                                        contentDescription = null,
                                        tint = colors.primaryText,
                                    )
                                },
                                text = { Text(removeLabel, style = typography.body, color = colors.primaryText) },
                                onClick = {
                                    overflowExpanded = false
                                    onRemoveFromContainer()
                                },
                            )
                        }
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = VayuIcons.Delete,
                                    contentDescription = null,
                                    tint = colors.destructive,
                                )
                            },
                            text = { Text("Delete from device", style = typography.body, color = colors.destructive) },
                            onClick = {
                                overflowExpanded = false
                                onDeleteFromDevice()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: androidx.compose.ui.graphics.Color = VayuThemeTokens.colors.primaryText,
) {
    val spacing = VayuThemeTokens.spacing
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(spacing.minTouchTarget),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}
