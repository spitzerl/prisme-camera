package dev.spitzerl.prisme.camera

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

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

    /**
     * Graduations of the zoom ruler: every 0.1× below 2×, every 0.5× below 5×,
     * then every 1×. Values are generated in tenths to avoid float drift.
     */
    fun rulerTicks(min: Float, max: Float): List<Float> {
        if (max < min) return emptyList()
        val ticks = mutableListOf<Float>()
        var tenths = ceil(min * 10f - TICK_EPSILON).toInt()
        val last = floor(max * 10f + TICK_EPSILON).toInt()
        while (tenths <= last) {
            val value = tenths / 10f
            ticks += value
            tenths += when {
                value < 2f -> 1
                value < 5f -> 5
                else -> 10
            }
        }
        return ticks
    }

    /** Whole zoom values and 0,5× get a long tick and a label. */
    fun isMajorRulerTick(value: Float): Boolean =
        abs(value - value.roundToInt()) < TICK_EPSILON || abs(value - 0.5f) < TICK_EPSILON

    /**
     * Finger travel, in dp, that moves the wheel by one full zoom fraction at
     * medium speed. Slow drags are finer, fast drags travel further.
     */
    const val WHEEL_DP_PER_FRACTION = 650f

    /**
     * Sensitivity multiplier. With adaptive scrolling, slow drags are finer and fast
     * drags travel further; without it the multiplier is constant. [sensitivity]
     * scales both cases.
     */
    fun dragGain(speedDpPerSecond: Float, adaptive: Boolean, sensitivity: Float): Float {
        if (!adaptive) return sensitivity
        val t = ((speedDpPerSecond - SLOW_SPEED_DP) / (FAST_SPEED_DP - SLOW_SPEED_DP)).coerceIn(0f, 1f)
        return sensitivity * (SLOW_GAIN + (FAST_GAIN - SLOW_GAIN) * t)
    }

    /**
     * Zoom fraction change for a drag. [dragDp] is positive when the finger moves
     * up: dragging up raises the zoom, dragging down lowers it.
     */
    fun dragFractionDelta(
        dragDp: Float,
        speedDpPerSecond: Float,
        adaptive: Boolean,
        sensitivity: Float,
    ): Float = dragDp * dragGain(speedDpPerSecond, adaptive, sensitivity) / WHEEL_DP_PER_FRACTION

    private const val TICK_EPSILON = 0.001f
    private const val SLOW_SPEED_DP = 150f
    private const val FAST_SPEED_DP = 1200f
    private const val SLOW_GAIN = 0.4f
    private const val FAST_GAIN = 2.0f
}
