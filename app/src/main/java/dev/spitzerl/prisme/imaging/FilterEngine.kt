package dev.spitzerl.prisme.imaging

import kotlin.math.pow

/** Identifiers for the built-in Prisme color looks. */
enum class FilterId { NONE, SOLAIRE, ARGENT, BOREAL, FILM, PRISME }

/**
 * Pure-Kotlin, Android-free color grading engine for ARGB_8888 pixel buffers.
 *
 * Pipeline (per pixel, no allocations inside the render loop):
 * 1. sRGB decode via a 256-entry lookup table into linear light.
 * 2. Luminance-preserving white balance (temperature/tint multipliers normalized to keep luma).
 * 3. Luminance-preserving saturation around Rec. 709 linear luma.
 * 4. Combined linear-to-sRGB + mid-gray contrast curve + matte lift/white-point rolloff,
 *    precomputed once per call as a 4097-entry lookup table.
 * 5. Optional shadow/highlight split toning in display space.
 * 6. Optional deterministic vignette and coordinate-hashed film grain.
 * 7. Clamp/round to bytes and repack, preserving the original alpha byte.
 *
 * All operations are deterministic and independent of global state.
 */
object FilterEngine {

    /** All looks in display order, with [FilterId.NONE] first. */
    val availableIds: List<FilterId> = listOf(
        FilterId.NONE,
        FilterId.SOLAIRE,
        FilterId.ARGENT,
        FilterId.BOREAL,
        FilterId.FILM,
        FilterId.PRISME,
    )

    private const val LUT_SEGMENTS = 4096
    private const val LUT_SIZE = LUT_SEGMENTS + 1
    private const val LUT_SCALE = 4096f

    private const val LUMA_R = 0.2126f
    private const val LUMA_G = 0.7152f
    private const val LUMA_B = 0.0722f

    private data class Look(
        val wbR: Float,
        val wbG: Float,
        val wbB: Float,
        val saturation: Float,
        val contrast: Float,
        val lift: Float,
        val white: Float,
        val shadowR: Float,
        val shadowG: Float,
        val shadowB: Float,
        val highlightR: Float,
        val highlightG: Float,
        val highlightB: Float,
        val vignette: Float,
        val grain: Float,
    )

    // Warm golden late-afternoon look: golden highlights, gentle warmth in shadows.
    private val LOOK_SOLAIRE = Look(
        wbR = 1.12f, wbG = 1.00f, wbB = 0.85f,
        saturation = 1.10f,
        contrast = 1.12f,
        lift = 0.012f,
        white = 0.985f,
        shadowR = 0.010f, shadowG = 0.004f, shadowB = -0.010f,
        highlightR = 0.045f, highlightG = 0.022f, highlightB = -0.050f,
        vignette = 0.16f,
        grain = 0f,
    )

    // Silver-print monochrome: strict R=G=B, steep mid-gray S-curve and deep corners.
    private val LOOK_ARGENT = Look(
        wbR = 1f, wbG = 1f, wbB = 1f,
        saturation = 0f,
        contrast = 1.50f,
        lift = 0f,
        white = 1f,
        shadowR = 0f, shadowG = 0f, shadowB = 0f,
        highlightR = 0f, highlightG = 0f, highlightB = 0f,
        vignette = 0.32f,
        grain = 0f,
    )

    // Cool teal/blue matte look: cool cast, lifted shadows, lowered white point.
    private val LOOK_BOREAL = Look(
        wbR = 0.88f, wbG = 1.01f, wbB = 1.12f,
        saturation = 0.82f,
        contrast = 0.84f,
        lift = 0.075f,
        white = 0.92f,
        shadowR = -0.025f, shadowG = 0.012f, shadowB = 0.050f,
        highlightR = -0.012f, highlightG = 0.008f, highlightB = 0.032f,
        vignette = 0.14f,
        grain = 0f,
    )

    // Analog film emulation: warm highlights, teal shadows, subtle grain and vignette.
    private val LOOK_FILM = Look(
        wbR = 1.05f, wbG = 1.00f, wbB = 0.93f,
        saturation = 1.06f,
        contrast = 1.12f,
        lift = 0.025f,
        white = 0.985f,
        shadowR = -0.035f, shadowG = 0.010f, shadowB = 0.045f,
        highlightR = 0.055f, highlightG = 0.018f, highlightB = -0.050f,
        vignette = 0.30f,
        grain = 0.028f,
    )

    // Vivid prism look: boosted color/contrast, cyan shadows and violet highlights.
    private val LOOK_PRISME = Look(
        wbR = 0.97f, wbG = 1.00f, wbB = 1.05f,
        saturation = 1.34f,
        contrast = 1.20f,
        lift = 0f,
        white = 1f,
        shadowR = -0.045f, shadowG = 0.030f, shadowB = 0.065f,
        highlightR = 0.070f, highlightG = -0.035f, highlightB = 0.090f,
        vignette = 0.18f,
        grain = 0f,
    )

    /** sRGB byte -> linear-light float lookup table. */
    private val srgbToLinear = FloatArray(256) { i ->
        val v = i / 255f
        if (v <= 0.04045f) v / 12.92f else ((v + 0.055f) / 1.055f).pow(2.4f)
    }

    private fun lookFor(id: FilterId): Look? = when (id) {
        FilterId.NONE -> null
        FilterId.SOLAIRE -> LOOK_SOLAIRE
        FilterId.ARGENT -> LOOK_ARGENT
        FilterId.BOREAL -> LOOK_BOREAL
        FilterId.FILM -> LOOK_FILM
        FilterId.PRISME -> LOOK_PRISME
    }

    private fun linearToSrgb(v: Float): Float =
        if (v <= 0.0031308f) v * 12.92f else 1.055f * v.pow(1f / 2.4f) - 0.055f

    /**
     * Applies a cinematic/privacy-friendly color look in place to ARGB pixels.
     *
     * @param pixels non-premultiplied ARGB_8888 pixels, modified in place.
     * @param width image width; `width * height` must equal `pixels.size`.
     * @param height image height.
     * @param id look to apply.
     * @param intensity 0f..1f, clamped; 0 leaves pixels untouched.
     *
     * Alpha is always preserved. An empty buffer is a no-op.
     */
    fun render(pixels: IntArray, width: Int, height: Int, id: FilterId, intensity: Float = 1f) {
        if (pixels.isEmpty() || id == FilterId.NONE) return
        if (intensity.isNaN() || intensity <= 0f) return
        val t = if (intensity >= 1f) 1f else intensity
        require(width > 0 && height > 0 && width.toLong() * height.toLong() == pixels.size.toLong()) {
            "width * height must equal pixels.size (width=$width, height=$height, size=${pixels.size})"
        }
        val look = lookFor(id) ?: return

        // Normalize white balance so overall linear luminance is preserved.
        val wbWeight = LUMA_R * look.wbR + LUMA_G * look.wbG + LUMA_B * look.wbB
        val wbR = 1f + (look.wbR / wbWeight - 1f) * t
        val wbG = 1f + (look.wbG / wbWeight - 1f) * t
        val wbB = 1f + (look.wbB / wbWeight - 1f) * t

        val saturation = 1f + (look.saturation - 1f) * t
        val contrast = 1f + (look.contrast - 1f) * t
        val lift = look.lift * t
        val white = 1f + (look.white - 1f) * t

        val shadowR = look.shadowR * t
        val shadowG = look.shadowG * t
        val shadowB = look.shadowB * t
        val highlightR = look.highlightR * t
        val highlightG = look.highlightG * t
        val highlightB = look.highlightB * t
        val hasSplit = shadowR != 0f || shadowG != 0f || shadowB != 0f ||
            highlightR != 0f || highlightG != 0f || highlightB != 0f

        val vignette = look.vignette * t
        val grain = look.grain * t
        val hasVignette = vignette > 0f
        val hasGrain = grain > 0f

        // Combined linear -> tone-mapped sRGB lookup table, built once per call.
        val toneLut = FloatArray(LUT_SIZE)
        val contrastIsOne = contrast == 1f
        val contrastPower = contrast
        val fadeRange = white - lift
        for (i in 0 until LUT_SIZE) {
            var s = linearToSrgb(i / LUT_SCALE)
            if (!contrastIsOne) {
                s = if (s < 0.5f) {
                    0.5f * (2f * s).pow(contrastPower)
                } else {
                    1f - 0.5f * (2f * (1f - s)).pow(contrastPower)
                }
            }
            toneLut[i] = lift + s * fadeRange
        }

        // Normalized horizontal squared distance for the vignette.
        val cx = (width - 1) * 0.5f
        val cy = (height - 1) * 0.5f
        val invHalfW = if (width > 1) 2f / (width - 1) else 0f
        val invHalfH = if (height > 1) 2f / (height - 1) else 0f
        val dxSquared = if (hasVignette) {
            FloatArray(width) { x ->
                val dx = (x - cx) * invHalfW
                dx * dx
            }
        } else {
            null
        }
        val vignetteInvSpan = 1f / (1.65f - 0.35f)

        val table = srgbToLinear
        var index = 0
        for (y in 0 until height) {
            val dy = (y - cy) * invHalfH
            val dySquared = dy * dy
            for (x in 0 until width) {
                val argb = pixels[index]
                val alpha = argb ushr 24

                // 1. Decode to linear light and apply normalized white balance.
                var rl = table[(argb ushr 16) and 0xFF] * wbR
                var gl = table[(argb ushr 8) and 0xFF] * wbG
                var bl = table[argb and 0xFF] * wbB

                // 2. Luminance-preserving saturation in linear light.
                val yLinear = LUMA_R * rl + LUMA_G * gl + LUMA_B * bl
                rl = yLinear + saturation * (rl - yLinear)
                gl = yLinear + saturation * (gl - yLinear)
                bl = yLinear + saturation * (bl - yLinear)

                // 3. Clamp to the LUT domain and apply tone mapping.
                if (rl <= 0f) rl = 0f else if (rl >= 1f) rl = 1f
                if (gl <= 0f) gl = 0f else if (gl >= 1f) gl = 1f
                if (bl <= 0f) bl = 0f else if (bl >= 1f) bl = 1f
                var r = toneLut[((rl * LUT_SCALE) + 0.5f).toInt()]
                var g = toneLut[((gl * LUT_SCALE) + 0.5f).toInt()]
                var b = toneLut[((bl * LUT_SCALE) + 0.5f).toInt()]

                // 4. Split toning: teal/cool shadows and warm/violet highlights.
                if (hasSplit) {
                    val luma = LUMA_R * r + LUMA_G * g + LUMA_B * b
                    var ts = (luma - 0.05f) * 2f
                    if (ts < 0f) ts = 0f else if (ts > 1f) ts = 1f
                    val shadowWeight = 1f - ts * ts * (3f - 2f * ts)
                    var th = (luma - 0.45f) * 2f
                    if (th < 0f) th = 0f else if (th > 1f) th = 1f
                    val highlightWeight = th * th * (3f - 2f * th)
                    r += shadowWeight * shadowR + highlightWeight * highlightR
                    g += shadowWeight * shadowG + highlightWeight * highlightG
                    b += shadowWeight * shadowB + highlightWeight * highlightB
                }

                // 5. Vignette (smoothstep falloff outside the central area).
                if (hasVignette) {
                    val r2 = dxSquared!![x] + dySquared
                    var v = (r2 - 0.35f) * vignetteInvSpan
                    if (v > 0f) {
                        if (v > 1f) v = 1f
                        val falloff = v * v * (3f - 2f * v)
                        val factor = 1f - vignette * falloff
                        r *= factor
                        g *= factor
                        b *= factor
                    }
                }

                // 6. Deterministic luminance grain hashed from pixel coordinates.
                if (hasGrain) {
                    var h = (x * 0x27d4eb2d) xor (y * 0x165667b1) xor 0x5bd1e995
                    h = (h xor (h ushr 15)) * 0x2c1b3c6d
                    h = (h xor (h ushr 12)) * 0x297a2d39
                    h = h xor (h ushr 15)
                    val noise = ((h and 0xFFFF) * (1f / 65535f) - 0.5f) * grain
                    r += noise
                    g += noise
                    b += noise
                }

                // 7. Clamp/round to bytes and repack with preserved alpha.
                val rOut = ((if (r < 0f) 0f else if (r > 1f) 1f else r) * 255f + 0.5f).toInt()
                val gOut = ((if (g < 0f) 0f else if (g > 1f) 1f else g) * 255f + 0.5f).toInt()
                val bOut = ((if (b < 0f) 0f else if (b > 1f) 1f else b) * 255f + 0.5f).toInt()
                pixels[index] = (alpha shl 24) or (rOut shl 16) or (gOut shl 8) or bOut
                index++
            }
        }
    }
}
