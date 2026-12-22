package com.example.vayu.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.SongPostcardStats
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.formatPostcardDate
import com.example.vayu.core.model.formatPostcardDayStreak
import com.example.vayu.core.model.formatPostcardGreetingMonth
import com.example.vayu.core.model.formatPostcardObsessionRange
import com.example.vayu.core.model.formatPostcardRepeat
import com.example.vayu.core.share.ShareCardRenderer
import com.example.vayu.ui.components.TrackArtworkBox
import com.example.vayu.ui.components.VayuSheet
import com.example.vayu.ui.player.loadTrackCoverSoftwareBitmap
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.ZoneId
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

internal const val POSTCARD_WIDTH_PX = 1080
internal const val POSTCARD_HEIGHT_PX = 1350

@Immutable
data class SongPostcardSheetState(
    val trackId: Long,
    val title: String,
    val artist: String,
    val track: Track? = null,
    val isLoading: Boolean = true,
    val stats: SongPostcardStats? = null,
    val isSharing: Boolean = false,
)

@Composable
internal fun SongPostcardIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val label = stringResource(R.string.stats_song_postcard_cd)
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .sizeIn(minWidth = 40.dp, minHeight = 40.dp)
            .clip(CircleShape)
            .pressScale(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        VayuTintedIcon(
            imageVector = VayuIcons.Postcard,
            contentDescription = null,
            tint = { colors.secondaryText },
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
internal fun SongPostcardSheet(
    state: SongPostcardSheetState,
    onDismiss: () -> Unit,
    onSharingChanged: (Boolean) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val locale = remember { Locale.getDefault() }
    val zoneId = remember { ZoneId.systemDefault() }
    val intFmt = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val paneTitle = stringResource(R.string.stats_song_postcard_cd)
    val accentArgb = colors.accent.toArgb()

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = paneTitle,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header: cover, title, artist
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TrackArtworkBox(
                    track = state.track,
                    fallbackSeed = "${state.title}:${state.artist}",
                    shape = RoundedCornerShape(14.dp),
                    largePlaceholder = false,
                    modifier = Modifier.size(64.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    VayuColorText(
                        text = state.title,
                        style = typography.sectionHeading,
                        color = { colors.primaryText },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    VayuColorText(
                        text = state.artist,
                        style = typography.artistMetadata,
                        color = { colors.secondaryText },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = colors.accent,
                            strokeWidth = 2.5.dp,
                        )
                    }
                }

                state.stats == null || !state.stats.hasPlays -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        VayuColorText(
                            text = stringResource(R.string.stats_postcard_no_plays),
                            style = typography.body,
                            color = { colors.secondaryText },
                        )
                    }
                }

                else -> {
                    val stats = state.stats
                    val firstPlayMs = stats.firstPlayMs
                    val latestPlayMs = stats.latestPlayMs

                    if (firstPlayMs != null) {
                        val greetingMonth = remember(firstPlayMs, zoneId, locale) {
                            formatPostcardGreetingMonth(firstPlayMs, zoneId, locale)
                        }
                        VayuColorText(
                            text = stringResource(R.string.stats_postcard_greetings, greetingMonth),
                            style = TextStyle(
                                fontFamily = FontFamily.Serif,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = { colors.accentText },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.secondarySurface)
                            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (firstPlayMs != null) {
                            PostcardStatRow(
                                label = stringResource(R.string.stats_postcard_first_played),
                                value = formatPostcardDate(firstPlayMs, zoneId, locale),
                            )
                        }
                        if (latestPlayMs != null) {
                            PostcardStatRow(
                                label = stringResource(R.string.stats_postcard_latest_play),
                                value = formatPostcardDate(latestPlayMs, zoneId, locale),
                            )
                        }
                        PostcardStatRow(
                            label = stringResource(R.string.stats_postcard_total_plays),
                            value = intFmt.format(stats.totalPlays),
                        )
                        stats.obsessionWindow?.let { window ->
                            PostcardStatRow(
                                label = stringResource(R.string.stats_postcard_obsession),
                                value = formatPostcardObsessionRange(window, zoneId, locale),
                            )
                        }
                        stats.longestPlayStreak?.let { streak ->
                            PostcardStatRow(
                                label = stringResource(R.string.stats_postcard_longest_repeat),
                                value = formatPostcardRepeat(streak),
                            )
                        }
                        stats.longestDayStreak?.let { days ->
                            PostcardStatRow(
                                label = stringResource(R.string.stats_postcard_longest_streak),
                                value = formatPostcardDayStreak(days),
                            )
                        }
                    }

                    stats.historyStartMs?.let { historyStart ->
                        VayuColorText(
                            text = stringResource(
                                R.string.stats_postcard_counted_since,
                                formatPostcardDate(historyStart, zoneId, locale),
                            ),
                            style = typography.artistMetadata.copy(fontSize = 12.sp, lineHeight = 16.sp),
                            color = { colors.secondaryText },
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    val shareInteraction = remember { MutableInteractionSource() }
                    val shareLabel = if (state.isSharing) {
                        stringResource(R.string.lyrics_share_creating)
                    } else {
                        stringResource(R.string.lyrics_share_button)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .clip(CircleShape)
                            .background(if (state.isSharing) colors.rail else colors.accent)
                            .pressScale(interactionSource = shareInteraction, enabled = !state.isSharing)
                            .clickable(
                                enabled = !state.isSharing,
                                interactionSource = shareInteraction,
                                indication = LocalIndication.current,
                                role = Role.Button,
                                onClick = {
                                    onSharingChanged(true)
                                    val appContext = context.applicationContext
                                    val currentStats = stats
                                    val currentTitle = state.title
                                    val currentArtist = state.artist
                                    val currentTrack = state.track
                                    scope.launch {
                                        try {
                                            val cover = currentTrack?.let {
                                                loadTrackCoverSoftwareBitmap(
                                                    context = appContext,
                                                    track = it,
                                                    maxDimensionPx = 512,
                                                )
                                            }
                                            val file = ShareCardRenderer.renderToCache(
                                                context = appContext,
                                                widthPx = POSTCARD_WIDTH_PX,
                                                heightPx = POSTCARD_HEIGHT_PX,
                                            ) { canvas, width, height ->
                                                drawSongPostcard(
                                                    canvas = canvas,
                                                    width = width,
                                                    height = height,
                                                    context = appContext,
                                                    title = currentTitle,
                                                    artist = currentArtist,
                                                    stats = currentStats,
                                                    accentColorArgb = accentArgb,
                                                    coverBitmap = cover,
                                                    zoneId = zoneId,
                                                    locale = locale,
                                                )
                                            }
                                            if (file != null) {
                                                ShareCardRenderer.shareImage(context, file)
                                            } else {
                                                ShareCardRenderer.showCardError(appContext)
                                            }
                                        } finally {
                                            onSharingChanged(false)
                                        }
                                    }
                                },
                            )
                            .semantics { contentDescription = shareLabel },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (state.isSharing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = colors.primaryText,
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                        } else {
                            VayuTintedIcon(
                                imageVector = VayuIcons.Share,
                                contentDescription = null,
                                tint = { colors.onAccent },
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                        }
                        VayuColorText(
                            text = shareLabel,
                            style = typography.trackTitle.copy(fontWeight = FontWeight.SemiBold),
                            color = { if (state.isSharing) colors.primaryText else colors.onAccent },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PostcardStatRow(
    label: String,
    value: String,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VayuColorText(
            text = label,
            style = typography.artistMetadata,
            color = { colors.secondaryText },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        VayuColorText(
            text = value,
            style = typography.body.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            color = { colors.primaryText },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

/**
 * Draws a 1080x1350 postcard image using android.graphics only.
 */
internal fun drawSongPostcard(
    canvas: Canvas,
    width: Int,
    height: Int,
    context: Context,
    title: String,
    artist: String,
    stats: SongPostcardStats,
    accentColorArgb: Int,
    coverBitmap: Bitmap?,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
) {
    // 1. Dark background with soft accent radial glow
    canvas.drawColor(Color.rgb(14, 13, 16))
    val glowRadius = width * 0.85f
    val glowColor = Color.argb(
        96,
        Color.red(accentColorArgb),
        Color.green(accentColorArgb),
        Color.blue(accentColorArgb),
    )
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            width * 0.5f,
            height * 0.36f,
            glowRadius,
            glowColor,
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), glowPaint)

    // 2. Warm paper postcard rounded card in the middle
    val cardMarginX = 64f
    val cardMarginTop = 96f
    val cardMarginBottom = 96f
    val cardRect = RectF(cardMarginX, cardMarginTop, width - cardMarginX, height - cardMarginBottom)
    val cardRadius = 36f

    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(120, 0, 0, 0)
        style = Paint.Style.FILL
    }
    val shadowRect = RectF(cardRect.left, cardRect.top + 14f, cardRect.right, cardRect.bottom + 18f)
    canvas.drawRoundRect(shadowRect, cardRadius, cardRadius, shadowPaint)

    val paperColor = Color.rgb(246, 239, 226)
    val inkColor = Color.rgb(34, 29, 24)
    val mutedInkColor = Color.rgb(112, 102, 90)
    val dividerColor = Color.argb(120, 120, 106, 90)

    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = paperColor
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(60, 90, 74, 56)
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    canvas.drawRoundRect(cardRect, cardRadius, cardRadius, borderPaint)

    val innerPad = 56f
    val contentLeft = cardRect.left + innerPad
    val contentRight = cardRect.right - innerPad
    val contentTop = cardRect.top + innerPad

    // 3. Postage stamp at top-right (perforated square)
    val stampSize = 132f
    val stampRight = contentRight
    val stampLeft = stampRight - stampSize
    val stampTop = contentTop
    val stampBottom = stampTop + stampSize
    drawPostageStamp(
        canvas = canvas,
        left = stampLeft,
        top = stampTop,
        size = stampSize,
        paperColor = paperColor,
        accentColorArgb = accentColorArgb,
        coverBitmap = coverBitmap,
        context = context,
    )

    // 4. Cover art on top-left
    val coverSize = 240f
    val coverRect = RectF(contentLeft, contentTop, contentLeft + coverSize, contentTop + coverSize)
    val coverPath = Path().apply {
        addRoundRect(coverRect, 22f, 22f, Path.Direction.CW)
    }
    canvas.save()
    canvas.clipPath(coverPath)
    if (coverBitmap != null && !coverBitmap.isRecycled && coverBitmap.width > 0 && coverBitmap.height > 0) {
        val src = postcardCenterCropRect(coverBitmap.width, coverBitmap.height, 1, 1)
        canvas.drawBitmap(coverBitmap, src, coverRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    } else {
        val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColorArgb }
        canvas.drawRect(coverRect, fallbackPaint)
    }
    canvas.restore()

    // 5. Greeting heading + Title + Artist beside cover or below cover
    val greetingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedInkColor
        textSize = 28f
        typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
    }
    val headingTop = coverRect.bottom + 42f
    var cursorY = headingTop

    stats.firstPlayMs?.let { firstMs ->
        val greeting = "Greetings from ${formatPostcardGreetingMonth(firstMs, zoneId, locale)}"
        val safeGreeting = TextUtils.ellipsize(
            greeting,
            greetingPaint,
            contentRight - contentLeft,
            TextUtils.TruncateAt.END,
        ).toString()
        val baseline = cursorY - greetingPaint.fontMetrics.ascent
        canvas.drawText(safeGreeting, contentLeft, baseline, greetingPaint)
        cursorY = baseline + greetingPaint.fontMetrics.descent + 16f
    }

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkColor
        textSize = 52f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val maxTextW = (contentRight - contentLeft).coerceAtLeast(100f)
    val safeTitle = TextUtils.ellipsize(title, titlePaint, maxTextW, TextUtils.TruncateAt.END).toString()
    val titleBaseline = cursorY - titlePaint.fontMetrics.ascent
    canvas.drawText(safeTitle, contentLeft, titleBaseline, titlePaint)
    cursorY = titleBaseline + titlePaint.fontMetrics.descent + 10f

    val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedInkColor
        textSize = 32f
        typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    }
    val safeArtist = TextUtils.ellipsize(artist, artistPaint, maxTextW, TextUtils.TruncateAt.END).toString()
    val artistBaseline = cursorY - artistPaint.fontMetrics.ascent
    canvas.drawText(safeArtist, contentLeft, artistBaseline, artistPaint)
    cursorY = artistBaseline + artistPaint.fontMetrics.descent + 32f

    // 6. Dashed horizontal divider
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = dividerColor
        style = Paint.Style.STROKE
        strokeWidth = 3f
        pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
    }
    canvas.drawLine(contentLeft, cursorY, contentRight, cursorY, dividerPaint)
    cursorY += 36f

    // 7. Stat rows (auto-fit so all rows fit above the footer)
    val intFmt = NumberFormat.getIntegerInstance(locale)
    val rows = buildList {
        stats.firstPlayMs?.let { add("First played" to formatPostcardDate(it, zoneId, locale)) }
        stats.latestPlayMs?.let { add("Latest play" to formatPostcardDate(it, zoneId, locale)) }
        add("Total plays" to intFmt.format(stats.totalPlays))
        stats.obsessionWindow?.let { add("Obsession" to formatPostcardObsessionRange(it, zoneId, locale)) }
        stats.longestPlayStreak?.let { add("Longest repeat" to formatPostcardRepeat(it)) }
        stats.longestDayStreak?.let { add("Longest streak" to formatPostcardDayStreak(it)) }
    }

    val footerReserved = 128f
    val footerTop = cardRect.bottom - footerReserved
    val availableRowsHeight = (footerTop - cursorY).coerceAtLeast(1f)
    val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedInkColor
        typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    }
    val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkColor
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
    }

    var rowFontSize = 32f
    val minRowFontSize = 20f
    var rowStep = rowFontSize * 1.95f
    while (rowFontSize > minRowFontSize && rows.size * rowStep > availableRowsHeight) {
        rowFontSize = max(minRowFontSize, rowFontSize - 2f)
        rowStep = rowFontSize * 1.95f
    }
    labelPaint.textSize = rowFontSize
    valuePaint.textSize = rowFontSize

    val maxLabelW = maxTextW * 0.42f
    val maxValueW = maxTextW * 0.54f
    rows.forEach { (label, value) ->
        val safeLabel = TextUtils.ellipsize(label, labelPaint, maxLabelW, TextUtils.TruncateAt.END).toString()
        val safeValue = TextUtils.ellipsize(value, valuePaint, maxValueW, TextUtils.TruncateAt.END).toString()
        val baseline = cursorY - labelPaint.fontMetrics.ascent
        canvas.drawText(safeLabel, contentLeft, baseline, labelPaint)
        canvas.drawText(safeValue, contentRight, baseline, valuePaint)
        cursorY += rowStep
    }

    // 8. Footnote and small Vayu mark at bottom
    val footnotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedInkColor
        textSize = 24f
        typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    }
    val footerBottomY = cardRect.bottom - 44f
    val footnoteBaseline = footerBottomY - footnotePaint.fontMetrics.descent
    stats.historyStartMs?.let { startMs ->
        val footnote = "Counted since ${formatPostcardDate(startMs, zoneId, locale)}"
        val safeFootnote = TextUtils.ellipsize(
            footnote,
            footnotePaint,
            maxTextW - 120f,
            TextUtils.TruncateAt.END,
        ).toString()
        canvas.drawText(safeFootnote, contentLeft, footnoteBaseline, footnotePaint)
    }

    val markPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkColor
        textSize = 28f
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    canvas.drawText("Vayu", contentRight, footnoteBaseline, markPaint)
}

private fun drawPostageStamp(
    canvas: Canvas,
    left: Float,
    top: Float,
    size: Float,
    paperColor: Int,
    accentColorArgb: Int,
    coverBitmap: Bitmap?,
    context: Context,
) {
    val right = left + size
    val bottom = top + size
    val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(252, 249, 242)
        style = Paint.Style.FILL
    }
    canvas.drawRect(left, top, right, bottom, stampPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(90, 90, 74, 56)
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    canvas.drawRect(left, top, right, bottom, borderPaint)

    // Perforated edge notches around the stamp perimeter
    val notchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = paperColor
        style = Paint.Style.FILL
    }
    val notchRadius = 5f
    val notchCount = 7
    val step = size / (notchCount - 1)
    for (i in 0 until notchCount) {
        val pos = i * step
        canvas.drawCircle(left + pos, top, notchRadius, notchPaint)
        canvas.drawCircle(left + pos, bottom, notchRadius, notchPaint)
        canvas.drawCircle(left, top + pos, notchRadius, notchPaint)
        canvas.drawCircle(right, top + pos, notchRadius, notchPaint)
    }

    // Inner art or Vayu mark
    val pad = 14f
    val innerRect = RectF(left + pad, top + pad, right - pad, bottom - pad)
    if (coverBitmap != null && !coverBitmap.isRecycled && coverBitmap.width > 0 && coverBitmap.height > 0) {
        val src = postcardCenterCropRect(coverBitmap.width, coverBitmap.height, 1, 1)
        canvas.drawBitmap(coverBitmap, src, innerRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    } else {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColorArgb }
        canvas.drawRect(innerRect, bgPaint)
        val drawn = try {
            val drawable = ContextCompat.getDrawable(context, R.drawable.ic_launcher_foreground)
            if (drawable != null) {
                drawable.setBounds(
                    innerRect.left.roundToInt(),
                    innerRect.top.roundToInt(),
                    innerRect.right.roundToInt(),
                    innerRect.bottom.roundToInt(),
                )
                drawable.draw(canvas)
                true
            } else {
                false
            }
        } catch (_: Throwable) {
            false
        }
        if (!drawn) {
            val vPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 44f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val cy = innerRect.centerY() - (vPaint.fontMetrics.ascent + vPaint.fontMetrics.descent) / 2f
            canvas.drawText("V", innerRect.centerX(), cy, vPaint)
        }
    }
}

private fun postcardCenterCropRect(
    srcW: Int,
    srcH: Int,
    dstW: Int,
    dstH: Int,
): Rect {
    val srcAspect = srcW.toFloat() / srcH.toFloat()
    val dstAspect = dstW.toFloat() / dstH.toFloat()
    return if (srcAspect > dstAspect) {
        val cropW = (srcH * dstAspect).roundToInt().coerceIn(1, srcW)
        val left = (srcW - cropW) / 2
        Rect(left, 0, left + cropW, srcH)
    } else {
        val cropH = (srcW / dstAspect).roundToInt().coerceIn(1, srcH)
        val top = (srcH - cropH) / 2
        Rect(0, top, srcW, top + cropH)
    }
}
