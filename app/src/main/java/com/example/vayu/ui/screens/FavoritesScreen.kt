package com.example.vayu.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.Track
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.playback.PlaybackController
import com.example.vayu.ui.components.SelectionActionBar
import com.example.vayu.ui.components.SelectionTopBar
import com.example.vayu.ui.components.TrackRow
import com.example.vayu.ui.components.rememberTrackSelectionState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class FavoritesUiState(
    val tracks: List<Track> = emptyList(),
    val activeTrackId: Long? = null,
)

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    libraryRepository: LibraryRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    val uiState: StateFlow<FavoritesUiState> = combine(
        libraryRepository.observeFavoriteTracks(),
        playbackController.uiState.map { it.currentTrack?.mediaStoreId }.distinctUntilChanged(),
    ) { tracks, activeTrackId ->
        FavoritesUiState(
            tracks = tracks,
            activeTrackId = activeTrackId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FavoritesUiState(),
    )

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) {
        playbackController.playTracks(tracks, startIndex)
    }

    fun shuffleTracks(tracks: List<Track>) {
        playbackController.playShuffled(tracks)
    }

    fun playNextTracks(tracks: List<Track>) {
        playbackController.playNextTracks(tracks)
    }

    fun addTracksToQueue(tracks: List<Track>) {
        playbackController.addTracksToQueue(tracks)
    }
}

@Composable
fun FavoritesScreen(
    contentPadding: PaddingValues,
    favoriteIds: Set<Long>,
    onNavigateBack: () -> Unit,
    onOpenTrackOptions: (Track, List<Track>) -> Unit,
    onAddTracksToPlaylist: (List<Track>) -> Unit,
    onSetFavorites: (List<Track>, Boolean) -> Unit,
    onDeleteTracks: (List<Track>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FavoritesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selection = rememberTrackSelectionState()

    val validIds = remember(uiState.tracks) {
        uiState.tracks.map { it.mediaStoreId }.toSet()
    }
    LaunchedEffect(validIds) {
        selection.retainValid(validIds)
    }

    BackHandler(enabled = selection.isActive) {
        selection.clear()
    }

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        if (selection.isActive) {
            SelectionTopBar(
                selectedCount = selection.count,
                allSelected = uiState.tracks.isNotEmpty() &&
                    uiState.tracks.all { selection.isSelected(it.mediaStoreId) },
                onExitSelection = { selection.clear() },
                onToggleSelectAll = {
                    selection.toggleSelectAll(uiState.tracks.map { it.mediaStoreId })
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
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.primaryText,
                    )
                }
                Spacer(modifier = Modifier.width(spacing.compact))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Favorites",
                        style = typography.sectionHeading,
                        color = colors.primaryText,
                        modifier = Modifier.semantics { heading() },
                    )
                    val countText = if (uiState.tracks.size == 1) "1 track" else "${uiState.tracks.size} tracks"
                    Text(
                        text = countText,
                        style = typography.artistMetadata,
                        color = colors.secondaryText,
                    )
                }
            }
        }

        if (uiState.tracks.isEmpty()) {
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
                                imageVector = Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = colors.secondaryText,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(spacing.section))
                    Text(
                        text = "No favorites yet",
                        style = typography.sectionHeading,
                        color = colors.primaryText,
                    )
                    Spacer(modifier = Modifier.height(spacing.compact))
                    Text(
                        text = "Tap the heart on Now Playing or in any track menu to keep your favorites close.",
                        style = typography.body,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            val listState = rememberLazyListState()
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
                if (!selection.isActive) {
                    item(key = "favorites_actions") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.compact),
                            horizontalArrangement = Arrangement.spacedBy(spacing.standard),
                        ) {
                            Button(
                                onClick = { viewModel.playTracks(uiState.tracks, 0) },
                                shape = shapes.smallButton,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = colors.onAccent,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = spacing.minTouchTarget),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(spacing.compact))
                                Text("Play all", style = typography.trackTitle)
                            }
                            OutlinedButton(
                                onClick = { viewModel.shuffleTracks(uiState.tracks) },
                                shape = shapes.smallButton,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = spacing.minTouchTarget),
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = colors.primaryText, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(spacing.compact))
                                Text("Shuffle", style = typography.trackTitle, color = colors.primaryText)
                            }
                        }
                        Spacer(modifier = Modifier.height(spacing.compact))
                    }
                }

                itemsIndexed(
                    items = uiState.tracks,
                    key = { _, track -> track.mediaStoreId },
                    contentType = { _, _ -> "track" },
                ) { index, track ->
                    TrackRow(
                        track = track,
                        isCurrentTrack = track.mediaStoreId == uiState.activeTrackId,
                        selectionMode = selection.isActive,
                        isSelected = selection.isSelected(track.mediaStoreId),
                        onClick = {
                            if (selection.isActive) {
                                selection.toggle(track.mediaStoreId)
                            } else {
                                viewModel.playTracks(uiState.tracks, index)
                            }
                        },
                        onLongClick = { selection.enter(track.mediaStoreId) },
                        onMoreClick = { onOpenTrackOptions(track, uiState.tracks) },
                    )
                }
            }

            if (selection.isActive) {
                val selectedTracks = uiState.tracks.filter { selection.isSelected(it.mediaStoreId) }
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
}
