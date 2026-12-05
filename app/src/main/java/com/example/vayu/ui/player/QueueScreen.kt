@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.vayu.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.LibraryScopeFilter
import com.example.vayu.core.model.Track
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.playback.QueueEntry
import com.example.vayu.ui.components.SelectionActionBar
import com.example.vayu.ui.components.SelectionTopBar
import com.example.vayu.ui.components.TrackThumbnail
import com.example.vayu.ui.components.rememberTrackSelectionState
import java.text.DateFormat
import java.util.Date
import java.util.Locale

internal data class QueueSections(
    val previouslyPlayed: List<QueueEntry>,
    val current: QueueEntry?,
    val upNext: List<QueueEntry>,
)

internal fun splitQueueSections(
    queue: List<QueueEntry>,
    currentIndex: Int,
): QueueSections {
    if (queue.isEmpty() || currentIndex !in queue.indices) {
        return QueueSections(
            previouslyPlayed = emptyList(),
            current = null,
            upNext = emptyList(),
        )
    }
    val previouslyPlayed = if (currentIndex > 0) queue.subList(0, currentIndex) else emptyList()
    val current = queue[currentIndex]
    val upNext = if (currentIndex + 1 < queue.size) queue.subList(currentIndex + 1, queue.size) else emptyList()
    return QueueSections(
        previouslyPlayed = previouslyPlayed,
        current = current,
        upNext = upNext,
    )
}

internal fun defaultQueuePlaylistName(
    nowMs: Long = System.currentTimeMillis(),
    locale: Locale = Locale.getDefault(),
): String {
    val dateLabel = DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date(nowMs))
    return "Queue, $dateLabel"
}

@Composable
fun QueueScreen(
    playbackState: PlaybackUiState,
    scopeConfig: LibraryScopeConfig = LibraryScopeConfig(),
    favoriteIds: Set<Long> = emptySet(),
    onClose: () -> Unit,
    onTapTrack: (Int) -> Unit,
    onUnavailableTap: () -> Unit = {},
    onRemoveTrack: (Int) -> Unit,
    onRemoveIndices: (Set<Int>) -> Unit = {},
    onPlayTracks: (List<Track>) -> Unit = {},
    onPlayNextTracks: (List<Track>) -> Unit = {},
    onAddTracksToQueue: (List<Track>) -> Unit = {},
    onAddTracksToPlaylist: (List<Track>) -> Unit = {},
    onSaveQueueAsPlaylist: () -> Unit = {},
    onSetFavorites: (List<Track>, Boolean) -> Unit = { _, _ -> },
    onDeleteTracks: (List<Track>) -> Unit = {},
    onMoveTrack: (Int, Int) -> Unit,
    onClearQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selection = rememberTrackSelectionState()
    val validUids = remember(playbackState.queue) {
        playbackState.queue.map { it.queueUid }.toSet()
    }
    LaunchedEffect(validUids) {
        selection.retainValid(validUids)
    }

    BackHandler {
        if (selection.isActive) {
            selection.clear()
        } else {
            onClose()
        }
    }

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    val density = LocalDensity.current
    val rowHeightPx = with(density) { 68.dp.toPx() }

    var draggingUid by remember { mutableStateOf<Long?>(null) }
    var dragIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        if (selection.isActive) {
            SelectionTopBar(
                selectedCount = selection.count,
                allSelected = playbackState.queue.isNotEmpty() &&
                    playbackState.queue.all { selection.isSelected(it.queueUid) },
                onExitSelection = { selection.clear() },
                onToggleSelectAll = {
                    selection.toggleSelectAll(playbackState.queue.map { it.queueUid })
                },
            )
        } else {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = spacing.compact,
                        end = spacing.compact,
                        top = spacing.compact,
                        bottom = spacing.compact,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(spacing.minTouchTarget),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Close queue",
                        tint = colors.primaryText,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Queue",
                        style = typography.sectionHeading,
                        color = colors.primaryText,
                        modifier = Modifier.semantics { heading() },
                    )
                    val countText = if (playbackState.queue.size == 1) "1 track" else "${playbackState.queue.size} tracks"
                    Text(
                        text = countText,
                        style = typography.supportingLabel,
                        color = colors.secondaryText,
                    )
                }

                if (playbackState.queue.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onSaveQueueAsPlaylist,
                            modifier = Modifier.size(spacing.minTouchTarget),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                contentDescription = "Save queue as playlist",
                                tint = colors.primaryText,
                            )
                        }
                        TextButton(
                            onClick = onClearQueue,
                            modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                        ) {
                            Text(
                                text = "Clear",
                                style = typography.trackTitle,
                                color = colors.accent,
                            )
                        }
                    }
                }
            }
        }

        if (playbackState.queue.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = spacing.screenHorizontal),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = colors.secondaryText,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(modifier = Modifier.height(spacing.standard))
                    Text(
                        text = "Your queue is quiet",
                        style = typography.sectionHeading,
                        color = colors.primaryText,
                    )
                    Spacer(modifier = Modifier.height(spacing.iconGap))
                    Text(
                        text = "Pick any track or album to start listening.",
                        style = typography.body,
                        color = colors.secondaryText,
                    )
                }
            }
        } else {
            val currentIdx = playbackState.currentIndex
            val sections = remember(playbackState.queue, currentIdx) {
                splitQueueSections(playbackState.queue, currentIdx)
            }
            val currentEntry = sections.current
            val upNextEntries = sections.upNext
            val earlierEntries = sections.previouslyPlayed
            var previouslyPlayedExpanded by rememberSaveable { mutableStateOf(false) }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = spacing.section),
            ) {
                if (earlierEntries.isNotEmpty()) {
                    item(key = "header_previously_played") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = spacing.minTouchTarget)
                                .clickable { previouslyPlayedExpanded = !previouslyPlayedExpanded }
                                .padding(
                                    start = spacing.screenHorizontal,
                                    end = spacing.compact,
                                    top = spacing.compact,
                                    bottom = spacing.compact,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Previously played (${earlierEntries.size})",
                                style = typography.supportingLabel,
                                color = colors.secondaryText,
                                modifier = Modifier.semantics { heading() },
                            )
                            Icon(
                                imageVector = if (previouslyPlayedExpanded) {
                                    Icons.Rounded.ExpandLess
                                } else {
                                    Icons.Rounded.ExpandMore
                                },
                                contentDescription = if (previouslyPlayedExpanded) {
                                    "Collapse previously played"
                                } else {
                                    "Expand previously played"
                                },
                                tint = colors.secondaryText,
                            )
                        }
                    }
                    if (previouslyPlayedExpanded) {
                        itemsIndexed(
                            items = earlierEntries,
                            key = { _, entry -> "prev_${entry.queueUid}" },
                        ) { index, entry ->
                            val isAvailable = LibraryScopeFilter.isTrackVisible(
                                relativePath = entry.track.relativePath,
                                displayName = entry.track.displayName,
                                config = scopeConfig,
                            )
                            QueueRow(
                                entry = entry,
                                isCurrent = false,
                                isAvailable = isAvailable,
                                isPreviouslyPlayed = true,
                                selectionMode = selection.isActive,
                                isSelected = selection.isSelected(entry.queueUid),
                                dragTranslationY = 0f,
                                showDragHandle = false,
                                onTap = {
                                    if (selection.isActive) {
                                        selection.toggle(entry.queueUid)
                                    } else if (isAvailable) {
                                        onTapTrack(index)
                                    } else {
                                        onUnavailableTap()
                                    }
                                },
                                onLongClick = { selection.enter(entry.queueUid) },
                                onRemove = { onRemoveTrack(index) },
                                onDragStart = {},
                                onDragDelta = {},
                                onDragEnd = {},
                            )
                        }
                        item(key = "divider_previously_played") {
                            HorizontalDivider(
                                color = colors.divider,
                                modifier = Modifier.padding(
                                    horizontal = spacing.screenHorizontal,
                                    vertical = spacing.compact,
                                ),
                            )
                        }
                    }
                }

                if (currentEntry != null) {
                    item(key = "header_current") {
                        QueueSectionHeader(title = "Currently playing")
                    }
                    item(key = "current_${currentEntry.queueUid}") {
                        val isCurrentAvailable = LibraryScopeFilter.isTrackVisible(
                            relativePath = currentEntry.track.relativePath,
                            displayName = currentEntry.track.displayName,
                            config = scopeConfig,
                        )
                        QueueRow(
                            entry = currentEntry,
                            isCurrent = true,
                            isAvailable = isCurrentAvailable,
                            selectionMode = selection.isActive,
                            isSelected = selection.isSelected(currentEntry.queueUid),
                            dragTranslationY = 0f,
                            showDragHandle = false,
                            onTap = {
                                if (selection.isActive) {
                                    selection.toggle(currentEntry.queueUid)
                                } else if (isCurrentAvailable) {
                                    onTapTrack(currentIdx)
                                } else {
                                    onUnavailableTap()
                                }
                            },
                            onLongClick = { selection.enter(currentEntry.queueUid) },
                            onRemove = { onRemoveTrack(currentIdx) },
                            onDragStart = {},
                            onDragDelta = {},
                            onDragEnd = {},
                        )
                    }
                }

                if (upNextEntries.isNotEmpty()) {
                    item(key = "header_up_next") {
                        QueueSectionHeader(title = "Up next")
                    }
                    itemsIndexed(
                        items = upNextEntries,
                        key = { _, entry -> "upnext_${entry.queueUid}" },
                    ) { offset, entry ->
                        val actualIndex = currentIdx + 1 + offset
                        val isDragging = draggingUid == entry.queueUid
                        val isAvailable = LibraryScopeFilter.isTrackVisible(
                            relativePath = entry.track.relativePath,
                            displayName = entry.track.displayName,
                            config = scopeConfig,
                        )
                        QueueRow(
                            entry = entry,
                            isCurrent = false,
                            isAvailable = isAvailable,
                            selectionMode = selection.isActive,
                            isSelected = selection.isSelected(entry.queueUid),
                            dragTranslationY = if (isDragging) dragOffsetY else 0f,
                            showDragHandle = !selection.isActive,
                            onTap = {
                                if (selection.isActive) {
                                    selection.toggle(entry.queueUid)
                                } else if (isAvailable) {
                                    onTapTrack(actualIndex)
                                } else {
                                    onUnavailableTap()
                                }
                            },
                            onLongClick = { selection.enter(entry.queueUid) },
                            onRemove = { onRemoveTrack(actualIndex) },
                            onDragStart = {
                                draggingUid = entry.queueUid
                                dragIndex = actualIndex
                                dragOffsetY = 0f
                            },
                            onDragDelta = { delta ->
                                dragOffsetY += delta
                                val currentDragIdx = dragIndex
                                if (currentDragIdx >= 0) {
                                    if (dragOffsetY > rowHeightPx * 0.7f && currentDragIdx < playbackState.queue.lastIndex) {
                                        onMoveTrack(currentDragIdx, currentDragIdx + 1)
                                        dragIndex = currentDragIdx + 1
                                        dragOffsetY -= rowHeightPx
                                    } else if (dragOffsetY < -rowHeightPx * 0.7f && currentDragIdx > currentIdx + 1) {
                                        onMoveTrack(currentDragIdx, currentDragIdx - 1)
                                        dragIndex = currentDragIdx - 1
                                        dragOffsetY += rowHeightPx
                                    }
                                }
                            },
                            onDragEnd = {
                                draggingUid = null
                                dragIndex = -1
                                dragOffsetY = 0f
                            },
                        )
                    }
                }
            }

            if (selection.isActive) {
                val selectedIndices = playbackState.queue.mapIndexedNotNull { idx, item ->
                    if (selection.isSelected(item.queueUid)) idx else null
                }.toSet()
                val selectedTracks = selectedIndices.sorted().map { playbackState.queue[it].track }
                val allFav = selectedTracks.isNotEmpty() && selectedTracks.all { it.mediaStoreId in favoriteIds }

                SelectionActionBar(
                    allSelectedFavorited = allFav,
                    onPlay = {
                        onPlayTracks(selectedTracks)
                        selection.clear()
                    },
                    onPlayNext = {
                        onPlayNextTracks(selectedTracks)
                        selection.clear()
                    },
                    onAddToQueue = {
                        onAddTracksToQueue(selectedTracks)
                        selection.clear()
                    },
                    onAddToPlaylist = {
                        onAddTracksToPlaylist(selectedTracks)
                        selection.clear()
                    },
                    onToggleFavorite = {
                        onSetFavorites(selectedTracks, !allFav)
                        selection.clear()
                    },
                    removeLabel = "Remove from queue",
                    onRemoveFromContainer = {
                        onRemoveIndices(selectedIndices)
                        selection.clear()
                    },
                    onDeleteFromDevice = {
                        onDeleteTracks(selectedTracks)
                        selection.clear()
                    },
                )
            }
        }
    }
}

@Composable
private fun QueueSectionHeader(title: String) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Text(
        text = title,
        style = typography.supportingLabel,
        color = colors.secondaryText,
        modifier = Modifier
            .padding(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = spacing.component,
                bottom = spacing.compact,
            )
            .semantics { heading() },
    )
}

@Composable
private fun QueueRow(
    entry: QueueEntry,
    isCurrent: Boolean,
    isAvailable: Boolean,
    isPreviouslyPlayed: Boolean = false,
    selectionMode: Boolean,
    isSelected: Boolean,
    dragTranslationY: Float,
    showDragHandle: Boolean,
    onTap: () -> Unit,
    onLongClick: () -> Unit,
    onRemove: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val track = entry.track

    val bgColor = when {
        isSelected -> colors.accentContainer.copy(alpha = 0.45f)
        isCurrent -> colors.accentContainer.copy(alpha = 0.5f)
        dragTranslationY != 0f -> colors.primarySurface
        else -> Color.Transparent
    }
    val rowContentAlpha = when {
        !isAvailable -> 0.45f
        isPreviouslyPlayed -> 0.78f
        else -> 1f
    }

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (dragTranslationY != 0f) 1f else 0f)
            .graphicsLayer { translationY = dragTranslationY },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .combinedClickable(
                    onClick = onTap,
                    onLongClick = onLongClick,
                )
                .padding(
                    start = spacing.screenHorizontal,
                    end = spacing.compact,
                    top = spacing.compact,
                    bottom = spacing.compact,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.alpha(rowContentAlpha)) {
                TrackThumbnail(
                    track = track,
                    size = 48.dp,
                    cornerShape = shapes.thumbnail,
                )
            }

            Spacer(modifier = Modifier.width(spacing.standard))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (isAvailable) rowContentAlpha else 0.55f),
            ) {
                Text(
                    text = track.title,
                    style = typography.trackTitle,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isCurrent) colors.accent else colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isAvailable) {
                        track.artist
                    } else {
                        "Unavailable · folder hidden"
                    },
                    style = typography.artistMetadata,
                    color = if (isAvailable) colors.secondaryText else colors.error,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (selectionMode) {
                Box(
                    modifier = Modifier.size(spacing.minTouchTarget),
                    contentAlignment = Alignment.Center,
                ) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onTap() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.accent,
                            uncheckedColor = colors.secondaryText,
                            checkmarkColor = colors.onAccent,
                        ),
                    )
                }
            } else {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(spacing.minTouchTarget),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove ${track.title} from queue",
                        tint = colors.secondaryText,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (showDragHandle) {
                val latestOnDragStart by rememberUpdatedState(onDragStart)
                val latestOnDragDelta by rememberUpdatedState(onDragDelta)
                val latestOnDragEnd by rememberUpdatedState(onDragEnd)

                Box(
                    modifier = Modifier
                        .size(spacing.minTouchTarget)
                        .pointerInput(entry.queueUid) {
                            detectDragGestures(
                                onDragStart = { latestOnDragStart() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    latestOnDragDelta(dragAmount.y)
                                },
                                onDragEnd = { latestOnDragEnd() },
                                onDragCancel = { latestOnDragEnd() },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = "Reorder ${track.title}",
                        tint = colors.secondaryText,
                    )
                }
            }
        }
    }
}
