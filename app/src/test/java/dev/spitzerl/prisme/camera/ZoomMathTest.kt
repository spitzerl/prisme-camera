package dev.spitzerl.prisme.camera

import org.junit.Assert.assertEquals
import org.junit.Test

class ZoomMathTest {

    @Test
    fun endpointsMapToZeroAndOne() {
        assertEquals(0f, ZoomMath.toFraction(0.5f, 0.5f, 8f), 0.0001f)
        assertEquals(1f, ZoomMath.toFraction(8f, 0.5f, 8f), 0.0001f)
        assertEquals(0.5f, ZoomMath.fromFraction(0f, 0.5f, 8f), 0.0001f)
        assertEquals(8f, ZoomMath.fromFraction(1f, 0.5f, 8f), 0.0001f)
    }

    @Test
    fun roundTripIsStableAcrossTheRange() {
        val ratios = listOf(0.5f, 0.75f, 1f, 1.5f, 2f, 3.3f, 5f, 8f)
        ratios.forEach { ratio ->
            val fraction = ZoomMath.toFraction(ratio, 0.5f, 8f)
            assertEquals(ratio, ZoomMath.fromFraction(fraction, 0.5f, 8f), 0.001f)
        }
    }

    @Test
    fun pixelNineRangeGivesMoreTravelToWideAndMainLenses() {
        val one = ZoomMath.toFraction(1f, 0.5f, 8f)
        val two = ZoomMath.toFraction(2f, 0.5f, 8f)
        val five = ZoomMath.toFraction(5f, 0.5f, 8f)
        assertEquals(0.25f, one, 0.01f)
        assertEquals(0.5f, two, 0.01f)
        assertEquals(0.8305f, five, 0.01f)
    }

    @Test
    fun clampsOutOfRangeInputs() {
        assertEquals(0f, ZoomMath.toFraction(0.1f, 0.5f, 8f), 0f)
        assertEquals(1f, ZoomMath.toFraction(99f, 0.5f, 8f), 0f)
        assertEquals(0.5f, ZoomMath.fromFraction(-2f, 0.5f, 8f), 0f)
        assertEquals(8f, ZoomMath.fromFraction(5f, 0.5f, 8f), 0f)
    }

    @Test
    fun degenerateRangeDoesNotDivideByZero() {
        assertEquals(0f, ZoomMath.toFraction(2f, 1f, 1f), 0f)
        assertEquals(1f, ZoomMath.fromFraction(0.4f, 1f, 1f), 0f)
    }
}
