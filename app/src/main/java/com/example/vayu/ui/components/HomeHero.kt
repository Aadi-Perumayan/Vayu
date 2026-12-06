package com.example.vayu.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.toNowPlayingDarkVayuColors
import com.example.vayu.playback.EmbeddedArtworkLoader
import com.example.vayu.ui.screens.HomeHeroEyebrow
import com.example.vayu.ui.screens.HomeHeroSubject
import com.example.vayu.ui.screens.isHeroSubjectPlaying
import com.example.vayu.ui.theme.rememberDarkCoverPalette
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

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
    dynamicArtworkEnabled: Boolean = true,
    embeddedArtworkLoader: EmbeddedArtworkLoader? = null,
    showTopHeader: Boolean = true,
) {
    val motion = VayuThemeTokens.motion
    val statusBarTop = if (showTopHeader) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    } else {
        0.dp
    }
    val minHeight = HOME_HERO_MIN_HEIGHT + statusBarTop
    val topHeaderClearance = if (showTopHeader) {
        statusBarTop + HOME_HERO_HEADER_TOP_PADDING + 48.dp + 16.dp
    } else {
        HOME_HERO_STANDALONE_TOP_PADDING
    }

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

    val crossfadeSpec = remember(motion.reducedMotion) {
        if (motion.reducedMotion) {
            snap<Float>()
        } else {
            tween<Float>(durationMillis = HOME_HERO_CROSSFADE_MS)
        }
    }

    val heroShape = if (showTopHeader) HomeHeroShape else HomeHeroStandaloneShape

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(heroShape),
    ) {
        Crossfade(
            targetState = subject,
            animationSpec = crossfadeSpec,
            label = "home_hero_subject",
            modifier = Modifier.fillMaxWidth(),
        ) { activeSubject ->
            val titleSizeSp = remember(activeSubject.title) {
                resolveHomeHeroTitleSizeSp(activeSubject.title)
            }
            val titleLineHeightSp = remember(titleSizeSp) {
                when (titleSizeSp) {
                    44 -> 48
                    36 -> 40
                    else -> 36
                }
            }
            val eyebrowText = stringResource(
                when (activeSubject.eyebrow) {
                    HomeHeroEyebrow.CONTINUE_LISTENING -> R.string.home_hero_eyebrow_continue_listening
                    HomeHeroEyebrow.JUST_ADDED -> R.string.home_hero_eyebrow_just_added
                },
            )
            val isHeroPlaying = isHeroSubjectPlaying(
                heroSubject = activeSubject,
                loadedTrackId = latestActiveTrackId,
                isPlaying = latestIsPlaying,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight),
            ) {
                HomeHeroBackground(
                    subject = activeSubject,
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
                            bottom = HOME_HERO_BOTTOM_PADDING,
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
                        text = activeSubject.title,
                        color = HomeHeroCreamColor,
                        fontSize = titleSizeSp.sp,
                        lineHeight = titleLineHeightSp.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.065).em,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )

                    if (activeSubject.artist.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = activeSubject.artist,
                            color = HomeHeroMutedCreamColor,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    HomeHeroPlayPill(
                        isPlaying = isHeroPlaying,
                        onClick = { latestOnPlayClick() },
                    )
                }
            }
        }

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
private const val HOME_HERO_CROSSFADE_MS = 300
private const val HOME_HERO_COLLAGE_ROTATION_DEG = -16f

private val HOME_HERO_MIN_HEIGHT = 430.dp
private val HOME_HERO_HORIZONTAL_PADDING = 20.dp
private val HOME_HERO_HEADER_END_PADDING = 18.dp
private val HOME_HERO_HEADER_TOP_PADDING = 12.dp
private val HOME_HERO_STANDALONE_TOP_PADDING = 32.dp
private val HOME_HERO_BOTTOM_PADDING = 24.dp
private val HOME_HERO_TILE_GAP = 12.dp
private val HOME_HERO_TILE_CORNER_RADIUS = 26.dp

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
