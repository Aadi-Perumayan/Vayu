package com.example.vayu.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.vayu.R
import com.example.vayu.core.designsystem.GlassStyle
import com.example.vayu.core.designsystem.GlassSurface
import com.example.vayu.core.designsystem.SurfaceRole
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.Track
import com.example.vayu.playback.TrackArtworkRequest
import com.example.vayu.ui.player.BlurredCoverStrength
import com.example.vayu.ui.player.rememberBlurredCoverState
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun computeHeroCollageTileSizePx(
    containerWidthPx: Float,
    containerHeightPx: Float,
    gapPx: Float,
    cornerRadiusPx: Float,
    rotationDegrees: Float = -16f,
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
    selection: HomeHeroSelection,
    currentOrLastPlayedTrack: Track?,
    isPlaying: Boolean,
    onCoverClick: (HeroSlot, Track) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onPlayRandomClick: () -> Unit = {},
    showTopHeader: Boolean = true,
    scrollProgress: () -> Float = { 0f },
) {
    val colors = VayuThemeTokens.colors
    val motion = VayuThemeTokens.motion
    val colorScheme = MaterialTheme.colorScheme
    val isLightHero = colorScheme.background.luminance() > 0.5f
    val statusBarTop = if (showTopHeader) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    } else {
        0.dp
    }
    val highlightedTrack = selection.highlightedTrack
    val fallbackSurface = remember(isLightHero, colors.primarySurface, colorScheme.surface) {
        if (isLightHero) colorScheme.surface else HomeHeroFallbackDarkSurface
    }
    val heroBorderColor = remember(isLightHero, colorScheme.onSurface) {
        if (isLightHero) colorScheme.onSurface.copy(alpha = 0.22f) else HomeHeroBorderColor
    }
    val heroPrimaryTextColor = remember(isLightHero, colorScheme.onSurface) {
        if (isLightHero) colorScheme.onSurface else Color.White
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = HOME_HERO_SHADOW_ELEVATION,
                shape = HomeHeroShape,
                clip = true,
                ambientColor = Color.Black.copy(alpha = if (isLightHero) 0.18f else 0.55f),
                spotColor = Color.Black.copy(alpha = if (isLightHero) 0.18f else 0.55f),
            )
            .clip(HomeHeroShape)
            .drawBehind {
                drawRect(fallbackSurface)
            }
            .drawWithCache {
                val strokePx = 1f.coerceAtLeast(1.dp.toPx().coerceAtMost(1.5f))
                val r = HOME_HERO_BOTTOM_RADIUS.toPx().coerceAtMost(size.height / 2f)
                val half = strokePx * 0.5f
                val bottomBorderPath = Path().apply {
                    moveTo(half, (size.height - r).coerceAtLeast(0f))
                    arcTo(
                        rect = Rect(half, size.height - 2f * r + half, 2f * r - half, size.height - half),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = -90f,
                        forceMoveTo = false,
                    )
                    lineTo((size.width - r).coerceAtLeast(r), size.height - half)
                    arcTo(
                        rect = Rect(size.width - 2f * r + half, size.height - 2f * r + half, size.width - half, size.height - half),
                        startAngleDegrees = 90f,
                        sweepAngleDegrees = -90f,
                        forceMoveTo = false,
                    )
                }
                val stroke = Stroke(width = strokePx)
                onDrawWithContent {
                    drawContent()
                    drawPath(
                        path = bottomBorderPath,
                        color = heroBorderColor,
                        style = stroke,
                    )
                }
            },
    ) {
        AnimatedContent(
            targetState = highlightedTrack,
            contentKey = { it?.mediaStoreId },
            transitionSpec = {
                if (motion.reducedMotion) {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                } else {
                    fadeIn(
                        animationSpec = tween(durationMillis = HOME_HERO_BACKDROP_CROSSFADE_MS),
                    ) togetherWith fadeOut(
                        animationSpec = tween(durationMillis = HOME_HERO_BACKDROP_CROSSFADE_MS),
                    )
                }
            },
            label = "home_hero_background",
            modifier = Modifier
                .matchParentSize()
                .clip(HomeHeroShape),
        ) { bgTrack ->
            HomeHeroArtworkBackdrop(
                track = bgTrack,
                fallbackSurface = fallbackSurface,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val topWash = if (isLightHero) {
                        Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = 0.55f),
                            0.5f to Color.White.copy(alpha = 0.25f),
                            1.0f to Color.White.copy(alpha = 0.25f),
                        )
                    } else {
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.50f),
                            0.5f to Color.Black.copy(alpha = 0.20f),
                            1.0f to Color.Black.copy(alpha = 0.20f),
                        )
                    }
                    val bottomScrim = if (isLightHero) {
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.45f to Color.Transparent,
                            1.0f to Color.White.copy(alpha = 0.80f),
                        )
                    } else {
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.75f),
                        )
                    }
                    onDrawBehind {
                        drawRect(brush = topWash)
                        drawRect(brush = bottomScrim)
                    }
                },
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = statusBarTop + HOME_HERO_TOP_PADDING,
                    bottom = HOME_HERO_BOTTOM_PADDING,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (showTopHeader) {
                HomeHeroTopHeader(
                    onOpenSettings = onOpenSettings,
                    isLightHero = isLightHero,
                    applyStatusBarPadding = false,
                    applyTopPadding = false,
                )
            }

            if (!selection.isEmpty || currentOrLastPlayedTrack != null) {
                if (!selection.isEmpty) {
                    Spacer(modifier = Modifier.height(HOME_HERO_TOP_BAR_STAGE_GAP))

                    HomeHeroVStage(
                        selection = selection,
                        isPlaying = isPlaying,
                        isLightHero = isLightHero,
                        playTriangleColor = heroPrimaryTextColor,
                        borderColor = heroBorderColor,
                        reducedMotion = motion.reducedMotion,
                        scrollProgress = scrollProgress,
                        onCoverClick = onCoverClick,
                        onPlayRandomClick = onPlayRandomClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = HOME_HERO_STAGE_HORIZONTAL_PADDING),
                    )
                }

                Spacer(modifier = Modifier.height(HOME_HERO_STAGE_TEXT_GAP))

                HomeHeroTextStack(
                    highlightedTrack = highlightedTrack,
                    currentOrLastPlayedTrack = currentOrLastPlayedTrack,
                    isPlaying = isPlaying,
                    isLightHero = isLightHero,
                    primaryTextColor = heroPrimaryTextColor,
                    reducedMotion = motion.reducedMotion,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun HomeHeroArtworkBackdrop(
    track: Track?,
    fallbackSurface: Color,
    modifier: Modifier = Modifier,
) {
    // Use the shared off-main-thread precomputed blurred bitmap cache rather than a live Modifier.blur.
    val blurredState = rememberBlurredCoverState(
        track = track,
        strength = BlurredCoverStrength.MEDIUM,
    )
    val entry = blurredState.entry
    val imageBitmap = remember(entry) { entry?.bitmap?.asImageBitmap() }
    Box(
        modifier = modifier
            .clip(HomeHeroShape)
            .drawBehind { drawRect(fallbackSurface) },
    ) {
        if (imageBitmap != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = HOME_HERO_BACKDROP_SCALE
                        scaleY = HOME_HERO_BACKDROP_SCALE
                        alpha = HOME_HERO_BACKDROP_ALPHA
                    }
                    .drawBehind {
                        val canvasW = size.width
                        val canvasH = size.height
                        if (canvasW <= 0f || canvasH <= 0f) return@drawBehind
                        val srcW = imageBitmap.width.toFloat().coerceAtLeast(1f)
                        val srcH = imageBitmap.height.toFloat().coerceAtLeast(1f)
                        val scale = max(canvasW / srcW, canvasH / srcH)
                        val dstW = (srcW * scale).roundToInt().coerceAtLeast(1)
                        val dstH = (srcH * scale).roundToInt().coerceAtLeast(1)
                        val dstX = ((canvasW - dstW) * 0.5f).roundToInt()
                        val dstY = ((canvasH - dstH) * 0.5f).roundToInt()
                        drawImage(
                            image = imageBitmap,
                            dstOffset = IntOffset(dstX, dstY),
                            dstSize = IntSize(dstW, dstH),
                            filterQuality = FilterQuality.Medium,
                        )
                    },
            )
        }
    }
}

@Composable
private fun HomeHeroVStage(
    selection: HomeHeroSelection,
    isPlaying: Boolean,
    isLightHero: Boolean,
    playTriangleColor: Color,
    borderColor: Color,
    reducedMotion: Boolean,
    scrollProgress: () -> Float,
    onCoverClick: (HeroSlot, Track) -> Unit,
    onPlayRandomClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val highlightedSlot = selection.highlightedSlot
    val showPlayTriangle = isHeroPlayTriangleVisible(
        hasDrawnTracks = !selection.isEmpty,
        isPlaying = isPlaying,
    )
    val playTriangleAlpha by animateFloatAsState(
        targetValue = if (showPlayTriangle) HOME_HERO_PLAY_TRIANGLE_ALPHA else 0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            tween(durationMillis = HOME_HERO_PLAY_TRIANGLE_FADE_MS)
        },
        label = "home_hero_play_triangle_alpha",
    )
    val isCoversInteractive by remember(reducedMotion, scrollProgress) {
        derivedStateOf {
            reducedMotion || HeroScrollMotion.isCoverInteractive(scrollProgress())
        }
    }
    val isPlayTriangleInteractive by remember(reducedMotion, showPlayTriangle, scrollProgress) {
        derivedStateOf {
            showPlayTriangle && (reducedMotion || HeroScrollMotion.isPlayTriangleInteractive(scrollProgress()))
        }
    }
    val topRowRestOffsetPx = remember(density) {
        with(density) { (HOME_HERO_TOP_COVER_CENTER_Y - HOME_HERO_APEX_CENTER_Y).toPx() }
    }
    val midRowRestOffsetPx = remember(density) {
        with(density) { (HOME_HERO_MID_COVER_CENTER_Y - HOME_HERO_APEX_CENTER_Y).toPx() }
    }

    Box(
        modifier = modifier.height(HOME_HERO_STAGE_HEIGHT),
    ) {
        selection[HeroSlot.TOP_LEFT]?.let { track ->
            HomeHeroStageCover(
                slot = HeroSlot.TOP_LEFT,
                track = track,
                size = HOME_HERO_TOP_COVER_SIZE,
                cornerRadius = 12.dp,
                isHighlighted = highlightedSlot == HeroSlot.TOP_LEFT,
                borderColor = borderColor,
                reducedMotion = reducedMotion,
                restOffsetFromApexCenterPx = topRowRestOffsetPx,
                scrollProgress = scrollProgress,
                interactive = isCoversInteractive,
                onClick = { onCoverClick(HeroSlot.TOP_LEFT, track) },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 0.dp, y = HOME_HERO_TOP_COVER_TOP),
            )
        }

        selection[HeroSlot.MID_LEFT]?.let { track ->
            HomeHeroStageCover(
                slot = HeroSlot.MID_LEFT,
                track = track,
                size = HOME_HERO_MID_COVER_SIZE,
                cornerRadius = 12.dp,
                isHighlighted = highlightedSlot == HeroSlot.MID_LEFT,
                borderColor = borderColor,
                reducedMotion = reducedMotion,
                restOffsetFromApexCenterPx = midRowRestOffsetPx,
                scrollProgress = scrollProgress,
                interactive = isCoversInteractive,
                onClick = { onCoverClick(HeroSlot.MID_LEFT, track) },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 60.dp, y = HOME_HERO_MID_COVER_TOP),
            )
        }

        selection[HeroSlot.MID_RIGHT]?.let { track ->
            HomeHeroStageCover(
                slot = HeroSlot.MID_RIGHT,
                track = track,
                size = HOME_HERO_MID_COVER_SIZE,
                cornerRadius = 12.dp,
                isHighlighted = highlightedSlot == HeroSlot.MID_RIGHT,
                borderColor = borderColor,
                reducedMotion = reducedMotion,
                restOffsetFromApexCenterPx = midRowRestOffsetPx,
                scrollProgress = scrollProgress,
                interactive = isCoversInteractive,
                onClick = { onCoverClick(HeroSlot.MID_RIGHT, track) },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-60).dp, y = HOME_HERO_MID_COVER_TOP),
            )
        }

        selection[HeroSlot.TOP_RIGHT]?.let { track ->
            HomeHeroStageCover(
                slot = HeroSlot.TOP_RIGHT,
                track = track,
                size = HOME_HERO_TOP_COVER_SIZE,
                cornerRadius = 12.dp,
                isHighlighted = highlightedSlot == HeroSlot.TOP_RIGHT,
                borderColor = borderColor,
                reducedMotion = reducedMotion,
                restOffsetFromApexCenterPx = topRowRestOffsetPx,
                scrollProgress = scrollProgress,
                interactive = isCoversInteractive,
                onClick = { onCoverClick(HeroSlot.TOP_RIGHT, track) },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 0.dp, y = HOME_HERO_TOP_COVER_TOP),
            )
        }

        selection[HeroSlot.APEX]?.let { track ->
            HomeHeroStageCover(
                slot = HeroSlot.APEX,
                track = track,
                size = HOME_HERO_APEX_COVER_SIZE,
                cornerRadius = 16.dp,
                isHighlighted = highlightedSlot == HeroSlot.APEX,
                borderColor = borderColor,
                reducedMotion = reducedMotion,
                restOffsetFromApexCenterPx = 0f,
                scrollProgress = scrollProgress,
                interactive = isCoversInteractive,
                onClick = { onCoverClick(HeroSlot.APEX, track) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(20f),
            )
        }

        if (!selection.isEmpty) {
            val playRandomDescription = stringResource(R.string.home_hero_play_random_song)
            val interactionSource = remember { MutableInteractionSource() }
            val shadowColor = if (isLightHero) {
                Color.White.copy(alpha = 0.55f)
            } else {
                Color.Black.copy(alpha = 0.45f)
            }
            val semanticsModifier = if (isPlayTriangleInteractive) {
                Modifier.semantics { contentDescription = playRandomDescription }
            } else {
                Modifier.clearAndSetSemantics {}
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = HOME_HERO_PLAY_TRIANGLE_BOTTOM_OFFSET)
                    .size(HOME_HERO_PLAY_TRIANGLE_TOUCH_SIZE)
                    .zIndex(30f)
                    .testTag("home_hero_play_random")
                    .graphicsLayer {
                        val p = if (reducedMotion) 0f else scrollProgress()
                        alpha = playTriangleAlpha * HeroScrollMotion.playTriangleAlphaFactor(p)
                    }
                    .then(semanticsModifier)
                    .pressScale(interactionSource)
                    .clickable(
                        enabled = isPlayTriangleInteractive,
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onPlayRandomClick,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = VayuIcons.Play,
                    contentDescription = null,
                    tint = shadowColor,
                    modifier = Modifier
                        .size(HOME_HERO_PLAY_TRIANGLE_ICON_SIZE)
                        .offset(y = 1.5.dp)
                        .graphicsLayer {
                            scaleX = 1.06f
                            scaleY = 1.06f
                        },
                )
                Icon(
                    imageVector = VayuIcons.Play,
                    contentDescription = null,
                    tint = playTriangleColor,
                    modifier = Modifier.size(HOME_HERO_PLAY_TRIANGLE_ICON_SIZE),
                )
            }
        }
    }
}

@Composable
private fun HomeHeroStageCover(
    slot: HeroSlot,
    track: Track,
    size: Dp,
    cornerRadius: Dp,
    isHighlighted: Boolean,
    borderColor: Color,
    reducedMotion: Boolean,
    restOffsetFromApexCenterPx: Float,
    scrollProgress: () -> Float,
    interactive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val density = LocalDensity.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val maxDimPx = remember(size, density) {
        with(density) { size.roundToPx() }
            .coerceIn(64, TrackArtworkRequest.THUMBNAIL_DIM_PX)
    }
    val description = remember(track.title, track.artist) {
        if (track.artist.isNotBlank()) {
            "Play ${track.title}, ${track.artist}"
        } else {
            "Play ${track.title}"
        }
    }
    val semanticsModifier = if (interactive) {
        Modifier.semantics { contentDescription = description }
    } else {
        Modifier.clearAndSetSemantics {}
    }

    Box(
        modifier = modifier
            .size(size)
            .testTag("home_hero_cover_${slot.name.lowercase()}")
            .graphicsLayer {
                if (!reducedMotion) {
                    val t = HeroScrollMotion.transform(
                        p = scrollProgress(),
                        restOffsetFromApexCenter = restOffsetFromApexCenterPx,
                    )
                    translationY = t.translationY
                    scaleX = t.scale
                    scaleY = t.scale
                    alpha = t.alpha
                }
            }
            .pressScale(interactionSource)
            .shadow(
                elevation = if (isHighlighted) 14.dp else 10.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.50f),
            )
            .clip(shape)
            .clickable(
                enabled = interactive,
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .drawWithCache {
                val strokePx = if (isHighlighted) {
                    2.dp.toPx().coerceAtLeast(2f)
                } else {
                    1f.coerceAtLeast(1.dp.toPx().coerceAtMost(1.5f))
                }
                val r = cornerRadius.toPx()
                val inset = strokePx * 0.5f
                val borderTopLeft = androidx.compose.ui.geometry.Offset(inset, inset)
                val borderSize = androidx.compose.ui.geometry.Size(
                    width = (this.size.width - strokePx).coerceAtLeast(0f),
                    height = (this.size.height - strokePx).coerceAtLeast(0f),
                )
                val borderCorner = androidx.compose.ui.geometry.CornerRadius(
                    (r - inset).coerceAtLeast(0f),
                    (r - inset).coerceAtLeast(0f),
                )
                val stroke = Stroke(width = strokePx)
                onDrawWithContent {
                    drawContent()
                    drawRoundRect(
                        color = if (isHighlighted) colors.accent else borderColor,
                        topLeft = borderTopLeft,
                        size = borderSize,
                        cornerRadius = borderCorner,
                        style = stroke,
                    )
                }
            }
            .then(semanticsModifier),
    ) {
        AnimatedContent(
            targetState = track,
            contentKey = { it.mediaStoreId },
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                } else {
                    fadeIn(
                        animationSpec = tween(durationMillis = HOME_HERO_COVER_CROSSFADE_MS),
                    ) togetherWith fadeOut(
                        animationSpec = tween(durationMillis = HOME_HERO_COVER_CROSSFADE_MS),
                    )
                }
            },
            label = "home_hero_cover_${slot.name}",
            modifier = Modifier.fillMaxSize(),
        ) { currentTrack ->
            TrackArtworkBox(
                track = currentTrack,
                fallbackSeed = currentTrack.title + currentTrack.artist,
                shape = shape,
                largePlaceholder = false,
                maxDimensionPx = maxDimPx,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

internal data class HomeHeroPillUiState(
    val isVisible: Boolean,
    val showNowPlayingTag: Boolean,
)

internal fun resolveHomeHeroPillState(
    hasTrack: Boolean,
    isPlaying: Boolean,
): HomeHeroPillUiState = HomeHeroPillUiState(
    isVisible = hasTrack,
    showNowPlayingTag = hasTrack && isPlaying,
)

@Composable
private fun HomeHeroTextStack(
    highlightedTrack: Track?,
    currentOrLastPlayedTrack: Track?,
    isPlaying: Boolean,
    isLightHero: Boolean,
    primaryTextColor: Color,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val pillState = remember(currentOrLastPlayedTrack != null, isPlaying) {
        resolveHomeHeroPillState(
            hasTrack = currentOrLastPlayedTrack != null,
            isPlaying = isPlaying,
        )
    }
    val pillDotColor = if (isLightHero) primaryTextColor else colors.accent
    val innerTagFillColor = remember(isLightHero, primaryTextColor) {
        if (isLightHero) primaryTextColor.copy(alpha = 0.08f) else primaryTextColor.copy(alpha = 0.14f)
    }
    val titleStyle = remember(typography.nowPlayingTitle) {
        typography.nowPlayingTitle.copy(
            fontSize = 24.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val tagTextStyle = remember(typography.supportingLabel) {
        typography.supportingLabel.copy(
            fontSize = 12.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
        )
    }
    val nowPlayingLabel = stringResource(R.string.home_hero_now_playing).uppercase()

    BoxWithConstraints(modifier = modifier) {
        val pillMaxWidth = maxWidth * HOME_HERO_PILL_MAX_WIDTH_FRACTION

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (highlightedTrack != null) {
                AnimatedContent(
                    targetState = highlightedTrack,
                    contentKey = { it.mediaStoreId },
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(snap()) togetherWith fadeOut(snap())
                        } else {
                            fadeIn(
                                animationSpec = tween(durationMillis = HOME_HERO_BACKDROP_CROSSFADE_MS),
                            ) togetherWith fadeOut(
                                animationSpec = tween(durationMillis = HOME_HERO_BACKDROP_CROSSFADE_MS),
                            )
                        }
                    },
                    label = "home_hero_highlighted_line",
                    modifier = Modifier.padding(horizontal = HOME_HERO_TEXT_HORIZONTAL_PADDING),
                ) { track ->
                    Text(
                        text = track.title,
                        style = typography.artistMetadata.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (pillState.isVisible && currentOrLastPlayedTrack != null) {
                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    // Invisible reservation matching full-size pill (NOW PLAYING tag + 2 title lines)
                    // so the hero height and everything below never shift when playback toggles.
                    Column(
                        modifier = Modifier
                            .widthIn(
                                min = HOME_HERO_PILL_MIN_WIDTH,
                                max = pillMaxWidth,
                            )
                            .graphicsLayer { alpha = 0f }
                            .clearAndSetSemantics {}
                            .padding(
                                horizontal = HOME_HERO_PILL_HORIZONTAL_PADDING,
                                vertical = HOME_HERO_PILL_VERTICAL_PADDING,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.size(6.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = nowPlayingLabel,
                                style = tagTextStyle,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = " \n ",
                            style = titleStyle,
                            minLines = 2,
                            maxLines = 2,
                        )
                    }

                    GlassSurface(
                        style = GlassStyle.Floating,
                        shape = HomeHeroTitlePillShape,
                        immersiveDark = !isLightHero,
                        surfaceRole = SurfaceRole.PILL,
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .widthIn(
                                min = HOME_HERO_PILL_MIN_WIDTH,
                                max = pillMaxWidth,
                            ),
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                horizontal = HOME_HERO_PILL_HORIZONTAL_PADDING,
                                vertical = HOME_HERO_PILL_VERTICAL_PADDING,
                            ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            val tagEnter = remember(reducedMotion) {
                                if (reducedMotion) {
                                    fadeIn(snap()) + expandVertically(snap(), expandFrom = Alignment.Bottom)
                                } else {
                                    fadeIn(
                                        animationSpec = tween(
                                            durationMillis = HOME_HERO_PILL_SIZE_MS,
                                            easing = FastOutSlowInEasing,
                                        ),
                                    ) + expandVertically(
                                        animationSpec = tween(
                                            durationMillis = HOME_HERO_PILL_SIZE_MS,
                                            easing = FastOutSlowInEasing,
                                        ),
                                        expandFrom = Alignment.Bottom,
                                    )
                                }
                            }
                            val tagExit = remember(reducedMotion) {
                                if (reducedMotion) {
                                    fadeOut(snap()) + shrinkVertically(snap(), shrinkTowards = Alignment.Bottom)
                                } else {
                                    fadeOut(
                                        animationSpec = tween(
                                            durationMillis = HOME_HERO_PILL_SIZE_MS,
                                            easing = FastOutSlowInEasing,
                                        ),
                                    ) + shrinkVertically(
                                        animationSpec = tween(
                                            durationMillis = HOME_HERO_PILL_SIZE_MS,
                                            easing = FastOutSlowInEasing,
                                        ),
                                        shrinkTowards = Alignment.Bottom,
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = pillState.showNowPlayingTag,
                                enter = tagEnter,
                                exit = tagExit,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .drawBehind { drawRect(innerTagFillColor) },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .drawBehind { drawCircle(pillDotColor) },
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = nowPlayingLabel,
                                                style = tagTextStyle,
                                                color = primaryTextColor,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                }
                            }

                            Text(
                                text = currentOrLastPlayedTrack.title,
                                style = titleStyle,
                                color = primaryTextColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.semantics { heading() },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeHeroTopHeader(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    isLightHero: Boolean = MaterialTheme.colorScheme.background.luminance() > 0.5f,
    applyStatusBarPadding: Boolean = true,
    applyTopPadding: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
            .padding(
                start = HOME_HERO_STAGE_HORIZONTAL_PADDING,
                end = HOME_HERO_HEADER_END_PADDING,
                top = if (applyTopPadding) HOME_HERO_TOP_PADDING else 0.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(HomeHeroLogoShape)
                .semantics { contentDescription = "Vayu" },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_logo_tile),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = HOME_HERO_LOGO_SCALE
                        scaleY = HOME_HERO_LOGO_SCALE
                    },
            )
        }

        HomeSettingsCircleButton(
            onClick = onOpenSettings,
            isLightHero = isLightHero,
        )
    }
}

@Composable
internal fun HomeSettingsCircleButton(
    onClick: () -> Unit,
    isLightHero: Boolean = MaterialTheme.colorScheme.background.luminance() > 0.5f,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.home_action_settings)
    val colorScheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val fillColor = if (isLightHero) HomeHeroLightSettingsFillColor else HomeHeroSettingsFillColor
    val borderColor = if (isLightHero) colorScheme.onSurface.copy(alpha = 0.22f) else HomeHeroBorderColor
    val iconTint = if (isLightHero) colorScheme.onSurface else Color.White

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
                .size(40.dp)
                .clip(CircleShape)
                .indication(interactionSource, indication)
                .drawWithCache {
                    val strokePx = 1f.coerceAtLeast(1.dp.toPx().coerceAtMost(1.5f))
                    val circleRadius = (size.minDimension - strokePx) * 0.5f
                    val stroke = Stroke(width = strokePx)
                    onDrawBehind {
                        drawCircle(fillColor)
                        drawCircle(
                            color = borderColor,
                            radius = circleRadius,
                            style = stroke,
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = VayuIcons.Settings,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private const val HOME_HERO_BACKDROP_SCALE = 1.05f
private const val HOME_HERO_BACKDROP_ALPHA = 0.75f
private const val HOME_HERO_BACKDROP_CROSSFADE_MS = 500
private const val HOME_HERO_COVER_CROSSFADE_MS = 400
private const val HOME_HERO_PILL_SIZE_MS = 300
private const val HOME_HERO_PLAY_TRIANGLE_FADE_MS = 300
private const val HOME_HERO_PLAY_TRIANGLE_ALPHA = 0.85f
private const val HOME_HERO_LOGO_SCALE = 1.08f

private const val HOME_HERO_PILL_MAX_WIDTH_FRACTION = 0.90f

internal val HOME_HERO_SCROLL_COLLAPSE_DISTANCE = 220.dp

private val HOME_HERO_TOP_PADDING = 16.dp
private val HOME_HERO_BOTTOM_PADDING = 32.dp
private val HOME_HERO_BOTTOM_RADIUS = 24.dp
private val HOME_HERO_SHADOW_ELEVATION = 18.dp
private val HOME_HERO_STAGE_HEIGHT = 256.dp
private val HOME_HERO_TOP_COVER_SIZE = 64.dp
private val HOME_HERO_TOP_COVER_TOP = 0.dp
private val HOME_HERO_MID_COVER_SIZE = 72.dp
private val HOME_HERO_MID_COVER_TOP = 72.dp
private val HOME_HERO_APEX_COVER_SIZE = 96.dp
private val HOME_HERO_TOP_COVER_CENTER_Y = HOME_HERO_TOP_COVER_TOP + HOME_HERO_TOP_COVER_SIZE / 2
private val HOME_HERO_MID_COVER_CENTER_Y = HOME_HERO_MID_COVER_TOP + HOME_HERO_MID_COVER_SIZE / 2
private val HOME_HERO_APEX_CENTER_Y = HOME_HERO_STAGE_HEIGHT - HOME_HERO_APEX_COVER_SIZE / 2
private val HOME_HERO_PLAY_TRIANGLE_BOTTOM_OFFSET = 112.dp
private val HOME_HERO_PLAY_TRIANGLE_TOUCH_SIZE = 56.dp
private val HOME_HERO_PLAY_TRIANGLE_ICON_SIZE = 52.dp
private val HOME_HERO_STAGE_HORIZONTAL_PADDING = 16.dp
private val HOME_HERO_HEADER_END_PADDING = 12.dp
private val HOME_HERO_TOP_BAR_STAGE_GAP = 16.dp
private val HOME_HERO_STAGE_TEXT_GAP = 20.dp
private val HOME_HERO_TEXT_HORIZONTAL_PADDING = 20.dp
private val HOME_HERO_PILL_CORNER_RADIUS = 28.dp
private val HOME_HERO_PILL_HORIZONTAL_PADDING = 20.dp
private val HOME_HERO_PILL_VERTICAL_PADDING = 14.dp
private val HOME_HERO_PILL_MIN_WIDTH = 180.dp

private val HomeHeroShape = RoundedCornerShape(
    bottomStart = HOME_HERO_BOTTOM_RADIUS,
    bottomEnd = HOME_HERO_BOTTOM_RADIUS,
)
private val HomeHeroTitlePillShape = RoundedCornerShape(HOME_HERO_PILL_CORNER_RADIUS)
private val HomeHeroLogoShape = RoundedCornerShape(9.dp)
private val HomeHeroFallbackDarkSurface = Color(0xFF171513)
private val HomeHeroBorderColor = Color.White.copy(alpha = 0.25f)
private val HomeHeroSettingsFillColor = Color.Black.copy(alpha = 0.40f)
private val HomeHeroLightSettingsFillColor = Color.White.copy(alpha = 0.65f)
