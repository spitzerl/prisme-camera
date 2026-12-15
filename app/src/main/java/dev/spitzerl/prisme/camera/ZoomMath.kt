package dev.spitzerl.prisme.camera

import kotlin.math.ln
import kotlin.math.pow

/**
 * Logarithmic mapping between camera zoom ratio and the 0..1 position on the
 * precision zoom arc. Logarithmic spacing gives more travel to 0,5x–2x, which
 * is where fine framing decisions happen.
 */
object ZoomMath {
    fun toFraction(ratio: Float, min: Float, max: Float): Float {
        if (max <= min || ratio <= 0f) return 0f
        val clamped = ratio.coerceIn(min, max)
        return (ln(clamped / min) / ln(max / min)).coerceIn(0f, 1f)
    }

    fun fromFraction(fraction: Float, min: Float, max: Float): Float {
        if (max <= min) return min
        val f = fraction.coerceIn(0f, 1f)
        return (min * (max / min).pow(f)).coerceIn(min, max)
    }
}
