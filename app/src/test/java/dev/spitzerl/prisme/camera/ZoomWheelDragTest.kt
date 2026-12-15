package dev.spitzerl.prisme.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ZoomWheelDragTest {

    @Test
    fun adaptiveGainGrowsWithSpeed() {
        assertEquals(0.4f, ZoomMath.dragGain(0f, adaptive = true, sensitivity = 1f), 0.0001f)
        assertEquals(2f, ZoomMath.dragGain(10_000f, adaptive = true, sensitivity = 1f), 0.0001f)
        assertTrue(ZoomMath.dragGain(300f, adaptive = true, sensitivity = 1f) < ZoomMath.dragGain(900f, adaptive = true, sensitivity = 1f))
    }

    @Test
    fun nonAdaptiveGainIgnoresSpeed() {
        assertEquals(1.5f, ZoomMath.dragGain(0f, adaptive = false, sensitivity = 1.5f), 0.0001f)
        assertEquals(1.5f, ZoomMath.dragGain(5_000f, adaptive = false, sensitivity = 1.5f), 0.0001f)
    }

    @Test
    fun sensitivityScalesBothModes() {
        assertEquals(
            2f * ZoomMath.dragGain(800f, adaptive = true, sensitivity = 1f),
            ZoomMath.dragGain(800f, adaptive = true, sensitivity = 2f),
            0.0001f,
        )
    }

    @Test
    fun draggingUpRaisesTheZoomFraction() {
        assertTrue(ZoomMath.dragFractionDelta(40f, 400f, adaptive = true, sensitivity = 1f) > 0f)
        assertTrue(ZoomMath.dragFractionDelta(-40f, 400f, adaptive = true, sensitivity = 1f) < 0f)
    }

    @Test
    fun slowMovementMovesLessThanFastMovement() {
        val slow = abs(ZoomMath.dragFractionDelta(100f, 50f, adaptive = true, sensitivity = 1f))
        val fast = abs(ZoomMath.dragFractionDelta(100f, 2000f, adaptive = true, sensitivity = 1f))
        assertTrue(slow < fast)
    }
}
