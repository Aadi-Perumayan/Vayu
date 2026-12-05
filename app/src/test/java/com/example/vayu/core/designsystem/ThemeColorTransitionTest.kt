package com.example.vayu.core.designsystem

import androidx.compose.ui.graphics.Color
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeColorTransitionTest {

    @Test
    fun interpolateOklabFrom_animatesAllDerivedTokensAndSnapsEndpoints() {
        val fromColors = DarkVayuColors.copyOf()
        val crimson = solidPixels(width = 16, height = 16, argb = 0xFFBF1A33.toInt())
        val toColors = CoverPalette.extract(crimson, CoverAppearance.DARK).toVayuColors()

        val holder = fromColors.copyOf()
        val fromSnap = fromColors.toOklabSnapshot()
        val toSnap = toColors.toOklabSnapshot()

        holder.interpolateOklabFrom(fromSnap, toSnap, 0f)
        assertTrue(holder.matchesColors(fromColors))

        holder.interpolateOklabFrom(fromSnap, toSnap, 0.5f)
        assertNotEquals(fromColors.accent, holder.accent)
        assertNotEquals(toColors.accent, holder.accent)
        assertNotEquals(fromColors.accentText, holder.accentText)
        assertNotEquals(fromColors.onAccent, holder.onAccent)
        assertNotEquals(fromColors.primaryText, holder.primaryText)
        assertNotEquals(fromColors.secondaryText, holder.secondaryText)
        assertNotEquals(fromColors.glow, holder.glow)
        assertNotEquals(fromColors.veil, holder.veil)
        assertNotEquals(fromColors.selectedFill, holder.selectedFill)
        assertNotEquals(fromColors.meshTopLeft, holder.meshTopLeft)
        assertNotEquals(fromColors.meshTopRight, holder.meshTopRight)
        assertNotEquals(fromColors.meshBottomLeft, holder.meshBottomLeft)
        assertNotEquals(fromColors.meshBottomRight, holder.meshBottomRight)

        holder.interpolateOklabFrom(fromSnap, toSnap, 1f)
        assertTrue(holder.matchesColors(toColors))
    }

    @Test
    fun lightDarkForegroundFlip_crossFadesThroughIntermediateLuminance() {
        val lightDynamic = CoverPalette.extract(
            solidPixels(16, 16, 0xFFE6D9F2.toInt()),
            CoverAppearance.LIGHT,
        ).toVayuColors()
        val darkDynamic = CoverPalette.extract(
            solidPixels(16, 16, 0xFF2B4C7E.toInt()),
            CoverAppearance.DARK,
        ).toVayuColors()

        val holder = lightDynamic.copyOf()
        holder.interpolateOklabFrom(
            from = lightDynamic.toOklabSnapshot(),
            to = darkDynamic.toOklabSnapshot(),
            t = 0.5f,
        )

        // Foreground transitions smoothly from #111111 to #FFFFFF rather than hard-swapping.
        assertNotEquals(Color(0xFF111111), holder.primaryText)
        assertNotEquals(Color.White, holder.primaryText)
        val midL = holder.primaryText.toOklab().l
        assertTrue("Expected midpoint lightness between dark and white, got $midL", midL in 0.4f..0.75f)
        assertEquals(0.72f, holder.secondaryText.alpha, 0.02f)
    }

    @Test
    fun interruptibleTransition_startsFromCurrentOnScreenColors() {
        val trackA = CoverPalette.extract(
            solidPixels(16, 16, 0xFFBF1A33.toInt()),
            CoverAppearance.DARK,
        ).toVayuColors()
        val trackB = CoverPalette.extract(
            solidPixels(16, 16, 0xFF1D6A96.toInt()),
            CoverAppearance.DARK,
        ).toVayuColors()
        val trackC = DarkVayuColors.copyOf() // Default theme (no artwork / nothing playing)

        val holder = trackA.copyOf()
        // Advance A -> B to 40%
        holder.interpolateOklabFrom(trackA.toOklabSnapshot(), trackB.toOklabSnapshot(), 0.4f)
        val interruptedOnScreen = holder.copyOf()

        // Interrupt mid-transition with C: new `from` must be `interruptedOnScreen`, not `trackB`.
        val newFrom = holder.toOklabSnapshot()
        val newTo = trackC.toOklabSnapshot()
        holder.interpolateOklabFrom(newFrom, newTo, 0f)

        assertTrue(holder.matchesColors(interruptedOnScreen))
        assertFalse(holder.matchesColors(trackB))

        holder.interpolateOklabFrom(newFrom, newTo, 1f)
        assertTrue(holder.matchesColors(trackC))
    }

    private fun solidPixels(width: Int, height: Int, argb: Int): CoverPixels =
        CoverPixels(width, height, IntArray(width * height) { argb })
}
