package com.example.vayu.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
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
    private const val RADIAL_CENTER_DARK_ARGB: Int = 0x38000000
    private const val RADIAL_EDGE_DARK_ARGB: Int = 0xC7000000.toInt()
    private const val COVER_BORDER_ARGB: Int = 0x29FFFFFF

    fun createMaskedCoverBitmap(
        source: Bitmap,
        targetSizePx: Int,
        isCircle: Boolean,
        borderWidthPx: Float = (targetSizePx / 110f).coerceAtLeast(1.5f),
    ): Bitmap {
        val size = targetSizePx.coerceAtLeast(32)
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val maskPath = buildOutlinePath(size = size.toFloat(), insetPx = 0f, isCircle = isCircle)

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

        // Baked radial scrim (~22% dark at centre to ~78% dark at edge) clipped inside the mask
        val half = size / 2f
        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
            shader = RadialGradient(
                half,
                half,
                half,
                intArrayOf(RADIAL_CENTER_DARK_ARGB, RADIAL_EDGE_DARK_ARGB),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), scrimPaint)

        // 1 dp border at 16% white along the mask outline
        val borderPath = buildOutlinePath(
            size = size.toFloat(),
            insetPx = borderWidthPx / 2f,
            isCircle = isCircle,
        )
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = borderWidthPx
            color = COVER_BORDER_ARGB
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        }
        canvas.drawPath(borderPath, borderPaint)

        return output
    }

    fun createZoomedCircleCoverBitmap(
        source: Bitmap,
        targetSizePx: Int,
        zoom: Float = 1.3f,
        borderWidthPx: Float = 2f,
        borderArgb: Int = 0x2EFFFFFF,
    ): Bitmap {
        val size = targetSizePx.coerceAtLeast(32)
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val maskPath = buildOutlinePath(size = size.toFloat(), insetPx = 0f, isCircle = true)
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF000000.toInt()
        }
        canvas.drawPath(maskPath, maskPaint)

        val safeZoom = zoom.coerceAtLeast(1f)
        val srcMin = min(source.width, source.height)
        val cropSize = (srcMin / safeZoom).toInt().coerceIn(1, srcMin)
        val srcLeft = (source.width - cropSize) / 2
        val srcTop = (source.height - cropSize) / 2
        val srcRect = Rect(srcLeft, srcTop, srcLeft + cropSize, srcTop + cropSize)
        val dstRect = Rect(0, 0, size, size)

        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        canvas.drawBitmap(source, srcRect, dstRect, bitmapPaint)

        val borderPath = buildOutlinePath(
            size = size.toFloat(),
            insetPx = borderWidthPx / 2f,
            isCircle = true,
        )
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = borderWidthPx
            color = borderArgb
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        }
        canvas.drawPath(borderPath, borderPaint)

        return output
    }

    fun createProgressRingBitmap(
        sizePx: Int,
        insetPx: Float,
        strokeWidthPx: Float,
        isCircle: Boolean,
        fraction: Float,
        trackArgb: Int = 0x24FFFFFF,
        fillArgb: Int,
    ): Bitmap {
        val size = sizePx.coerceIn(32, 300)
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val outlinePath = buildOutlinePath(
            size = size.toFloat(),
            insetPx = insetPx + strokeWidthPx / 2f,
            isCircle = isCircle,
        )

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeWidthPx
            strokeCap = Paint.Cap.ROUND
            color = trackArgb
        }
        canvas.drawPath(outlinePath, trackPaint)

        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped > 0f) {
            val measure = PathMeasure(outlinePath, true)
            val totalLength = measure.length
            if (totalLength > 0f) {
                val fillPath = Path()
                measure.getSegment(0f, totalLength * clamped, fillPath, true)
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = strokeWidthPx
                    strokeCap = Paint.Cap.ROUND
                    color = fillArgb
                }
                canvas.drawPath(fillPath, fillPaint)
            }
        }
        return output
    }

    fun buildOutlinePath(
        size: Float,
        insetPx: Float,
        isCircle: Boolean,
    ): Path {
        val safeInset = insetPx.coerceIn(0f, (size / 2f) - 1f)
        if (isCircle) {
            return Path().apply {
                addArc(
                    RectF(safeInset, safeInset, size - safeInset, size - safeInset),
                    -90f,
                    360f,
                )
            }
        }
        val path = Path()
        val half = size / 2f
        val radius = half - safeInset
        val exp = 2.0 / SUPERELLIPSE_EXPONENT
        val startAngle = -Math.PI / 2.0
        for (i in 0..CURVE_STEPS) {
            val theta = startAngle + (2.0 * Math.PI * i) / CURVE_STEPS
            val cosT = cos(theta)
            val sinT = sin(theta)
            val x = half + radius * sign(cosT).toFloat() * abs(cosT).pow(exp).toFloat()
            val y = half + radius * sign(sinT).toFloat() * abs(sinT).pow(exp).toFloat()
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
