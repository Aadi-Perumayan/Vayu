package com.example.vayu.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.vayu.R
import com.example.vayu.core.designsystem.LocalSurfaceStyle
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.resolveControlSurfaceFill
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.model.Track
import com.example.vayu.playback.TrackArtworkRequest
import com.example.vayu.ui.navigation.SharedCoverMemoryKeyRegistry
import com.example.vayu.ui.navigation.sharedCoverBounds
import java.io.File

@Immutable
sealed interface DetailHeroImageSource {
    data class Album(
        val tracks: List<Track>,
    ) : DetailHeroImageSource

    data class PlaylistOrSmartList(
        val playlistId: Long,
        val customCoverPath: String?,
        val updatedAtMs: Long,
        val tracks: List<Track>,
    ) : DetailHeroImageSource
}

internal sealed interface HeroCollagePlan {
    data object None : HeroCollagePlan
    data class Single(val track: Track) : HeroCollagePlan
    data class Grid2x2(val tiles: List<Track>) : HeroCollagePlan
}

internal fun trackHeroArtworkKey(track: Track): String = when {
    track.albumId > 0L -> "album_${track.albumId}"
    !track.albumArtUri.isNullOrBlank() -> "uri_${track.albumArtUri}"
    else -> "track_${track.mediaStoreId}"
}

internal fun selectHeroCollage(
    tracks: List<Track>,
    artworkKeyOf: (Track) -> String? = ::trackHeroArtworkKey,
): HeroCollagePlan {
    val distinctTracks = ArrayList<Track>(4)
    val seenKeys = HashSet<String>(4)
    for (track in tracks) {
        val key = artworkKeyOf(track) ?: continue
        if (seenKeys.add(key)) {
            distinctTracks.add(track)
            if (distinctTracks.size == 4) break
        }
    }
    return when (distinctTracks.size) {
        0 -> HeroCollagePlan.None
        1 -> HeroCollagePlan.Single(distinctTracks[0])
        else -> HeroCollagePlan.Grid2x2(
            List(4) { index -> distinctTracks[index % distinctTracks.size] },
        )
    }
}

internal fun resolveHeroTitleSizeSp(
    title: String,
    longTitleSizeSp: Int = 30,
): Int {
    val length = title.trim().length
    return when {
        length <= 18 -> 44
        length <= 36 -> 36
        else -> longTitleSizeSp
    }
}

internal fun resolveDetailHeroTitleSizeSp(title: String): Int =
    resolveHeroTitleSizeSp(title = title, longTitleSizeSp = 30)

internal fun resolveHomeHeroTitleSizeSp(title: String): Int =
    resolveHeroTitleSizeSp(title = title, longTitleSizeSp = 32)

@Composable
fun DetailHero(
    badgeLabel: String,
    title: String,
    subtitle: String,
    imageSource: DetailHeroImageSource,
    modifier: Modifier = Modifier,
    onSubtitleClick: (() -> Unit)? = null,
    sharedCoverKey: String? = null,
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val minHeight = HERO_MIN_HEIGHT + statusBarTop
    val topButtonClearance = statusBarTop + HERO_TOP_CLEARANCE

    val titleSizeSp = remember(title) { resolveDetailHeroTitleSizeSp(title) }
    val titleLineHeightSp = remember(titleSizeSp) {
        when (titleSizeSp) {
            44 -> 48
            36 -> 40
            else -> 34
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(DetailHeroShape),
    ) {
        DetailHeroBackground(
            imageSource = imageSource,
            sharedCoverKey = sharedCoverKey,
            modifier = Modifier
                .matchParentSize()
                .sharedCoverBounds(
                    sharedKey = sharedCoverKey,
                    shape = DetailHeroShape,
                    zIndexInOverlay = 0f,
                ),
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    drawRect(brush = HeroGradientBrush)
                },
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(
                    start = HERO_HORIZONTAL_PADDING,
                    end = HERO_HORIZONTAL_PADDING,
                    top = topButtonClearance,
                    bottom = HERO_BOTTOM_PADDING,
                ),
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(HeroPillBackgroundColor)
                    .border(
                        width = 1.dp,
                        color = HeroPillBorderColor,
                        shape = CircleShape,
                    )
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = badgeLabel.uppercase(),
                    color = HeroCreamColor,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.08.em,
                    maxLines = 1,
                    softWrap = false,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                color = HeroCreamColor,
                fontSize = titleSizeSp.sp,
                lineHeight = titleLineHeightSp.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.03).em,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )

            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    color = HeroSubtitleCreamColor,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (onSubtitleClick != null) {
                        Modifier.clickable(
                            role = Role.Button,
                            onClick = onSubtitleClick,
                        )
                    } else {
                        Modifier
                    },
                )
            }
        }
    }
}

@Composable
private fun DetailHeroBackground(
    imageSource: DetailHeroImageSource,
    modifier: Modifier = Modifier,
    sharedCoverKey: String? = null,
) {
    val colors = VayuThemeTokens.colors
    val context = LocalContext.current
    val density = LocalDensity.current

    val heroMaxDimPx = remember(density) {
        with(density) {
            360.dp.roundToPx().coerceIn(512, TrackArtworkRequest.FULL_ART_DIM_PX)
        }
    }
    val collageTileDimPx = remember(heroMaxDimPx) {
        (heroMaxDimPx / 2).coerceIn(256, 512)
    }

    Box(
        modifier = modifier.drawBehind {
            drawRect(colors.secondarySurface)
        },
        contentAlignment = Alignment.Center,
    ) {
        when (imageSource) {
            is DetailHeroImageSource.Album -> {
                val resetKey = remember(imageSource.tracks) {
                    imageSource.tracks.take(8).map { it.mediaStoreId to it.albumId }
                }
                var failedKeys by remember(resetKey) { mutableStateOf(emptySet<String>()) }
                val activeTrack = remember(imageSource.tracks, failedKeys) {
                    imageSource.tracks.firstOrNull { track ->
                        trackHeroArtworkKey(track) !in failedKeys
                    }
                }
                if (activeTrack == null) {
                    HeroFallbackMusicGlyph()
                } else {
                    val artworkKey = remember(activeTrack) { trackHeroArtworkKey(activeTrack) }
                    val contentSignature = "${activeTrack.mediaStoreId}_${activeTrack.dateModifiedSec}"
                    val placeholderKey = remember(sharedCoverKey, contentSignature) {
                        SharedCoverMemoryKeyRegistry.get(sharedCoverKey, contentSignature)
                    }
                    val request = remember(
                        context,
                        activeTrack.mediaStoreId,
                        activeTrack.dateModifiedSec,
                        activeTrack.albumArtUri,
                        activeTrack.contentUri,
                        activeTrack.format,
                        heroMaxDimPx,
                        placeholderKey,
                    ) {
                        buildTrackHeroRequest(
                            context = context,
                            track = activeTrack,
                            maxDimensionPx = heroMaxDimPx,
                            placeholderMemoryCacheKey = placeholderKey,
                        )
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        onError = { failedKeys = failedKeys + artworkKey },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            is DetailHeroImageSource.PlaylistOrSmartList -> {
                val customPath = imageSource.customCoverPath
                val customFile = remember(customPath) {
                    customPath?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
                }
                var customLoadFailed by remember(customFile?.absolutePath, imageSource.updatedAtMs) {
                    mutableStateOf(false)
                }

                if (customFile != null && !customLoadFailed) {
                    val playlistSignature = "playlist_${imageSource.playlistId}_${imageSource.updatedAtMs}"
                    val placeholderKey = remember(sharedCoverKey, playlistSignature) {
                        SharedCoverMemoryKeyRegistry.get(sharedCoverKey, playlistSignature)
                    }
                    val fileRequest = remember(
                        context,
                        imageSource.playlistId,
                        customFile.absolutePath,
                        imageSource.updatedAtMs,
                        heroMaxDimPx,
                        placeholderKey,
                    ) {
                        ImageRequest.Builder(context)
                            .data(customFile)
                            .memoryCacheKey(
                                "hero_playlist_${imageSource.playlistId}_${customFile.absolutePath}_${imageSource.updatedAtMs}_$heroMaxDimPx",
                            )
                            .placeholderMemoryCacheKey(placeholderKey)
                            .size(heroMaxDimPx)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = fileRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        onError = { customLoadFailed = true },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    val tracksResetKey = remember(imageSource.playlistId, imageSource.tracks) {
                        imageSource.playlistId to imageSource.tracks.map { it.mediaStoreId to it.albumId }
                    }
                    var failedKeys by remember(tracksResetKey) { mutableStateOf(emptySet<String>()) }
                    val plan = remember(imageSource.tracks, failedKeys) {
                        selectHeroCollage(imageSource.tracks) { track ->
                            val key = trackHeroArtworkKey(track)
                            if (key in failedKeys) null else key
                        }
                    }

                    when (plan) {
                        HeroCollagePlan.None -> HeroFallbackMusicGlyph()
                        is HeroCollagePlan.Single -> {
                            val track = plan.track
                            val artworkKey = remember(track) { trackHeroArtworkKey(track) }
                            val contentSignature = if (imageSource.playlistId < 0L) {
                                "${track.mediaStoreId}_${track.dateModifiedSec}"
                            } else {
                                "playlist_${imageSource.playlistId}_${imageSource.updatedAtMs}"
                            }
                            val placeholderKey = remember(sharedCoverKey, contentSignature) {
                                SharedCoverMemoryKeyRegistry.get(sharedCoverKey, contentSignature)
                            }
                            val request = remember(
                                context,
                                track.mediaStoreId,
                                track.dateModifiedSec,
                                track.albumArtUri,
                                track.contentUri,
                                track.format,
                                heroMaxDimPx,
                                placeholderKey,
                            ) {
                                buildTrackHeroRequest(
                                    context = context,
                                    track = track,
                                    maxDimensionPx = heroMaxDimPx,
                                    placeholderMemoryCacheKey = placeholderKey,
                                )
                            }
                            AsyncImage(
                                model = request,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                onError = { failedKeys = failedKeys + artworkKey },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        is HeroCollagePlan.Grid2x2 -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                for (rowIndex in 0..1) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                    ) {
                                        for (colIndex in 0..1) {
                                            val tileTrack = plan.tiles[rowIndex * 2 + colIndex]
                                            val tileKey = remember(tileTrack) { trackHeroArtworkKey(tileTrack) }
                                            val tileRequest = remember(
                                                context,
                                                tileTrack.mediaStoreId,
                                                tileTrack.dateModifiedSec,
                                                tileTrack.albumArtUri,
                                                tileTrack.contentUri,
                                                tileTrack.format,
                                                collageTileDimPx,
                                            ) {
                                                buildTrackHeroRequest(
                                                    context = context,
                                                    track = tileTrack,
                                                    maxDimensionPx = collageTileDimPx,
                                                )
                                            }
                                            AsyncImage(
                                                model = tileRequest,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                onError = { failedKeys = failedKeys + tileKey },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight(),
                                            )
                                        }
                                    }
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
private fun HeroFallbackMusicGlyph() {
    val colors = VayuThemeTokens.colors
    VayuTintedIcon(
        imageVector = VayuIcons.Tracks,
        contentDescription = null,
        tint = { colors.primaryText.copy(alpha = 0.45f) },
        modifier = Modifier.size(64.dp),
    )
}

internal fun buildTrackHeroRequest(
    context: android.content.Context,
    track: Track,
    maxDimensionPx: Int,
    placeholderMemoryCacheKey: MemoryCache.Key? = null,
): ImageRequest {
    val data = TrackArtworkRequest(
        mediaStoreId = track.mediaStoreId,
        dateModifiedSec = track.dateModifiedSec,
        albumArtUri = track.albumArtUri,
        contentUri = track.contentUri,
        format = track.format,
        relativePath = track.relativePath,
        displayName = track.displayName,
        maxDimensionPx = maxDimensionPx,
    )
    return ImageRequest.Builder(context)
        .data(data)
        .size(maxDimensionPx)
        .placeholderMemoryCacheKey(placeholderMemoryCacheKey)
        .crossfade(false)
        .build()
}

@Composable
fun DetailFloatingTopBar(
    title: String,
    showCompactBar: Boolean,
    showBackButton: Boolean,
    onBackClick: () -> Unit,
    moreContentDescription: String,
    showMoreButton: Boolean,
    modifier: Modifier = Modifier,
    useThemeSurfaceButtons: Boolean = false,
    isReorderMode: Boolean = false,
    onDoneReorder: (() -> Unit)? = null,
    menuExpanded: Boolean = false,
    onOpenMenu: () -> Unit = {},
    onDismissMenu: () -> Unit = {},
    menuContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val motion = VayuThemeTokens.motion

    val compactTitleStyle = remember(typography.sectionHeading) {
        typography.sectionHeading.copy(
            fontSize = 18.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
        )
    }

    val enterTransition = remember(motion.reducedMotion) {
        if (motion.reducedMotion) {
            EnterTransition.None
        } else {
            fadeIn(animationSpec = tween(durationMillis = COMPACT_BAR_FADE_MS))
        }
    }
    val exitTransition = remember(motion.reducedMotion) {
        if (motion.reducedMotion) {
            ExitTransition.None
        } else {
            fadeOut(animationSpec = tween(durationMillis = COMPACT_BAR_FADE_MS))
        }
    }

    val titleStartPadding = if (showBackButton) 12.dp + 48.dp + 8.dp else 20.dp
    val titleEndPadding = when {
        isReorderMode -> 12.dp + 92.dp + 8.dp
        showMoreButton -> 12.dp + 48.dp + 8.dp
        else -> 20.dp
    }

    Box(modifier = modifier.fillMaxWidth()) {
        AnimatedVisibility(
            visible = showCompactBar,
            enter = enterTransition,
            exit = exitTransition,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        drawRect(colors.primarySurface.copy(alpha = COMPACT_BAR_ALPHA))
                    }
                    .statusBarsPadding()
                    .padding(
                        start = titleStartPadding,
                        end = titleEndPadding,
                        top = 12.dp,
                        bottom = 12.dp,
                    )
                    .heightIn(min = 48.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                VayuColorText(
                    text = title,
                    style = compactTitleStyle,
                    color = { colors.primaryText },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (showBackButton) {
                HeroCircleIconButton(
                    icon = VayuIcons.Back,
                    contentDescription = stringResource(R.string.detail_action_back),
                    onClick = onBackClick,
                    useThemeSurface = useThemeSurfaceButtons,
                )
            } else {
                Spacer(modifier = Modifier.size(0.dp))
            }

            if (isReorderMode && onDoneReorder != null) {
                HeroDonePillButton(onClick = onDoneReorder)
            } else if (showMoreButton) {
                Box {
                    HeroCircleIconButton(
                        icon = VayuIcons.More,
                        contentDescription = moreContentDescription,
                        onClick = onOpenMenu,
                        useThemeSurface = useThemeSurfaceButtons,
                    )
                    if (menuContent != null) {
                        val surfaceStyle = LocalSurfaceStyle.current
                        val shapes = VayuThemeTokens.shapes
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = onDismissMenu,
                            containerColor = colors.primarySurface,
                            shape = shapes.smallCard,
                            tonalElevation = 0.dp,
                            shadowElevation = if (surfaceStyle == SurfaceStyle.FLAT) 0.dp else 3.dp,
                            border = if (surfaceStyle == SurfaceStyle.FLAT) BorderStroke(1.dp, colors.border) else null,
                            content = menuContent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useThemeSurface: Boolean = false,
) {
    val colors = VayuThemeTokens.colors
    val surfaceStyle = LocalSurfaceStyle.current
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val buttonFill = resolveControlSurfaceFill(
        colors = colors,
        surfaceStyle = surfaceStyle,
        glassFill = if (useThemeSurface) colors.glassSurface else HeroFloatingButtonBgColor,
        immersiveDark = !useThemeSurface,
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .pressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .indication(interactionSource, indication)
                .drawBehind {
                    drawCircle(buttonFill)
                    if (useThemeSurface || surfaceStyle == SurfaceStyle.FLAT) {
                        drawCircle(
                            color = colors.border,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = 1.dp.toPx().coerceAtLeast(1f),
                            ),
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (useThemeSurface) {
                VayuTintedIcon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = { colors.primaryText },
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = HeroCreamColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun HeroDonePillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val label = stringResource(R.string.detail_action_done)

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {},
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .clip(CircleShape)
                .indication(interactionSource, indication)
                .drawBehind {
                    drawRect(HeroFloatingButtonBgColor)
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = VayuIcons.Check,
                contentDescription = null,
                tint = HeroCreamColor,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                color = HeroCreamColor,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun DetailPlayShuffleRow(
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val spacing = VayuThemeTokens.spacing
    val gapPx = with(LocalDensity.current) { spacing.compact.roundToPx() }

    Layout(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenHorizontal),
        content = {
            LibraryPlayPausePill(
                isPlaying = false,
                enabled = enabled,
                onClick = onPlayAll,
            )
            LibraryShufflePill(
                enabled = enabled,
                onClick = onShuffle,
            )
        },
    ) { measurables, constraints ->
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(childConstraints) }
        val maxWidth = constraints.maxWidth
        val rows = mutableListOf<MutableList<Placeable>>()
        var currentRow = mutableListOf<Placeable>()
        var currentWidth = 0

        for (p in placeables) {
            val needed = if (currentRow.isEmpty()) p.width else currentWidth + gapPx + p.width
            if (currentRow.isNotEmpty() && maxWidth != Constraints.Infinity && needed > maxWidth) {
                rows.add(currentRow)
                currentRow = mutableListOf(p)
                currentWidth = p.width
            } else {
                currentRow.add(p)
                currentWidth = needed
            }
        }
        if (currentRow.isNotEmpty()) {
            rows.add(currentRow)
        }

        val rowHeights = rows.map { row -> row.maxOf { it.height } }
        val totalHeight = rowHeights.sum() + gapPx * (rows.size - 1).coerceAtLeast(0)
        val layoutWidth = if (maxWidth != Constraints.Infinity) {
            maxWidth
        } else {
            rows.maxOfOrNull { row ->
                row.sumOf { it.width } + gapPx * (row.size - 1).coerceAtLeast(0)
            } ?: 0
        }

        layout(layoutWidth, totalHeight) {
            var y = 0
            for (rowIndex in rows.indices) {
                val row = rows[rowIndex]
                val rowH = rowHeights[rowIndex]
                var x = 0
                for (p in row) {
                    p.placeRelative(x, y + (rowH - p.height) / 2)
                    x += p.width + gapPx
                }
                y += rowH + gapPx
            }
        }
    }
}

internal const val HERO_COMPACT_BAR_HEIGHT_DP = 72
private val HERO_MIN_HEIGHT = 275.dp
private val HERO_TOP_CLEARANCE = 72.dp
private val HERO_HORIZONTAL_PADDING = 20.dp
private val HERO_BOTTOM_PADDING = 20.dp
private val DetailHeroShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)

private val HeroCreamColor = Color.White
private val HeroSubtitleCreamColor = HeroCreamColor.copy(alpha = 0.80f)
private val HeroPillBackgroundColor = Color(0xDF141416)
private val HeroPillBorderColor = HeroCreamColor.copy(alpha = 0.30f)
private val HeroFloatingButtonBgColor = Color(0xFF141416).copy(alpha = 0.80f)

private val HeroGradientBrush = Brush.verticalGradient(
    0.0f to Color(0x00141416),
    0.32f to Color(0x38141416),
    0.64f to Color(0xB8141416),
    1.0f to Color(0xFF141416).copy(alpha = 0.95f),
)

private const val COMPACT_BAR_ALPHA = 0.92f
private const val COMPACT_BAR_FADE_MS = 150
