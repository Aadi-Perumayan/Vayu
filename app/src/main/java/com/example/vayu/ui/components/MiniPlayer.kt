package com.example.vayu.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.vayu.core.designsystem.GlassStyle
import com.example.vayu.core.designsystem.GlassSurface
import com.example.vayu.core.designsystem.LocalVayuBackdropSource
import com.example.vayu.core.designsystem.SurfaceRole
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuGlassSpec
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuMeshBackground
import com.example.vayu.core.designsystem.VayuTheme
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.ProgressBarStyle
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.playback.QueueEntry
import com.example.vayu.ui.navigation.LocalAnimatedVisibilityScope
import com.example.vayu.ui.navigation.LocalSharedTransitionScope
import com.example.vayu.ui.navigation.SharedCoverType
import com.example.vayu.ui.navigation.buildSharedCoverKey
import com.example.vayu.ui.navigation.sharedCoverBounds
import com.example.vayu.ui.player.drawWavyProgressBar
import com.example.vayu.ui.player.rememberWavyPhaseState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun MiniPlayer(
    playbackState: PlaybackUiState,
    positionMsFlow: StateFlow<Long>,
    onExpandNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = LocalSharedTransitionScope.current,
    animatedVisibilityScope: AnimatedVisibilityScope? = LocalAnimatedVisibilityScope.current,
    isProgressActive: Boolean = true,
) {
    val track = playbackState.currentTrack ?: return
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val motion = VayuThemeTokens.motion
    val jumpHost = LocalJumpToCurrentTrackHost.current

    val artistTextStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(fontSize = 14.sp, lineHeight = 20.sp)
    }

    var horizontalDragTotal by remember { mutableFloatStateOf(0f) }
    var verticalDragTotal by remember { mutableFloatStateOf(0f) }

    val playPulseScale = remember { Animatable(1f) }
    var previousIsPlaying by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(playbackState.isPlaying) {
        val prev = previousIsPlaying
        previousIsPlaying = playbackState.isPlaying
        if (prev != null && prev != playbackState.isPlaying && !motion.reducedMotion) {
            playPulseScale.snapTo(1.10f)
            playPulseScale.animateTo(1f, animationSpec = motion.quickPressSpring())
        }
    }

    val veilAlphaOverride = if (colors.isLight) {
        MINI_PLAYER_LIGHT_VEIL_ALPHA
    } else {
        MINI_PLAYER_DARK_VEIL_ALPHA
    }
    val bodyInteractionSource = remember { MutableInteractionSource() }

    GlassSurface(
        style = GlassStyle.Floating,
        shape = shapes.pill,
        veilAlphaOverride = veilAlphaOverride,
        surfaceRole = SurfaceRole.PILL,
        backdrop = LocalVayuBackdropSource.current,
        blurRadius = VayuGlassSpec.PILL_BLUR_RADIUS,
        ambientGlow = true,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.standard)
            .pressScale(bodyInteractionSource)
            .heightIn(min = MINI_PLAYER_MIN_HEIGHT)
            .pointerInput(track.mediaStoreId) {
                detectHorizontalDragGestures(
                    onDragStart = { horizontalDragTotal = 0f },
                    onHorizontalDrag = { _, dragAmount -> horizontalDragTotal += dragAmount },
                    onDragEnd = {
                        when {
                            horizontalDragTotal <= -SWIPE_THRESHOLD_PX -> onSkipNext()
                            horizontalDragTotal >= SWIPE_THRESHOLD_PX -> onSkipPrevious()
                        }
                        horizontalDragTotal = 0f
                    },
                    onDragCancel = { horizontalDragTotal = 0f },
                )
            }
            .pointerInput(track.mediaStoreId) {
                detectVerticalDragGestures(
                    onDragStart = { verticalDragTotal = 0f },
                    onVerticalDrag = { _, dragAmount -> verticalDragTotal += dragAmount },
                    onDragEnd = {
                        if (verticalDragTotal <= -SWIPE_UP_THRESHOLD_PX) {
                            onExpandNowPlaying()
                        }
                        verticalDragTotal = 0f
                    },
                    onDragCancel = { verticalDragTotal = 0f },
                )
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MINI_PLAYER_MIN_HEIGHT),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = MINI_PLAYER_MIN_HEIGHT)
                    .padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val playStateAnnouncement = if (playbackState.isPlaying) "Playing" else "Paused"
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = MINI_PLAYER_MIN_HEIGHT)
                        .testTag("mini_player_open")
                        .clickable(
                            interactionSource = bodyInteractionSource,
                            indication = if (motion.reducedMotion) LocalIndication.current else null,
                            onClickLabel = "Open Now Playing",
                            role = Role.Button,
                            onClick = onExpandNowPlaying,
                        )
                        .semantics(mergeDescendants = true) {
                            contentDescription = "Now playing: ${track.title} by ${track.artist}"
                            stateDescription = playStateAnnouncement
                        }
                        .padding(
                            start = 10.dp,
                            end = spacing.compact,
                            top = 10.dp,
                            bottom = 10.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val nowPlayingCoverKey = buildSharedCoverKey(SharedCoverType.NOW_PLAYING)
                    Box(
                        modifier = Modifier
                            .size(MINI_PLAYER_THUMBNAIL_SIZE)
                            .sharedCoverBounds(
                                sharedKey = nowPlayingCoverKey,
                                shape = shapes.thumbnail,
                                zIndexInOverlay = 2f,
                                sharedTransitionScopeOverride = sharedTransitionScope,
                                animatedVisibilityScopeOverride = animatedVisibilityScope,
                            ),
                    ) {
                        AnimatedContent(
                            targetState = track,
                            contentKey = { it.mediaStoreId },
                            transitionSpec = {
                                fadeIn(motion.shortTween(240)) togetherWith fadeOut(motion.shortTween(200))
                            },
                            label = "miniPlayerArtworkCrossfade",
                        ) { targetTrack ->
                            TrackThumbnail(
                                track = targetTrack,
                                size = MINI_PLAYER_THUMBNAIL_SIZE,
                                cornerShape = shapes.thumbnail,
                                sharedCoverKey = nowPlayingCoverKey,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(spacing.standard))

                    Column(modifier = Modifier.weight(1f)) {
                        VayuColorText(
                            text = track.title,
                            style = typography.trackTitle,
                            fontWeight = FontWeight.Bold,
                            color = { colors.primaryText },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        VayuColorText(
                            text = track.artist,
                            style = artistTextStyle,
                            color = { colors.secondaryText },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                MiniPlayerJumpButtonSlot(jumpHost = jumpHost)

                IconButton(
                    onClick = onTogglePlayPause,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color.Unspecified,
                        disabledContainerColor = Color.Transparent,
                        disabledContentColor = Color.Unspecified,
                    ),
                    modifier = Modifier
                        .size(spacing.minTouchTarget)
                        .scale(playPulseScale.value)
                        .semantics {
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play"
                            stateDescription = playStateAnnouncement
                        },
                ) {
                    AnimatedContent(
                        targetState = playbackState.isPlaying,
                        transitionSpec = {
                            if (motion.reducedMotion) {
                                fadeIn(motion.shortFade()) togetherWith fadeOut(motion.shortFade())
                            } else {
                                (fadeIn(motion.shortFade()) + scaleIn(
                                    initialScale = 0.85f,
                                    animationSpec = motion.quickPressSpring(),
                                )) togetherWith (fadeOut(motion.shortFade()) + scaleOut(
                                    targetScale = 0.85f,
                                    animationSpec = motion.shortFade(),
                                ))
                            }
                        },
                        label = "miniPlayerPlayPauseIcon",
                    ) { playing ->
                        VayuTintedIcon(
                            imageVector = if (playing) VayuIcons.Pause else VayuIcons.Play,
                            contentDescription = null,
                            tint = { colors.primaryText },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onSkipNext,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color.Unspecified,
                        disabledContainerColor = Color.Transparent,
                        disabledContentColor = Color.Unspecified,
                    ),
                    modifier = Modifier.size(spacing.minTouchTarget),
                ) {
                    VayuTintedIcon(
                        imageVector = VayuIcons.Next,
                        contentDescription = "Next track",
                        tint = { colors.primaryText },
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            MiniPlayerProgressLine(
                trackId = track.mediaStoreId,
                isPlaying = playbackState.isPlaying,
                isActive = isProgressActive,
                durationMs = playbackState.durationMs,
                positionMsFlow = positionMsFlow,
                reducedMotion = motion.reducedMotion,
                accentColorProvider = { colors.accent },
                trackColorProvider = { colors.rail },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = MINI_PLAYER_PROGRESS_HORIZONTAL_INSET),
            )
        }
    }
}

@Composable
private fun MiniPlayerJumpButtonSlot(
    jumpHost: JumpToCurrentTrackHost?,
) {
    if (jumpHost == null) return
    val motion = VayuThemeTokens.motion
    val enterTransition = remember(motion) {
        if (motion.reducedMotion) {
            fadeIn(animationSpec = tween(durationMillis = JUMP_REDUCED_FADE_IN_MS))
        } else {
            fadeIn(animationSpec = motion.shortTween(160)) +
                scaleIn(
                    initialScale = JUMP_ENTRY_SCALE,
                    animationSpec = motion.floatSpring(),
                ) +
                expandHorizontally(
                    animationSpec = motion.intSizeSpring(),
                    expandFrom = Alignment.End,
                )
        }
    }
    val exitTransition = remember(motion) {
        if (motion.reducedMotion) {
            fadeOut(animationSpec = tween(durationMillis = JUMP_REDUCED_FADE_OUT_MS))
        } else {
            fadeOut(animationSpec = motion.shortTween(140)) +
                scaleOut(
                    targetScale = JUMP_ENTRY_SCALE,
                    animationSpec = motion.floatSpring(),
                ) +
                shrinkHorizontally(
                    animationSpec = motion.intSizeSpring(),
                    shrinkTowards = Alignment.End,
                )
        }
    }
    AnimatedVisibility(
        visible = jumpHost.canJump,
        enter = enterTransition,
        exit = exitTransition,
    ) {
        JumpToCurrentTrackIconButton(
            onClick = jumpHost::jump,
        )
    }
}

@Composable
private fun MiniPlayerProgressLine(
    trackId: Long,
    isPlaying: Boolean,
    isActive: Boolean,
    durationMs: Long,
    positionMsFlow: StateFlow<Long>,
    reducedMotion: Boolean,
    accentColorProvider: () -> Color,
    trackColorProvider: () -> Color,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val layoutDirection = LocalLayoutDirection.current
    val currentDurationMs by rememberUpdatedState(durationMs)
    val progressAnimatable = remember {
        Animatable(computeMiniPlayerProgressFraction(positionMsFlow.value, durationMs))
    }
    val tracker = remember { ProgressTrackerState() }

    LaunchedEffect(
        positionMsFlow,
        lifecycleOwner,
        trackId,
        isPlaying,
        isActive,
        reducedMotion,
    ) {
        if (!isActive) {
            progressAnimatable.snapTo(
                computeMiniPlayerProgressFraction(positionMsFlow.value, currentDurationMs),
            )
            tracker.previousTrackId = trackId
            tracker.previousPositionMs = positionMsFlow.value
            return@LaunchedEffect
        }

        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            positionMsFlow.collectLatest { positionMs ->
                val targetFraction = computeMiniPlayerProgressFraction(positionMs, currentDurationMs)
                val updateMode = resolveMiniPlayerProgressUpdate(
                    previousTrackId = tracker.previousTrackId,
                    currentTrackId = trackId,
                    previousPositionMs = tracker.previousPositionMs,
                    currentPositionMs = positionMs,
                    isPlaying = isPlaying,
                    reducedMotion = reducedMotion,
                )
                tracker.previousTrackId = trackId
                tracker.previousPositionMs = positionMs

                when (updateMode) {
                    ProgressUpdateMode.SNAP -> progressAnimatable.snapTo(targetFraction)
                    ProgressUpdateMode.SMOOTH -> progressAnimatable.animateTo(
                        targetValue = targetFraction,
                        animationSpec = tween(
                            durationMillis = MINI_PLAYER_PROGRESS_SMOOTH_MS,
                            easing = LinearEasing,
                        ),
                    )
                }
            }
        }
    }

    val progressBarStyle = VayuThemeTokens.progressBarStyle
    val isWavy = progressBarStyle == ProgressBarStyle.WAVY
    val wavePhaseState = rememberWavyPhaseState(
        isAnimating = isWavy && isPlaying && isActive && !reducedMotion,
    )
    val wavyPath = remember { Path() }

    if (isWavy) {
        Canvas(
            modifier = modifier
                .height(MINI_PLAYER_PROGRESS_WAVY_HEIGHT),
        ) {
            val fraction = progressAnimatable.value.coerceIn(0f, 1f)
            val isRtl = layoutDirection == LayoutDirection.Rtl
            if (isRtl) {
                scale(scaleX = -1f, scaleY = 1f, pivot = center) {
                    drawWavyProgressBar(
                        fraction = fraction,
                        trackColor = trackColorProvider(),
                        activeColor = accentColorProvider(),
                        railHeightPx = 2.dp.toPx(),
                        amplitudePx = 1.6.dp.toPx(),
                        wavelengthPx = 20.dp.toPx(),
                        phaseRad = wavePhaseState.value,
                        wavyPath = wavyPath,
                    )
                }
            } else {
                drawWavyProgressBar(
                    fraction = fraction,
                    trackColor = trackColorProvider(),
                    activeColor = accentColorProvider(),
                    railHeightPx = 2.dp.toPx(),
                    amplitudePx = 1.6.dp.toPx(),
                    wavelengthPx = 20.dp.toPx(),
                    phaseRad = wavePhaseState.value,
                    wavyPath = wavyPath,
                )
            }
        }
    } else {
        Box(
            modifier = modifier
                .height(MINI_PLAYER_PROGRESS_HEIGHT)
                .clip(CircleShape)
                .drawBehind { drawRect(trackColorProvider()) },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val fraction = progressAnimatable.value
                        scaleX = fraction
                        transformOrigin = TransformOrigin(
                            pivotFractionX = if (layoutDirection == LayoutDirection.Rtl) 1f else 0f,
                            pivotFractionY = 0.5f,
                        )
                    }
                    .drawBehind {
                        if (progressAnimatable.value > 0f) {
                            drawRect(accentColorProvider())
                        }
                    },
            )
        }
    }
}

private class ProgressTrackerState(
    var previousTrackId: Long? = null,
    var previousPositionMs: Long? = null,
)

internal enum class ProgressUpdateMode {
    SNAP,
    SMOOTH,
}

internal fun computeMiniPlayerProgressFraction(
    positionMs: Long,
    durationMs: Long,
): Float = if (durationMs > 0L) {
    (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
} else {
    0f
}

internal fun resolveMiniPlayerProgressUpdate(
    previousTrackId: Long?,
    currentTrackId: Long,
    previousPositionMs: Long?,
    currentPositionMs: Long,
    isPlaying: Boolean,
    reducedMotion: Boolean,
): ProgressUpdateMode {
    if (previousTrackId != currentTrackId) return ProgressUpdateMode.SNAP
    if (previousPositionMs == null) return ProgressUpdateMode.SNAP
    if (reducedMotion || !isPlaying) return ProgressUpdateMode.SNAP
    if (currentPositionMs <= previousPositionMs) return ProgressUpdateMode.SNAP
    val deltaMs = currentPositionMs - previousPositionMs
    return if (deltaMs > MANUAL_SEEK_THRESHOLD_MS) {
        ProgressUpdateMode.SNAP
    } else {
        ProgressUpdateMode.SMOOTH
    }
}

internal const val MINI_PLAYER_DARK_VEIL_ALPHA = VayuGlassSpec.DARK_PILL_GLASS_ALPHA
internal const val MINI_PLAYER_LIGHT_VEIL_ALPHA = VayuGlassSpec.LIGHT_PILL_GLASS_ALPHA
internal const val MINI_PLAYER_PROGRESS_SMOOTH_MS = 180
internal const val MANUAL_SEEK_THRESHOLD_MS = 1_200L

private val MINI_PLAYER_MIN_HEIGHT = 64.dp
private val MINI_PLAYER_THUMBNAIL_SIZE = 44.dp
private val MINI_PLAYER_PROGRESS_HEIGHT = 3.dp
private val MINI_PLAYER_PROGRESS_WAVY_HEIGHT = 6.dp
private val MINI_PLAYER_PROGRESS_HORIZONTAL_INSET = 32.dp
private const val JUMP_ENTRY_SCALE = 0.85f
private const val JUMP_REDUCED_FADE_IN_MS = 120
private const val JUMP_REDUCED_FADE_OUT_MS = 100
private const val SWIPE_THRESHOLD_PX = 96f
private const val SWIPE_UP_THRESHOLD_PX = 72f

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun MiniPlayerPreviewHost(
    themeMode: ThemeMode,
    dynamicArtworkEnabled: Boolean,
    samplePalette: CoverPalette?,
) {
    val track = Track(
        mediaStoreId = 1L,
        contentUri = "content://media/external/audio/media/1",
        title = "Clair de Lune (Suite bergamasque, L. 75)",
        artist = "Claude Debussy · Studio Recording",
        artistId = 1L,
        album = "Complete Piano Works",
        albumId = 1L,
        albumArtist = null,
        genre = "Classical",
        trackNumber = 3,
        year = 2021,
        durationMs = 300_000L,
        sizeBytes = 32_000_000L,
        mimeType = "audio/flac",
        format = AudioFormat.FLAC,
        displayName = "clair.flac",
        relativePath = "Music/Classical/",
        dateAddedSec = 1_700_000_000L,
        dateModifiedSec = 1_700_000_000L,
        isTagFallbackChecked = true,
    )
    val state = PlaybackUiState(
        queue = listOf(QueueEntry(1L, track)),
        currentIndex = 0,
        isPlaying = true,
        durationMs = track.durationMs,
    )
    VayuTheme(
        themeMode = themeMode,
        dynamicPalette = samplePalette,
        dynamicArtworkEnabled = dynamicArtworkEnabled,
    ) {
        val colors = VayuThemeTokens.colors
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (dynamicArtworkEnabled && samplePalette != null) {
                VayuMeshBackground(
                    isDynamicMeshActive = true,
                    isDarkAppearance = themeMode == ThemeMode.DARK,
                    dynamicArtworkEnabled = true,
                    isBedsideVisible = false,
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background),
                )
            }
            SharedTransitionLayout {
                AnimatedVisibility(visible = true) {
                    MiniPlayer(
                        playbackState = state,
                        positionMsFlow = remember { MutableStateFlow(135_000L) },
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this@AnimatedVisibility,
                        onExpandNowPlaying = {},
                        onTogglePlayPause = {},
                        onSkipNext = {},
                        onSkipPrevious = {},
                    )
                }
            }
        }
    }
}

private fun miniPlayerPreviewPalette(appearance: CoverAppearance): CoverPalette {
    val pixels = IntArray(16) { index ->
        when (index) {
            0, 1, 4, 5 -> 0xFFC26A27.toInt()
            2, 3, 6, 7 -> 0xFF3E6C96.toInt()
            8, 9, 12, 13 -> 0xFF7B3B48.toInt()
            else -> 0xFF285E58.toInt()
        }
    }
    return CoverPalette.extract(CoverPixels(4, 4, pixels), appearance)
}

@Preview(name = "MiniPlayer - Default Dark", showBackground = true, widthDp = 412)
@Composable
private fun MiniPlayerDefaultDarkPreview() {
    MiniPlayerPreviewHost(
        themeMode = ThemeMode.DARK,
        dynamicArtworkEnabled = false,
        samplePalette = null,
    )
}

@Preview(name = "MiniPlayer - Default Light", showBackground = true, widthDp = 412)
@Composable
private fun MiniPlayerDefaultLightPreview() {
    MiniPlayerPreviewHost(
        themeMode = ThemeMode.LIGHT,
        dynamicArtworkEnabled = false,
        samplePalette = null,
    )
}

@Preview(name = "MiniPlayer - Dynamic Dark", showBackground = true, widthDp = 412)
@Composable
private fun MiniPlayerDynamicDarkPreview() {
    MiniPlayerPreviewHost(
        themeMode = ThemeMode.DARK,
        dynamicArtworkEnabled = true,
        samplePalette = miniPlayerPreviewPalette(CoverAppearance.DARK),
    )
}

@Preview(name = "MiniPlayer - Dynamic Light", showBackground = true, widthDp = 412)
@Composable
private fun MiniPlayerDynamicLightPreview() {
    MiniPlayerPreviewHost(
        themeMode = ThemeMode.LIGHT,
        dynamicArtworkEnabled = true,
        samplePalette = miniPlayerPreviewPalette(CoverAppearance.LIGHT),
    )
}

@Preview(name = "MiniPlayer - 200% Font Scale", showBackground = true, widthDp = 412, fontScale = 2.0f)
@Composable
private fun MiniPlayerLargeFontPreview() {
    MiniPlayerPreviewHost(
        themeMode = ThemeMode.DARK,
        dynamicArtworkEnabled = true,
        samplePalette = miniPlayerPreviewPalette(CoverAppearance.DARK),
    )
}
