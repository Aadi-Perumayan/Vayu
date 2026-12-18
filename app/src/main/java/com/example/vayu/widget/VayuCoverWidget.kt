package com.example.vayu.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.datastore.preferences.core.Preferences
import androidx.glance.currentState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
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
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.unit.ColorProvider
import com.example.vayu.R
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
            val maskedBitmap by produceState<Bitmap?>(initialValue = null, state.maskedCoverPath) {
                value = withContext(Dispatchers.IO) {
                    entryPoint.widgetCoverCache().decodeCachedBitmap(state.maskedCoverPath)
                }
            }
            val colors = remember(state) { resolveWidgetColorsForState(context, state) }
            VayuCoverWidgetContent(
                context = context,
                state = state,
                maskedBitmap = maskedBitmap,
                colors = colors,
            )
        }
    }
}

class VayuCoverWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VayuCoverWidget()
}

@Composable
private fun VayuCoverWidgetContent(
    context: Context,
    state: WidgetDisplayState,
    maskedBitmap: Bitmap?,
    colors: WidgetColors,
) {
    val hasTrack = state.trackId != null && !state.title.isNullOrBlank()
    val coverCd = if (hasTrack) {
        val title = state.title!!
        val artist = state.artist.orEmpty()
        if (artist.isNotBlank()) {
            "Open Now Playing, $title by $artist"
        } else {
            "Open Now Playing, $title"
        }
    } else {
        context.getString(R.string.widget_nothing_playing)
    }
    val coverAction = if (hasTrack) {
        WidgetNavigation.openNowPlayingAction(context)
    } else {
        WidgetNavigation.openAppAction(context)
    }

    val activeTint = ColorProvider(Color(0xFFF7F4EF))
    val disabledTint = ColorProvider(Color(0x66F7F4EF))
    val playFillColor = ColorProvider(Color(colors.accentArgb))
    val playIconColor = ColorProvider(Color(WidgetColorLogic.pickContrastInk(colors.accentArgb)))

    Box(
        modifier = GlanceModifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val provider = if (maskedBitmap != null) {
            ImageProvider(maskedBitmap)
        } else {
            ImageProvider(R.drawable.ic_widget_logo)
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

        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(bottom = 6.dp, start = 6.dp, end = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CoverWidgetIconButton(
                    resId = R.drawable.ic_widget_previous,
                    contentDescription = context.getString(R.string.widget_cd_previous),
                    tint = if (hasTrack) activeTint else disabledTint,
                    enabled = hasTrack,
                    onClick = actionRunCallback<WidgetPreviousAction>(),
                )
                Spacer(modifier = GlanceModifier.size(2.dp))
                CoverWidgetPlayCircleButton(
                    resId = if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                    contentDescription = context.getString(
                        if (state.isPlaying) R.string.widget_cd_pause else R.string.widget_cd_play,
                    ),
                    fillColor = playFillColor,
                    iconTint = playIconColor,
                    onClick = actionRunCallback<WidgetPlayPauseAction>(),
                )
                Spacer(modifier = GlanceModifier.size(2.dp))
                CoverWidgetIconButton(
                    resId = R.drawable.ic_widget_next,
                    contentDescription = context.getString(R.string.widget_cd_next),
                    tint = if (hasTrack) activeTint else disabledTint,
                    enabled = hasTrack,
                    onClick = actionRunCallback<WidgetNextAction>(),
                )
            }
        }
    }
}

@Composable
private fun CoverWidgetPlayCircleButton(
    resId: Int,
    contentDescription: String,
    fillColor: ColorProvider,
    iconTint: ColorProvider,
    onClick: Action,
) {
    Box(
        modifier = GlanceModifier
            .size(42.dp)
            .cornerRadius(21.dp)
            .background(fillColor)
            .clickable(onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(resId),
            contentDescription = contentDescription,
            colorFilter = ColorFilter.tint(iconTint),
            modifier = GlanceModifier.size(19.dp),
        )
    }
}

@Composable
private fun CoverWidgetIconButton(
    resId: Int,
    contentDescription: String,
    tint: ColorProvider,
    enabled: Boolean,
    onClick: Action,
) {
    val baseModifier = GlanceModifier
        .size(40.dp)
        .padding(9.dp)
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
