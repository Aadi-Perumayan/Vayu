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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import com.example.vayu.R
import com.example.vayu.core.designsystem.GlassStyle
import com.example.vayu.core.designsystem.GlassSurface
import com.example.vayu.core.designsystem.SurfaceRole
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.Track
import com.example.vayu.playback.TrackArtworkRequest
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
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
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    showTopHeader: Boolean = true,
) {
    val colors = VayuThemeTokens.colors
    val motion = VayuThemeTokens.motion
    val statusBarTop = if (showTopHeader) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    } else {
        0.dp
    }
    val highlightedTrack = selection.highlightedTrack
    val fallbackDarkSurface = remember(colors.isLight, colors.primarySurface) {
        if (colors.isLight) HomeHeroFallbackDarkSurface else colors.primarySurface
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = HOME_HERO_SHADOW_ELEVATION,
                shape = HomeHeroShape,
                clip = true,
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.55f),
            )
            .clip(HomeHeroShape)
            .drawBehind {
                drawRect(fallbackDarkSurface)
            }
            .drawWithContent {
                drawContent()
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
                drawPath(
                    path = bottomBorderPath,
                    color = HomeHeroBorderColor,
                    style = Stroke(width = strokePx),
                )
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
                        animationSpec = tween(durationMillis = HOME_HERO_CROSSFADE_MS),
                    ) togetherWith fadeOut(
                        animationSpec = tween(durationMillis = HOME_HERO_CROSSFADE_MS),
                    )
                }
            },
            label = "home_hero_background",
            modifier = Modifier.matchParentSize(),
        ) { bgTrack ->
            HomeHeroArtworkBackdrop(
                track = bgTrack,
                fallbackSurface = fallbackDarkSurface,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.50f),
                            0.5f to Color.Black.copy(alpha = 0.20f),
                            1.0f to Color.Black.copy(alpha = 0.20f),
                        ),
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.75f),
                        ),
                    )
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
                    applyStatusBarPadding = false,
                    applyTopPadding = false,
                )
            }

            if (!selection.isEmpty) {
                Spacer(modifier = Modifier.height(HOME_HERO_TOP_BAR_STAGE_GAP))

                HomeHeroVStage(
                    selection = selection,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HOME_HERO_STAGE_HORIZONTAL_PADDING),
                )

                Spacer(modifier = Modifier.height(HOME_HERO_STAGE_TEXT_GAP))

                HomeHeroTextStack(
                    highlightedTrack = highlightedTrack,
                    currentOrLastPlayedTrack = currentOrLastPlayedTrack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HOME_HERO_TEXT_HORIZONTAL_PADDING),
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
    val context = LocalContext.current
    Box(
        modifier = modifier.drawBehind { drawRect(fallbackSurface) },
    ) {
        if (track != null) {
            val request = remember(
                context,
                track.mediaStoreId,
                track.dateModifiedSec,
                track.albumArtUri,
                track.contentUri,
                track.format,
            ) {
                buildTrackHeroRequest(
                    context = context,
                    track = track,
                    maxDimensionPx = HOME_HERO_BACKDROP_DIM_PX,
                )
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = HOME_HERO_BACKDROP_SCALE
                        scaleY = HOME_HERO_BACKDROP_SCALE
                        alpha = HOME_HERO_BACKDROP_ALPHA
                    },
            )
        }
    }
}

@Composable
private fun HomeHeroVStage(
    selection: HomeHeroSelection,
    modifier: Modifier = Modifier,
) {
    val highlightedSlot = selection.highlightedSlot

    Box(
        modifier = modifier.height(HOME_HERO_STAGE_HEIGHT),
    ) {
        selection[HeroSlot.TOP_LEFT]?.let { track ->
            HomeHeroStageCover(
                track = track,
                size = 64.dp,
                cornerRadius = 12.dp,
                isHighlighted = highlightedSlot == HeroSlot.TOP_LEFT,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 0.dp, y = 0.dp),
            )
        }

        selection[HeroSlot.MID_LEFT]?.let { track ->
            HomeHeroStageCover(
                track = track,
                size = 72.dp,
                cornerRadius = 12.dp,
                isHighlighted = highlightedSlot == HeroSlot.MID_LEFT,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 60.dp, y = 72.dp),
            )
        }

        selection[HeroSlot.MID_RIGHT]?.let { track ->
            HomeHeroStageCover(
                track = track,
                size = 72.dp,
                cornerRadius = 12.dp,
                isHighlighted = highlightedSlot == HeroSlot.MID_RIGHT,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-60).dp, y = 72.dp),
            )
        }

        selection[HeroSlot.TOP_RIGHT]?.let { track ->
            HomeHeroStageCover(
                track = track,
                size = 64.dp,
                cornerRadius = 12.dp,
                isHighlighted = highlightedSlot == HeroSlot.TOP_RIGHT,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 0.dp, y = 0.dp),
            )
        }

        selection[HeroSlot.APEX]?.let { track ->
            HomeHeroStageCover(
                track = track,
                size = 96.dp,
                cornerRadius = 16.dp,
                isHighlighted = highlightedSlot == HeroSlot.APEX,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(20f),
            )
        }
    }
}

@Composable
private fun HomeHeroStageCover(
    track: Track,
    size: Dp,
    cornerRadius: Dp,
    isHighlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val density = LocalDensity.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val maxDimPx = remember(size, density) {
        with(density) { size.roundToPx() }
            .coerceIn(64, TrackArtworkRequest.THUMBNAIL_DIM_PX)
    }
    val description = remember(track.title, track.artist) {
        if (track.artist.isNotBlank()) {
            "Cover: ${track.title}, ${track.artist}"
        } else {
            "Cover: ${track.title}"
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = if (isHighlighted) 14.dp else 10.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.50f),
                spotColor = Color.Black.copy(alpha = 0.55f),
            )
            .clip(shape)
            .drawWithContent {
                drawContent()
                val strokePx = if (isHighlighted) {
                    2.dp.toPx().coerceAtLeast(2f)
                } else {
                    1f.coerceAtLeast(1.dp.toPx().coerceAtMost(1.5f))
                }
                val borderColor = if (isHighlighted) colors.accent else HomeHeroBorderColor
                val r = cornerRadius.toPx()
                val inset = strokePx * 0.5f
                drawRoundRect(
                    color = borderColor,
                    topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(
                        width = (this.size.width - strokePx).coerceAtLeast(0f),
                        height = (this.size.height - strokePx).coerceAtLeast(0f),
                    ),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                        (r - inset).coerceAtLeast(0f),
                        (r - inset).coerceAtLeast(0f),
                    ),
                    style = Stroke(width = strokePx),
                )
            }
            .semantics { contentDescription = description },
    ) {
        TrackArtworkBox(
            track = track,
            fallbackSeed = track.title + track.artist,
            shape = shape,
            largePlaceholder = false,
            maxDimensionPx = maxDimPx,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun HomeHeroTextStack(
    highlightedTrack: Track?,
    currentOrLastPlayedTrack: Track?,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (highlightedTrack != null) {
            val highlightedLine = remember(highlightedTrack.title, highlightedTrack.artist) {
                if (highlightedTrack.artist.isNotBlank()) {
                    "${highlightedTrack.title} · ${highlightedTrack.artist}"
                } else {
                    highlightedTrack.title
                }
            }
            Text(
                text = highlightedLine,
                style = typography.artistMetadata.copy(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }

        if (currentOrLastPlayedTrack != null) {
            Spacer(modifier = Modifier.height(12.dp))

            GlassSurface(
                style = GlassStyle.Floating,
                shape = CircleShape,
                immersiveDark = true,
                surfaceRole = SurfaceRole.PILL,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .drawBehind { drawCircle(colors.accent) },
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.home_hero_now_playing).uppercase(),
                        style = typography.supportingLabel.copy(
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = currentOrLastPlayedTrack.title,
                style = typography.nowPlayingTitle.copy(
                    fontSize = 24.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { heading() },
            )

            Spacer(modifier = Modifier.height(6.dp))

            val metaLine = remember(currentOrLastPlayedTrack.artist, currentOrLastPlayedTrack.album) {
                listOf(currentOrLastPlayedTrack.artist, currentOrLastPlayedTrack.album)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
            }
            Text(
                text = metaLine,
                style = typography.artistMetadata.copy(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                ),
                color = Color.White.copy(alpha = 0.70f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun HomeHeroTopHeader(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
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
                .size(40.dp)
                .clip(CircleShape)
                .indication(interactionSource, indication)
                .drawBehind {
                    drawCircle(HomeHeroSettingsFillColor)
                    val strokePx = 1f.coerceAtLeast(1.dp.toPx().coerceAtMost(1.5f))
                    drawCircle(
                        color = HomeHeroBorderColor,
                        radius = (size.minDimension - strokePx) * 0.5f,
                        style = Stroke(width = strokePx),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = VayuIcons.Settings,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private const val HOME_HERO_BACKDROP_DIM_PX = 512
private const val HOME_HERO_BACKDROP_SCALE = 1.05f
private const val HOME_HERO_BACKDROP_ALPHA = 0.75f
private const val HOME_HERO_CROSSFADE_MS = 500
private const val HOME_HERO_LOGO_SCALE = 1.08f

private val HOME_HERO_TOP_PADDING = 16.dp
private val HOME_HERO_BOTTOM_PADDING = 32.dp
private val HOME_HERO_BOTTOM_RADIUS = 24.dp
private val HOME_HERO_SHADOW_ELEVATION = 18.dp
private val HOME_HERO_STAGE_HEIGHT = 256.dp
private val HOME_HERO_STAGE_HORIZONTAL_PADDING = 16.dp
private val HOME_HERO_HEADER_END_PADDING = 12.dp
private val HOME_HERO_TOP_BAR_STAGE_GAP = 16.dp
private val HOME_HERO_STAGE_TEXT_GAP = 20.dp
private val HOME_HERO_TEXT_HORIZONTAL_PADDING = 20.dp

private val HomeHeroShape = RoundedCornerShape(
    bottomStart = HOME_HERO_BOTTOM_RADIUS,
    bottomEnd = HOME_HERO_BOTTOM_RADIUS,
)
private val HomeHeroLogoShape = RoundedCornerShape(9.dp)
private val HomeHeroFallbackDarkSurface = Color(0xFF171513)
private val HomeHeroBorderColor = Color.White.copy(alpha = 0.25f)
private val HomeHeroSettingsFillColor = Color.Black.copy(alpha = 0.40f)
