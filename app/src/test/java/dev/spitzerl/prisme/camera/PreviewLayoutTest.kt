package dev.spitzerl.prisme.camera

import dev.spitzerl.prisme.settings.PhotoRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewLayoutTest {

    private val screenW = 1080f
    private val screenH = 2424f
    private val topBar = 210f
    private val bottomBar = 1827f

    @Test
    fun fourThreeFitsBetweenBarsWithBlackBands() {
        val frame = PreviewLayout.frame(screenW, screenH, topBar, bottomBar, PhotoRatio.FOUR_THREE)
        assertEquals(screenW, frame.width, 0.5f)
        assertEquals(screenW / (3f / 4f), frame.height, 0.5f)
        assertEquals(0f, frame.left, 0.5f)
        assertTrue("must start below top bar", frame.top >= topBar)
        assertTrue("must end above bottom bar", frame.top + frame.height <= bottomBar)
        assertTrue("must actually leave black bands", frame.top - topBar > 1f)
        assertTrue("must actually leave black bands", bottomBar - (frame.top + frame.height) > 1f)
    }

    @Test
    fun squareIsCenteredInAvailableArea() {
        val frame = PreviewLayout.frame(screenW, screenH, topBar, bottomBar, PhotoRatio.SQUARE)
        assertEquals(screenW, frame.width, 0.5f)
        assertEquals(screenW, frame.height, 0.5f)
        val topBand = frame.top - topBar
        val bottomBand = bottomBar - (frame.top + frame.height)
        assertEquals(topBand, bottomBand, 0.5f)
    }

    @Test
    fun sixteenNineFillsWidthAndCentersOnScreen() {
        val frame = PreviewLayout.frame(screenW, screenH, topBar, bottomBar, PhotoRatio.SIXTEEN_NINE)
        assertEquals(screenW, frame.width, 0.5f)
        assertEquals(screenW / (9f / 16f), frame.height, 0.5f)
        assertEquals(0f, frame.left, 0.5f)
        assertEquals((screenH - frame.height) / 2f, frame.top, 0.5f)
        assertTrue("16:9 is allowed to extend behind the bottom controls", frame.top + frame.height > bottomBar)
    }

    @Test
    fun sixteenNineFitsHeightOnShortScreens() {
        val frame = PreviewLayout.frame(1080f, 1500f, 200f, 1000f, PhotoRatio.SIXTEEN_NINE)
        assertEquals(1500f, frame.height, 0.5f)
        assertEquals(1500f * 9f / 16f, frame.width, 0.5f)
        assertEquals(0f, frame.top, 0.5f)
        assertTrue(frame.left > 0f)
    }

    @Test
    fun handlesNotYetMeasuredBarsAndEmptyConstraints() {
        val fallback = PreviewLayout.frame(screenW, screenH, 0f, 0f, PhotoRatio.FOUR_THREE)
        assertEquals((screenH - fallback.height) / 2f, fallback.top, 0.5f)
        assertEquals(1440f, fallback.height, 0.5f)
        assertTrue(fallback.height <= screenH)

        val empty = PreviewLayout.frame(0f, 0f, 0f, 0f, PhotoRatio.FOUR_THREE)
        assertEquals(0f, empty.width, 0f)
    }
}
