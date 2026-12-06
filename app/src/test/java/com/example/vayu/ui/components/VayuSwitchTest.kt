package com.example.vayu.ui.components

import androidx.compose.ui.graphics.Color
import com.example.vayu.core.designsystem.DarkVayuColors
import com.example.vayu.core.designsystem.LightVayuColors
import org.junit.Assert.assertEquals
import org.junit.Test

class VayuSwitchTest {

    @Test
    fun resolveVayuSwitchVisualState_checkedMapsToRightAndAccent() {
        val state = resolveVayuSwitchVisualState(
            checked = true,
            accentColor = DarkVayuColors.accent,
            onSurfaceColor = DarkVayuColors.primaryText,
        )
        assertEquals(1f, state.knobFraction, 0.0001f)
        assertEquals(DarkVayuColors.accent, state.trackColor)
        assertEquals(Color(0xFF29201B), state.knobColor)
    }

    @Test
    fun resolveVayuSwitchVisualState_uncheckedMapsToLeftAndMutedTranslucent() {
        val state = resolveVayuSwitchVisualState(
            checked = false,
            accentColor = LightVayuColors.accent,
            onSurfaceColor = LightVayuColors.primaryText,
        )
        assertEquals(0f, state.knobFraction, 0.0001f)
        assertEquals(LightVayuColors.primaryText.copy(alpha = 0.16f), state.trackColor)
        assertEquals(LightVayuColors.primaryText.copy(alpha = 0.60f), state.knobColor)
    }
}
