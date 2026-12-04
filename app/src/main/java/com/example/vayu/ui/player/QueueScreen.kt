package com.example.vayu.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.playback.QueueEntry
import com.example.vayu.ui.components.TrackThumbnail

@Composable
fun QueueScreen(
    playbackState: PlaybackUiState,
    scopeConfig: LibraryScopeConfig = LibraryScopeConfig(),
    onClose: () -> Unit,
    onTapTrack: (Int) -> Unit,
    onUnavailableTap: () -> Unit = {},
    onRemoveTrack: (Int) -> Unit,
    onMoveTrack: (Int, Int) -> Unit,
    onClearQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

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
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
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
            val currentEntry = playbackState.queue.getOrNull(currentIdx)
            val upNextEntries = if (currentIdx >= 0 && currentIdx + 1 < playbackState.queue.size) {
                playbackState.queue.subList(currentIdx + 1, playbackState.queue.size)
            } else {
                emptyList()
            }
            val earlierEntries = if (currentIdx > 0) {
                playbackState.queue.subList(0, currentIdx)
            } else {
                emptyList()
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = spacing.section),
            ) {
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
                            dragTranslationY = 0f,
                            showDragHandle = false,
                            onTap = {
                                if (isCurrentAvailable) onTapTrack(currentIdx) else onUnavailableTap()
                            },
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
                            dragTranslationY = if (isDragging) dragOffsetY else 0f,
                            showDragHandle = true,
                            onTap = {
                                if (isAvailable) onTapTrack(actualIndex) else onUnavailableTap()
                            },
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

                if (earlierEntries.isNotEmpty()) {
                    item(key = "header_earlier") {
                        QueueSectionHeader(title = "Earlier in queue")
                    }
                    itemsIndexed(
                        items = earlierEntries,
                        key = { _, entry -> "earlier_${entry.queueUid}" },
                    ) { index, entry ->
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
                            dragTranslationY = if (isDragging) dragOffsetY else 0f,
                            showDragHandle = true,
                            onTap = {
                                if (isAvailable) onTapTrack(index) else onUnavailableTap()
                            },
                            onRemove = { onRemoveTrack(index) },
                            onDragStart = {
                                draggingUid = entry.queueUid
                                dragIndex = index
                                dragOffsetY = 0f
                            },
                            onDragDelta = { delta ->
                                dragOffsetY += delta
                                val currentDragIdx = dragIndex
                                if (currentDragIdx >= 0) {
                                    if (dragOffsetY > rowHeightPx * 0.7f && currentDragIdx < currentIdx - 1) {
                                        onMoveTrack(currentDragIdx, currentDragIdx + 1)
                                        dragIndex = currentDragIdx + 1
                                        dragOffsetY -= rowHeightPx
                                    } else if (dragOffsetY < -rowHeightPx * 0.7f && currentDragIdx > 0) {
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
    dragTranslationY: Float,
    showDragHandle: Boolean,
    onTap: () -> Unit,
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

    Surface(
        color = if (isCurrent) colors.accentContainer.copy(alpha = 0.5f) else colors.background,
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (dragTranslationY != 0f) 1f else 0f)
            .graphicsLayer { translationY = dragTranslationY },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clickable(onClick = onTap)
                .padding(
                    start = spacing.screenHorizontal,
                    end = spacing.compact,
                    top = spacing.compact,
                    bottom = spacing.compact,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.alpha(if (isAvailable) 1f else 0.45f)) {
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
                    .alpha(if (isAvailable) 1f else 0.55f),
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
