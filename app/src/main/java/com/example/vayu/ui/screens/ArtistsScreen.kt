package com.example.vayu.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.ui.adaptive.LocalVayuAdaptiveLayout
import com.example.vayu.ui.components.ALPHABET_STRIP_END_INSET
import com.example.vayu.ui.components.ALPHABET_STRIP_ROW_EXTRA_END_PADDING
import com.example.vayu.ui.components.AlphabetScrollStrip
import com.example.vayu.ui.components.EmptyFilteredLibraryContent
import com.example.vayu.ui.components.LibraryCardGrid
import com.example.vayu.ui.components.LibraryEmptyContent
import com.example.vayu.ui.components.LibraryFilterIndicator
import com.example.vayu.ui.components.LibraryGridCard
import com.example.vayu.ui.components.LibraryLoadingSkeletonContent
import com.example.vayu.ui.components.TrackArtworkBox
import com.example.vayu.ui.components.rememberCollapsingHeaderConnection
import com.example.vayu.ui.components.rememberCollapsingHeaderState
import com.example.vayu.ui.navigation.SharedCoverType
import com.example.vayu.ui.navigation.buildSharedCoverKey
import com.example.vayu.ui.navigation.sharedCoverBounds

@Composable
fun ArtistsScreen(
    contentPadding: PaddingValues,
    isTabVisible: Boolean,
    onOpenArtist: (String) -> Unit,
    onOpenLibrarySettings: () -> Unit,
    modifier: Modifier = Modifier,
    enableSharedElement: Boolean = true,
    viewModel: ArtistsViewModel = hiltViewModel(),
) {
    LaunchedEffect(isTabVisible) {
        viewModel.setTabVisible(isTabVisible)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spacing = VayuThemeTokens.spacing
    val density = LocalDensity.current
    val adaptive = LocalVayuAdaptiveLayout.current
    val enableSharedCover = enableSharedElement && !adaptive.useTwoPaneMasterDetail
    val gridState = rememberLazyGridState()
    val showAlphabetStrip = uiState.alphabetIndex.isAvailable
    val stripExtraEndPadding = if (showAlphabetStrip) ALPHABET_STRIP_ROW_EXTRA_END_PADDING else 0.dp

    val headerState = rememberCollapsingHeaderState()
    val headerConnection = rememberCollapsingHeaderConnection(
        headerState = headerState,
        enabled = uiState.artists.isNotEmpty(),
        topScrollOffsetPx = {
            if (gridState.firstVisibleItemIndex == 0) gridState.firstVisibleItemScrollOffset else null
        },
    )
    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val statusBarTopPx = with(density) { statusBarTopDp.toPx() }
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val topChromeDp = statusBarTopDp + with(density) { headerHeightPx.toDp() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(headerConnection),
    ) {
        if (uiState.artists.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topChromeDp),
            ) {
                LibraryFilterIndicator(
                    bannerState = uiState.bannerState,
                    onClick = onOpenLibrarySettings,
                )
                if (uiState.bannerState.scopeConfig.isFilterActive && !uiState.syncState.isScanning) {
                    EmptyFilteredLibraryContent(
                        scopeConfig = uiState.bannerState.scopeConfig,
                        onChangeFolders = onOpenLibrarySettings,
                        onShowAllMusic = viewModel::showAllMusic,
                        bottomPadding = contentPadding.calculateBottomPadding(),
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (uiState.syncState.isScanning) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = contentPadding.calculateBottomPadding()),
                    ) {
                        LibraryLoadingSkeletonContent()
                    }
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = maxHeight)
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = contentPadding.calculateBottomPadding()),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            LibraryEmptyContent(onScanClick = viewModel::scanLibrary)
                        }
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                LibraryCardGrid(
                    items = uiState.artists,
                    key = { it.artistKey },
                    contentType = { "artist" },
                    contentPadding = contentPadding,
                    gridState = gridState,
                    extraEndPadding = stripExtraEndPadding,
                    topContentPadding = topChromeDp + spacing.standard,
                    topEdgeInsetPx = { statusBarTopPx + headerState.visibleHeightPx },
                ) { artist, coverMaxDimPx ->
                    val onCardClick = remember(artist.name, onOpenArtist) {
                        { onOpenArtist(artist.name) }
                    }
                    val albumLabel = if (artist.albumCount == 1) "1 album" else "${artist.albumCount} albums"
                    val songLabel = if (artist.songCount == 1) "1 song" else "${artist.songCount} songs"
                    val subtitle = "$albumLabel · $songLabel"

                    val sharedCoverKey = remember(enableSharedCover, artist.artistKey) {
                        if (enableSharedCover) {
                            buildSharedCoverKey(SharedCoverType.ARTIST, artist.artistKey)
                        } else {
                            null
                        }
                    }

                    LibraryGridCard(
                        title = artist.name,
                        subtitle = subtitle,
                        onClick = onCardClick,
                        modifier = Modifier.testTag("artist_card"),
                    ) { coverShape, artModifier ->
                        TrackArtworkBox(
                            track = artist.representativeTrack,
                            fallbackSeed = artist.name,
                            shape = coverShape,
                            largePlaceholder = true,
                            maxDimensionPx = coverMaxDimPx,
                            sharedCoverKey = sharedCoverKey,
                            modifier = artModifier.sharedCoverBounds(
                                sharedKey = sharedCoverKey,
                                shape = coverShape,
                                zIndexInOverlay = 0f,
                            ),
                        )
                    }
                }

                if (showAlphabetStrip) {
                    AlphabetScrollStrip(
                        alphabetIndex = uiState.alphabetIndex,
                        gridState = gridState,
                        headerItemCount = 0,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(
                                end = ALPHABET_STRIP_END_INSET,
                                top = topChromeDp + spacing.standard,
                                bottom = contentPadding.calculateBottomPadding() + spacing.component,
                            ),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = statusBarTopDp)
                .clipToBounds(),
        ) {
            ArtistsHeader(
                artistCount = uiState.artists.size,
                isScanningAndEmpty = uiState.syncState.isScanning && uiState.artists.isEmpty(),
                modifier = Modifier
                    .graphicsLayer { translationY = headerState.offsetPx }
                    .onSizeChanged { size ->
                        if (headerHeightPx != size.height) {
                            headerHeightPx = size.height
                        }
                        headerState.updateHeight(size.height.toFloat())
                    },
            )
        }
    }
}

@Composable
private fun ArtistsHeader(
    artistCount: Int,
    isScanningAndEmpty: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    val titleStyle = remember(typography.screenTitle) {
        typography.screenTitle.copy(
            fontSize = 32.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.05).em,
        )
    }
    val subtitleStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
        )
    }
    val countLabel = if (artistCount == 1) "1 artist" else "$artistCount artists"

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .padding(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = spacing.component,
                bottom = spacing.compact,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            VayuColorText(
                text = "Artists",
                style = titleStyle,
                color = { colors.primaryText },
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(2.dp))
            VayuColorText(
                text = if (isScanningAndEmpty) "Scanning library…" else countLabel,
                style = subtitleStyle,
                color = { colors.secondaryText },
                modifier = Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                },
            )
        }
    }
}
