package com.example.vayu.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.data.repository.PlaylistCoverStorage
import kotlin.math.max

@Composable
fun SquareCropDialog(
    sourceBitmap: Bitmap,
    onDismiss: () -> Unit,
    onConfirm: (Bitmap) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    var viewportSizePx by remember { mutableFloatStateOf(0f) }
    var scale by remember(sourceBitmap) { mutableFloatStateOf(1f) }
    var offset by remember(sourceBitmap) { mutableStateOf(Offset.Zero) }
    val imageBitmap = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }

    val clampOffset: (Offset, Float) -> Offset = { candidate, currentScale ->
        if (viewportSizePx <= 0f) {
            Offset.Zero
        } else {
            val w = sourceBitmap.width.toFloat()
            val h = sourceBitmap.height.toFloat()
            val baseScale = max(viewportSizePx / w, viewportSizePx / h)
            val drawnW = w * baseScale * currentScale
            val drawnH = h * baseScale * currentScale
            val maxX = ((drawnW - viewportSizePx) / 2f).coerceAtLeast(0f)
            val maxY = ((drawnH - viewportSizePx) / 2f).coerceAtLeast(0f)
            Offset(
                x = candidate.x.coerceIn(-maxX, maxX),
                y = candidate.y.coerceIn(-maxY, maxY),
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.primarySurface,
        title = {
            Text(
                text = "Crop cover",
                style = typography.sectionHeading,
                color = colors.primaryText,
            )
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Pinch to zoom and drag to frame a square.",
                    style = typography.artistMetadata,
                    color = colors.secondaryText,
                )
                Spacer(modifier = Modifier.height(spacing.standard))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .background(colors.secondarySurface)
                        .clipToBounds()
                        .border(1.5.dp, colors.accent)
                        .onSizeChanged { size ->
                            viewportSizePx = size.width.toFloat()
                            offset = clampOffset(offset, scale)
                        }
                        .pointerInput(sourceBitmap) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                val nextOffset = clampOffset(offset + pan, nextScale)
                                scale = nextScale
                                offset = nextOffset
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = "Selected cover preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            },
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val thirdW = size.width / 3f
                        val thirdH = size.height / 3f
                        val guideColor = Color.White.copy(alpha = 0.28f)
                        drawLine(guideColor, Offset(thirdW, 0f), Offset(thirdW, size.height), strokeWidth = 1f)
                        drawLine(guideColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), strokeWidth = 1f)
                        drawLine(guideColor, Offset(0f, thirdH), Offset(size.width, thirdH), strokeWidth = 1f)
                        drawLine(guideColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), strokeWidth = 1f)
                    }
                }
                Spacer(modifier = Modifier.height(spacing.compact))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = {
                            scale = 1f
                            offset = Offset.Zero
                        },
                    ) {
                        Text("Reset crop", color = colors.secondaryText)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cropped = PlaylistCoverStorage.cropSquareBitmap(
                        source = sourceBitmap,
                        viewportSizePx = viewportSizePx,
                        scale = scale,
                        offsetX = offset.x,
                        offsetY = offset.y,
                    )
                    onConfirm(cropped)
                },
                shape = shapes.smallButton,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
                modifier = Modifier.heightIn(min = spacing.minTouchTarget),
            ) {
                Text("Use cover")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.secondaryText)
            }
        },
    )
}
