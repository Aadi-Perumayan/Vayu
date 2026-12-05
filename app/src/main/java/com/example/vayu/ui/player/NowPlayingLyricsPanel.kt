package com.example.vayu.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.Track
import com.example.vayu.lyrics.model.LyricsDisplayStatus
import com.example.vayu.lyrics.model.LyricsLine
import com.example.vayu.lyrics.model.LyricsUiState
import com.example.vayu.lyrics.parser.LrcParser
import com.example.vayu.ui.theme.DynamicThemeTints
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NowPlayingLyricsPanel(
    track: Track,
    lyricsState: LyricsUiState,
    positionMsFlow: StateFlow<Long>,
    tints: DynamicThemeTints,
    onSeekTo: (Long) -> Unit,
    onRetry: () -> Unit,
    onChooseAnotherResult: () -> Unit,
    onImportLrc: () -> Unit,
    onPasteLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    var toolsMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize(),
    ) {
        // Compact header inside lyrics view so track & tools stay accessible without crowding
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = spacing.compact),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = typography.sectionHeading,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track.artist,
                    style = typography.artistMetadata,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box {
                IconButton(
                    onClick = { toolsMenuExpanded = true },
                    modifier = Modifier.size(spacing.minTouchTarget),
                ) {
                    Icon(
                        imageVector = VayuIcons.More,
                        contentDescription = "Lyrics options",
                        tint = colors.secondaryText,
                        modifier = Modifier.size(20.dp),
                    )
                }

                DropdownMenu(
                    expanded = toolsMenuExpanded,
                    onDismissRequest = { toolsMenuExpanded = false },
                    containerColor = colors.primarySurface,
                ) {
                    DropdownMenuItem(
                        text = { Text("Retry lookup", color = colors.primaryText) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = colors.secondaryText)
                        },
                        onClick = {
                            toolsMenuExpanded = false
                            onRetry()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Choose another result", color = colors.primaryText) },
                        leadingIcon = {
                            Icon(
                                imageVector = VayuIcons.Search,
                                contentDescription = null,
                                tint = colors.secondaryText,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = {
                            toolsMenuExpanded = false
                            onChooseAnotherResult()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Import .lrc file", color = colors.primaryText) },
                        leadingIcon = {
                            Icon(Icons.Rounded.FileOpen, contentDescription = null, tint = colors.secondaryText)
                        },
                        onClick = {
                            toolsMenuExpanded = false
                            onImportLrc()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Paste lyrics", color = colors.primaryText) },
                        leadingIcon = {
                            Icon(Icons.Rounded.EditNote, contentDescription = null, tint = colors.secondaryText)
                        },
                        onClick = {
                            toolsMenuExpanded = false
                            onPasteLyrics()
                        },
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when (lyricsState.status) {
                LyricsDisplayStatus.LOADING -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = colors.accent,
                        )
                        Spacer(modifier = Modifier.height(spacing.standard))
                        Text(
                            text = "Looking for lyrics…",
                            style = typography.artistMetadata,
                            color = colors.secondaryText,
                        )
                    }
                }

                LyricsDisplayStatus.LOADED -> {
                    if (lyricsState.isSynced && lyricsState.syncedLines.isNotEmpty()) {
                        val positionMs by positionMsFlow.collectAsStateWithLifecycle()
                        SyncedLyricsList(
                            trackId = track.mediaStoreId,
                            lines = lyricsState.syncedLines,
                            positionMs = positionMs,
                            tints = tints,
                            sourceLabel = lyricsState.sourceLabel,
                            onSeekTo = onSeekTo,
                        )
                    } else {
                        PlainLyricsList(
                            lines = lyricsState.plainLines,
                            sourceLabel = lyricsState.sourceLabel,
                        )
                    }
                }

                LyricsDisplayStatus.INSTRUMENTAL -> {
                    LyricsEmptyState(
                        title = "Instrumental",
                        subtitle = "No lyrics for this track",
                        showChooseResult = true,
                        onRetry = onRetry,
                        onChooseAnotherResult = onChooseAnotherResult,
                        onImportLrc = onImportLrc,
                        onPasteLyrics = onPasteLyrics,
                    )
                }

                LyricsDisplayStatus.OFFLINE -> {
                    LyricsEmptyState(
                        title = "Lyrics not available offline",
                        subtitle = "Connect to fetch lyrics, or load a local .lrc file",
                        showChooseResult = false,
                        onRetry = onRetry,
                        onChooseAnotherResult = onChooseAnotherResult,
                        onImportLrc = onImportLrc,
                        onPasteLyrics = onPasteLyrics,
                    )
                }

                LyricsDisplayStatus.NOT_FOUND -> {
                    LyricsEmptyState(
                        title = "No lyrics found",
                        subtitle = "Try another source or add your own lyrics",
                        showChooseResult = true,
                        onRetry = onRetry,
                        onChooseAnotherResult = onChooseAnotherResult,
                        onImportLrc = onImportLrc,
                        onPasteLyrics = onPasteLyrics,
                    )
                }

                LyricsDisplayStatus.IDLE -> {
                    LyricsEmptyState(
                        title = "Lyrics ready when playing",
                        subtitle = "Start playback to search automatically, or retry now",
                        showChooseResult = true,
                        onRetry = onRetry,
                        onChooseAnotherResult = onChooseAnotherResult,
                        onImportLrc = onImportLrc,
                        onPasteLyrics = onPasteLyrics,
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncedLyricsList(
    trackId: Long,
    lines: List<LyricsLine>,
    positionMs: Long,
    tints: DynamicThemeTints,
    sourceLabel: String?,
    onSeekTo: (Long) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val motion = VayuThemeTokens.motion

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var userScrolledRecently by remember(trackId) { mutableStateOf(false) }
    var scrollIdleTrigger by remember(trackId) { mutableIntStateOf(0) }

    val activeIndex = remember(lines, positionMs) {
        LrcParser.findActiveLineIndex(lines, positionMs)
    }

    // Track user drag gestures so auto-scroll never fights manual scrolling.
    LaunchedEffect(listState.interactionSource, trackId) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start || interaction is DragInteraction.Stop) {
                userScrolledRecently = true
                scrollIdleTrigger++
            }
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            userScrolledRecently = true
            scrollIdleTrigger++
        }
    }

    LaunchedEffect(scrollIdleTrigger) {
        if (userScrolledRecently) {
            delay(AUTO_SCROLL_RESUME_DELAY_MS)
            if (!listState.isScrollInProgress) {
                userScrolledRecently = false
            }
        }
    }

    LaunchedEffect(activeIndex, userScrolledRecently, trackId) {
        if (activeIndex >= 0 && !userScrolledRecently) {
            val viewportHeight = listState.layoutInfo.viewportSize.height
            val centerOffset = if (viewportHeight > 0) -(viewportHeight / 3) else 0
            if (motion.reducedMotion) {
                listState.scrollToItem(activeIndex, centerOffset)
            } else {
                listState.animateScrollToItem(activeIndex, centerOffset)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 32.dp, bottom = 72.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.standard),
        ) {
            itemsIndexed(
                items = lines,
                key = { index, line -> "${trackId}_${index}_${line.timeMs}" },
            ) { index, line ->
                val isActive = index == activeIndex
                val textColor by animateColorAsState(
                    targetValue = when {
                        isActive -> colors.primaryText
                        index < activeIndex -> colors.secondaryText.copy(alpha = 0.55f)
                        else -> colors.secondaryText.copy(alpha = 0.78f)
                    },
                    animationSpec = motion.shortTween(220),
                    label = "lyricLineColor",
                )

                val displayText = line.text.ifBlank { "• • •" }
                Text(
                    text = displayText,
                    style = typography.sectionHeading.copy(
                        fontSize = if (isActive) 21.sp else 18.sp,
                        lineHeight = if (isActive) 29.sp else 26.sp,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = textColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shapes.smallButton)
                        .clickable {
                            userScrolledRecently = false
                            onSeekTo(line.timeMs)
                        }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                )
            }

            if (!sourceLabel.isNullOrBlank()) {
                item(key = "lyrics_source_footer") {
                    SourceAttributionRow(sourceLabel = sourceLabel)
                }
            }
        }

        AnimatedVisibility(
            visible = userScrolledRecently && activeIndex >= 0,
            enter = fadeIn(motion.shortTween(160)),
            exit = fadeOut(motion.shortTween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = spacing.compact),
        ) {
            Surface(
                onClick = {
                    userScrolledRecently = false
                    coroutineScope.launch {
                        val viewportHeight = listState.layoutInfo.viewportSize.height
                        val offset = if (viewportHeight > 0) -(viewportHeight / 3) else 0
                        listState.animateScrollToItem(activeIndex.coerceAtLeast(0), offset)
                    }
                },
                shape = shapes.pill,
                color = colors.accentContainer,
                contentColor = colors.onAccentContainer,
                shadowElevation = 2.dp,
            ) {
                Text(
                    text = "Resume sync",
                    style = typography.supportingLabel,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = spacing.standard, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun PlainLyricsList(
    lines: List<String>,
    sourceLabel: String?,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = spacing.component, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.compact),
    ) {
        itemsIndexed(
            items = lines,
            key = { index, _ -> "plain_$index" },
        ) { _, line ->
            if (line.isBlank()) {
                Spacer(modifier = Modifier.height(spacing.compact))
            } else {
                Text(
                    text = line,
                    style = typography.body.copy(fontSize = 17.sp, lineHeight = 26.sp),
                    color = colors.primaryText,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (!sourceLabel.isNullOrBlank()) {
            item(key = "plain_source_footer") {
                SourceAttributionRow(sourceLabel = sourceLabel)
            }
        }
    }
}

@Composable
private fun SourceAttributionRow(sourceLabel: String) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Text(
        text = "Source · $sourceLabel",
        style = typography.supportingLabel,
        color = colors.secondaryText.copy(alpha = 0.78f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = spacing.component, bottom = spacing.compact),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LyricsEmptyState(
    title: String,
    subtitle: String,
    showChooseResult: Boolean,
    onRetry: () -> Unit,
    onChooseAnotherResult: () -> Unit,
    onImportLrc: () -> Unit,
    onPasteLyrics: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = spacing.component),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = VayuIcons.Tracks,
            contentDescription = null,
            tint = colors.secondaryText.copy(alpha = 0.65f),
            modifier = Modifier.size(32.dp),
        )
        Spacer(modifier = Modifier.height(spacing.standard))
        Text(
            text = title,
            style = typography.sectionHeading,
            color = colors.primaryText,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = typography.artistMetadata,
            color = colors.secondaryText,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(spacing.component))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.compact, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(spacing.compact),
        ) {
            OutlinedButton(
                onClick = onRetry,
                shape = shapes.smallButton,
                modifier = Modifier.heightIn(min = spacing.minTouchTarget),
            ) {
                Text("Retry", color = colors.primaryText)
            }
            if (showChooseResult) {
                OutlinedButton(
                    onClick = onChooseAnotherResult,
                    shape = shapes.smallButton,
                    modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                ) {
                    Text("Choose another result", color = colors.primaryText)
                }
            }
            OutlinedButton(
                onClick = onImportLrc,
                shape = shapes.smallButton,
                modifier = Modifier.heightIn(min = spacing.minTouchTarget),
            ) {
                Text("Import .lrc", color = colors.primaryText)
            }
            OutlinedButton(
                onClick = onPasteLyrics,
                shape = shapes.smallButton,
                modifier = Modifier.heightIn(min = spacing.minTouchTarget),
            ) {
                Text("Paste", color = colors.primaryText)
            }
        }
    }
}

private const val AUTO_SCROLL_RESUME_DELAY_MS = 3_500L
