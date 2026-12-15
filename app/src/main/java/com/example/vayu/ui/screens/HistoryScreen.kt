package com.example.vayu.ui.screens

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.AlbumSummary
import com.example.vayu.core.model.FolderHierarchyBuilder
import com.example.vayu.core.model.PlaybackHistoryEntry
import com.example.vayu.core.model.RecentAlbumEntry
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.albumGroupingKey
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.playback.PlaybackController
import com.example.vayu.playback.TrackArtworkRequest
import com.example.vayu.ui.components.AlbumArtworkBox
import com.example.vayu.ui.components.SelectionActionBar
import com.example.vayu.ui.components.SelectionTopBar
import com.example.vayu.ui.components.TrackRow
import com.example.vayu.ui.components.VayuDialog
import com.example.vayu.ui.components.rememberTrackSelectionState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private enum class HistoryTab(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
}

data class HistoryUiState(
    val entries: List<PlaybackHistoryEntry> = emptyList(),
    val recentAlbums: List<RecentAlbumEntry> = emptyList(),
    val activeTrackId: Long? = null,
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> = combine(
        libraryRepository.observePlaybackHistory(500),
        libraryRepository.tracks,
        playbackController.uiState.map { it.currentTrack?.mediaStoreId }.distinctUntilChanged(),
    ) { entries, allTracks, activeTrackId ->
        val albumMap = FolderHierarchyBuilder.buildAlbums(allTracks).associateBy { it.albumKey }
        val seenAlbums = LinkedHashSet<String>()
        val recentAlbums = mutableListOf<RecentAlbumEntry>()
        for (entry in entries) {
            val key = entry.track.albumGroupingKey()
            if (key in seenAlbums) continue
            val summary = albumMap[key] ?: AlbumSummary(
                albumKey = key,
                albumId = entry.track.albumId,
                title = entry.track.album,
                artist = entry.track.albumArtist?.takeIf { it.isNotBlank() } ?: entry.track.artist,
                year = entry.track.year,
                trackCount = 1,
                totalDurationMs = entry.track.durationMs,
                representativeTrack = entry.track,
                coverTracks = listOf(entry.track),
            )
            seenAlbums.add(key)
            recentAlbums += RecentAlbumEntry(albumSummary = summary, lastPlayedAtMs = entry.playedAtMs)
        }

        HistoryUiState(
            entries = entries,
            recentAlbums = recentAlbums,
            activeTrackId = activeTrackId,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(),
    )

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) {
        playbackController.playTracks(tracks, startIndex)
    }

    fun playNextTracks(tracks: List<Track>) {
        playbackController.playNextTracks(tracks)
    }

    fun addTracksToQueue(tracks: List<Track>) {
        playbackController.addTracksToQueue(tracks)
    }

    fun clearHistory() {
        viewModelScope.launch {
            libraryRepository.clearPlaybackHistory()
            playbackController.showMessage("Playback history cleared")
        }
    }
}

@Composable
fun HistoryScreen(
    contentPadding: PaddingValues,
    favoriteIds: Set<Long>,
    onNavigateBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenTrackOptions: (Track, List<Track>) -> Unit,
    onAddTracksToPlaylist: (List<Track>) -> Unit,
    onSetFavorites: (List<Track>, Boolean) -> Unit,
    onDeleteTracks: (List<Track>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var activeTab by rememberSaveable { mutableStateOf(HistoryTab.SONGS) }
    var showClearDialog by remember { mutableStateOf(false) }

    val selection = rememberTrackSelectionState()
    val validHistoryIds = remember(uiState.entries) {
        uiState.entries.map { it.historyId }.toSet()
    }
    LaunchedEffect(validHistoryIds, activeTab) {
        if (activeTab != HistoryTab.SONGS) {
            selection.clear()
        } else {
            selection.retainValid(validHistoryIds)
        }
    }

    BackHandler(enabled = selection.isActive) {
        selection.clear()
    }

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val listState = rememberLazyListState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        if (selection.isActive) {
            SelectionTopBar(
                selectedCount = selection.count,
                allSelected = uiState.entries.isNotEmpty() &&
                    uiState.entries.all { selection.isSelected(it.historyId) },
                onExitSelection = { selection.clear() },
                onToggleSelectAll = {
                    selection.toggleSelectAll(uiState.entries.map { it.historyId })
                },
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.compact, vertical = spacing.compact),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val backInteractionSource = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onNavigateBack,
                    interactionSource = backInteractionSource,
                    modifier = Modifier
                        .size(spacing.minTouchTarget)
                        .pressScale(backInteractionSource),
                ) {
                    Icon(
                        imageVector = VayuIcons.Back,
                        contentDescription = "Back",
                        tint = colors.primaryText,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(spacing.compact))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "History",
                        style = typography.sectionHeading,
                        color = colors.primaryText,
                        modifier = Modifier.semantics { heading() },
                    )
                    val subtitle = when (activeTab) {
                        HistoryTab.SONGS -> "${uiState.entries.size} recent plays"
                        HistoryTab.ALBUMS -> "${uiState.recentAlbums.size} recent albums"
                    }
                    Text(
                        text = subtitle,
                        style = typography.artistMetadata,
                        color = colors.secondaryText,
                    )
                }

                if (uiState.entries.isNotEmpty()) {
                    TextButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            tint = colors.accentText,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(spacing.iconGap))
                        Text(
                            text = "Clear history",
                            style = typography.supportingLabel,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accentText,
                        )
                    }
                }
            }
        }

        if (!selection.isActive && uiState.entries.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.iconGap),
                horizontalArrangement = Arrangement.spacedBy(spacing.compact),
            ) {
                HistoryTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    if (selected) {
                        Button(
                            onClick = { activeTab = tab },
                            shape = shapes.pill,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentContainer,
                                contentColor = colors.onAccentContainer,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = spacing.minTouchTarget)
                                .semantics { this.selected = true },
                        ) {
                            Text(tab.label, style = typography.trackTitle, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { activeTab = tab },
                            shape = shapes.pill,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = spacing.minTouchTarget)
                                .semantics { this.selected = false },
                        ) {
                            Text(tab.label, style = typography.trackTitle, color = colors.primaryText)
                        }
                    }
                }
            }
        }

        if (uiState.entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(
                        start = spacing.screenHorizontal,
                        end = spacing.screenHorizontal,
                        bottom = contentPadding.calculateBottomPadding(),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = shapes.artwork,
                        color = colors.secondarySurface,
                        modifier = Modifier.size(72.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = colors.secondaryText,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(spacing.section))
                    Text(
                        text = "No playback history yet",
                        style = typography.sectionHeading,
                        color = colors.primaryText,
                    )
                    Spacer(modifier = Modifier.height(spacing.compact))
                    Text(
                        text = "Tracks you listen to for at least 30 seconds or half their length will appear here.",
                        style = typography.body,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            val tracksList = remember(uiState.entries) { uiState.entries.map { it.track } }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    top = spacing.compact,
                    bottom = if (selection.isActive) spacing.component else contentPadding.calculateBottomPadding() + spacing.component,
                ),
            ) {
                if (activeTab == HistoryTab.SONGS) {
                    itemsIndexed(
                        items = uiState.entries,
                        key = { _, entry -> entry.historyId },
                        contentType = { _, _ -> "history_track" },
                    ) { index, entry ->
                        val track = entry.track
                        TrackRow(
                            track = track,
                            isCurrentTrack = track.mediaStoreId == uiState.activeTrackId,
                            selectionMode = selection.isActive,
                            isSelected = selection.isSelected(entry.historyId),
                            onClick = {
                                if (selection.isActive) {
                                    selection.toggle(entry.historyId)
                                } else {
                                    viewModel.playTracks(tracksList, index)
                                }
                            },
                            onLongClick = { selection.enter(entry.historyId) },
                            onMoreClick = { onOpenTrackOptions(track, tracksList) },
                        )
                    }
                } else {
                    items(
                        items = uiState.recentAlbums,
                        key = { it.albumSummary.albumKey },
                        contentType = { "history_album" },
                    ) { item ->
                        RecentAlbumRow(
                            entry = item,
                            onClick = { onOpenAlbum(item.albumSummary.albumKey) },
                        )
                    }
                }
            }

            if (selection.isActive) {
                val selectedTracks = uiState.entries
                    .filter { selection.isSelected(it.historyId) }
                    .map { it.track }
                    .distinctBy { it.mediaStoreId }
                val allFav = selectedTracks.isNotEmpty() && selectedTracks.all { it.mediaStoreId in favoriteIds }
                SelectionActionBar(
                    allSelectedFavorited = allFav,
                    onPlay = {
                        viewModel.playTracks(selectedTracks, 0)
                        selection.clear()
                    },
                    onPlayNext = {
                        viewModel.playNextTracks(selectedTracks)
                        selection.clear()
                    },
                    onAddToQueue = {
                        viewModel.addTracksToQueue(selectedTracks)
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
                    onDeleteFromDevice = {
                        onDeleteTracks(selectedTracks)
                        selection.clear()
                    },
                    modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding()),
                )
            }
        }
    }

    if (showClearDialog) {
        VayuDialog(
            title = stringResource(R.string.dialog_clear_history_title),
            body = stringResource(R.string.dialog_clear_history_body),
            confirmLabel = stringResource(R.string.action_clear),
            dismissLabel = stringResource(R.string.action_cancel),
            isDestructive = true,
            onDismissRequest = { showClearDialog = false },
            onConfirm = {
                showClearDialog = false
                viewModel.clearHistory()
            },
        )
    }
}

@Composable
private fun RecentAlbumRow(
    entry: RecentAlbumEntry,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val album = entry.albumSummary
    val relativeTime = remember(entry.lastPlayedAtMs) {
        DateUtils.getRelativeTimeSpanString(
            entry.lastPlayedAtMs,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE,
        ).toString()
    }

    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .pressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.compact),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArtworkBox(
            album = album,
            shape = shapes.thumbnail,
            maxDimensionPx = TrackArtworkRequest.THUMBNAIL_DIM_PX,
            modifier = Modifier.size(56.dp),
        )
        Spacer(modifier = Modifier.width(spacing.standard))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = album.title,
                style = typography.trackTitle,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${album.artist} · $relativeTime",
                style = typography.artistMetadata,
                color = colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
