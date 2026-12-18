package com.example.vayu.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import com.example.vayu.R
import com.example.vayu.core.designsystem.LocalSurfaceStyle
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuMotion
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.resolveControlSurfaceFill
import com.example.vayu.core.designsystem.toNowPlayingDarkVayuColors
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.playback.EmbeddedArtworkLoader
import com.example.vayu.playback.TrackArtworkRequest
import com.example.vayu.ui.player.NowPlayingCoverFallbackBlack
import com.example.vayu.ui.player.NowPlayingPrimaryWhite
import com.example.vayu.ui.player.NowPlayingSecondaryWhite
import com.example.vayu.ui.player.READABILITY_ALPHA_AT_BOTTOM
import com.example.vayu.ui.player.READABILITY_ALPHA_AT_TITLE
import com.example.vayu.ui.screens.HomeHeroEyebrow
import com.example.vayu.ui.screens.HomeHeroSubject
import com.example.vayu.ui.screens.isHeroSubjectPlaying
import com.example.vayu.ui.theme.rememberDarkCoverPalette
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

@Immutable
private data class HeroTransitionKey(
    val variant: HeroVariant,
    val subjectKey: String,
)

@Immutable
private data class HeroRenderState(
    val key: HeroTransitionKey,
    val subject: HomeHeroSubject,
)

internal fun computeHeroCollageTileSizePx(
    containerWidthPx: Float,
    containerHeightPx: Float,
    gapPx: Float,
    cornerRadiusPx: Float,
    rotationDegrees: Float = HOME_HERO_COLLAGE_ROTATION_DEG,
): Float {
    if (containerWidthPx <= 0f || containerHeightPx <= 0f) return 0f
    val rad = Math.toRadians(abs(rotationDegrees).toDouble())
    val cosA = cos(rad).toFloat()
    val sinA = sin(rad).toFloat()
    val requiredSpanX = containerWidthPx * cosA + containerHeightPx * sinA
    val requiredSpanY = containerWidthPx * sinA + containerHeightPx * cosA
    val gridSpan = max(requiredSpanX, requiredSpanY) + cornerRadiusPx * 2f
    return ((gridSpan - gapPx * 2f) / 3f).coerceAtLeast(1f)
}

@Composable
fun HomeHero(
    subject: HomeHeroSubject,
    activeTrackId: Long?,
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    variant: HeroVariant = HeroVariant.COLLAGE,
    dynamicArtworkEnabled: Boolean = true,
    embeddedArtworkLoader: EmbeddedArtworkLoader? = null,
    showTopHeader: Boolean = true,
) {
    val motion = VayuThemeTokens.motion
    val density = LocalDensity.current
    val statusBarTop = if (showTopHeader) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    } else {
        0.dp
    }
    val heroHeight = HOME_HERO_MIN_HEIGHT + statusBarTop
    val topHeaderClearance = if (showTopHeader) {
        statusBarTop + HOME_HERO_HEADER_TOP_PADDING + 48.dp + 16.dp
    } else {
        HOME_HERO_STANDALONE_TOP_PADDING
    }

    var playPillHeightPx by remember { mutableIntStateOf(0) }
    val playPillHeightDp = if (playPillHeightPx > 0) {
        with(density) { playPillHeightPx.toDp() }
    } else {
        48.dp
    }
    val bottomPlayClearance = HOME_HERO_BOTTOM_PADDING + playPillHeightDp + HOME_HERO_PLAY_GAP

    val latestActiveTrackId by rememberUpdatedState(activeTrackId)
    val latestIsPlaying by rememberUpdatedState(isPlaying)
    val latestOnPlayClick by rememberUpdatedState(onPlayClick)

    val darkHeroPalette = if (embeddedArtworkLoader != null) {
        rememberDarkCoverPalette(
            track = subject.artworkTrack,
            enabled = dynamicArtworkEnabled,
            embeddedArtworkLoader = embeddedArtworkLoader,
            maxDimensionPx = HOME_HERO_LOGO_PALETTE_DIM_PX,
        )
    } else {
        null
    }
    val darkHeroTokens = remember(darkHeroPalette, dynamicArtworkEnabled) {
        darkHeroPalette?.toNowPlayingDarkVayuColors(dynamicArtworkEnabled)
    }
    val logoColors = remember(dynamicArtworkEnabled, darkHeroTokens) {
        resolveVayuLogoColors(
            dynamicArtworkEnabled = dynamicArtworkEnabled,
            darkPaletteTokens = darkHeroTokens,
        )
    }
    val fullBleedOverlayColor = remember(dynamicArtworkEnabled, darkHeroTokens) {
        resolveFullBleedReadabilityOverlayColor(
            dynamicArtworkEnabled = dynamicArtworkEnabled && darkHeroTokens != null,
            darkBackgroundToken = darkHeroTokens?.background ?: NowPlayingCoverFallbackBlack,
        )
    }

    val heroShape = if (showTopHeader) HomeHeroShape else HomeHeroStandaloneShape
    val renderState = remember(variant, subject) {
        HeroRenderState(
            key = HeroTransitionKey(variant = variant, subjectKey = subject.key),
            subject = subject,
        )
    }
    val isHeroPlaying = isHeroSubjectPlaying(
        heroSubject = subject,
        loadedTrackId = latestActiveTrackId,
        isPlaying = latestIsPlaying,
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heroHeight)
            .clip(heroShape),
    ) {
        AnimatedContent(
            targetState = renderState,
            contentKey = { it.key },
            transitionSpec = {
                if (motion.reducedMotion) {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                } else {
                    fadeIn(
                        animationSpec = tween(durationMillis = VayuMotion.PALETTE_TRANSITION_DURATION_MS),
                    ) togetherWith fadeOut(
                        animationSpec = tween(durationMillis = VayuMotion.PALETTE_TRANSITION_DURATION_MS),
                    )
                }
            },
            label = "home_hero_variant",
            modifier = Modifier.fillMaxSize(),
        ) { activeState ->
            val activeSubject = activeState.subject
            val artworkDescription = remember(activeSubject.title, activeSubject.artist) {
                if (activeSubject.artist.isNotBlank()) {
                    "${activeSubject.title}, ${activeSubject.artist}"
                } else {
                    activeSubject.title
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clearAndSetSemantics {
                        contentDescription = artworkDescription
                    },
            ) {
                when (activeState.key.variant) {
                    HeroVariant.COLLAGE -> CollageHeroLook(
                        subject = activeSubject,
                        topHeaderClearance = topHeaderClearance,
                        bottomPlayClearance = bottomPlayClearance,
                    )
                    HeroVariant.FULL_BLEED -> FullBleedHeroLook(
                        subject = activeSubject,
                        showTopHeader = showTopHeader,
                        topHeaderClearance = topHeaderClearance,
                        bottomPlayClearance = bottomPlayClearance,
                        readabilityOverlayColor = fullBleedOverlayColor,
                    )
                }
            }
        }

        HomeHeroPlayPill(
            isPlaying = isHeroPlaying,
            onClick = { latestOnPlayClick() },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(
                    start = HOME_HERO_HORIZONTAL_PADDING,
                    end = HOME_HERO_HORIZONTAL_PADDING,
                    bottom = HOME_HERO_BOTTOM_PADDING,
                )
                .onSizeChanged { playPillHeightPx = it.height },
        )

        if (showTopHeader) {
            HomeHeroTopHeader(
                onOpenSettings = onOpenSettings,
                logoColors = logoColors,
                isSplashLogoTarget = true,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun CollageHeroLook(
    subject: HomeHeroSubject,
    topHeaderClearance: Dp,
    bottomPlayClearance: Dp,
) {
    val titleSizeSp = remember(subject.title) {
        resolveHomeHeroTitleSizeSp(subject.title)
    }
    val titleLineHeightSp = remember(titleSizeSp) {
        when (titleSizeSp) {
            44 -> 48
            36 -> 40
            else -> 36
        }
    }
    val eyebrowText = stringResource(
        when (subject.eyebrow) {
            HomeHeroEyebrow.CONTINUE_LISTENING -> R.string.home_hero_eyebrow_continue_listening
            HomeHeroEyebrow.JUST_ADDED -> R.string.home_hero_eyebrow_just_added
        },
    )

    Box(modifier = Modifier.fillMaxSize()) {
        HomeHeroBackground(
            subject = subject,
            modifier = Modifier.matchParentSize(),
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    drawRect(brush = HomeHeroGradientBrush)
                },
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(
                    start = HOME_HERO_HORIZONTAL_PADDING,
                    end = HOME_HERO_HORIZONTAL_PADDING,
                    top = topHeaderClearance,
                    bottom = bottomPlayClearance,
                ),
        ) {
            Text(
                text = eyebrowText,
                color = HomeHeroMutedCreamColor,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.16.em,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = subject.title,
                color = HomeHeroCreamColor,
                fontSize = titleSizeSp.sp,
                lineHeight = titleLineHeightSp.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.065).em,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )

            if (subject.artist.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subject.artist,
                    color = HomeHeroMutedCreamColor,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FullBleedHeroLook(
    subject: HomeHeroSubject,
    showTopHeader: Boolean,
    topHeaderClearance: Dp,
    bottomPlayClearance: Dp,
    readabilityOverlayColor: Color,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val artworkTrack = subject.artworkTrack
    val titleSizeSp = remember(subject.title) {
        resolveHomeHeroTitleSizeSp(subject.title)
    }
    val titleLineHeightSp = remember(titleSizeSp) {
        when (titleSizeSp) {
            44 -> 48
            36 -> 40
            else -> 36
        }
    }

    var textBlockHeightPx by remember { mutableIntStateOf(0) }
    val bottomPlayClearancePx = with(density) { bottomPlayClearance.toPx() }
    val topHeaderClearancePx = with(density) { topHeaderClearance.toPx() }
    val fadeRampPx = with(density) { FULL_BLEED_READABILITY_RAMP_DP.toPx() }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.roundToPx() }
        val heightPx = with(density) { maxHeight.roundToPx() }
        val maxDimPx = maxOf(widthPx, heightPx).coerceIn(256, TrackArtworkRequest.FULL_ART_DIM_PX)

        val request = if (artworkTrack != null) {
            remember(
                context,
                artworkTrack.mediaStoreId,
                artworkTrack.dateModifiedSec,
                artworkTrack.albumArtUri,
                artworkTrack.contentUri,
                artworkTrack.format,
                maxDimPx,
            ) {
                buildTrackHeroRequest(
                    context = context,
                    track = artworkTrack,
                    maxDimensionPx = maxDimPx,
                )
            }
        } else {
            null
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithCache {
                    val maskBrush = Brush.verticalGradient(
                        0.0f to Color.Black,
                        FULL_BLEED_IMAGE_FADE_START to Color.Black,
                        1.0f to Color.Transparent,
                        startY = 0f,
                        endY = size.height,
                    )
                    onDrawWithContent {
                        drawContent()
                        drawRect(brush = maskBrush, blendMode = BlendMode.DstIn)
                    }
                },
        ) {
            GeneratedArtworkPlaceholder(
                seedText = subject.title + subject.artist,
                badgeLabel = artworkTrack?.format?.label,
                large = true,
                modifier = Modifier.fillMaxSize(),
            )
            if (request != null) {
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        if (showTopHeader) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topHeaderClearance)
                    .align(Alignment.TopCenter)
                    .drawWithCache {
                        val topScrim = Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = FULL_BLEED_TOP_SCRIM_ALPHA),
                            1.0f to Color.Black.copy(alpha = 0f),
                            startY = 0f,
                            endY = size.height,
                        )
                        onDrawBehind {
                            drawRect(topScrim)
                        }
                    },
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val totalH = size.height.coerceAtLeast(1f)
                    val defaultTitleReachPx = totalH * FULL_BLEED_DEFAULT_TITLE_REACH
                    val measuredTitleTopPx = if (textBlockHeightPx > 0) {
                        (totalH - bottomPlayClearancePx - textBlockHeightPx.toFloat())
                            .coerceAtLeast(topHeaderClearancePx)
                    } else {
                        defaultTitleReachPx
                    }
                    val titleReachPx = min(defaultTitleReachPx, measuredTitleTopPx)
                    val fadeStartPx = (titleReachPx - fadeRampPx).coerceAtLeast(topHeaderClearancePx * 0.5f)
                    val fadeStartStop = (fadeStartPx / totalH).coerceIn(0f, 0.90f)
                    val titleReachStop = (titleReachPx / totalH)
                        .coerceIn((fadeStartStop + 0.02f).coerceAtMost(0.95f), 0.96f)
                    val readabilityBrush = Brush.verticalGradient(
                        fadeStartStop to readabilityOverlayColor.copy(alpha = 0f),
                        titleReachStop to readabilityOverlayColor.copy(alpha = READABILITY_ALPHA_AT_TITLE),
                        1.0f to readabilityOverlayColor.copy(alpha = READABILITY_ALPHA_AT_BOTTOM),
                        startY = 0f,
                        endY = totalH,
                    )
                    drawRect(readabilityBrush)
                },
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(
                    start = HOME_HERO_HORIZONTAL_PADDING,
                    end = HOME_HERO_HORIZONTAL_PADDING,
                    top = topHeaderClearance,
                    bottom = bottomPlayClearance,
                )
                .onSizeChanged { textBlockHeightPx = it.height },
        ) {
            Text(
                text = subject.title,
                color = NowPlayingPrimaryWhite,
                fontSize = titleSizeSp.sp,
                lineHeight = titleLineHeightSp.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.055).em,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (subject.artist.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subject.artist,
                    color = NowPlayingSecondaryWhite,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HomeHeroBackground(
    subject: HomeHeroSubject,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val artworkTrack = subject.artworkTrack

    val painter = if (artworkTrack != null) {
        val request = remember(
            context,
            artworkTrack.mediaStoreId,
            artworkTrack.dateModifiedSec,
            artworkTrack.albumArtUri,
            artworkTrack.contentUri,
            artworkTrack.format,
        ) {
            buildTrackHeroRequest(
                context = context,
                track = artworkTrack,
                maxDimensionPx = HOME_HERO_ARTWORK_DIM_PX,
            )
        }
        rememberAsyncImagePainter(
            model = request,
            contentScale = ContentScale.Crop,
        )
    } else {
        null
    }

    val painterState = painter?.state?.collectAsStateWithLifecycle()?.value

    BoxWithConstraints(
        modifier = modifier.drawBehind {
            drawRect(HomeHeroFallbackSurfaceColor)
        },
        contentAlignment = Alignment.Center,
    ) {
        if (painter != null && painterState is AsyncImagePainter.State.Success) {
            val gapPx = with(density) { HOME_HERO_TILE_GAP.toPx() }
            val cornerRadiusPx = with(density) { HOME_HERO_TILE_CORNER_RADIUS.toPx() }
            val tileSizePx = computeHeroCollageTileSizePx(
                containerWidthPx = constraints.maxWidth.toFloat(),
                containerHeightPx = constraints.maxHeight.toFloat(),
                gapPx = gapPx,
                cornerRadiusPx = cornerRadiusPx,
                rotationDegrees = HOME_HERO_COLLAGE_ROTATION_DEG,
            )
            val tileSizeDp = with(density) { tileSizePx.toDp() }
            val gridSizeDp = tileSizeDp * 3 + HOME_HERO_TILE_GAP * 2

            Column(
                modifier = Modifier
                    .requiredSize(gridSizeDp)
                    .graphicsLayer {
                        rotationZ = HOME_HERO_COLLAGE_ROTATION_DEG
                    },
                verticalArrangement = Arrangement.spacedBy(HOME_HERO_TILE_GAP),
            ) {
                repeat(3) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(HOME_HERO_TILE_GAP),
                    ) {
                        repeat(3) {
                            Image(
                                painter = painter,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(tileSizeDp)
                                    .clip(HomeHeroTileShape),
                            )
                        }
                    }
                }
            }
        } else if (painter == null ||
            painterState is AsyncImagePainter.State.Error ||
            painterState is AsyncImagePainter.State.Empty
        ) {
            Icon(
                imageVector = VayuIcons.Tracks,
                contentDescription = null,
                tint = HomeHeroFallbackGlyphColor,
                modifier = Modifier.size(64.dp),
            )
        }
    }
}

@Composable
private fun HomeHeroPlayPill(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val label = stringResource(
        if (isPlaying) R.string.home_hero_now_playing else R.string.home_hero_play_now,
    )
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource)
            .clip(CircleShape)
            .drawBehind {
                drawRect(colors.accent)
            }
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = label
            }
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = VayuIcons.Play,
            contentDescription = null,
            tint = colors.onAccent,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            color = colors.onAccent,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
internal fun HomeHeroTopHeader(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    logoColors: VayuLogoColors = DefaultVayuLogoColors,
    isSplashLogoTarget: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                start = HOME_HERO_HORIZONTAL_PADDING,
                end = HOME_HERO_HEADER_END_PADDING,
                top = HOME_HERO_HEADER_TOP_PADDING,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        VayuLogoMark(
            colors = logoColors,
            contentDescription = stringResource(R.string.app_name),
            isSplashTarget = isSplashLogoTarget,
        )

        HomeSettingsCircleButton(onClick = onOpenSettings)
    }
}

@Composable
internal fun HomeSettingsCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val surfaceStyle = LocalSurfaceStyle.current
    val description = stringResource(R.string.home_action_settings)
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val buttonFill = resolveControlSurfaceFill(
        colors = colors,
        surfaceStyle = surfaceStyle,
        glassFill = HomeHeroSettingsBgColor,
        immersiveDark = true,
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .testTag("home_settings_button")
            .pressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .indication(interactionSource, indication)
                .drawBehind {
                    drawCircle(buttonFill)
                    if (surfaceStyle == SurfaceStyle.FLAT) {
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
            Icon(
                imageVector = VayuIcons.Settings,
                contentDescription = null,
                tint = HomeHeroCreamColor,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private const val HOME_HERO_ARTWORK_DIM_PX = 256
private const val HOME_HERO_LOGO_PALETTE_DIM_PX = 64
private const val HOME_HERO_COLLAGE_ROTATION_DEG = -16f
private const val FULL_BLEED_IMAGE_FADE_START = 0.65f
private const val FULL_BLEED_TOP_SCRIM_ALPHA = 0.36f
private const val FULL_BLEED_DEFAULT_TITLE_REACH = 0.60f

private val HOME_HERO_MIN_HEIGHT = 430.dp
private val HOME_HERO_HORIZONTAL_PADDING = 20.dp
private val HOME_HERO_HEADER_END_PADDING = 18.dp
private val HOME_HERO_HEADER_TOP_PADDING = 12.dp
private val HOME_HERO_STANDALONE_TOP_PADDING = 32.dp
private val HOME_HERO_BOTTOM_PADDING = 24.dp
private val HOME_HERO_PLAY_GAP = 16.dp
private val HOME_HERO_TILE_GAP = 12.dp
private val HOME_HERO_TILE_CORNER_RADIUS = 26.dp
private val FULL_BLEED_READABILITY_RAMP_DP = 56.dp

private val HomeHeroShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
private val HomeHeroStandaloneShape = RoundedCornerShape(28.dp)
private val HomeHeroTileShape = RoundedCornerShape(HOME_HERO_TILE_CORNER_RADIUS)

private val HomeHeroFallbackSurfaceColor = Color(0xFF141416)
private val HomeHeroCreamColor = Color.White
private val HomeHeroMutedCreamColor = HomeHeroCreamColor.copy(alpha = 0.80f)
private val HomeHeroFallbackGlyphColor = HomeHeroCreamColor.copy(alpha = 0.45f)
private val HomeHeroSettingsBgColor = Color(0xFF141416)

private val HomeHeroGradientBrush = Brush.verticalGradient(
    0.0f to Color(0xA6130F12),
    1.0f to Color(0xE8130F12),
)
