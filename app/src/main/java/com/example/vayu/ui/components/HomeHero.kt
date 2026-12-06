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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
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
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuMotion
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.toNowPlayingDarkVayuColors
import com.example.vayu.core.model.Track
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
import kotlin.math.roundToInt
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
    val fanStackTracks: List<Track>,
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
    fanStackTracks: List<Track> = emptyList(),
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
    val renderState = remember(variant, subject, fanStackTracks) {
        HeroRenderState(
            key = HeroTransitionKey(variant = variant, subjectKey = subject.key),
            subject = subject,
            fanStackTracks = fanStackTracks,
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
                    HeroVariant.BIG_COVER -> BigCoverHeroLook(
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
                    HeroVariant.FAN_STACK -> FanStackHeroLook(
                        subject = activeSubject,
                        fanStackTracks = activeState.fanStackTracks,
                        topHeaderClearance = topHeaderClearance,
                        bottomPlayClearance = bottomPlayClearance,
                    )
                    HeroVariant.BIG_TYPE -> BigTypeHeroLook(
                        subject = activeSubject,
                        topHeaderClearance = topHeaderClearance,
                        bottomPlayClearance = bottomPlayClearance,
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
private fun BigCoverHeroLook(
    subject: HomeHeroSubject,
    topHeaderClearance: Dp,
    bottomPlayClearance: Dp,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val shapes = VayuThemeTokens.shapes
    val density = LocalDensity.current

    val titleStyle = remember(typography.nowPlayingTitle) {
        typography.nowPlayingTitle.copy(
            fontWeight = FontWeight.Bold,
        )
    }
    val artistStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = HOME_HERO_HORIZONTAL_PADDING,
                end = HOME_HERO_HORIZONTAL_PADDING,
                top = topHeaderClearance,
                bottom = bottomPlayClearance,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val innerPad = 16.dp
        val maxCoverByHeight = (maxHeight - innerPad * 2).coerceAtLeast(88.dp)
        val maxCoverByWidth = ((maxWidth - innerPad * 2) * 0.44f).coerceAtLeast(88.dp)
        val coverSizeDp = minOf(maxCoverByHeight, maxCoverByWidth).coerceIn(88.dp, 184.dp)
        val coverDimPx = with(density) { coverSizeDp.roundToPx().coerceAtLeast(1) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shapes.card)
                .drawWithCache {
                    val strokePx = max(1f, 1.dp.toPx())
                    val halfStroke = strokePx * 0.5f
                    val radiusPx = BIG_COVER_CARD_RADIUS.toPx()
                    val innerRadius = (radiusPx - halfStroke).coerceAtLeast(0f)
                    val borderCorner = CornerRadius(innerRadius, innerRadius)
                    val topLeft = Offset(halfStroke, halfStroke)
                    val borderSize = Size(
                        width = (size.width - strokePx).coerceAtLeast(0f),
                        height = (size.height - strokePx).coerceAtLeast(0f),
                    )
                    val stroke = Stroke(width = strokePx)
                    onDrawBehind {
                        drawRect(colors.glassSurface)
                        drawRoundRect(
                            color = colors.border,
                            topLeft = topLeft,
                            size = borderSize,
                            cornerRadius = borderCorner,
                            style = stroke,
                        )
                    }
                }
                .padding(innerPad),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeroTrackCover(
                track = subject.artworkTrack,
                fallbackSeed = subject.title + subject.artist,
                shape = shapes.card,
                maxDimensionPx = coverDimPx,
                largePlaceholder = true,
                modifier = Modifier.size(coverSizeDp),
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                VayuColorText(
                    text = subject.title,
                    style = titleStyle,
                    color = { colors.primaryText },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subject.artist.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    VayuColorText(
                        text = subject.artist,
                        style = artistStyle,
                        color = { colors.secondaryText },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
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
                            1.0f to Color.Transparent,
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
                        fadeStartStop to Color.Transparent,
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
private fun FanStackHeroLook(
    subject: HomeHeroSubject,
    fanStackTracks: List<Track>,
    topHeaderClearance: Dp,
    bottomPlayClearance: Dp,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val shapes = VayuThemeTokens.shapes
    val density = LocalDensity.current

    val titleStyle = remember(typography.sectionHeading) {
        typography.sectionHeading.copy(
            fontWeight = FontWeight.Bold,
        )
    }
    val artistStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
    }

    val cards = remember(fanStackTracks, subject) {
        if (fanStackTracks.isNotEmpty()) {
            fanStackTracks
        } else {
            listOfNotNull(subject.artworkTrack)
        }
    }
    val centerTrack = cards.getOrNull(0)
    val leftTrack = cards.getOrNull(1)
    val rightTrack = cards.getOrNull(2)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = HOME_HERO_HORIZONTAL_PADDING,
                end = HOME_HERO_HORIZONTAL_PADDING,
                top = topHeaderClearance,
                bottom = bottomPlayClearance,
            ),
    ) {
        val estimatedTextReserveDp = ((26f * 2f + 20f + 16f) * density.fontScale.coerceAtLeast(1f))
            .coerceAtMost(maxHeight.value * 0.56f)
        val maxStackByHeight = (maxHeight.value - estimatedTextReserveDp).dp
        val maxStackByWidth = (maxWidth - 72.dp).coerceAtLeast(72.dp)
        val cardSizeDp = minOf(maxStackByHeight, maxStackByWidth).coerceIn(72.dp, 152.dp)
        val cardDimPx = with(density) { cardSizeDp.roundToPx().coerceAtLeast(1) }
        val fanOffsetPx = with(density) { (cardSizeDp * 0.28f).toPx() }
        val cardShape = shapes.card

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardSizeDp + 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (leftTrack != null) {
                    FanStackCard(
                        track = leftTrack,
                        shape = cardShape,
                        maxDimensionPx = cardDimPx,
                        modifier = Modifier
                            .size(cardSizeDp)
                            .graphicsLayer {
                                rotationZ = -FAN_STACK_ROTATION_DEG
                                translationX = -fanOffsetPx
                            },
                    )
                }

                if (rightTrack != null) {
                    FanStackCard(
                        track = rightTrack,
                        shape = cardShape,
                        maxDimensionPx = cardDimPx,
                        modifier = Modifier
                            .size(cardSizeDp)
                            .graphicsLayer {
                                rotationZ = FAN_STACK_ROTATION_DEG
                                translationX = fanOffsetPx
                            },
                    )
                }

                FanStackCard(
                    track = centerTrack,
                    fallbackSeed = subject.title + subject.artist,
                    shape = cardShape,
                    maxDimensionPx = cardDimPx,
                    modifier = Modifier
                        .size(cardSizeDp)
                        .graphicsLayer {
                            rotationZ = 0f
                        },
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            VayuColorText(
                text = subject.title,
                style = titleStyle,
                color = { colors.primaryText },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (subject.artist.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                VayuColorText(
                    text = subject.artist,
                    style = artistStyle,
                    color = { colors.secondaryText },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FanStackCard(
    track: Track?,
    shape: Shape,
    maxDimensionPx: Int,
    modifier: Modifier = Modifier,
    fallbackSeed: String = track?.let { it.album + it.artist }.orEmpty(),
) {
    val colors = VayuThemeTokens.colors
    Box(
        modifier = modifier
            .clip(shape)
            .drawWithCache {
                val strokePx = max(1f, 1.dp.toPx())
                val halfStroke = strokePx * 0.5f
                val radiusPx = BIG_COVER_CARD_RADIUS.toPx()
                val innerRadius = (radiusPx - halfStroke).coerceAtLeast(0f)
                val borderCorner = CornerRadius(innerRadius, innerRadius)
                val topLeft = Offset(halfStroke, halfStroke)
                val borderSize = Size(
                    width = (size.width - strokePx).coerceAtLeast(0f),
                    height = (size.height - strokePx).coerceAtLeast(0f),
                )
                val stroke = Stroke(width = strokePx)
                onDrawWithContent {
                    drawContent()
                    drawRoundRect(
                        color = colors.border,
                        topLeft = topLeft,
                        size = borderSize,
                        cornerRadius = borderCorner,
                        style = stroke,
                    )
                }
            },
    ) {
        HeroTrackCover(
            track = track,
            fallbackSeed = fallbackSeed,
            shape = shape,
            maxDimensionPx = maxDimensionPx,
            largePlaceholder = false,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun BigTypeHeroLook(
    subject: HomeHeroSubject,
    topHeaderClearance: Dp,
    bottomPlayClearance: Dp,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val shapes = VayuThemeTokens.shapes
    val density = LocalDensity.current

    val coverSizeDp = BIG_TYPE_COVER_SIZE
    val coverDimPx = with(density) { coverSizeDp.roundToPx().coerceAtLeast(1) }
    val artistStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = HOME_HERO_HORIZONTAL_PADDING,
                end = HOME_HERO_HORIZONTAL_PADDING,
                top = topHeaderClearance,
                bottom = bottomPlayClearance,
            ),
    ) {
        val coverGapDp = 12.dp
        val availableTextHeightDp = (maxHeight.value - coverSizeDp.value - coverGapDp.value).coerceAtLeast(60f)
        val effectiveTitleSp = remember(subject.title, density.fontScale, availableTextHeightDp) {
            resolveBigTypeTitleSizeSp(
                title = subject.title,
                fontScale = density.fontScale,
                maxHeightDp = availableTextHeightDp,
                maxLines = 3,
            )
        }
        val titleFontSize = with(density) { effectiveTitleSp.dp.toSp() }
        val titleLineHeight = with(density) { (effectiveTitleSp * BIG_TYPE_LINE_HEIGHT_RATIO).dp.toSp() }
        val titleStyle = remember(titleFontSize, titleLineHeight) {
            TextStyle(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Bold,
                fontSize = titleFontSize,
                lineHeight = titleLineHeight,
                letterSpacing = (-0.035).em,
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.Start,
        ) {
            HeroTrackCover(
                track = subject.artworkTrack,
                fallbackSeed = subject.title + subject.artist,
                shape = shapes.smallButton,
                maxDimensionPx = coverDimPx,
                largePlaceholder = false,
                modifier = Modifier.size(coverSizeDp),
            )

            Spacer(modifier = Modifier.height(coverGapDp))

            VayuColorText(
                text = subject.title,
                style = titleStyle,
                color = { colors.primaryText },
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )

            if (subject.artist.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                VayuColorText(
                    text = subject.artist,
                    style = artistStyle,
                    color = { colors.secondaryText },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HeroTrackCover(
    track: Track?,
    fallbackSeed: String,
    shape: Shape,
    maxDimensionPx: Int,
    largePlaceholder: Boolean,
    modifier: Modifier = Modifier,
) {
    TrackArtworkBox(
        track = track,
        fallbackSeed = fallbackSeed,
        shape = shape,
        largePlaceholder = largePlaceholder,
        badgeLabel = track?.format?.label,
        contentDescription = null,
        maxDimensionPx = maxDimensionPx,
        modifier = modifier,
    )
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
                drawRect(HomeHeroPlayPillBgColor)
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
            tint = HomeHeroPlayPillTextColor,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            color = HomeHeroPlayPillTextColor,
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
    val description = stringResource(R.string.home_action_settings)
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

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
                    drawCircle(HomeHeroSettingsBgColor)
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
private const val FAN_STACK_ROTATION_DEG = 8f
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
private val BIG_COVER_CARD_RADIUS = 24.dp
private val BIG_TYPE_COVER_SIZE = 72.dp
private val FULL_BLEED_READABILITY_RAMP_DP = 56.dp

private val HomeHeroShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
private val HomeHeroStandaloneShape = RoundedCornerShape(28.dp)
private val HomeHeroTileShape = RoundedCornerShape(HOME_HERO_TILE_CORNER_RADIUS)

private val HomeHeroFallbackSurfaceColor = Color(0xFF171513)
private val HomeHeroCreamColor = Color(0xFFFFF8EC)
private val HomeHeroMutedCreamColor = HomeHeroCreamColor.copy(alpha = 0.80f)
private val HomeHeroFallbackGlyphColor = HomeHeroCreamColor.copy(alpha = 0.45f)
private val HomeHeroPlayPillBgColor = Color(0xFFF9EDDF)
private val HomeHeroPlayPillTextColor = Color(0xFF39271C)
private val HomeHeroSettingsBgColor = Color(0xFF201814)

private val HomeHeroGradientBrush = Brush.verticalGradient(
    0.0f to Color(0xA6130F12),
    1.0f to Color(0xE8130F12),
)
