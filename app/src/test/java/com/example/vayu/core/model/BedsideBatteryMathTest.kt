package com.example.vayu.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BedsideBatteryMathTest {
    @Test
    fun calculatePercent_validValues_returnsExpected() {
        assertEquals(87, BedsideBatteryMath.calculatePercent(level = 87, scale = 100))
        assertEquals(50, BedsideBatteryMath.calculatePercent(level = 1, scale = 2))
        assertEquals(0, BedsideBatteryMath.calculatePercent(level = 0, scale = 100))
        assertEquals(100, BedsideBatteryMath.calculatePercent(level = 120, scale = 100))
    }

    @Test
    fun calculatePercent_invalidValues_returnsNull() {
        assertNull(BedsideBatteryMath.calculatePercent(level = -1, scale = 100))
        assertNull(BedsideBatteryMath.calculatePercent(level = 50, scale = 0))
        assertNull(BedsideBatteryMath.calculatePercent(level = 50, scale = -10))
    }

    @Test
    fun isCharging_detectsStatusAndPlugged() {
        assertTrue(BedsideBatteryMath.isCharging(status = BedsideBatteryMath.STATUS_CHARGING, plugged = 0))
        assertTrue(BedsideBatteryMath.isCharging(status = BedsideBatteryMath.STATUS_FULL, plugged = 0))
        assertTrue(BedsideBatteryMath.isCharging(status = 3, plugged = 1))
        assertFalse(BedsideBatteryMath.isCharging(status = 3, plugged = 0))
    }

    @Test
    fun fromRaw_andContentDescription() {
        val charging = BedsideBatteryMath.fromRaw(
            level = 64,
            scale = 100,
            status = BedsideBatteryMath.STATUS_CHARGING,
            plugged = 1,
        )
        assertEquals(BedsideBatteryInfo(percent = 64, isCharging = true), charging)
        assertEquals("Battery 64 percent, charging", BedsideBatteryMath.contentDescription(charging!!))

        val discharging = BedsideBatteryMath.fromRaw(
            level = 22,
            scale = 100,
            status = 3,
            plugged = 0,
        )
        assertEquals(BedsideBatteryInfo(percent = 22, isCharging = false), discharging)
        assertEquals("Battery 22 percent", BedsideBatteryMath.contentDescription(discharging!!))

        assertNull(BedsideBatteryMath.fromRaw(level = -1, scale = 100, status = 3, plugged = 0))
    }

    @Test
    fun burnInOffsetDp_wrapsAroundPatternSize() {
        val size = BedsideMath.BURN_IN_PATTERN_SIZE
        assertEquals(BedsideMath.burnInOffsetDp(0), BedsideMath.burnInOffsetDp(size))
        assertEquals(BedsideMath.burnInOffsetDp(1), BedsideMath.burnInOffsetDp(size + 1))
        assertEquals(BedsideMath.burnInOffsetDp(size - 1), BedsideMath.burnInOffsetDp(-1))
    }
}
