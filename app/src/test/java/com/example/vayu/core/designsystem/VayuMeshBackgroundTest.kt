package com.example.vayu.core.designsystem

import androidx.compose.ui.graphics.Color
import com.example.vayu.core.model.SurfaceStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VayuMeshBackgroundTest {

    @Test
    fun meshSpotSpecs_matchUiSpecSection12_2() {
        assertEquals(0.08f, VayuMeshSpec.TL_SPOT.centerXFraction, 1e-5f)
        assertEquals(0.08f, VayuMeshSpec.TL_SPOT.centerYFraction, 1e-5f)
        assertEquals(0.68f, VayuMeshSpec.TL_SPOT.radiusFraction, 1e-5f)

        assertEquals(0.92f, VayuMeshSpec.TR_SPOT.centerXFraction, 1e-5f)
        assertEquals(0.10f, VayuMeshSpec.TR_SPOT.centerYFraction, 1e-5f)
        assertEquals(0.70f, VayuMeshSpec.TR_SPOT.radiusFraction, 1e-5f)

        assertEquals(0.03f, VayuMeshSpec.BL_SPOT.centerXFraction, 1e-5f)
        assertEquals(0.92f, VayuMeshSpec.BL_SPOT.centerYFraction, 1e-5f)
        assertEquals(0.72f, VayuMeshSpec.BL_SPOT.radiusFraction, 1e-5f)

        assertEquals(0.96f, VayuMeshSpec.BR_SPOT.centerXFraction, 1e-5f)
        assertEquals(0.95f, VayuMeshSpec.BR_SPOT.centerYFraction, 1e-5f)
        assertEquals(0.72f, VayuMeshSpec.BR_SPOT.radiusFraction, 1e-5f)
    }

    @Test
    fun computeMeshBaseFill_isEvenOklabMixOfTopRightAndBottomLeft() {
        val tr = Color(0xFF804020)
        val bl = Color(0xFF2060A0)
        val mix = computeMeshBaseFill(meshTopRight = tr, meshBottomLeft = bl)

        val expected = androidx.compose.ui.graphics.lerp(tr, bl, 0.5f)
        assertEquals(expected, mix)
        assertEquals(1f, mix.alpha, 1e-3f)
        val trLab = tr.toOklab()
        val blLab = bl.toOklab()
        val mixLab = mix.toOklab()
        assertEquals((trLab.l + blLab.l) * 0.5f, mixLab.l, 0.01f)
    }

    @Test
    fun resolveMeshScrimColor_uses35PercentDarkOrWhiteByAppearance() {
        val darkScrim = resolveMeshScrimColor(isLight = false)
        assertEquals(0x0A / 255f, darkScrim.red, 1e-2f)
        assertEquals(0x0A / 255f, darkScrim.green, 1e-2f)
        assertEquals(0x0C / 255f, darkScrim.blue, 1e-2f)
        assertEquals(0.35f, darkScrim.alpha, 1e-2f)

        val lightScrim = resolveMeshScrimColor(isLight = true)
        assertEquals(1f, lightScrim.red, 1e-3f)
        assertEquals(1f, lightScrim.green, 1e-3f)
        assertEquals(1f, lightScrim.blue, 1e-3f)
        assertEquals(0.35f, lightScrim.alpha, 1e-2f)

        val amoledScrim = resolveMeshScrimColor(isLight = false, isAmoledBlack = true)
        assertEquals(0f, amoledScrim.red, 1e-3f)
        assertEquals(0f, amoledScrim.green, 1e-3f)
        assertEquals(0f, amoledScrim.blue, 1e-3f)
        assertEquals(0.35f, amoledScrim.alpha, 1e-2f)
    }

    @Test
    fun shouldRenderDynamicMesh_isActiveInGlassAndSuppressedInFlatOnly() {
        assertTrue(shouldRenderDynamicMesh(isDynamicMeshActive = true, surfaceStyle = SurfaceStyle.GLASS))
        assertFalse(shouldRenderDynamicMesh(isDynamicMeshActive = true, surfaceStyle = SurfaceStyle.FLAT))
        assertFalse(shouldRenderDynamicMesh(isDynamicMeshActive = false, surfaceStyle = SurfaceStyle.GLASS))
        assertFalse(shouldRenderDynamicMesh(isDynamicMeshActive = false, surfaceStyle = SurfaceStyle.FLAT))
    }

    @Test
    fun resolveMeshRenderMode_handlesBedsideSolidCrossFadeAndMesh() {
        assertEquals(MeshRenderMode.BEDSIDE_OLED, resolveMeshRenderMode(isBedsideVisible = true, meshWeight = 1f))
        assertEquals(MeshRenderMode.BEDSIDE_OLED, resolveMeshRenderMode(isBedsideVisible = true, meshWeight = 0f))
        assertEquals(MeshRenderMode.SOLID_DEFAULT, resolveMeshRenderMode(isBedsideVisible = false, meshWeight = 0f))
        assertEquals(MeshRenderMode.CROSS_FADE, resolveMeshRenderMode(isBedsideVisible = false, meshWeight = 0.5f))
        assertEquals(MeshRenderMode.DYNAMIC_MESH, resolveMeshRenderMode(isBedsideVisible = false, meshWeight = 1f))
    }

    @Test
    fun generateGrainNoisePixels_isDeterministicGrayscaleAnd128x128() {
        assertEquals(128, VayuMeshSpec.GRAIN_SIZE_PX)
        assertEquals(0.03f, VayuMeshSpec.GRAIN_ALPHA, 1e-5f)

        val first = generateGrainNoisePixels()
        val second = generateGrainNoisePixels()
        assertEquals(128 * 128, first.size)
        assertTrue(first.contentEquals(second))

        var minLuma = 255
        var maxLuma = 0
        for (pixel in first) {
            val alpha = (pixel ushr 24) and 0xFF
            val r = (pixel ushr 16) and 0xFF
            val g = (pixel ushr 8) and 0xFF
            val b = pixel and 0xFF
            assertEquals(0xFF, alpha)
            assertEquals(r, g)
            assertEquals(g, b)
            if (r < minLuma) minLuma = r
            if (r > maxLuma) maxLuma = r
        }
        assertFalse("Noise bitmap must not be uniform", minLuma == maxLuma)
        assertTrue("Noise should span dark to bright luma", minLuma < 16 && maxLuma > 240)
    }
}
