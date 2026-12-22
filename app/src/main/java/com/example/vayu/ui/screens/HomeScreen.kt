@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.vayu.ui.screens

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.HomeSectionId
import com.example.vayu.core.model.Track
import com.example.vayu.playback.EmbeddedArtworkLoader
import com.example.vayu.playback.TrackArtworkRequest
import com.example.vayu.ui.components.EmptyFilteredLibraryContent
import com.example.vayu.ui.components.HOME_HERO_SCROLL_COLLAPSE_DISTANCE
import com.example.vayu.ui.components.HeroScrollMotion
import com.example.vayu.ui.components.HomeHero
import com.example.vayu.ui.components.HomeHeroSelection
import com.example.vayu.ui.components.HomeHeroTopHeader
import com.example.vayu.ui.components.LibraryActionPill
import com.example.vayu.ui.components.LibraryFilterIndicator
import com.example.vayu.ui.components.TrackArtworkBox
import com.example.vayu.ui.components.TrackRow
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    contentPadding: PaddingValues,
    onOpenSettings: () -> Unit,
    onOpenLibrarySettings: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenRecentlyAdded: () -> Unit,
    onOpenMostPlayed: () -> Unit,
    onOpenTrackOptions: (Track, List<Track>) -> Unit,
    modifier: Modifier = Modifier,
    dynamicArtworkEnabled: Boolean = true,
    embeddedArtworkLoader: EmbeddedArtworkLoader? = null,
    isHomeVisible: Boolean = true,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val motion = VayuThemeTokens.motion
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(isHomeVisible, motion.reducedMotion, lifecycleOwner) {
        if (!isHomeVisible) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.runHeroTicker(reducedMotion = motion.reducedMotion)
        }
    }

    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val collapseDistancePx = remember(density) {
        with(density) { HOME_HERO_SCROLL_COLLAPSE_DISTANCE.toPx() }
    }
    val heroScrollProgressState = remember(listState, collapseDistancePx) {
        derivedStateOf {
            HeroScrollMotion.computeProgress(
                firstVisibleItemIndex = listState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
                collapseDistancePx = collapseDistancePx,
            )
        }
    }
    val heroScrollProgressProvider: () -> Float = remember(heroScrollProgressState) {
        { heroScrollProgressState.value }
    }
    val hasHero = uiState.isLibraryLoaded && uiState.trackCount > 0
    val visibleSections = remember(uiState.homeLayout) {
        uiState.homeLayout.visibleSections()
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            bottom = contentPadding.calculateBottomPadding() + spacing.component,
        ),
    ) {
        if (!uiState.isLibraryLoaded) {
            item(key = "home_loading_header", contentType = "home_hero") {
                HomeHero(
                    selection = HomeHeroSelection(),
                    currentOrLastPlayedTrack = null,
                    isPlaying = false,
                    onCoverClick = { _, _ -> },
                    onPlayRandomClick = {},
                    onOpenSettings = onOpenSettings,
                )
            }
        } else if (!hasHero) {
            item(key = "home_empty_header", contentType = "home_hero") {
                HomeHero(
                    selection = HomeHeroSelection(),
                    currentOrLastPlayedTrack = null,
                    isPlaying = false,
                    onCoverClick = { _, _ -> },
                    onPlayRandomClick = {},
                    onOpenSettings = onOpenSettings,
                )
                Spacer(modifier = Modifier.height(spacing.standard))
            }

            if (uiState.bannerState.shouldShow) {
                item(key = "home_filter_indicator", contentType = "scope_banner") {
                    LibraryFilterIndicator(
                        bannerState = uiState.bannerState,
                        onClick = onOpenLibrarySettings,
                    )
                    Spacer(modifier = Modifier.height(spacing.standard))
                }
            }

            item(key = "home_empty", contentType = "empty_state") {
                if (uiState.bannerState.scopeConfig.isFilterActive && !uiState.syncState.isScanning) {
                    EmptyFilteredLibraryContent(
                        scopeConfig = uiState.bannerState.scopeConfig,
                        onChangeFolders = onOpenLibrarySettings,
                        onShowAllMusic = viewModel::showAllMusic,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = spacing.component),
                    )
                } else {
                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenHorizontal),
                    ) {
                        Column(
                            modifier = Modifier.padding(spacing.section),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (uiState.syncState.isScanning && !uiState.syncState.hasCompletedInitialSync) {
                                CircularProgressIndicator(
                                    color = colors.accent,
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.5.dp,
                                )
                                Spacer(modifier = Modifier.height(spacing.standard))
                                Text(
                                    text = "Scanning your library…",
                                    style = typography.trackTitle,
                                    color = colors.primaryText,
                                )
                            } else {
                                Icon(
                                    imageVector = VayuIcons.Tracks,
                                    contentDescription = null,
                                    tint = colors.secondaryText,
                                    modifier = Modifier.size(32.dp),
                                )
                                Spacer(modifier = Modifier.height(spacing.standard))
                                Text(
                                    text = "No music indexed yet",
                                    style = typography.trackTitle,
                                    color = colors.primaryText,
                                )
                                Spacer(modifier = Modifier.height(spacing.iconGap))
                                Text(
                                    text = "Scan your device to gather your FLAC, MP3, M4A, OGG, OPUS, and WAV collection.",
                                    style = typography.artistMetadata,
                                    color = colors.secondaryText,
                                )
                                Spacer(modifier = Modifier.height(spacing.component))
                                Button(
                                    onClick = viewModel::scanLibrary,
                                    shape = shapes.smallButton,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accent,
                                        contentColor = colors.onAccent,
                                    ),
                                    modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                                ) {
                                    Text("Scan library", style = typography.trackTitle)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val heroIsFirst = visibleSections.firstOrNull() == HomeSectionId.HERO

            if (!heroIsFirst) {
                item(key = "home_top_header", contentType = "header") {
                    HomeHeroTopHeader(
                        onOpenSettings = onOpenSettings,
                    )
                    Spacer(modifier = Modifier.height(spacing.standard))
                }
                if (uiState.bannerState.shouldShow) {
                    item(key = "home_filter_indicator", contentType = "scope_banner") {
                        LibraryFilterIndicator(
                            bannerState = uiState.bannerState,
                            onClick = onOpenLibrarySettings,
                        )
                        Spacer(modifier = Modifier.height(spacing.component))
                    }
                }
            }

            visibleSections.forEachIndexed { sectionIndex, sectionId ->
                val isLastSection = sectionIndex == visibleSections.lastIndex
                when (sectionId) {
                    HomeSectionId.HERO -> {
                        item(key = "home_hero", contentType = "home_hero") {
                            HomeHero(
                                selection = uiState.heroSelection,
                                currentOrLastPlayedTrack = uiState.currentOrLastPlayedTrack,
                                isPlaying = uiState.isPlaying,
                                onCoverClick = viewModel::onHeroCoverClick,
                                onPlayRandomClick = viewModel::onHeroPlayRandomClick,
                                onOpenSettings = onOpenSettings,
                                showTopHeader = heroIsFirst,
                                scrollProgress = if (heroIsFirst) heroScrollProgressProvider else { { 0f } },
                            )
                            if (!isLastSection) {
                                Spacer(
                                    modifier = Modifier.height(
                                        if (heroIsFirst) spacing.component else spacing.section,
                                    ),
                                )
                            }
                        }

                        if (heroIsFirst && uiState.bannerState.shouldShow) {
                            item(key = "home_filter_indicator", contentType = "scope_banner") {
                                LibraryFilterIndicator(
                                    bannerState = uiState.bannerState,
                                    onClick = onOpenLibrarySettings,
                                )
                                Spacer(modifier = Modifier.height(spacing.component))
                            }
                        }
                    }

                    HomeSectionId.QUICK_ACTIONS -> {
                        item(key = "home_pills_row", contentType = "home_pills_row") {
                            HomeActionPillsRow(
                                favoriteCount = uiState.favoriteCount,
                                onShuffleAll = viewModel::shuffleAll,
                                onOpenFavorites = onOpenFavorites,
                                onOpenHistory = onOpenHistory,
                                modifier = Modifier.padding(bottom = spacing.component),
                            )
                        }
                    }

                    HomeSectionId.RECENTLY_ADDED -> {
                        if (uiState.recentlyAddedTracks.isNotEmpty()) {
                            item(key = "home_recently_added_header", contentType = "section_header") {
                                HomeSectionHeader(
                                    title = stringResource(R.string.home_section_recently_added),
                                    actionLabel = stringResource(R.string.home_section_see_all),
                                    onActionClick = onOpenRecentlyAdded,
                                    useSeeAllIcon = true,
                                )
                                Spacer(modifier = Modifier.height(spacing.compact))
                            }

                            item(key = "home_recently_added_shelf", contentType = "recently_added_shelf") {
                                RecentlyAddedSongsShelf(
                                    tracks = uiState.recentlyAddedTracks,
                                    activeTrackId = uiState.activeTrackId,
                                    isPlaying = uiState.isPlaying,
                                    onPlayTrackAt = viewModel::playRecentlyAddedAt,
                                    onLongPressTrack = { track ->
                                        onOpenTrackOptions(track, uiState.recentlyAddedTracks)
                                    },
                                )
                                if (!isLastSection) {
                                    Spacer(modifier = Modifier.height(spacing.section))
                                }
                            }
                        }
                    }

                    HomeSectionId.ON_REPEAT -> {
                        if (uiState.onRepeatTracks.isNotEmpty()) {
                            item(key = "home_on_repeat_header", contentType = "section_header") {
                                HomeSectionHeader(
                                    title = stringResource(R.string.home_section_on_repeat),
                                    actionLabel = stringResource(R.string.home_section_see_all),
                                    onActionClick = onOpenMostPlayed,
                                    useSeeAllIcon = true,
                                )
                                Spacer(modifier = Modifier.height(spacing.compact))
                            }

                            itemsIndexed(
                                items = uiState.onRepeatTracks,
                                key = { _, track -> "on_repeat_${track.mediaStoreId}" },
                                contentType = { _, _ -> "on_repeat_track" },
                            ) { index, track ->
                                TrackRow(
                                    track = track,
                                    isCurrentTrack = track.mediaStoreId == uiState.activeTrackId,
                                    isPlaying = track.mediaStoreId == uiState.activeTrackId && uiState.isPlaying,
                                    onClick = { viewModel.playOnRepeatAt(index) },
                                    onMoreClick = { onOpenTrackOptions(track, uiState.mostPlayedTracks) },
                                    modifier = if (motion.reducedMotion) {
                                        Modifier
                                    } else {
                                        Modifier.animateItem(
                                            fadeInSpec = motion.shortFade(),
                                            placementSpec = motion.intOffsetSpring(),
                                            fadeOutSpec = motion.shortFade(),
                                        )
                                    },
                                )
                            }

                            if (!isLastSection) {
                                item(key = "home_on_repeat_spacer", contentType = "section_spacer") {
                                    Spacer(modifier = Modifier.height(spacing.section))
                                }
                            }
                        }
                    }

                    HomeSectionId.RECENTLY_PLAYED -> {
                        item(key = "home_recent_header", contentType = "section_header") {
                            HomeSectionHeader(
                                title = "Recently played",
                                actionLabel = "History",
                                onActionClick = onOpenHistory,
                            )
                            Spacer(modifier = Modifier.height(spacing.compact))
                        }

                        if (uiState.recentTracks.isEmpty()) {
                            item(key = "home_recent_empty", contentType = "empty_state") {
                                VayuColorText(
                                    text = "Tracks you listen to will appear here.",
                                    style = typography.body,
                                    color = { colors.secondaryText },
                                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                                )
                                if (!isLastSection) {
                                    Spacer(modifier = Modifier.height(spacing.section))
                                }
                            }
                        } else {
                            item(key = "home_recent_carousel", contentType = "recent_carousel") {
                                val recentCardTracks = remember(uiState.recentTracks) {
                                    uiState.recentTracks.take(6)
                                }
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
                                    horizontalArrangement = Arrangement.spacedBy(spacing.standard),
                                ) {
                                    itemsIndexed(
                                        items = recentCardTracks,
                                        key = { _, track -> "recent_card_${track.mediaStoreId}" },
                                        contentType = { _, _ -> "recent_card" },
                                    ) { index, track ->
                                        HomeTrackCard(
                                            track = track,
                                            isCurrent = track.mediaStoreId == uiState.activeTrackId,
                                            onClick = { viewModel.playRecentAt(index) },
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(spacing.component))
                            }

                            itemsIndexed(
                                items = uiState.recentTracks,
                                key = { _, track -> "recent_row_${track.mediaStoreId}" },
                                contentType = { _, _ -> "recent_track" },
                            ) { index, track ->
                                TrackRow(
                                    track = track,
                                    isCurrentTrack = track.mediaStoreId == uiState.activeTrackId,
                                    isPlaying = track.mediaStoreId == uiState.activeTrackId && uiState.isPlaying,
                                    onClick = { viewModel.playRecentAt(index) },
                                    onMoreClick = { onOpenTrackOptions(track, uiState.recentTracks) },
                                )
                            }

                            if (!isLastSection) {
                                item(key = "home_recent_spacer", contentType = "section_spacer") {
                                    Spacer(modifier = Modifier.height(spacing.section))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeActionPillsRow(
    favoriteCount: Int,
    onShuffleAll: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = VayuThemeTokens.spacing
    val favoritesLabel = if (favoriteCount > 0) "Favorites · $favoriteCount" else "Favorites"
    val favoritesDescription = if (favoriteCount == 1) {
        "Favorites, 1 track"
    } else {
        "Favorites, $favoriteCount tracks"
    }

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
        horizontalArrangement = Arrangement.spacedBy(spacing.compact),
    ) {
        item(key = "pill_shuffle_all", contentType = "home_pill") {
            LibraryActionPill(
                icon = Icons.Rounded.Shuffle,
                label = "Shuffle all",
                highlighted = true,
                onClick = onShuffleAll,
            )
        }
        item(key = "pill_favorites", contentType = "home_pill") {
            LibraryActionPill(
                icon = VayuIcons.Favorite,
                label = favoritesLabel,
                contentDescription = favoritesDescription,
                onClick = onOpenFavorites,
            )
        }
        item(key = "pill_history", contentType = "home_pill") {
            LibraryActionPill(
                icon = Icons.Rounded.History,
                label = "History",
                contentDescription = "History, songs and albums",
                onClick = onOpenHistory,
            )
        }
    }
}

@Composable
private fun HomeSectionHeader(
    title: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
    useSeeAllIcon: Boolean = false,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    val headingStyle = remember(typography.sectionHeading) {
        typography.sectionHeading.copy(
            fontSize = 20.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val actionStyle = remember(typography.supportingLabel) {
        typography.supportingLabel.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
    val actionInteractionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = spacing.screenHorizontal,
                end = if (useSeeAllIcon) spacing.compact else spacing.standard,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        VayuColorText(
            text = title,
            style = headingStyle,
            color = { colors.primaryText },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )

        if (useSeeAllIcon) {
            val seeAllDescription = remember(actionLabel, title) { "$actionLabel $title" }
            Box(
                modifier = Modifier
                    .size(spacing.minTouchTarget)
                    .pressScale(actionInteractionSource)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = actionInteractionSource,
                        indication = indication,
                        role = Role.Button,
                        onClick = onActionClick,
                    )
                    .semantics { contentDescription = seeAllDescription },
                contentAlignment = Alignment.Center,
            ) {
                VayuTintedIcon(
                    imageVector = VayuIcons.Menu,
                    contentDescription = null,
                    tint = { colors.accentText },
                    modifier = Modifier.size(22.dp),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .heightIn(min = spacing.minTouchTarget)
                    .pressScale(actionInteractionSource)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = actionInteractionSource,
                        indication = indication,
                        role = Role.Button,
                        onClick = onActionClick,
                    )
                    .padding(horizontal = spacing.compact),
                contentAlignment = Alignment.Center,
            ) {
                VayuColorText(
                    text = actionLabel,
                    style = actionStyle,
                    color = { colors.accentText },
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun RecentlyAddedSongsShelf(
    tracks: List<Track>,
    activeTrackId: Long?,
    isPlaying: Boolean,
    onPlayTrackAt: (Int) -> Unit,
    onLongPressTrack: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = VayuThemeTokens.spacing
    val density = LocalDensity.current
    val shelfState = rememberLazyListState()
    val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = shelfState)

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val cardWidth = (maxWidth * RECENTLY_ADDED_CARD_WIDTH_FRACTION)
            .coerceAtLeast(RECENTLY_ADDED_CARD_MIN_WIDTH)
        val coverMaxDimPx = remember(cardWidth, density) {
            with(density) {
                cardWidth.toPx().roundToInt()
                    .coerceIn(TrackArtworkRequest.THUMBNAIL_DIM_PX, TrackArtworkRequest.ALBUM_CARD_DIM_PX)
            }
        }

        LazyRow(
            state = shelfState,
            flingBehavior = snapFlingBehavior,
            contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
            horizontalArrangement = Arrangement.spacedBy(spacing.standard),
        ) {
            itemsIndexed(
                items = tracks,
                key = { _, track -> track.mediaStoreId },
                contentType = { _, _ -> "recently_added_song" },
            ) { index, track ->
                val isCurrent = track.mediaStoreId == activeTrackId
                RecentSongCard(
                    track = track,
                    isCurrent = isCurrent,
                    isPlaying = isCurrent && isPlaying,
                    cardWidth = cardWidth,
                    coverMaxDimPx = coverMaxDimPx,
                    onClick = { onPlayTrackAt(index) },
                    onLongClick = { onLongPressTrack(track) },
                )
            }
        }
    }
}

@Composable
private fun RecentSongCard(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    cardWidth: Dp,
    coverMaxDimPx: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    val titleStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val artistStyle = remember(typography.supportingLabel) {
        typography.supportingLabel.copy(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Normal,
        )
    }
    val cardDescription = remember(track.title, track.artist) {
        "${track.title}, ${track.artist}"
    }

    Column(
        modifier = Modifier
            .width(cardWidth)
            .pressScale(interactionSource)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = cardDescription
                if (isCurrent) {
                    stateDescription = if (isPlaying) "Playing" else "Current track"
                }
            },
    ) {
        TrackArtworkBox(
            track = track,
            fallbackSeed = track.album + track.artist,
            shape = ShelfCoverShape,
            largePlaceholder = true,
            maxDimensionPx = coverMaxDimPx,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
        )
        Spacer(modifier = Modifier.height(spacing.compact))
        VayuColorText(
            text = track.title,
            style = titleStyle,
            color = { if (isCurrent) colors.accentText else colors.primaryText },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        VayuColorText(
            text = track.artist,
            style = artistStyle,
            color = { colors.secondaryText },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HomeTrackCard(
    track: Track,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    val titleStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val artistStyle = remember(typography.supportingLabel) {
        typography.supportingLabel.copy(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    Column(
        modifier = Modifier
            .width(128.dp)
            .pressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {},
    ) {
        TrackArtworkBox(
            track = track,
            fallbackSeed = track.album + track.artist,
            shape = ShelfCoverShape,
            largePlaceholder = true,
            maxDimensionPx = TrackArtworkRequest.ALBUM_CARD_DIM_PX,
            modifier = Modifier.size(128.dp),
        )
        Spacer(modifier = Modifier.height(spacing.compact))
        VayuColorText(
            text = track.title,
            style = titleStyle,
            color = { if (isCurrent) colors.accentText else colors.primaryText },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        VayuColorText(
            text = track.artist,
            style = artistStyle,
            color = { colors.secondaryText },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val RECENTLY_ADDED_CARD_WIDTH_FRACTION = 0.39f
private val RECENTLY_ADDED_CARD_MIN_WIDTH = 112.dp
private val ShelfCoverShape = RoundedCornerShape(21.dp)
