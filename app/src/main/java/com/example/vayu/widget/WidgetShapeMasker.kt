package com.example.vayu.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.Shader
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

object WidgetShapeMasker {
    private const val SUPERELLIPSE_EXPONENT: Double = 4.5
    private const val CURVE_STEPS: Int = 96

    fun createMaskedCoverBitmap(
        source: Bitmap,
        targetSizePx: Int,
        isCircle: Boolean,
    ): Bitmap {
        val size = targetSizePx.coerceAtLeast(32)
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val maskPath = if (isCircle) {
            Path().apply {
                val r = size / 2f
                addCircle(r, r, r, Path.Direction.CW)
            }
        } else {
            buildSquirclePath(size.toFloat())
        }

        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF000000.toInt()
        }
        canvas.drawPath(maskPath, maskPaint)

        // Center-crop source into square target
        val srcMin = min(source.width, source.height)
        val srcLeft = (source.width - srcMin) / 2
        val srcTop = (source.height - srcMin) / 2
        val srcRect = Rect(srcLeft, srcTop, srcLeft + srcMin, srcTop + srcMin)
        val dstRect = Rect(0, 0, size, size)

        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        canvas.drawBitmap(source, srcRect, dstRect, bitmapPaint)

        // Dark bottom scrim clipped inside the same mask
        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
            shader = LinearGradient(
                0f,
                size * 0.42f,
                0f,
                size.toFloat(),
                intArrayOf(0x00000000, 0x99000000.toInt(), 0xCC000000.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), scrimPaint)

        return output
    }

    private fun buildSquirclePath(size: Float): Path {
        val path = Path()
        val half = size / 2f
        val exp = 2.0 / SUPERELLIPSE_EXPONENT
        for (i in 0..CURVE_STEPS) {
            val theta = (2.0 * Math.PI * i) / CURVE_STEPS
            val cosT = cos(theta)
            val sinT = sin(theta)
            val x = half + half * sign(cosT).toFloat() * abs(cosT).pow(exp).toFloat()
            val y = half + half * sign(sinT).toFloat() * abs(sinT).pow(exp).toFloat()
            if (i == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }
        path.close()
        return path
    }
}
