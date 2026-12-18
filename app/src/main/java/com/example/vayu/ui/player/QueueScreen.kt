@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.vayu.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.vayu.R
import com.example.vayu.core.designsystem.LocalSurfaceStyle
import com.example.vayu.core.designsystem.LocalShowFormatBadge
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.resolveCoverShape
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.LibraryScopeFilter
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.model.Track
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.playback.QueueEntry
import com.example.vayu.playback.TrackArtworkRequest
import com.example.vayu.ui.components.JUMP_PRIORITY_DETAIL
import com.example.vayu.ui.components.JumpToCurrentTrackButton
import com.example.vayu.ui.components.RegisterJumpToCurrentTrackTarget
import com.example.vayu.ui.components.SelectionActionBar
import com.example.vayu.ui.components.SelectionTopBar
import com.example.vayu.ui.components.TrackArtworkBox
import com.example.vayu.ui.components.TrackFormatBadge
import com.example.vayu.ui.components.VayuSheet
import com.example.vayu.ui.components.rememberTrackSelectionState
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private val QueueRowShape = RoundedCornerShape(14.dp)
private val QueueRowMinHeight = 60.dp
private val QueueRowThumbnailSize = 44.dp

internal data class QueueSections(
    val previouslyPlayed: List<QueueEntry>,
    val current: QueueEntry?,
    val upNext: List<QueueEntry>,
)

internal data class IndexedQueueEntry(
    val queueIndex: Int,
    val entry: QueueEntry,
)

internal data class IndexedQueueSections(
    val previouslyPlayed: List<IndexedQueueEntry>,
    val current: IndexedQueueEntry?,
    val upNext: List<IndexedQueueEntry>,
)

internal fun splitQueueSectionsWithShuffle(
    queue: List<QueueEntry>,
    currentIndex: Int,
    shuffleEnabled: Boolean,
    shuffledUpNextIndices: List<Int>,
): IndexedQueueSections {
    if (queue.isEmpty() || currentIndex !in queue.indices) {
        return IndexedQueueSections(
            previouslyPlayed = emptyList(),
            current = null,
            upNext = emptyList(),
        )
    }
    if (!shuffleEnabled) {
        val prev = List(currentIndex) { idx -> IndexedQueueEntry(idx, queue[idx]) }
        val curr = IndexedQueueEntry(currentIndex, queue[currentIndex])
        val nextCount = (queue.size - 1 - currentIndex).coerceAtLeast(0)
        val next = List(nextCount) { offset ->
            val idx = currentIndex + 1 + offset
            IndexedQueueEntry(idx, queue[idx])
        }
        return IndexedQueueSections(
            previouslyPlayed = prev,
            current = curr,
            upNext = next,
        )
    }
    val curr = IndexedQueueEntry(currentIndex, queue[currentIndex])
    val next = ArrayList<IndexedQueueEntry>(shuffledUpNextIndices.size)
    for (idx in shuffledUpNextIndices) {
        val item = queue.getOrNull(idx) ?: continue
        next.add(IndexedQueueEntry(idx, item))
    }
    return IndexedQueueSections(
        previouslyPlayed = emptyList(),
        current = curr,
        upNext = next,
    )
}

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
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
    onReshuffle: () -> Unit = {},
) {
    val sheetTitle = stringResource(R.string.queue_title_up_next)
    var isSelectionActive by remember { mutableStateOf(false) }

    VayuSheet(
        onDismissRequest = onClose,
        paneTitle = sheetTitle,
        scrollable = false,
        dismissOnBackPress = !isSelectionActive,
    ) {
        QueuePanelContent(
            playbackState = playbackState,
            scopeConfig = scopeConfig,
            favoriteIds = favoriteIds,
            onTapTrack = onTapTrack,
            onUnavailableTap = onUnavailableTap,
            onRemoveTrack = onRemoveTrack,
            onRemoveIndices = onRemoveIndices,
            onPlayTracks = onPlayTracks,
            onPlayNextTracks = onPlayNextTracks,
            onAddTracksToQueue = onAddTracksToQueue,
            onAddTracksToPlaylist = onAddTracksToPlaylist,
            onSaveQueueAsPlaylist = onSaveQueueAsPlaylist,
            onSetFavorites = onSetFavorites,
            onDeleteTracks = onDeleteTracks,
            onMoveTrack = onMoveTrack,
            onClearQueue = onClearQueue,
            onReshuffle = onReshuffle,
            onSelectionActiveChanged = { isSelectionActive = it },
        )
    }
}

@Composable
internal fun QueuePanelContent(
    playbackState: PlaybackUiState,
    scopeConfig: LibraryScopeConfig = LibraryScopeConfig(),
    favoriteIds: Set<Long> = emptySet(),
    scrollToCurrentOnOpen: Boolean = false,
    isMiniPlayerVisible: Boolean = false,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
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
    onReshuffle: () -> Unit = {},
    onSelectionActiveChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val selection = rememberTrackSelectionState()
    val validUids = remember(playbackState.queue) {
        playbackState.queue.map { it.queueUid }.toSet()
    }
    LaunchedEffect(validUids) {
        selection.retainValid(validUids)
    }
    LaunchedEffect(selection.isActive) {
        onSelectionActiveChanged(selection.isActive)
    }

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val motion = VayuThemeTokens.motion

    val density = LocalDensity.current
    val rowHeightPx = with(density) { QueueRowMinHeight.toPx() }

    var draggingUid by remember { mutableStateOf<Long?>(null) }
    var dragIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val sheetTitle = stringResource(R.string.queue_title_up_next)
    val countText = if (playbackState.queue.size == 1) {
        stringResource(R.string.queue_count_one)
    } else {
        stringResource(R.string.queue_count_many, playbackState.queue.size)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = topPadding, bottom = bottomPadding),
    ) {
        BackHandler(enabled = selection.isActive) {
            selection.clear()
        }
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = spacing.screenHorizontal,
                        end = spacing.compact,
                        bottom = spacing.compact,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sheetTitle,
                        style = typography.sectionHeading,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryText,
                        modifier = Modifier.semantics { heading() },
                    )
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
                                imageVector = VayuIcons.PlaylistAdd,
                                contentDescription = "Save queue as playlist",
                                tint = colors.primaryText,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        TextButton(
                            onClick = onClearQueue,
                            modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                        ) {
                            Text(
                                text = stringResource(R.string.action_clear),
                                style = typography.trackTitle,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.destructive,
                            )
                        }
                    }
                }
            }
        }

        if (playbackState.queue.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.largeSection),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = VayuIcons.Queue,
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
            val sections = remember(
                playbackState.queue,
                currentIdx,
                playbackState.shuffleEnabled,
                playbackState.shuffledUpNextIndices,
            ) {
                splitQueueSectionsWithShuffle(
                    queue = playbackState.queue,
                    currentIndex = currentIdx,
                    shuffleEnabled = playbackState.shuffleEnabled,
                    shuffledUpNextIndices = playbackState.shuffledUpNextIndices,
                )
            }
            val currentEntry = sections.current
            val upNextEntries = sections.upNext
            val earlierEntries = sections.previouslyPlayed
            var previouslyPlayedExpanded by rememberSaveable { mutableStateOf(false) }

            if (playbackState.shuffleEnabled) {
                val shuffleLabel = stringResource(R.string.queue_shuffle_on)
                val reshuffleLabel = stringResource(R.string.queue_reshuffle)
                val reshuffleCd = stringResource(R.string.queue_reshuffle_cd)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = spacing.screenHorizontal,
                            end = spacing.compact,
                            bottom = spacing.compact,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.semantics(mergeDescendants = true) {
                            contentDescription = shuffleLabel
                        },
                    ) {
                        Icon(
                            imageVector = VayuIcons.Shuffle,
                            contentDescription = null,
                            tint = colors.accentText,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = shuffleLabel,
                            style = typography.supportingLabel,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accentText,
                        )
                    }
                    if (upNextEntries.isNotEmpty()) {
                        TextButton(
                            onClick = onReshuffle,
                            modifier = Modifier
                                .heightIn(min = spacing.minTouchTarget)
                                .semantics {
                                    contentDescription = reshuffleCd
                                },
                        ) {
                            Text(
                                text = reshuffleLabel,
                                style = typography.supportingLabel,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.accentText,
                            )
                        }
                    }
                }
            }
            val listState = rememberLazyListState()
            val currentRowLazyIndex = remember(currentEntry, earlierEntries.size, previouslyPlayedExpanded) {
                when {
                    currentEntry == null -> null
                    earlierEntries.isEmpty() -> 1
                    previouslyPlayedExpanded -> earlierEntries.size + 3
                    else -> 2
                }
            }

            LaunchedEffect(scrollToCurrentOnOpen) {
                if (scrollToCurrentOnOpen && currentEntry != null) {
                    val targetIndex = when {
                        earlierEntries.isEmpty() -> 0
                        previouslyPlayedExpanded -> earlierEntries.size + 2
                        else -> 1
                    }
                    listState.scrollToItem(targetIndex)
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = spacing.compact),
                ) {
                if (earlierEntries.isNotEmpty()) {
                    item(
                        key = "header_previously_played",
                        contentType = "section_header",
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = spacing.minTouchTarget)
                                .clickableNoScale { previouslyPlayedExpanded = !previouslyPlayedExpanded }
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
                            key = { _, item -> "prev_${item.entry.queueUid}" },
                            contentType = { _, _ -> "queue_row" },
                        ) { _, item ->
                            val entry = item.entry
                            val queueIndex = item.queueIndex
                            val animateItems = !motion.reducedMotion && !listState.isScrollInProgress
                            val isAvailable = LibraryScopeFilter.isTrackVisible(
                                relativePath = entry.track.relativePath,
                                displayName = entry.track.displayName,
                                config = scopeConfig,
                            )
                            Box(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = if (animateItems) motion.shortFade() else null,
                                    placementSpec = if (animateItems) motion.intOffsetSpring() else null,
                                    fadeOutSpec = if (animateItems) motion.shortFade() else null,
                                ),
                            ) {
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
                                        onTapTrack(queueIndex)
                                    } else {
                                        onUnavailableTap()
                                    }
                                },
                                onLongClick = { selection.enter(entry.queueUid) },
                                onRemove = { onRemoveTrack(queueIndex) },
                                onDragStart = {},
                                onDragDelta = {},
                                onDragEnd = {},
                            )
                            }
                        }
                        item(
                            key = "divider_previously_played",
                            contentType = "divider",
                        ) {
                            HorizontalDivider(
                                color = colors.border,
                                modifier = Modifier.padding(
                                    horizontal = spacing.screenHorizontal,
                                    vertical = spacing.compact,
                                ),
                            )
                        }
                    }
                }

                if (currentEntry != null) {
                    val currentQueueEntry = currentEntry.entry
                    val currentQueueIndex = currentEntry.queueIndex
                    item(
                        key = "header_current",
                        contentType = "section_header",
                    ) {
                        QueueSectionHeader(title = "Currently playing")
                    }
                    item(
                        key = "current_${currentQueueEntry.queueUid}",
                        contentType = "queue_row",
                    ) {
                        val isCurrentAvailable = LibraryScopeFilter.isTrackVisible(
                            relativePath = currentQueueEntry.track.relativePath,
                            displayName = currentQueueEntry.track.displayName,
                            config = scopeConfig,
                        )
                        QueueRow(
                            entry = currentQueueEntry,
                            isCurrent = true,
                            isAvailable = isCurrentAvailable,
                            selectionMode = selection.isActive,
                            isSelected = selection.isSelected(currentQueueEntry.queueUid),
                            dragTranslationY = 0f,
                            showDragHandle = false,
                            onTap = {
                                if (selection.isActive) {
                                    selection.toggle(currentQueueEntry.queueUid)
                                } else if (isCurrentAvailable) {
                                    onTapTrack(currentQueueIndex)
                                } else {
                                    onUnavailableTap()
                                }
                            },
                            onLongClick = { selection.enter(currentQueueEntry.queueUid) },
                            onRemove = { onRemoveTrack(currentQueueIndex) },
                            onDragStart = {},
                            onDragDelta = {},
                            onDragEnd = {},
                        )
                    }
                }

                if (upNextEntries.isNotEmpty()) {
                    item(
                        key = "header_up_next",
                        contentType = "section_header",
                    ) {
                        QueueSectionHeader(title = "Up next (${upNextEntries.size})")
                    }
                    itemsIndexed(
                        items = upNextEntries,
                        key = { _, item -> "upnext_${item.entry.queueUid}" },
                        contentType = { _, _ -> "queue_row" },
                    ) { _, item ->
                        val entry = item.entry
                        val actualIndex = item.queueIndex
                        val isDragging = draggingUid == entry.queueUid
                        val animateItems = !motion.reducedMotion && !listState.isScrollInProgress
                        val isAvailable = LibraryScopeFilter.isTrackVisible(
                            relativePath = entry.track.relativePath,
                            displayName = entry.track.displayName,
                            config = scopeConfig,
                        )
                        Box(
                            modifier = Modifier.animateItem(
                                fadeInSpec = if (animateItems) motion.shortFade() else null,
                                placementSpec = if (animateItems && !isDragging) motion.intOffsetSpring() else null,
                                fadeOutSpec = if (animateItems) motion.shortFade() else null,
                            ),
                        ) {
                        QueueRow(
                            entry = entry,
                            isCurrent = false,
                            isAvailable = isAvailable,
                            selectionMode = selection.isActive,
                            isSelected = selection.isSelected(entry.queueUid),
                            dragTranslationY = if (isDragging) dragOffsetY else 0f,
                            showDragHandle = !selection.isActive && !playbackState.shuffleEnabled,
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
            }

                if (isMiniPlayerVisible) {
                    RegisterJumpToCurrentTrackTarget(
                        listState = listState,
                        targetIndex = currentRowLazyIndex,
                        enabled = !selection.isActive,
                        priority = JUMP_PRIORITY_DETAIL,
                    )
                } else {
                    JumpToCurrentTrackButton(
                        listState = listState,
                        targetIndex = currentRowLazyIndex,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(
                                end = spacing.screenHorizontal,
                                bottom = spacing.component,
                            ),
                    )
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
    val motion = VayuThemeTokens.motion

    Text(
        text = title,
        style = typography.supportingLabel,
        color = colors.secondaryText,
        modifier = Modifier
            .padding(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = spacing.standard,
                bottom = spacing.iconGap,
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
    val motion = VayuThemeTokens.motion
    val shapes = VayuThemeTokens.shapes
    val track = entry.track

    val fallbackSeed = remember(track.album, track.artist) { track.album + track.artist }
    val showFlacBadge = track.format == AudioFormat.FLAC ||
        track.verifiedCodec.equals("FLAC", ignoreCase = true)

    val titleStyle = remember(typography.trackTitle) {
        typography.trackTitle.copy(
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val artistStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
        )
    }
    val badgeStyle = remember(typography.supportingLabel) {
        typography.supportingLabel.copy(
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.05.em,
        )
    }

    val rowContentAlpha = when {
        !isAvailable -> 0.45f
        isPreviouslyPlayed -> 0.78f
        else -> 1f
    }

    val surfaceStyle = LocalSurfaceStyle.current
    val listDensity = VayuThemeTokens.listDensity
    val coverShape = resolveCoverShape(VayuThemeTokens.coverShape, shapes.thumbnail)
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.standard)
            .heightIn(min = listDensity.queueRowMinHeight)
            .zIndex(if (dragTranslationY != 0f) 1f else 0f)
            .graphicsLayer { translationY = dragTranslationY }
            .clip(QueueRowShape)
            .drawBehind {
                when {
                    isCurrent || isSelected -> {
                        drawRect(
                            if (surfaceStyle == SurfaceStyle.FLAT) {
                                colors.primarySurface
                            } else {
                                colors.glassSurface.copy(alpha = 0.14f)
                            },
                        )
                        drawRect(colors.selectedFill)
                    }
                    dragTranslationY != 0f -> {
                        drawRect(
                            if (surfaceStyle == SurfaceStyle.FLAT) {
                                colors.primarySurface
                            } else {
                                colors.primarySurface.copy(alpha = 0.94f)
                            },
                        )
                    }
                }
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = indication,
                onClick = onTap,
                onLongClick = onLongClick,
            )
            .semantics(mergeDescendants = true) {
                if (selectionMode) {
                    selected = isSelected
                }
                if (isCurrent) {
                    stateDescription = "Currently playing"
                }
            }
            .padding(
                start = spacing.compact,
                end = spacing.iconGap,
                top = listDensity.queueRowVerticalPadding,
                bottom = listDensity.queueRowVerticalPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.alpha(rowContentAlpha)) {
            TrackArtworkBox(
                track = track,
                fallbackSeed = fallbackSeed,
                shape = coverShape,
                badgeLabel = track.format.label,
                maxDimensionPx = TrackArtworkRequest.THUMBNAIL_DIM_PX,
                modifier = Modifier.size(listDensity.queueRowThumbnailSize),
            )
        }

        Spacer(modifier = Modifier.width(spacing.standard))

        Column(
            modifier = Modifier
                .weight(1f)
                .alpha(if (isAvailable) rowContentAlpha else 0.55f),
        ) {
            VayuColorText(
                text = track.title,
                style = titleStyle,
                color = { if (isCurrent) colors.accentText else colors.primaryText },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                VayuColorText(
                    text = if (isAvailable) track.artist else "Unavailable · folder hidden",
                    style = artistStyle,
                    color = { if (isAvailable) colors.secondaryText else colors.destructive },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                val showFormatBadge = LocalShowFormatBadge.current
                if (isAvailable && showFormatBadge) {
                    Spacer(modifier = Modifier.width(6.dp))
                    TrackFormatBadge(
                        track = track,
                        badgeStyle = badgeStyle,
                    )
                }
            }
        }

        if (selectionMode) {
            val checkInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(spacing.minTouchTarget)
                    .toggleable(
                        value = isSelected,
                        onValueChange = { onTap() },
                        role = Role.Checkbox,
                        interactionSource = checkInteraction,
                        indication = null,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .drawBehind {
                            if (isSelected) {
                                drawCircle(colors.accent)
                            } else {
                                drawCircle(
                                    color = colors.secondaryText,
                                    style = Stroke(width = 1.5.dp.toPx()),
                                )
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        VayuTintedIcon(
                            imageVector = VayuIcons.Check,
                            contentDescription = "Selected",
                            tint = { colors.onAccent },
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        } else {
            IconButton(
                onClick = onRemove,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.Unspecified,
                ),
                modifier = Modifier.size(spacing.minTouchTarget),
            ) {
                VayuTintedIcon(
                    imageVector = VayuIcons.Close,
                    contentDescription = "Remove ${track.title} from queue",
                    tint = { colors.secondaryText },
                    modifier = Modifier.size(18.dp),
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
                VayuTintedIcon(
                    imageVector = VayuIcons.DragHandle,
                    contentDescription = "Reorder ${track.title}",
                    tint = { colors.secondaryText },
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun Modifier.clickableNoScale(onClick: () -> Unit): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    return this.then(
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = indication,
            onClick = onClick,
        ),
    )
}
