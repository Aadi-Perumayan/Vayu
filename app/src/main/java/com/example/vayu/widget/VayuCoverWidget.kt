package com.example.vayu.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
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
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.vayu.R
import com.example.vayu.core.model.CoverShape
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class VayuCoverWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java,
        )

        provideContent {
            val prefs = currentState<Preferences>()
            val state = remember(prefs) { WidgetDisplayState.fromPreferences(prefs) }
            val size = LocalSize.current
            val widgetSizeDp = minOf(size.width.value, size.height.value).coerceAtLeast(80f)
            val scale = (widgetSizeDp / 110f).coerceIn(0.8f, 1.8f)
            val density = context.resources.displayMetrics.density
            val ringSizePx = (widgetSizeDp * density).roundToInt().coerceIn(64, WidgetCoverCache.MAX_RING_PX)
            val pxPerDp = ringSizePx / widgetSizeDp
            val isCircle = state.coverShape == CoverShape.CIRCLE
            val colors = remember(state) { resolveWidgetColorsForState(context, state) }
            val hasTrack = state.trackId != null && !state.title.isNullOrBlank()

            val maskedBitmap by produceState<Bitmap?>(initialValue = null, state.maskedCoverPath) {
                value = if (hasTrack) {
                    withContext(Dispatchers.IO) {
                        entryPoint.widgetCoverCache().decodeCachedBitmap(state.maskedCoverPath)
                    }
                } else {
                    null
                }
            }

            val progressPercent = state.progressPercent
            val ringBitmap by produceState<Bitmap?>(
                initialValue = null,
                hasTrack,
                ringSizePx,
                isCircle,
                progressPercent,
                colors.accentArgb,
            ) {
                value = if (hasTrack && progressPercent != null) {
                    withContext(Dispatchers.Default) {
                        entryPoint.widgetCoverCache().getOrCreateProgressRingBitmap(
                            sizePx = ringSizePx,
                            insetPx = (2f * scale) * pxPerDp,
                            strokeWidthPx = (2.5f * scale) * pxPerDp,
                            isCircle = isCircle,
                            progressPercent = progressPercent,
                            trackArgb = 0x24FFFFFF,
                            fillArgb = colors.accentArgb,
                        )
                    }
                } else {
                    null
                }
            }

            if (hasTrack) {
                VayuCoverPlayingContent(
                    context = context,
                    state = state,
                    maskedBitmap = maskedBitmap,
                    ringBitmap = ringBitmap,
                    colors = colors,
                    scale = scale,
                    widgetHeightDp = widgetSizeDp,
                )
            } else {
                VayuCoverIdleContent(
                    context = context,
                    state = state,
                    colors = colors,
                    scale = scale,
                    widgetHeightDp = widgetSizeDp,
                )
            }
        }
    }
}

class VayuCoverWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VayuCoverWidget()
}

@Composable
private fun VayuCoverPlayingContent(
    context: Context,
    state: WidgetDisplayState,
    maskedBitmap: Bitmap?,
    ringBitmap: Bitmap?,
    colors: WidgetColors,
    scale: Float,
    widgetHeightDp: Float,
) {
    val title = state.title.orEmpty()
    val artist = state.artist.orEmpty()
    val coverCd = if (artist.isNotBlank()) {
        "Open Now Playing, $title by $artist"
    } else {
        "Open Now Playing, $title"
    }
    val coverAction = WidgetNavigation.openNowPlayingAction(context)

    val whiteInk = ColorProvider(Color(0xFFFFFFFF))
    val artistInk = ColorProvider(Color(0xA6FFFFFF))
    val playFillColor = ColorProvider(Color(colors.accentArgb))
    val playIconColor = ColorProvider(Color(WidgetColorLogic.pickContrastInk(colors.accentArgb)))

    val prevVisualDp = (28f * scale).dp
    val playVisualDp = (38f * scale).coerceIn(36f, 40f * scale).dp
    val touchTargetDp = 40.dp
    val sidePadPerButton = ((touchTargetDp - prevVisualDp) / 2).coerceAtLeast(0.dp)
    val gapSpacerDp = (8.dp * scale - sidePadPerButton).coerceAtLeast(1.dp)
    val nudgeDownDp = (12f * scale).dp
    val showArtist = artist.isNotBlank() && widgetHeightDp >= 125f

    Box(
        modifier = GlanceModifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val provider = if (maskedBitmap != null) {
            ImageProvider(maskedBitmap)
        } else {
            ImageProvider(R.drawable.ic_logo_tile)
        }
        Image(
            provider = provider,
            contentDescription = coverCd,
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier
                .fillMaxSize()
                .clickable(coverAction)
                .semantics { contentDescription = coverCd },
        )

        if (ringBitmap != null) {
            Image(
                provider = ImageProvider(ringBitmap),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier.fillMaxSize(),
            )
        }

        // Controls row centred, nudged 6 dp below centre
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(top = nudgeDownDp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CoverWidgetSideButton(
                    resId = R.drawable.ic_widget_previous,
                    contentDescription = context.getString(R.string.widget_cd_previous),
                    visualSizeDp = prevVisualDp,
                    touchSizeDp = touchTargetDp,
                    iconTint = whiteInk,
                    onClick = actionRunCallback<WidgetPreviousAction>(),
                )
                Spacer(modifier = GlanceModifier.width(gapSpacerDp))
                CoverWidgetPlayCircleButton(
                    resId = if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                    contentDescription = context.getString(
                        if (state.isPlaying) R.string.widget_cd_pause else R.string.widget_cd_play,
                    ),
                    visualSizeDp = playVisualDp,
                    touchSizeDp = maxOf(touchTargetDp, playVisualDp),
                    fillColor = playFillColor,
                    iconTint = playIconColor,
                    onClick = actionRunCallback<WidgetPlayPauseAction>(),
                )
                Spacer(modifier = GlanceModifier.width(gapSpacerDp))
                CoverWidgetSideButton(
                    resId = R.drawable.ic_widget_next,
                    contentDescription = context.getString(R.string.widget_cd_next),
                    visualSizeDp = prevVisualDp,
                    touchSizeDp = touchTargetDp,
                    iconTint = whiteInk,
                    onClick = actionRunCallback<WidgetNextAction>(),
                )
            }
        }

        // Bottom-centred title + optional artist constrained to the circle's inscribed square (~0.70 x diameter)
        val inscribedWidthDp = WidgetLayoutLogic.circleInscribedSquareDp(widgetHeightDp).dp
        val bottomInsetDp = WidgetLayoutLogic.circleInscribedMarginDp(widgetHeightDp).dp
        val titleSizeSp = WidgetLayoutLogic.circleTextSizeSp(title, isTitle = true).sp
        val artistSizeSp = WidgetLayoutLogic.circleTextSizeSp(artist, isTitle = false).sp
        Box(
            modifier = GlanceModifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = GlanceModifier
                    .width(inscribedWidthDp)
                    .padding(
                        start = 4.dp,
                        end = 4.dp,
                        bottom = bottomInsetDp,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    maxLines = 1,
                    style = TextStyle(
                        color = whiteInk,
                        fontSize = titleSizeSp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                    ),
                )
                if (showArtist) {
                    Text(
                        text = artist,
                        maxLines = 1,
                        style = TextStyle(
                            color = artistInk,
                            fontSize = artistSizeSp,
                            textAlign = TextAlign.Center,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun VayuCoverIdleContent(
    context: Context,
    state: WidgetDisplayState,
    colors: WidgetColors,
    scale: Float,
    widgetHeightDp: Float,
) {
    val openAppAction = WidgetNavigation.openAppAction(context)
    val idleBgColor = if (state.amoledBlack) Color(0xFF000000) else Color(0xFF141318)
    val borderColor = ColorProvider(Color(0x1CFFFFFF))
    val accentColor = Color(colors.accentArgb)
    val pillFill = ColorProvider(accentColor.copy(alpha = 0.12f))
    val pillBorder = ColorProvider(accentColor.copy(alpha = 0.25f))
    val pillInk = ColorProvider(accentColor)
    val cornerDp = (28f * scale).dp
    val logoSizeDp = (if (widgetHeightDp < 120f) 44f else 56f * scale).dp
    val resumeLabel = context.getString(R.string.widget_resume_last)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(cornerDp)
            .background(borderColor)
            .padding(1.dp)
            .clickable(openAppAction)
            .semantics { contentDescription = context.getString(R.string.widget_nothing_playing) },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(cornerDp - 1.dp)
                .background(ColorProvider(idleBgColor))
                .padding(horizontal = (10f * scale).dp, vertical = (6f * scale).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_logo_tile),
                contentDescription = null,
                modifier = GlanceModifier.size(logoSizeDp),
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = context.getString(R.string.widget_nothing_playing),
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(Color(0xE0FFFFFF)),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                ),
            )
            Text(
                text = context.getString(R.string.widget_tap_to_play),
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(Color(0x7AFFFFFF)),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                ),
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .cornerRadius(99.dp)
                    .background(pillBorder)
                    .padding(1.dp)
                    .clickable(actionRunCallback<WidgetPlayPauseAction>())
                    .semantics { contentDescription = resumeLabel },
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = GlanceModifier
                        .cornerRadius(98.dp)
                        .background(pillFill)
                        .padding(horizontal = (10f * scale).dp, vertical = (5f * scale).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_play),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(pillInk),
                        modifier = GlanceModifier.size(11.dp),
                    )
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    Text(
                        text = resumeLabel,
                        maxLines = 1,
                        style = TextStyle(
                            color = pillInk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun CoverWidgetPlayCircleButton(
    resId: Int,
    contentDescription: String,
    visualSizeDp: Dp,
    touchSizeDp: Dp,
    fillColor: ColorProvider,
    iconTint: ColorProvider,
    onClick: Action,
) {
    Box(
        modifier = GlanceModifier
            .size(touchSizeDp)
            .clickable(onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = GlanceModifier
                .size(visualSizeDp)
                .cornerRadius(visualSizeDp / 2)
                .background(fillColor),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(resId),
                contentDescription = contentDescription,
                colorFilter = ColorFilter.tint(iconTint),
                modifier = GlanceModifier.size((visualSizeDp.value * 0.48f).dp),
            )
        }
    }
}

@Composable
private fun CoverWidgetSideButton(
    resId: Int,
    contentDescription: String,
    visualSizeDp: Dp,
    touchSizeDp: Dp,
    iconTint: ColorProvider,
    onClick: Action,
) {
    Box(
        modifier = GlanceModifier
            .size(touchSizeDp)
            .clickable(onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = GlanceModifier
                .size(visualSizeDp)
                .cornerRadius(visualSizeDp / 2)
                .background(ColorProvider(Color(0x24FFFFFF)))
                .padding(1.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius((visualSizeDp - 2.dp) / 2)
                    .background(ColorProvider(Color(0x8C000000))),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(resId),
                    contentDescription = contentDescription,
                    colorFilter = ColorFilter.tint(iconTint),
                    modifier = GlanceModifier.size((visualSizeDp.value * 0.56f).dp),
                )
            }
        }
    }
}
