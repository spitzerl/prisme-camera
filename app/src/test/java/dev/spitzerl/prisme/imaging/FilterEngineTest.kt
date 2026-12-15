package dev.spitzerl.prisme.imaging

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterEngineTest {

    private val width = 24
    private val height = 16

    private fun representativeImage(w: Int = width, h: Int = height): IntArray {
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val r = if (w > 1) x * 255 / (w - 1) else 128
                val g = if (h > 1) y * 255 / (h - 1) else 128
                val b = (x * 3 + y * 5) % 256
                val a = if ((x + y) % 5 == 0) 0x80 else 0xFF
                pixels[y * w + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return pixels
    }

    private fun flatImage(value: Int, w: Int, h: Int, alpha: Int = 0xFF): IntArray {
        val p = (alpha shl 24) or (value shl 16) or (value shl 8) or value
        return IntArray(w * h) { p }
    }

    private fun renderCopy(
        source: IntArray,
        w: Int,
        h: Int,
        id: FilterId,
        intensity: Float = 1f,
    ): IntArray {
        val out = source.copyOf()
        FilterEngine.render(out, w, h, id, intensity)
        return out
    }

    private fun red(p: Int): Int = (p ushr 16) and 0xFF
    private fun green(p: Int): Int = (p ushr 8) and 0xFF
    private fun blue(p: Int): Int = p and 0xFF

    private fun luma(p: Int): Double = 0.2126 * red(p) + 0.7152 * green(p) + 0.0722 * blue(p)

    private fun meanChannel(pixels: IntArray, shift: Int): Double {
        var sum = 0L
        for (p in pixels) sum += (p ushr shift) and 0xFF
        return sum.toDouble() / pixels.size
    }

    private fun meanChroma(pixels: IntArray): Double {
        var sum = 0.0
        for (p in pixels) {
            val r = red(p)
            val g = green(p)
            val b = blue(p)
            sum += (maxOf(r, g, b) - minOf(r, g, b)).toDouble()
        }
        return sum / pixels.size
    }

    @Test
    fun availableIdsContainsAllSixLooksWithNoneFirst() {
        val ids = FilterEngine.availableIds
        assertEquals(FilterId.NONE, ids.first())
        assertEquals(6, ids.size)
        assertEquals(FilterId.values().toSet(), ids.toSet())
    }

    @Test
    fun noneLeavesPixelsUntouched() {
        val source = representativeImage()
        for (intensity in floatArrayOf(-1f, 0f, 0.25f, 0.5f, 1f, 2f, Float.NaN)) {
            val out = renderCopy(source, width, height, FilterId.NONE, intensity)
            assertArrayEquals("NONE must be a no-op at intensity=$intensity", source, out)
        }
    }

    @Test
    fun intensityZeroLeavesEveryPixelUnchanged() {
        val source = representativeImage()
        for (id in FilterId.values()) {
            val out = renderCopy(source, width, height, id, 0f)
            assertArrayEquals("intensity=0 must be a no-op for $id", source, out)
        }
    }

    @Test
    fun intensityIsClampedToZeroAndOne() {
        val source = representativeImage()
        for (id in FilterId.values()) {
            val negative = renderCopy(source, width, height, id, -3f)
            assertArrayEquals("negative intensity must clamp to 0 for $id", source, negative)

            val full = renderCopy(source, width, height, id, 1f)
            val aboveOne = renderCopy(source, width, height, id, 4.5f)
            val infinity = renderCopy(source, width, height, id, Float.POSITIVE_INFINITY)
            assertArrayEquals("intensity > 1 must clamp to 1 for $id", full, aboveOne)
            assertArrayEquals("+Inf intensity must clamp to 1 for $id", full, infinity)
        }
    }

    @Test
    fun alphaChannelIsAlwaysPreserved() {
        val w = 8
        val h = 8
        val source = IntArray(w * h) { i ->
            val alpha = when (i % 6) {
                0 -> 0x00
                1 -> 0x01
                2 -> 0x40
                3 -> 0x80
                4 -> 0xFE
                else -> 0xFF
            }
            val r = (i * 37) and 0xFF
            val g = (i * 73) and 0xFF
            val b = (i * 109) and 0xFF
            (alpha shl 24) or (r shl 16) or (g shl 8) or b
        }
        for (id in FilterId.values()) {
            for (intensity in floatArrayOf(0f, 0.35f, 1f)) {
                val out = renderCopy(source, w, h, id, intensity)
                for (i in out.indices) {
                    assertEquals(
                        "alpha changed at index $i for $id @ $intensity",
                        source[i] ushr 24,
                        out[i] ushr 24,
                    )
                }
            }
        }
    }

    @Test
    fun extremeColorsClampWithinByteRangeWithoutOverflow() {
        val source = intArrayOf(
            0xFFFFFFFF.toInt(),
            0xFF000000.toInt(),
            0xFFFF0000.toInt(),
            0xFF00FF00.toInt(),
            0xFF0000FF.toInt(),
            0xFFFFFF00.toInt(),
            0xFF00FFFF.toInt(),
            0xFFFF00FF.toInt(),
            0xFF7F7F7F.toInt(),
            0x007F7F7F,
        )
        for (id in FilterId.values()) {
            for (intensity in floatArrayOf(0.01f, 0.5f, 1f)) {
                val out = renderCopy(source, source.size, 1, id, intensity)
                for (i in source.indices) {
                    assertEquals(
                        "alpha overflow at index $i for $id @ $intensity",
                        source[i] ushr 24,
                        out[i] ushr 24,
                    )
                    // Unpacked channels are inherently bytes; all must be in 0..255.
                    val r = red(out[i])
                    val g = green(out[i])
                    val b = blue(out[i])
                    assertTrue(r in 0..255 && g in 0..255 && b in 0..255)
                }
            }
        }
    }

    @Test
    fun everyNonNoneLookChangesRepresentativeColorImage() {
        val source = representativeImage()
        for (id in FilterId.values()) {
            if (id == FilterId.NONE) continue
            val out = renderCopy(source, width, height, id, 1f)
            val changed = source.indices.count { source[it] != out[it] }
            assertNotEquals("$id should change the image", 0, changed)
            assertTrue("$id changed only $changed pixels", changed >= source.size / 2)
        }
    }

    @Test
    fun allLooksProduceDistinctResults() {
        val source = representativeImage()
        val looks = FilterId.values().filter { it != FilterId.NONE }
        val outputs = looks.associateWith { renderCopy(source, width, height, it, 1f) }
        for (i in looks.indices) {
            for (j in i + 1 until looks.size) {
                val a = looks[i]
                val b = looks[j]
                assertTrue(
                    "$a and $b produced identical output",
                    !outputs.getValue(a).contentEquals(outputs.getValue(b)),
                )
            }
        }
    }

    @Test
    fun argentOutputIsMonochrome() {
        val source = representativeImage()
        val out = renderCopy(source, width, height, FilterId.ARGENT, 1f)
        for (p in out) {
            val r = red(p)
            assertEquals("ARGENT should have R == G", r, green(p))
            assertEquals("ARGENT should have G == B", green(p), blue(p))
        }
        assertTrue("ARGENT must still change a color image", !source.contentEquals(out))
    }

    @Test
    fun renderIsDeterministicIncludingFilmGrain() {
        val source = representativeImage()
        for (id in FilterId.values()) {
            val first = renderCopy(source, width, height, id, 1f)
            val second = renderCopy(source, width, height, id, 1f)
            assertArrayEquals("$id must be deterministic", first, second)
        }
        val filmA = renderCopy(source, width, height, FilterId.FILM, 0.6f)
        val filmB = renderCopy(source, width, height, FilterId.FILM, 0.6f)
        assertArrayEquals("FILM at fractional intensity must be deterministic", filmA, filmB)
    }

    @Test
    fun handlesEmptyArrayAndSinglePixelImage() {
        val empty = IntArray(0)
        for (id in FilterId.values()) {
            FilterEngine.render(empty, 0, 0, id, 1f)
            FilterEngine.render(empty, 0, 0, id, 0f)
        }
        assertEquals(0, empty.size)

        val onePixel = intArrayOf(0xFFC08040.toInt())
        for (id in FilterId.values()) {
            val out = renderCopy(onePixel, 1, 1, id, 1f)
            assertEquals(1, out.size)
            assertEquals(0xFF, out[0] ushr 24)
            if (id != FilterId.NONE) {
                assertNotEquals("$id should affect a colored 1x1 image", onePixel[0], out[0])
            } else {
                assertEquals(onePixel[0], out[0])
            }
        }
    }

    @Test
    fun solaireWarmsNeutralGray() {
        val w = 16
        val h = 16
        val gray = flatImage(0x80, w, h)
        val out = renderCopy(gray, w, h, FilterId.SOLAIRE, 1f)
        val meanR = meanChannel(out, 16)
        val meanB = meanChannel(out, 0)
        assertTrue("SOLAIRE should raise R relative to B (meanR=$meanR, meanB=$meanB)", meanR > meanB + 3.0)
        assertTrue("SOLAIRE should change neutral gray", !gray.contentEquals(out))
    }

    @Test
    fun borealIsCoolAndFaded() {
        val w = 16
        val h = 16
        val gray = flatImage(0x80, w, h)
        val out = renderCopy(gray, w, h, FilterId.BOREAL, 1f)
        val meanR = meanChannel(out, 16)
        val meanB = meanChannel(out, 0)
        assertTrue("BOREAL should be cool (meanR=$meanR, meanB=$meanB)", meanB > meanR + 3.0)

        val black = flatImage(0x00, 9, 9)
        val blackOut = renderCopy(black, 9, 9, FilterId.BOREAL, 1f)
        val blackCenterLuma = luma(blackOut[4 * 9 + 4])
        assertTrue("BOREAL should lift shadows (luma=$blackCenterLuma)", blackCenterLuma > 8.0)

        val white = flatImage(0xFF, 9, 9)
        val whiteOut = renderCopy(white, 9, 9, FilterId.BOREAL, 1f)
        val whiteCenterLuma = luma(whiteOut[4 * 9 + 4])
        assertTrue("BOREAL should fade highlights (luma=$whiteCenterLuma)", whiteCenterLuma < 247.0)
    }

    @Test
    fun filmHasWarmHighlightsTealShadowsGrainAndVignette() {
        val bright = flatImage(0xC8, 9, 9)
        val brightOut = renderCopy(bright, 9, 9, FilterId.FILM, 1f)
        val brightCenter = brightOut[4 * 9 + 4]
        assertTrue(
            "FILM highlights should be warm (R=${red(brightCenter)}, B=${blue(brightCenter)})",
            red(brightCenter) > blue(brightCenter) + 2,
        )

        val dark = flatImage(0x26, 9, 9)
        val darkOut = renderCopy(dark, 9, 9, FilterId.FILM, 1f)
        val darkCenter = darkOut[4 * 9 + 4]
        assertTrue(
            "FILM shadows should be teal (R=${red(darkCenter)}, B=${blue(darkCenter)})",
            blue(darkCenter) > red(darkCenter) + 2,
        )

        // Grain: a flat mid-gray center region (inside the flat vignette zone) must vary
        // from pixel to pixel only because of grain.
        val w = 16
        val h = 16
        val gray = flatImage(0x80, w, h)
        val grayOut = renderCopy(gray, w, h, FilterId.FILM, 1f)
        val centerLumas = HashSet<Int>()
        for (y in 6..9) {
            for (x in 6..9) {
                centerLumas.add(luma(grayOut[y * w + x]).toInt())
            }
        }
        assertTrue("FILM should add visible grain (distinct center lumas=${centerLumas.size})", centerLumas.size > 1)

        // Vignette: corners should be darker than the center on a flat gray image.
        val flat = flatImage(0x80, 33, 33)
        val flatOut = renderCopy(flat, 33, 33, FilterId.FILM, 1f)
        val centerLuma = luma(flatOut[16 * 33 + 16])
        val cornerLuma = luma(flatOut[0])
        assertTrue(
            "FILM vignette should darken corners (center=$centerLuma, corner=$cornerLuma)",
            cornerLuma < centerLuma - 10.0,
        )
    }

    @Test
    fun prismeIsVividWithCyanShadowsAndVioletHighlights() {
        val w = 12
        val h = 12
        val midColor = IntArray(w * h) { 0xFFB08060.toInt() }
        val out = renderCopy(midColor, w, h, FilterId.PRISME, 1f)
        val inChroma = meanChroma(midColor)
        val outChroma = meanChroma(out)
        assertTrue(
            "PRISME should increase color vividness (in=$inChroma, out=$outChroma)",
            outChroma > inChroma + 4.0,
        )

        val dark = flatImage(0x32, 9, 9)
        val darkOut = renderCopy(dark, 9, 9, FilterId.PRISME, 1f)
        val cyanCenter = darkOut[4 * 9 + 4]
        assertTrue(
            "PRISME shadows should lean cyan (R=${red(cyanCenter)}, G=${green(cyanCenter)}, B=${blue(cyanCenter)})",
            green(cyanCenter) > red(cyanCenter) + 4 && blue(cyanCenter) > red(cyanCenter) + 4,
        )

        val bright = flatImage(0xCC, 9, 9)
        val brightOut = renderCopy(bright, 9, 9, FilterId.PRISME, 1f)
        val violetCenter = brightOut[4 * 9 + 4]
        assertTrue(
            "PRISME highlights should lean violet (R=${red(violetCenter)}, G=${green(violetCenter)}, B=${blue(violetCenter)})",
            red(violetCenter) > green(violetCenter) + 2 && blue(violetCenter) > green(violetCenter) + 4,
        )
    }
}
