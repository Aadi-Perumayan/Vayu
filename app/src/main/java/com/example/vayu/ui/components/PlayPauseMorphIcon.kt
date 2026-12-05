package com.example.vayu.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.util.lerp
import com.example.vayu.core.designsystem.VayuThemeTokens

@Composable
fun PlayPauseMorphIcon(
    isPlaying: Boolean,
    tint: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    PlayPauseMorphIcon(
        isPlaying = isPlaying,
        tint = { tint },
        contentDescription = contentDescription,
        modifier = modifier,
    )
}

@Composable
fun PlayPauseMorphIcon(
    isPlaying: Boolean,
    tint: () -> Color,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val motion = VayuThemeTokens.motion
    val progress by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = if (motion.reducedMotion) {
            snap()
        } else {
            tween(durationMillis = 220, easing = FastOutSlowInEasing)
        },
        label = "playPauseMorph",
    )

    val leftPath = remember { Path() }
    val rightPath = remember { Path() }
    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier.then(semanticsModifier),
    ) {
        val resolvedTint = tint()
        val w = size.width
        val h = size.height

        // Left half of Play triangle -> Left Pause bar
        val lTopLeftX = lerp(0.26f, 0.22f, progress) * w
        val lTopLeftY = lerp(0.16f, 0.18f, progress) * h
        val lTopRightX = lerp(0.55f, 0.41f, progress) * w
        val lTopRightY = lerp(0.33f, 0.18f, progress) * h
        val lBotRightX = lerp(0.55f, 0.41f, progress) * w
        val lBotRightY = lerp(0.67f, 0.82f, progress) * h
        val lBotLeftX = lerp(0.26f, 0.22f, progress) * w
        val lBotLeftY = lerp(0.84f, 0.82f, progress) * h

        // Right half of Play triangle -> Right Pause bar
        val rTopLeftX = lerp(0.54f, 0.59f, progress) * w
        val rTopLeftY = lerp(0.325f, 0.18f, progress) * h
        val rTopRightX = lerp(0.84f, 0.78f, progress) * w
        val rTopRightY = lerp(0.50f, 0.18f, progress) * h
        val rBotRightX = lerp(0.84f, 0.78f, progress) * w
        val rBotRightY = lerp(0.50f, 0.82f, progress) * h
        val rBotLeftX = lerp(0.54f, 0.59f, progress) * w
        val rBotLeftY = lerp(0.675f, 0.82f, progress) * h

        leftPath.reset()
        leftPath.moveTo(lTopLeftX, lTopLeftY)
        leftPath.lineTo(lTopRightX, lTopRightY)
        leftPath.lineTo(lBotRightX, lBotRightY)
        leftPath.lineTo(lBotLeftX, lBotLeftY)
        leftPath.close()

        rightPath.reset()
        rightPath.moveTo(rTopLeftX, rTopLeftY)
        rightPath.lineTo(rTopRightX, rTopRightY)
        rightPath.lineTo(rBotRightX, rBotRightY)
        rightPath.lineTo(rBotLeftX, rBotLeftY)
        rightPath.close()

        val cornerStroke = Stroke(
            width = (w * 0.06f).coerceAtLeast(1.5f),
            join = StrokeJoin.Round,
        )

        drawPath(path = leftPath, color = resolvedTint, style = Fill)
        drawPath(path = leftPath, color = resolvedTint, style = cornerStroke)
        drawPath(path = rightPath, color = resolvedTint, style = Fill)
        drawPath(path = rightPath, color = resolvedTint, style = cornerStroke)
    }
}
