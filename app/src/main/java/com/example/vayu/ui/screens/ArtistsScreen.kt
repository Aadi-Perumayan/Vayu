package com.example.vayu.ui.screens

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.core.designsystem.LocalVayuDockOverlayMetrics
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.verticalEdgeFade
import com.example.vayu.core.model.ArtistSummary
import com.example.vayu.playback.TrackArtworkRequest
import com.example.vayu.ui.components.ALPHABET_STRIP_END_INSET
import com.example.vayu.ui.components.ALPHABET_STRIP_ROW_EXTRA_END_PADDING
import com.example.vayu.ui.components.AlphabetScrollStrip
import com.example.vayu.ui.components.EmptyFilteredLibraryContent
import com.example.vayu.ui.components.LibraryEmptyContent
import com.example.vayu.ui.components.LibraryFilterIndicator
import com.example.vayu.ui.components.LibraryLoadingSkeletonContent
import com.example.vayu.ui.components.TrackArtworkBox

@Composable
fun ArtistsScreen(
    contentPadding: PaddingValues,
    isTabVisible: Boolean,
    onOpenArtist: (String) -> Unit,
    onOpenLibrarySettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ArtistsViewModel = hiltViewModel(),
) {
    LaunchedEffect(isTabVisible) {
        viewModel.setTabVisible(isTabVisible)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spacing = VayuThemeTokens.spacing
    val dockOverlayMetrics = LocalVayuDockOverlayMetrics.current
    val listState = rememberLazyListState()
    val showAlphabetStrip = uiState.alphabetIndex.isAvailable
    val stripExtraEndPadding = if (showAlphabetStrip) ALPHABET_STRIP_ROW_EXTRA_END_PADDING else 0.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        ArtistsHeader(
            artistCount = uiState.artists.size,
            isScanningAndEmpty = uiState.syncState.isScanning && uiState.artists.isEmpty(),
        )

        LibraryFilterIndicator(
            bannerState = uiState.bannerState,
            onClick = onOpenLibrarySettings,
        )

        if (uiState.artists.isEmpty()) {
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
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalEdgeFade(
                            listState = listState,
                            bottomEdgeInsetPx = { dockOverlayMetrics.bottomLineInsetPx(isTabScreen = true) },
                        ),
                    contentPadding = PaddingValues(
                        start = spacing.screenHorizontal,
                        end = spacing.screenHorizontal + stripExtraEndPadding,
                        top = spacing.standard,
                        bottom = contentPadding.calculateBottomPadding() + spacing.component,
                    ),
                    verticalArrangement = Arrangement.spacedBy(spacing.compact),
                ) {
                    items(
                        items = uiState.artists,
                        key = { it.artistKey },
                        contentType = { "artist" },
                    ) { artist ->
                        val onRowClick = remember(artist.name, onOpenArtist) {
                            { onOpenArtist(artist.name) }
                        }
                        ArtistPillRow(
                            artist = artist,
                            onClick = onRowClick,
                        )
                    }
                }

                if (showAlphabetStrip) {
                    AlphabetScrollStrip(
                        alphabetIndex = uiState.alphabetIndex,
                        listState = listState,
                        headerItemCount = 0,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(
                                end = ALPHABET_STRIP_END_INSET,
                                top = spacing.standard,
                                bottom = contentPadding.calculateBottomPadding() + spacing.component,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistsHeader(
    artistCount: Int,
    isScanningAndEmpty: Boolean,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = spacing.standard,
                bottom = spacing.compact,
            ),
    ) {
        Text(
            text = "Artists",
            style = typography.screenTitle,
            color = colors.primaryText,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(modifier = Modifier.height(2.dp))
        val subtitle = when {
            isScanningAndEmpty -> "Scanning..."
            artistCount == 1 -> "1 artist"
            else -> "$artistCount artists"
        }
        Text(
            text = subtitle,
            style = typography.artistMetadata,
            color = colors.secondaryText,
        )
    }
}

private val ArtistPillShape = RoundedCornerShape(32.dp)
private val ArtistPillRadius = 32.dp
private val ArtistRowMinHeight = 64.dp
private val ArtistCoverSize = 52.dp

@Composable
private fun ArtistPillRow(
    artist: ArtistSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }

    val albumLabel = if (artist.albumCount == 1) "1 album" else "${artist.albumCount} albums"
    val songLabel = if (artist.songCount == 1) "1 song" else "${artist.songCount} songs"
    val subtitle = "$albumLabel · $songLabel"

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ArtistRowMinHeight)
            .pressScale(interactionSource)
            .clip(ArtistPillShape)
            .drawWithCache {
                val radiusPx = ArtistPillRadius.toPx()
                val corner = CornerRadius(radiusPx, radiusPx)
                val borderWidthPx = 1.dp.toPx()
                val halfBorder = borderWidthPx * 0.5f
                onDrawBehind {
                    drawRoundRect(
                        color = colors.glassSurface,
                        cornerRadius = corner,
                    )
                    drawRoundRect(
                        color = colors.border,
                        topLeft = Offset(halfBorder, halfBorder),
                        size = Size(size.width - borderWidthPx, size.height - borderWidthPx),
                        cornerRadius = corner,
                        style = Stroke(width = borderWidthPx),
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackArtworkBox(
            track = artist.representativeTrack,
            fallbackSeed = artist.name,
            contentDescription = null,
            shape = CircleShape,
            maxDimensionPx = TrackArtworkRequest.THUMBNAIL_DIM_PX,
            modifier = Modifier.size(ArtistCoverSize),
        )

        Spacer(modifier = Modifier.width(spacing.standard))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            VayuColorText(
                text = artist.name,
                style = typography.trackTitle.copy(fontWeight = FontWeight.Bold),
                color = { colors.primaryText },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            VayuColorText(
                text = subtitle,
                style = typography.artistMetadata,
                color = { colors.secondaryText },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
