package com.example.vayu.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.datastore.preferences.core.Preferences
import androidx.glance.currentState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
            val colors = remember(state) { resolveColorsForState(context, state) }
            val size = LocalSize.current
            val layoutConfig = WidgetLayoutLogic.resolve(
                widthDp = size.width.value,
                heightDp = size.height.value,
            )
            VayuWidgetContent(
                context = context,
                state = state,
                coverBitmap = coverBitmap,
                colors = colors,
                size = size,
                layoutConfig = layoutConfig,
            )
        }
    }

    private fun resolveColorsForState(context: Context, state: WidgetDisplayState): WidgetColors {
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
}

class VayuWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VayuWidget()
}

@Composable
private fun VayuWidgetContent(
    context: Context,
    state: WidgetDisplayState,
    coverBitmap: Bitmap?,
    colors: WidgetColors,
    size: DpSize,
    layoutConfig: WidgetLayoutConfig,
) {
    val hasTrack = state.trackId != null && !state.title.isNullOrBlank()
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

    val bgColor = ColorProvider(Color(colors.backgroundArgb))
    val primaryTextColor = ColorProvider(Color(colors.primaryTextArgb))
    val secondaryTextColor = ColorProvider(Color(colors.secondaryTextArgb))
    val disabledColor = ColorProvider(Color(colors.disabledIconArgb))

    val isFull = layoutConfig.mode == WidgetLayoutMode.FULL
    val outerPaddingDp = if (isFull) 10.dp else 8.dp
    val availableWidthDp = (size.width - outerPaddingDp * 2).coerceAtLeast(120.dp)
    val availableHeightDp = (size.height - outerPaddingDp * 2).coerceAtLeast(36.dp)
    val buttonCount = if (layoutConfig.showPrevious) 3 else 2
    val controlsWidthDp = (buttonCount * 40).dp
    val coverSpacerDp = if (size.width < 240.dp) 8.dp else 10.dp
    val maxCoverForWidth = (availableWidthDp - coverSpacerDp - controlsWidthDp).coerceAtLeast(48.dp)
    val fullCoverSizeDp = minOf(availableHeightDp, maxCoverForWidth).coerceIn(48.dp, 104.dp)
    val stripCoverSizeDp = minOf(40.dp, availableHeightDp)
    val titleMaxLines = if (availableHeightDp >= 96.dp) 2 else 1

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(bgColor)
            .cornerRadius(24.dp)
            .padding(outerPaddingDp),
    ) {
        if (isFull) {
            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WidgetCoverArt(
                    coverBitmap = coverBitmap,
                    coverShape = state.coverShape,
                    sizeDp = fullCoverSizeDp,
                    contentDescription = bodyCd,
                    onClick = bodyAction,
                )
                Spacer(modifier = GlanceModifier.width(coverSpacerDp))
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
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    WidgetControlsRow(
                        context = context,
                        isPlaying = state.isPlaying,
                        hasTrack = hasTrack,
                        showPrevious = layoutConfig.showPrevious,
                        activeColor = primaryTextColor,
                        disabledColor = disabledColor,
                    )
                }
            }
        } else {
            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WidgetCoverArt(
                    coverBitmap = coverBitmap,
                    coverShape = state.coverShape,
                    sizeDp = stripCoverSizeDp,
                    contentDescription = bodyCd,
                    onClick = bodyAction,
                )
                Spacer(modifier = GlanceModifier.width(10.dp))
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
                Spacer(modifier = GlanceModifier.width(4.dp))
                WidgetControlsRow(
                    context = context,
                    isPlaying = state.isPlaying,
                    hasTrack = hasTrack,
                    showPrevious = layoutConfig.showPrevious,
                    activeColor = primaryTextColor,
                    disabledColor = disabledColor,
                )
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
        CoverShape.ROUNDED -> if (sizeDp >= 72.dp) 18.dp else 10.dp
    }
    val provider = if (coverBitmap != null) {
        ImageProvider(coverBitmap)
    } else {
        ImageProvider(R.drawable.ic_widget_logo)
    }
    Image(
        provider = provider,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = GlanceModifier
            .size(sizeDp)
            .cornerRadius(radiusDp)
            .clickable(onClick),
    )
}

@Composable
private fun WidgetControlsRow(
    context: Context,
    isPlaying: Boolean,
    hasTrack: Boolean,
    showPrevious: Boolean,
    activeColor: ColorProvider,
    disabledColor: ColorProvider,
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
                onClick = actionRunCallback<WidgetPreviousAction>(),
            )
        }
        WidgetIconButton(
            resId = if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
            contentDescription = context.getString(
                if (isPlaying) R.string.widget_cd_pause else R.string.widget_cd_play,
            ),
            tint = activeColor,
            enabled = true,
            onClick = actionRunCallback<WidgetPlayPauseAction>(),
        )
        WidgetIconButton(
            resId = R.drawable.ic_widget_next,
            contentDescription = context.getString(R.string.widget_cd_next),
            tint = if (hasTrack) activeColor else disabledColor,
            enabled = hasTrack,
            onClick = actionRunCallback<WidgetNextAction>(),
        )
    }
}

@Composable
private fun WidgetIconButton(
    resId: Int,
    contentDescription: String,
    tint: ColorProvider,
    enabled: Boolean,
    onClick: Action,
) {
    val baseModifier = GlanceModifier
        .size(40.dp)
        .padding(8.dp)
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
            modifier = GlanceModifier.size(22.dp),
        )
    }
}
