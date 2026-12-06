package com.example.vayu.core.palette

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin OKLab color representation (`L` in 0..1, `a`/`b` opponent axes).
 */
data class Oklab(
    val l: Float,
    val a: Float,
    val b: Float,
)

internal object OklabMath {

    private const val ACHROMATIC_EPSILON = 1e-5f
    private const val GAMUT_SEARCH_ITERATIONS = 18

    fun srgbToLinear(c: Float): Float =
        if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()

    fun linearToSrgb(c: Float): Float {
        val x = c.coerceIn(0f, 1f)
        return (if (x <= 0.0031308f) 12.92f * x else 1.055f * x.toDouble().pow(1.0 / 2.4).toFloat() - 0.055f)
            .coerceIn(0f, 1f)
    }

    fun rgbFloatToOklab(r: Float, g: Float, b: Float): Oklab {
        val rl = srgbToLinear(r.coerceIn(0f, 1f))
        val gl = srgbToLinear(g.coerceIn(0f, 1f))
        val bl = srgbToLinear(b.coerceIn(0f, 1f))
        val l_ = cbrt((0.4122214708f * rl + 0.5363325363f * gl + 0.0514459929f * bl).toDouble()).toFloat()
        val m_ = cbrt((0.2119034982f * rl + 0.6806995451f * gl + 0.1073969566f * bl).toDouble()).toFloat()
        val s_ = cbrt((0.0883024619f * rl + 0.2817188376f * gl + 0.6299787005f * bl).toDouble()).toFloat()
        return Oklab(
            l = 0.2104542553f * l_ + 0.7936177850f * m_ - 0.0040720468f * s_,
            a = 1.9779984951f * l_ - 2.4285922050f * m_ + 0.4505937099f * s_,
            b = 0.0259040371f * l_ + 0.7827717662f * m_ - 0.8086757660f * s_,
        )
    }

    fun argbToOklab(argb: Int): Oklab = rgbFloatToOklab(
        r = ((argb ushr 16) and 0xFF) / 255f,
        g = ((argb ushr 8) and 0xFF) / 255f,
        b = (argb and 0xFF) / 255f,
    )

    fun oklabToLinearR(l: Float, a: Float, b: Float): Float {
        val l_ = l + 0.3963377774f * a + 0.2158037573f * b
        val m_ = l - 0.1055613458f * a - 0.0638541728f * b
        val s_ = l - 0.0894841775f * a - 1.2914855480f * b
        val lLin = l_ * l_ * l_
        val mLin = m_ * m_ * m_
        val sLin = s_ * s_ * s_
        return +4.0767416621f * lLin - 3.3077115913f * mLin + 0.2309699292f * sLin
    }

    fun oklabToLinearG(l: Float, a: Float, b: Float): Float {
        val l_ = l + 0.3963377774f * a + 0.2158037573f * b
        val m_ = l - 0.1055613458f * a - 0.0638541728f * b
        val s_ = l - 0.0894841775f * a - 1.2914855480f * b
        val lLin = l_ * l_ * l_
        val mLin = m_ * m_ * m_
        val sLin = s_ * s_ * s_
        return -1.2684380046f * lLin + 2.6097574011f * mLin - 0.3413193965f * sLin
    }

    fun oklabToLinearB(l: Float, a: Float, b: Float): Float {
        val l_ = l + 0.3963377774f * a + 0.2158037573f * b
        val m_ = l - 0.1055613458f * a - 0.0638541728f * b
        val s_ = l - 0.0894841775f * a - 1.2914855480f * b
        val lLin = l_ * l_ * l_
        val mLin = m_ * m_ * m_
        val sLin = s_ * s_ * s_
        return -0.0041960863f * lLin - 0.7034186147f * mLin + 1.7076147010f * sLin
    }

    fun isInLinearSrgbGamut(l: Float, a: Float, b: Float): Boolean {
        val l_ = l + 0.3963377774f * a + 0.2158037573f * b
        val m_ = l - 0.1055613458f * a - 0.0638541728f * b
        val s_ = l - 0.0894841775f * a - 1.2914855480f * b
        val lLin = l_ * l_ * l_
        val mLin = m_ * m_ * m_
        val sLin = s_ * s_ * s_
        val r = +4.0767416621f * lLin - 3.3077115913f * mLin + 0.2309699292f * sLin
        val g = -1.2684380046f * lLin + 2.6097574011f * mLin - 0.3413193965f * sLin
        val bl = -0.0041960863f * lLin - 0.7034186147f * mLin + 1.7076147010f * sLin
        return r in 0f..1f && g in 0f..1f && bl in 0f..1f
    }

    /**
     * Brings an OKLab color into the sRGB gamut by scaling chroma `(a, b)` toward zero
     * while preserving lightness `L` and OKLCH hue `atan2(b, a)` (never channel-clipping).
     */
    fun clampToSrgbGamutByChroma(l: Float, a: Float, b: Float): Oklab {
        val clampedL = l.coerceIn(0f, 1f)
        if (clampedL <= ACHROMATIC_EPSILON) return Oklab(0f, 0f, 0f)
        if (clampedL >= 1f - ACHROMATIC_EPSILON) return Oklab(1f, 0f, 0f)
        if (hypot(a, b) <= ACHROMATIC_EPSILON) return Oklab(clampedL, 0f, 0f)
        if (isInLinearSrgbGamut(clampedL, a, b)) return Oklab(clampedL, a, b)

        var lo = 0f
        var hi = 1f
        repeat(GAMUT_SEARCH_ITERATIONS) {
            val mid = (lo + hi) * 0.5f
            if (isInLinearSrgbGamut(clampedL, a * mid, b * mid)) {
                lo = mid
            } else {
                hi = mid
            }
        }
        return Oklab(clampedL, a * lo, b * lo)
    }

    fun oklabToArgb(oklab: Oklab): Int {
        val inGamut = clampToSrgbGamutByChroma(oklab.l, oklab.a, oklab.b)
        val rLin = oklabToLinearR(inGamut.l, inGamut.a, inGamut.b)
        val gLin = oklabToLinearG(inGamut.l, inGamut.a, inGamut.b)
        val bLin = oklabToLinearB(inGamut.l, inGamut.a, inGamut.b)
        val rByte = (linearToSrgb(rLin) * 255f).roundToInt().coerceIn(0, 255)
        val gByte = (linearToSrgb(gLin) * 255f).roundToInt().coerceIn(0, 255)
        val bByte = (linearToSrgb(bLin) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (rByte shl 16) or (gByte shl 8) or bByte
    }

    fun chroma(oklab: Oklab): Float = hypot(oklab.a, oklab.b)

    fun hueDegrees(oklab: Oklab): Float {
        val rad = atan2(oklab.b.toDouble(), oklab.a.toDouble())
        return (((rad * 180.0 / PI).toFloat() % 360f) + 360f) % 360f
    }

    fun distance(first: Oklab, second: Oklab): Float {
        val dl = first.l - second.l
        val da = first.a - second.a
        val db = first.b - second.b
        return sqrt(dl * dl + da * da + db * db)
    }

    fun rotateAndShift(
        base: Oklab,
        hueDeltaDegrees: Float,
        lightnessDelta: Float,
        minChroma: Float = 0f,
    ): Oklab {
        val baseChroma = chroma(base)
        val targetChroma = maxOf(baseChroma, minChroma)
        val newHueRad = if (baseChroma > ACHROMATIC_EPSILON) {
            atan2(base.b.toDouble(), base.a.toDouble()) + hueDeltaDegrees * PI / 180.0
        } else {
            hueDeltaDegrees * PI / 180.0
        }
        val newL = (base.l + lightnessDelta).coerceIn(0.14f, 0.92f)
        val newA = (targetChroma * cos(newHueRad)).toFloat()
        val newB = (targetChroma * sin(newHueRad)).toFloat()
        return clampToSrgbGamutByChroma(newL, newA, newB)
    }

    fun boostChromaInGamut(oklab: Oklab, chromaMultiplier: Float): Oklab {
        if (chromaMultiplier == 1f) return clampToSrgbGamutByChroma(oklab.l, oklab.a, oklab.b)
        return clampToSrgbGamutByChroma(
            l = oklab.l,
            a = oklab.a * chromaMultiplier,
            b = oklab.b * chromaMultiplier,
        )
    }

    fun boostChromaInGamutArgb(argb: Int, chromaMultiplier: Float): Int {
        if (chromaMultiplier == 1f) return (0xFF shl 24) or (argb and 0x00FFFFFF)
        return oklabToArgb(boostChromaInGamut(argbToOklab(argb), chromaMultiplier))
    }
}
