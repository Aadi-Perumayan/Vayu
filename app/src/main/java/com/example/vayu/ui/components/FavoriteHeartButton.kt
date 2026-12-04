package com.example.vayu.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import com.example.vayu.core.designsystem.VayuThemeTokens

@Composable
fun FavoriteHeartButton(
    isFavorite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    activeTint: Color = VayuThemeTokens.colors.accent,
    inactiveTint: Color = VayuThemeTokens.colors.secondaryText,
) {
    val motion = VayuThemeTokens.motion
    val scale = remember { Animatable(1f) }
    var previousFavorite by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(isFavorite) {
        val prev = previousFavorite
        previousFavorite = isFavorite
        if (prev != null && prev != isFavorite && !motion.reducedMotion) {
            scale.snapTo(if (isFavorite) 1.24f else 0.88f)
            scale.animateTo(1f, animationSpec = motion.overshootSpring())
        }
    }

    val tint by animateColorAsState(
        targetValue = if (isFavorite) activeTint else inactiveTint,
        animationSpec = motion.shortTween(180),
        label = "favoriteHeartTint",
    )

    IconButton(
        onClick = onToggle,
        modifier = modifier
            .size(VayuThemeTokens.spacing.minTouchTarget)
            .scale(scale.value),
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
            tint = tint,
        )
    }
}
