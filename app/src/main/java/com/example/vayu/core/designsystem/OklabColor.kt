package com.example.vayu.core.designsystem

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

internal data class OklabColor(
    val l: Float,
    val a: Float,
    val b: Float,
    val alpha: Float = 1f,
)

private const val ACHROMATIC_CHROMA_EPSILON = 1e-4f
private const val PI_F = PI.toFloat()
private const val TWO_PI_F = (2.0 * PI).toFloat()

private fun srgbToLinear(c: Float): Float =
    if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()

private fun linearToSrgb(c: Float): Float {
    val x = c.coerceIn(0f, 1f)
    return (if (x <= 0.0031308f) 12.92f * x else 1.055f * x.toDouble().pow(1.0 / 2.4).toFloat() - 0.055f)
        .coerceIn(0f, 1f)
}

internal fun Color.toOklab(): OklabColor {
    val r = srgbToLinear(red.coerceIn(0f, 1f))
    val g = srgbToLinear(green.coerceIn(0f, 1f))
    val b = srgbToLinear(blue.coerceIn(0f, 1f))
    val l_ = cbrt((0.4122214708f * r + 0.5363325363f * g + 0.0514459929f * b).toDouble()).toFloat()
    val m_ = cbrt((0.2119034982f * r + 0.6806995451f * g + 0.1073969566f * b).toDouble()).toFloat()
    val s_ = cbrt((0.0883024619f * r + 0.2817188376f * g + 0.6299787005f * b).toDouble()).toFloat()
    return OklabColor(
        l = 0.2104542553f * l_ + 0.7936177850f * m_ - 0.0040720468f * s_,
        a = 1.9779984951f * l_ - 2.4285922050f * m_ + 0.4505937099f * s_,
        b = 0.0259040371f * l_ + 0.7827717662f * m_ - 0.8086757660f * s_,
        alpha = alpha.coerceIn(0f, 1f),
    )
}

internal fun OklabColor.toComposeColor(): Color {
    val l_ = l + 0.3963377774f * a + 0.2158037573f * b
    val m_ = l - 0.1055613458f * a - 0.0638541728f * b
    val s_ = l - 0.0894841775f * a - 1.2914855480f * b
    val lLin = l_ * l_ * l_
    val mLin = m_ * m_ * m_
    val sLin = s_ * s_ * s_
    return Color(
        red = linearToSrgb(+4.0767416621f * lLin - 3.3077115913f * mLin + 0.2309699292f * sLin),
        green = linearToSrgb(-1.2684380046f * lLin + 2.6097574011f * mLin - 0.3413193965f * sLin),
        blue = linearToSrgb(-0.0041960863f * lLin - 0.7034186147f * mLin + 1.7076147010f * sLin),
        alpha = alpha.coerceIn(0f, 1f),
    )
}

internal fun lerpOklab(from: OklabColor, to: OklabColor, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    val l = from.l + (to.l - from.l) * f
    val alpha = from.alpha + (to.alpha - from.alpha) * f
    val c0 = hypot(from.a, from.b)
    val c1 = hypot(to.a, to.b)
    val (a, b) = if (c0 > ACHROMATIC_CHROMA_EPSILON && c1 > ACHROMATIC_CHROMA_EPSILON) {
        val h0 = atan2(from.b, from.a)
        var dh = atan2(to.b, to.a) - h0
        if (dh > PI_F) dh -= TWO_PI_F else if (dh < -PI_F) dh += TWO_PI_F
        val c = c0 + (c1 - c0) * f
        val h = h0 + dh * f
        c * cos(h) to c * sin(h)
    } else {
        (from.a + (to.a - from.a) * f) to (from.b + (to.b - from.b) * f)
    }
    return OklabColor(l = l, a = a, b = b, alpha = alpha).toComposeColor()
}

fun lerpOklab(from: Color, to: Color, t: Float): Color {
    if (t <= 0f || from == to) return from
    if (t >= 1f) return to
    return lerpOklab(from.toOklab(), to.toOklab(), t)
}
