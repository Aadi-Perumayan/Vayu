package com.example.vayu.ui.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.ContextCompat
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.example.vayu.R
import com.example.vayu.core.model.Track
import com.example.vayu.playback.TrackArtworkRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

const val MAX_SELECTED_LYRIC_LINES = 4

private const val CARD_MARGIN_PX = 96f
private const val CARD_FOOTER_RESERVED_PX = 160f
private const val CARD_ACCENT_BAR_WIDTH_PX = 8f
private const val CARD_ACCENT_BAR_GAP_PX = 32f
private const val CARD_BLUR_SMALL_WIDTH_PX = 48
private const val CARD_BLUR_MID_WIDTH_PX = 128
private const val CARD_SCRIM_ALPHA = 140 // ~55% black
private const val CARD_TEXT_MAX_SIZE_PX = 64f
private const val CARD_TEXT_MIN_SIZE_PX = 36f
private const val CARD_TEXT_STEP_PX = 2f
private const val CARD_TITLE_SIZE_PX = 34f
private const val CARD_ARTIST_SIZE_PX = 28f
private const val CARD_MARK_SIZE_PX = 56
private const val CARD_TEXT_LINE_SPACING_MULT = 1.24f

private val INSTRUMENTAL_ONLY_REGEX = Regex(
    pattern = "^[\\[\\(]?(instrumental|music|intro|outro|interlude|solo)[\\]\\)]?$",
    option = RegexOption.IGNORE_CASE,
)

/**
 * Returns true if the lyric line contains selectable text (not blank or instrumental-only).
 */
internal fun isSelectableLyricText(text: String): Boolean {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return false
    if (INSTRUMENTAL_ONLY_REGEX.matches(trimmed)) return false
    val hasWordChar = trimmed.any { it.isLetterOrDigit() }
    return hasWordChar
}

internal enum class LyricToggleResult {
    ADDED,
    REMOVED,
    MAX_REACHED,
    NOT_SELECTABLE,
}

internal data class LyricSelectionUpdate(
    val state: LyricSelectionState,
    val result: LyricToggleResult,
)

/**
 * Pure Kotlin selection model for full-screen lyric card creation.
 * Maintains selected line indices ordered ascending, capped at [maxLines].
 */
internal data class LyricSelectionState(
    val selectedIndices: List<Int> = emptyList(),
    val maxLines: Int = MAX_SELECTED_LYRIC_LINES,
) {
    val count: Int get() = selectedIndices.size
    val isEmpty: Boolean get() = selectedIndices.isEmpty()

    fun isSelected(index: Int): Boolean = selectedIndices.contains(index)

    fun toggle(index: Int, lineText: String): LyricSelectionUpdate {
        if (!isSelectableLyricText(lineText)) {
            return LyricSelectionUpdate(this, LyricToggleResult.NOT_SELECTABLE)
        }
        return if (selectedIndices.contains(index)) {
            val next = selectedIndices.filterNot { it == index }
            LyricSelectionUpdate(copy(selectedIndices = next), LyricToggleResult.REMOVED)
        } else if (selectedIndices.size >= maxLines) {
            LyricSelectionUpdate(this, LyricToggleResult.MAX_REACHED)
        } else {
            val next = (selectedIndices + index).sorted()
            LyricSelectionUpdate(copy(selectedIndices = next), LyricToggleResult.ADDED)
        }
    }

    fun clear(): LyricSelectionState =
        if (selectedIndices.isEmpty()) this else copy(selectedIndices = emptyList())

    fun selectedLines(allTexts: List<String>): List<String> =
        selectedIndices.mapNotNull { idx ->
            allTexts.getOrNull(idx)?.takeIf { isSelectableLyricText(it) }?.trim()
        }
}

/**
 * Pure text-fit step function: starts at [maxSizePx] and steps down by [stepPx] until
 * [measureHeight] fits within [availableHeightPx], clamping at [minSizePx].
 */
internal fun computeFittingTextSizePx(
    availableHeightPx: Int,
    maxSizePx: Float = CARD_TEXT_MAX_SIZE_PX,
    minSizePx: Float = CARD_TEXT_MIN_SIZE_PX,
    stepPx: Float = CARD_TEXT_STEP_PX,
    measureHeight: (sizePx: Float) -> Int,
): Float {
    val safeMin = minSizePx.coerceAtLeast(1f)
    val safeMax = max(maxSizePx, safeMin)
    val safeStep = stepPx.coerceAtLeast(0.5f)
    if (availableHeightPx <= 0) return safeMin

    var size = safeMax
    while (size > safeMin) {
        if (measureHeight(size) <= availableHeightPx) {
            return size
        }
        size = max(safeMin, size - safeStep)
    }
    return safeMin
}

/**
 * Loads the track's cover art as a software [Bitmap] using Coil 3.
 * Returns null safely on any failure without logging track details.
 */
internal suspend fun loadTrackCoverSoftwareBitmap(
    context: Context,
    track: Track,
    maxDimensionPx: Int = 512,
): Bitmap? = withContext(Dispatchers.IO) {
    try {
        val request = ImageRequest.Builder(context)
            .data(
                TrackArtworkRequest(
                    mediaStoreId = track.mediaStoreId,
                    dateModifiedSec = track.dateModifiedSec,
                    albumArtUri = track.albumArtUri,
                    contentUri = track.contentUri,
                    format = track.format,
                    relativePath = track.relativePath,
                    displayName = track.displayName,
                    maxDimensionPx = maxDimensionPx,
                ),
            )
            .size(maxDimensionPx)
            .allowHardware(false)
            .build()
        val result = SingletonImageLoader.get(context).execute(request)
        (result as? SuccessResult)?.image?.toBitmap()
    } catch (_: Throwable) {
        null
    }
}

/**
 * Draws the 1080x1080 lyric card using android.graphics only.
 */
internal fun drawLyricCard(
    canvas: Canvas,
    width: Int,
    height: Int,
    context: Context,
    lines: List<String>,
    title: String,
    artist: String,
    accentColorArgb: Int,
    coverBitmap: Bitmap?,
) {
    drawLyricCardBackground(
        canvas = canvas,
        width = width,
        height = height,
        accentColorArgb = accentColorArgb,
        coverBitmap = coverBitmap,
    )

    val margin = CARD_MARGIN_PX
    val contentLeft = margin
    val contentRight = width - margin
    val footerTop = height - CARD_FOOTER_RESERVED_PX
    val textBlockTop = margin
    val textBlockBottom = footerTop - 48f
    val availableHeight = (textBlockBottom - textBlockTop).roundToInt().coerceAtLeast(1)

    val textLeft = contentLeft + CARD_ACCENT_BAR_WIDTH_PX + CARD_ACCENT_BAR_GAP_PX
    val textWidth = (contentRight - textLeft).roundToInt().coerceAtLeast(1)

    val joinedText = lines.joinToString(separator = "\n\n")
    val lyricPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.SERIF
    }

    val chosenSize = computeFittingTextSizePx(
        availableHeightPx = availableHeight,
        maxSizePx = CARD_TEXT_MAX_SIZE_PX,
        minSizePx = CARD_TEXT_MIN_SIZE_PX,
        stepPx = CARD_TEXT_STEP_PX,
    ) { candidatePx ->
        lyricPaint.textSize = candidatePx
        buildLyricStaticLayout(joinedText, lyricPaint, textWidth, maxLines = Int.MAX_VALUE).height
    }

    lyricPaint.textSize = chosenSize
    var layout = buildLyricStaticLayout(joinedText, lyricPaint, textWidth, maxLines = Int.MAX_VALUE)
    if (layout.height > availableHeight && layout.lineCount > 1) {
        val avgLineHeight = (layout.height.toFloat() / layout.lineCount.toFloat()).coerceAtLeast(1f)
        val fittingLines = (availableHeight / avgLineHeight).toInt().coerceAtLeast(1)
        layout = buildLyricStaticLayout(joinedText, lyricPaint, textWidth, maxLines = fittingLines)
        if (layout.height > availableHeight && fittingLines > 1) {
            layout = buildLyricStaticLayout(joinedText, lyricPaint, textWidth, maxLines = fittingLines - 1)
        }
    }

    val textTopY = textBlockTop + ((availableHeight - layout.height).coerceAtLeast(0) * 0.5f)
    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColorArgb
        style = Paint.Style.FILL
    }
    val barRect = RectF(
        contentLeft,
        textTopY + 6f,
        contentLeft + CARD_ACCENT_BAR_WIDTH_PX,
        textTopY + layout.height.coerceAtLeast(48) - 6f,
    )
    canvas.drawRoundRect(barRect, 4f, 4f, barPaint)

    canvas.save()
    canvas.translate(textLeft, textTopY)
    layout.draw(canvas)
    canvas.restore()

    drawLyricCardFooter(
        canvas = canvas,
        width = width,
        height = height,
        context = context,
        title = title,
        artist = artist,
        margin = margin,
    )
}

private fun drawLyricCardBackground(
    canvas: Canvas,
    width: Int,
    height: Int,
    accentColorArgb: Int,
    coverBitmap: Bitmap?,
) {
    if (coverBitmap != null && !coverBitmap.isRecycled && coverBitmap.width > 0 && coverBitmap.height > 0) {
        val srcRect = centerCropRect(coverBitmap.width, coverBitmap.height, width, height)
        val smallW = CARD_BLUR_SMALL_WIDTH_PX
        val smallH = (smallW * (height.toFloat() / width.toFloat())).roundToInt().coerceAtLeast(1)
        val midW = CARD_BLUR_MID_WIDTH_PX
        val midH = (midW * (height.toFloat() / width.toFloat())).roundToInt().coerceAtLeast(1)

        val filterPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val smallBitmap = Bitmap.createBitmap(smallW, smallH, Bitmap.Config.ARGB_8888)
        val midBitmap = Bitmap.createBitmap(midW, midH, Bitmap.Config.ARGB_8888)
        try {
            Canvas(smallBitmap).drawBitmap(
                coverBitmap,
                srcRect,
                Rect(0, 0, smallW, smallH),
                filterPaint,
            )
            // Second pass through an intermediate size softens upscaling blocks.
            Canvas(midBitmap).drawBitmap(
                smallBitmap,
                null,
                Rect(0, 0, midW, midH),
                filterPaint,
            )
            canvas.drawBitmap(
                midBitmap,
                null,
                Rect(0, 0, width, height),
                filterPaint,
            )
        } finally {
            smallBitmap.recycle()
            midBitmap.recycle()
        }

        canvas.drawColor(Color.argb(CARD_SCRIM_ALPHA, 0, 0, 0))
    } else {
        val darkenedAccent = darkenColor(accentColorArgb, 0.36f)
        val gradient = LinearGradient(
            0f,
            0f,
            0f,
            height.toFloat(),
            darkenedAccent,
            Color.rgb(10, 10, 12),
            Shader.TileMode.CLAMP,
        )
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = gradient
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
    }
}

private fun drawLyricCardFooter(
    canvas: Canvas,
    width: Int,
    height: Int,
    context: Context,
    title: String,
    artist: String,
    margin: Float,
) {
    val markSize = CARD_MARK_SIZE_PX
    val footerBottomY = height - margin
    val markRight = width - margin
    val markLeft = markRight - markSize
    val markTop = footerBottomY - markSize

    val maxMetaWidth = (markLeft - margin - 32f).coerceAtLeast(100f)

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = CARD_TITLE_SIZE_PX
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(179, 255, 255, 255) // ~70% white
        textSize = CARD_ARTIST_SIZE_PX
        typeface = Typeface.DEFAULT
    }

    val safeTitle = TextUtils.ellipsize(title, titlePaint, maxMetaWidth, TextUtils.TruncateAt.END).toString()
    val safeArtist = TextUtils.ellipsize(artist, artistPaint, maxMetaWidth, TextUtils.TruncateAt.END).toString()

    val artistBaseline = footerBottomY - artistPaint.fontMetrics.descent
    val titleBaseline = artistBaseline + artistPaint.fontMetrics.ascent - 10f - titlePaint.fontMetrics.descent

    canvas.drawText(safeTitle, margin, titleBaseline, titlePaint)
    canvas.drawText(safeArtist, margin, artistBaseline, artistPaint)

    val markDrawn = try {
        val drawable = ContextCompat.getDrawable(context, R.drawable.ic_launcher_foreground)
        if (drawable != null) {
            drawable.setBounds(
                markLeft.roundToInt(),
                markTop.roundToInt(),
                markRight.roundToInt(),
                footerBottomY.roundToInt(),
            )
            drawable.alpha = 230
            drawable.draw(canvas)
            true
        } else {
            false
        }
    } catch (_: Throwable) {
        false
    }

    if (!markDrawn) {
        val fallbackPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(160, 255, 255, 255)
            textSize = 24f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Vayu", markRight, artistBaseline, fallbackPaint)
    }
}

private fun buildLyricStaticLayout(
    text: String,
    paint: TextPaint,
    width: Int,
    maxLines: Int,
): StaticLayout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
    .setLineSpacing(0f, CARD_TEXT_LINE_SPACING_MULT)
    .setIncludePad(false)
    .setEllipsize(TextUtils.TruncateAt.END)
    .setMaxLines(maxLines)
    .build()

private fun centerCropRect(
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

private fun darkenColor(argb: Int, factor: Float): Int {
    val r = ((Color.red(argb) * factor).roundToInt()).coerceIn(0, 255)
    val g = ((Color.green(argb) * factor).roundToInt()).coerceIn(0, 255)
    val b = ((Color.blue(argb) * factor).roundToInt()).coerceIn(0, 255)
    return Color.argb(255, r, g, b)
}
