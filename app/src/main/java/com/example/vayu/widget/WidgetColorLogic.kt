package com.example.vayu.widget

import com.example.vayu.core.palette.CoverColorSample
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

data class WidgetColors(
    val backgroundArgb: Int,
    val primaryTextArgb: Int,
    val secondaryTextArgb: Int,
    val accentArgb: Int,
    val disabledIconArgb: Int,
)

object WidgetColorLogic {
    private const val LIGHT_INK_ARGB: Int = 0xFFF7F4EF.toInt()
    private const val DARK_INK_ARGB: Int = 0xFF1A1816.toInt()
    private const val BLACK_ARGB: Int = 0xFF000000.toInt()

    const val AMOLED_TINT_FRACTION: Float = 0.10f
    const val DARK_BLEND_FRACTION: Float = 0.28f
    const val LIGHT_BLEND_FRACTION: Float = 0.22f
    private const val SECONDARY_TEXT_BLEND: Float = 0.72f
    private const val DISABLED_ICON_BLEND: Float = 0.35f

    fun pickCoverColor(sample: CoverColorSample?): Int? {
        if (sample == null || sample.isNeutral || sample.zoneColors.isEmpty()) {
            return null
        }
        return sample.zoneColors.first().argb
    }

    fun blendBackground(
        baseBackgroundArgb: Int,
        coverColorArgb: Int?,
        isNeutral: Boolean,
        isDark: Boolean,
        amoledBlack: Boolean,
    ): Int {
        val base = if (amoledBlack) BLACK_ARGB else (baseBackgroundArgb or (0xFF shl 24))
        if (coverColorArgb == null || isNeutral) {
            return base
        }
        val fraction = when {
            amoledBlack -> AMOLED_TINT_FRACTION
            isDark -> DARK_BLEND_FRACTION
            else -> LIGHT_BLEND_FRACTION
        }
        return lerpArgb(base, coverColorArgb or (0xFF shl 24), fraction)
    }

    fun pickContrastInk(backgroundArgb: Int): Int {
        val lightContrast = contrastRatio(LIGHT_INK_ARGB, backgroundArgb)
        val darkContrast = contrastRatio(DARK_INK_ARGB, backgroundArgb)
        return if (lightContrast >= darkContrast) LIGHT_INK_ARGB else DARK_INK_ARGB
    }

    fun pickTextColors(backgroundArgb: Int): Pair<Int, Int> {
        val primary = pickContrastInk(backgroundArgb)
        var secondary = lerpArgb(backgroundArgb, primary, SECONDARY_TEXT_BLEND)
        if (contrastRatio(secondary, backgroundArgb) < 4.5f) {
            secondary = lerpArgb(backgroundArgb, primary, 0.85f)
        }
        return primary to secondary
    }

    fun resolve(
        baseBackgroundArgb: Int,
        baseAccentArgb: Int,
        coverSample: CoverColorSample?,
        isDark: Boolean,
        amoledBlack: Boolean,
    ): WidgetColors {
        val isNeutral = coverSample == null || coverSample.isNeutral
        val coverColor = pickCoverColor(coverSample)
        val bg = blendBackground(
            baseBackgroundArgb = baseBackgroundArgb,
            coverColorArgb = coverColor,
            isNeutral = isNeutral,
            isDark = isDark,
            amoledBlack = amoledBlack,
        )
        val (primary, secondary) = pickTextColors(bg)
        val disabled = lerpArgb(bg, primary, DISABLED_ICON_BLEND)
        val accent = coverColor ?: baseAccentArgb
        return WidgetColors(
            backgroundArgb = bg,
            primaryTextArgb = primary,
            secondaryTextArgb = secondary,
            accentArgb = accent,
            disabledIconArgb = disabled,
        )
    }

    fun contrastRatio(foregroundArgb: Int, backgroundArgb: Int): Float {
        val l1 = relativeLuminance(foregroundArgb)
        val l2 = relativeLuminance(backgroundArgb)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    fun relativeLuminance(argb: Int): Float {
        val r = linearizeChannel(((argb ushr 16) and 0xFF) / 255f)
        val g = linearizeChannel(((argb ushr 8) and 0xFF) / 255f)
        val b = linearizeChannel((argb and 0xFF) / 255f)
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    private fun linearizeChannel(c: Float): Float {
        return if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
    }

    internal fun lerpArgb(startArgb: Int, endArgb: Int, fraction: Float): Int {
        val t = fraction.coerceIn(0f, 1f)
        val sr = (startArgb ushr 16) and 0xFF
        val sg = (startArgb ushr 8) and 0xFF
        val sb = startArgb and 0xFF
        val er = (endArgb ushr 16) and 0xFF
        val eg = (endArgb ushr 8) and 0xFF
        val eb = endArgb and 0xFF
        val r = (sr + (er - sr) * t).roundToInt().coerceIn(0, 255)
        val g = (sg + (eg - sg) * t).roundToInt().coerceIn(0, 255)
        val b = (sb + (eb - sb) * t).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
