package com.example.vayu.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.vayu.R
import com.example.vayu.core.designsystem.resolveBaseColorScheme
import com.example.vayu.core.model.CoverShape
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.palette.CoverColorSample
import com.example.vayu.core.palette.CoverCorner
import com.example.vayu.core.palette.CoverZonePosition
import com.example.vayu.core.palette.ZoneColorSample
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class VayuWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(180.dp, 56.dp),
            DpSize(250.dp, 56.dp),
            DpSize(320.dp, 56.dp),
            DpSize(180.dp, 96.dp),
            DpSize(210.dp, 96.dp),
            DpSize(250.dp, 96.dp),
            DpSize(320.dp, 110.dp),
            DpSize(180.dp, 150.dp),
            DpSize(210.dp, 150.dp),
            DpSize(250.dp, 150.dp),
            DpSize(320.dp, 150.dp),
        ),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java,
        )

        provideContent {
            val prefs = currentState<Preferences>()
            val state = remember(prefs) { WidgetDisplayState.fromPreferences(prefs) }
            val coverBitmap by produceState<Bitmap?>(initialValue = null, state.rawCoverPath) {
                value = withContext(Dispatchers.IO) {
                    entryPoint.widgetCoverCache().decodeCachedBitmap(state.rawCoverPath)
                }
            }
            val size = LocalSize.current
            val density = context.resources.displayMetrics.density
            val widthPx = (size.width.value * density).roundToInt()
            val heightPx = (size.height.value * density).roundToInt()
            val cornerRadiusPx = WIDGET_CORNER_RADIUS_DP * density
            val shapeTag = state.coverShape.storedValue
            val bgBitmap by produceState<Bitmap?>(
                initialValue = null,
                state.trackId,
                state.rawCoverPath,
                widthPx,
                heightPx,
                state.amoledBlack,
                shapeTag,
            ) {
                value = if (state.trackId != null && state.hasCover && !state.rawCoverPath.isNullOrBlank()) {
                    entryPoint.widgetCoverCache().getOrCreateBlurredBackground(
                        trackId = state.trackId,
                        rawCoverPath = state.rawCoverPath,
                        targetWidthPx = widthPx,
                        targetHeightPx = heightPx,
                        cornerRadiusPx = cornerRadiusPx,
                        amoledBlack = state.amoledBlack,
                        shapeTag = shapeTag,
                    )
                } else {
                    null
                }
            }
            val colors = remember(state) { resolveWidgetColorsForState(context, state) }
            val layoutConfig = WidgetLayoutLogic.resolve(
                widthDp = size.width.value,
                heightDp = size.height.value,
            )
            VayuWidgetContent(
                context = context,
                state = state,
                coverBitmap = coverBitmap,
                bgBitmap = bgBitmap,
                coverCache = entryPoint.widgetCoverCache(),
                density = density,
                colors = colors,
                size = size,
                layoutConfig = layoutConfig,
            )
        }
    }

    companion object {
        private const val WIDGET_CORNER_RADIUS_DP = 26f
    }
}

class VayuWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VayuWidget()
}

internal fun resolveWidgetColorsForState(context: Context, state: WidgetDisplayState): WidgetColors {
    val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val isDark = when (state.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }
    val (scheme, _) = resolveBaseColorScheme(
        context = context,
        colorTheme = state.colorTheme,
        isDark = isDark,
    )
    val coverSample = if (!state.coverIsNeutral && state.coverColorArgb != null) {
        CoverColorSample(
            zoneColors = listOf(ZoneColorSample(state.coverColorArgb, CoverZonePosition.CENTER)),
            brightestCorner = CoverCorner.TOP_LEFT,
            isNeutral = false,
        )
    } else {
        null
    }
    return WidgetColorLogic.resolve(
        baseBackgroundArgb = scheme.surfaceContainer.toArgb(),
        baseAccentArgb = scheme.primary.toArgb(),
        coverSample = coverSample,
        isDark = isDark,
        amoledBlack = state.amoledBlack,
    )
}

@Composable
private fun VayuWidgetContent(
    context: Context,
    state: WidgetDisplayState,
    coverBitmap: Bitmap?,
    bgBitmap: Bitmap?,
    coverCache: WidgetCoverCache,
    density: Float,
    colors: WidgetColors,
    size: DpSize,
    layoutConfig: WidgetLayoutConfig,
) {
    val hasTrack = state.trackId != null && !state.title.isNullOrBlank()
    val hasBlurredBg = hasTrack && state.hasCover && bgBitmap != null
    val titleText = if (hasTrack) state.title!! else context.getString(R.string.widget_nothing_playing)
    val artistText = if (hasTrack) state.artist.orEmpty() else ""
    val bodyAction = if (hasTrack) {
        WidgetNavigation.openNowPlayingAction(context)
    } else {
        WidgetNavigation.openAppAction(context)
    }
    val bodyCd = if (hasTrack) {
        if (artistText.isNotBlank()) {
            "Open Now Playing, $titleText by $artistText"
        } else {
            "Open Now Playing, $titleText"
        }
    } else {
        context.getString(R.string.widget_nothing_playing)
    }

    val playFillArgb = colors.accentArgb
    val playIconArgb = WidgetColorLogic.pickContrastInk(playFillArgb)

    val primaryTextColor = if (hasBlurredBg) {
        ColorProvider(Color(0xFFFFFFFF))
    } else {
        ColorProvider(Color(colors.primaryTextArgb))
    }
    val secondaryTextColor = if (hasBlurredBg) {
        ColorProvider(Color(0xB3FFFFFF))
    } else {
        ColorProvider(Color(colors.secondaryTextArgb))
    }
    val controlActiveColor = if (hasBlurredBg) {
        ColorProvider(Color(0xFFFFFFFF))
    } else {
        ColorProvider(Color(colors.primaryTextArgb))
    }
    val controlDisabledColor = if (hasBlurredBg) {
        ColorProvider(Color(0x66FFFFFF))
    } else {
        ColorProvider(Color(colors.disabledIconArgb))
    }
    val trackColorArgb = if (hasBlurredBg) {
        0x40FFFFFF
    } else {
        Color(colors.primaryTextArgb).copy(alpha = 0.22f).toArgb()
    }
    val playFillColor = ColorProvider(Color(playFillArgb))
    val playIconColor = ColorProvider(Color(playIconArgb))

    val isFull = layoutConfig.mode == WidgetLayoutMode.FULL
    val fullPaddingDp = 12.dp
    val fullGapDp = 12.dp
    val availableWidthDp = (size.width - fullPaddingDp * 2).coerceAtLeast(120.dp)
    val availableHeightDp = (size.height - fullPaddingDp * 2).coerceAtLeast(36.dp)
    val fullPlayButtonSizeDp = when {
        availableHeightDp < 80.dp -> 36.dp
        availableHeightDp < 100.dp -> 42.dp
        else -> 48.dp
    }
    val fullSideButtonSizeDp = when {
        availableHeightDp < 80.dp -> 32.dp
        availableHeightDp < 100.dp -> 36.dp
        else -> 40.dp
    }
    val controlsWidthDp = if (layoutConfig.showPrevious) {
        fullPlayButtonSizeDp + fullSideButtonSizeDp * 2 + 8.dp
    } else {
        fullPlayButtonSizeDp + fullSideButtonSizeDp + 4.dp
    }
    val maxCoverForWidth = (availableWidthDp - fullGapDp - controlsWidthDp).coerceAtLeast(48.dp)
    val fullCoverSizeDp = minOf(availableHeightDp, maxCoverForWidth).coerceIn(48.dp, 126.dp)
    val stripHorizontalPaddingDp = 12.dp
    val stripTopPaddingDp = 5.dp
    val stripBottomPaddingDp = 7.dp
    val stripCoverSizeDp = minOf(34.dp, (size.height - 22.dp).coerceAtLeast(26.dp))
    val titleMaxLines = if (availableHeightDp >= 96.dp) 2 else 1
    val progressPercent = if (hasTrack) state.progressPercent else null
    val progressBarHeightDp = 4.dp
    val progressBarWidthDp = if (isFull) {
        (availableWidthDp - fullCoverSizeDp - fullGapDp).coerceAtLeast(48.dp)
    } else {
        (size.width - stripHorizontalPaddingDp * 2).coerceAtLeast(48.dp)
    }
    val progressBarBitmap = if (progressPercent != null) {
        val barWidthPx = (progressBarWidthDp.value * density).roundToInt().coerceAtLeast(16)
        val barHeightPx = (progressBarHeightDp.value * density).roundToInt().coerceAtLeast(4)
        remember(progressPercent, barWidthPx, barHeightPx, trackColorArgb, playFillArgb) {
            coverCache.getOrCreateProgressBarBitmap(
                widthPx = barWidthPx,
                heightPx = barHeightPx,
                progressPercent = progressPercent,
                trackArgb = trackColorArgb,
                fillArgb = playFillArgb,
            )
        }
    } else {
        null
    }

    val rootModifier = if (hasBlurredBg) {
        GlanceModifier.fillMaxSize()
    } else {
        GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(colors.backgroundArgb)))
            .cornerRadius(26.dp)
    }

    Box(modifier = rootModifier) {
        if (hasBlurredBg) {
            Image(
                provider = ImageProvider(bgBitmap!!),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxSize(),
            )
        }

        if (isFull) {
            Row(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(fullPaddingDp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WidgetCoverArt(
                    coverBitmap = coverBitmap,
                    coverShape = state.coverShape,
                    sizeDp = fullCoverSizeDp,
                    contentDescription = bodyCd,
                    onClick = bodyAction,
                )
                Spacer(modifier = GlanceModifier.width(fullGapDp))
                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight()
                            .clickable(bodyAction)
                            .semantics { contentDescription = bodyCd },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = titleText,
                            maxLines = titleMaxLines,
                            style = TextStyle(
                                color = primaryTextColor,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        if (layoutConfig.showArtist && artistText.isNotBlank()) {
                            Spacer(modifier = GlanceModifier.height(2.dp))
                            Text(
                                text = artistText,
                                maxLines = 1,
                                style = TextStyle(
                                    color = secondaryTextColor,
                                    fontSize = 12.sp,
                                ),
                            )
                        }
                    }
                    Spacer(modifier = GlanceModifier.height(if (availableHeightDp < 80.dp) 2.dp else 4.dp))
                    WidgetControlsRow(
                        context = context,
                        isPlaying = state.isPlaying,
                        hasTrack = hasTrack,
                        showPrevious = layoutConfig.showPrevious,
                        activeColor = controlActiveColor,
                        disabledColor = controlDisabledColor,
                        playFillColor = playFillColor,
                        playIconColor = playIconColor,
                        playButtonSizeDp = fullPlayButtonSizeDp,
                        sideButtonSizeDp = fullSideButtonSizeDp,
                    )
                    if (progressPercent != null && progressBarBitmap != null) {
                        Spacer(modifier = GlanceModifier.height(if (availableHeightDp >= 100.dp) 6.dp else 4.dp))
                        Image(
                            provider = ImageProvider(progressBarBitmap),
                            contentDescription = "Progress, $progressPercent percent",
                            contentScale = ContentScale.FillBounds,
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .height(progressBarHeightDp),
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(
                        start = stripHorizontalPaddingDp,
                        end = stripHorizontalPaddingDp,
                        top = stripTopPaddingDp,
                        bottom = stripBottomPaddingDp,
                    ),
            ) {
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WidgetCoverArt(
                        coverBitmap = coverBitmap,
                        coverShape = state.coverShape,
                        sizeDp = stripCoverSizeDp,
                        contentDescription = bodyCd,
                        onClick = bodyAction,
                    )
                    Spacer(modifier = GlanceModifier.width(12.dp))
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxHeight()
                            .clickable(bodyAction)
                            .semantics { contentDescription = bodyCd },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = titleText,
                            maxLines = 1,
                            style = TextStyle(
                                color = primaryTextColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    WidgetControlsRow(
                        context = context,
                        isPlaying = state.isPlaying,
                        hasTrack = hasTrack,
                        showPrevious = layoutConfig.showPrevious,
                        activeColor = controlActiveColor,
                        disabledColor = controlDisabledColor,
                        playFillColor = playFillColor,
                        playIconColor = playIconColor,
                        playButtonSizeDp = 34.dp,
                        sideButtonSizeDp = 30.dp,
                    )
                }
                if (progressPercent != null && progressBarBitmap != null) {
                    Spacer(modifier = GlanceModifier.height(3.dp))
                    Image(
                        provider = ImageProvider(progressBarBitmap),
                        contentDescription = "Progress, $progressPercent percent",
                        contentScale = ContentScale.FillBounds,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(progressBarHeightDp),
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetCoverArt(
    coverBitmap: Bitmap?,
    coverShape: CoverShape,
    sizeDp: Dp,
    contentDescription: String,
    onClick: Action,
) {
    val radiusDp = when (coverShape) {
        CoverShape.CIRCLE -> sizeDp / 2
        CoverShape.SQUARE -> 0.dp
        CoverShape.ROUNDED -> if (sizeDp >= 72.dp) 16.dp else 10.dp
    }
    val innerRadiusDp = (radiusDp - 1.dp).coerceAtLeast(0.dp)
    val provider = if (coverBitmap != null) {
        ImageProvider(coverBitmap)
    } else {
        ImageProvider(R.drawable.ic_widget_logo)
    }
    Box(
        modifier = GlanceModifier
            .size(sizeDp)
            .cornerRadius(radiusDp)
            .background(ColorProvider(Color(0x38FFFFFF)))
            .padding(1.dp)
            .clickable(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = provider,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(innerRadiusDp),
        )
    }
}

@Composable
private fun WidgetControlsRow(
    context: Context,
    isPlaying: Boolean,
    hasTrack: Boolean,
    showPrevious: Boolean,
    activeColor: ColorProvider,
    disabledColor: ColorProvider,
    playFillColor: ColorProvider,
    playIconColor: ColorProvider,
    playButtonSizeDp: Dp,
    sideButtonSizeDp: Dp,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showPrevious) {
            WidgetIconButton(
                resId = R.drawable.ic_widget_previous,
                contentDescription = context.getString(R.string.widget_cd_previous),
                tint = if (hasTrack) activeColor else disabledColor,
                enabled = hasTrack,
                buttonSizeDp = sideButtonSizeDp,
                onClick = actionRunCallback<WidgetPreviousAction>(),
            )
            Spacer(modifier = GlanceModifier.width(2.dp))
        }
        WidgetPlayCircleButton(
            resId = if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
            contentDescription = context.getString(
                if (isPlaying) R.string.widget_cd_pause else R.string.widget_cd_play,
            ),
            fillColor = playFillColor,
            iconTint = playIconColor,
            sizeDp = playButtonSizeDp,
            onClick = actionRunCallback<WidgetPlayPauseAction>(),
        )
        Spacer(modifier = GlanceModifier.width(2.dp))
        WidgetIconButton(
            resId = R.drawable.ic_widget_next,
            contentDescription = context.getString(R.string.widget_cd_next),
            tint = if (hasTrack) activeColor else disabledColor,
            enabled = hasTrack,
            buttonSizeDp = sideButtonSizeDp,
            onClick = actionRunCallback<WidgetNextAction>(),
        )
    }
}

@Composable
private fun WidgetPlayCircleButton(
    resId: Int,
    contentDescription: String,
    fillColor: ColorProvider,
    iconTint: ColorProvider,
    sizeDp: Dp,
    onClick: Action,
) {
    Box(
        modifier = GlanceModifier
            .size(sizeDp)
            .cornerRadius(sizeDp / 2)
            .background(fillColor)
            .clickable(onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(resId),
            contentDescription = contentDescription,
            colorFilter = ColorFilter.tint(iconTint),
            modifier = GlanceModifier.size(if (sizeDp >= 46.dp) 22.dp else 18.dp),
        )
    }
}

@Composable
private fun WidgetIconButton(
    resId: Int,
    contentDescription: String,
    tint: ColorProvider,
    enabled: Boolean,
    buttonSizeDp: Dp,
    onClick: Action,
) {
    val baseModifier = GlanceModifier
        .size(buttonSizeDp)
        .semantics { this.contentDescription = contentDescription }
    val modifier = if (enabled) baseModifier.clickable(onClick) else baseModifier
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(resId),
            contentDescription = contentDescription,
            colorFilter = ColorFilter.tint(tint),
            modifier = GlanceModifier.size(20.dp),
        )
    }
}
