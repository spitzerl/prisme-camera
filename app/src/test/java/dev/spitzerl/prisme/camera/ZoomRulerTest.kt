package dev.spitzerl.prisme.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ZoomRulerTest {

    private fun List<Float>.containsValue(value: Float) = any { abs(it - value) < 0.0001f }

    @Test
    fun ticksCoverTheWholeRangeAndKeepPresets() {
        val ticks = ZoomMath.rulerTicks(0.5f, 8f)
        assertEquals(0.5f, ticks.first(), 0.0001f)
        assertEquals(8f, ticks.last(), 0.0001f)
        listOf(1f, 2f, 5f).forEach { assertTrue(ticks.containsValue(it)) }
    }

    @Test
    fun ticksAreFinerNearWideAndMainLenses() {
        val ticks = ZoomMath.rulerTicks(0.5f, 8f)
        assertTrue(ticks.containsValue(1.1f))
        assertTrue(ticks.containsValue(1.9f))
        assertFalse(ticks.containsValue(3.1f))
        assertTrue(ticks.containsValue(3.5f))
    }

    @Test
    fun majorTicksAreWholeValuesAndHalf() {
        assertTrue(ZoomMath.isMajorRulerTick(1f))
        assertTrue(ZoomMath.isMajorRulerTick(0.5f))
        assertTrue(ZoomMath.isMajorRulerTick(5f))
        assertFalse(ZoomMath.isMajorRulerTick(1.2f))
    }

    @Test
    fun emptyWhenRangeIsInverted() {
        assertTrue(ZoomMath.rulerTicks(8f, 0.5f).isEmpty())
    }
}
