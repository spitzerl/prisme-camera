package dev.spitzerl.prisme.ui.camera

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.spitzerl.prisme.camera.ZoomMath
import dev.spitzerl.prisme.camera.ZoomRange
import kotlin.math.abs
import kotlin.math.min

private val RULER_THICKNESS = 96.dp
private val RULER_LENGTH = 360.dp
private val RULER_HORIZONTAL_HEIGHT = 96.dp
private val RULER_HORIZONTAL_WIDTH = 320.dp

/** Share of the logarithmic zoom scale visible along the ruler at once. */
private const val RULER_SPAN = 0.4f

/**
 * Zoom ruler. In portrait it runs horizontally above the zoom presets and is
 * dragged sideways; in landscape it runs vertically along the right edge and
 * is dragged up and down. Higher zoom is to the right or towards the top.
 */
@Composable
internal fun ZoomDial(
    zoom: ZoomRange,
    fraction: Float,
    vertical: Boolean,
    modifier: Modifier = Modifier,
) {
    val f = fraction.coerceIn(0f, 1f)
    val ticks = remember(zoom.min, zoom.max) { ZoomMath.rulerTicks(zoom.min, zoom.max) }
    val textMeasurer = rememberTextMeasurer()
    val onLight = LocalCameraLightBackground.current
    val ink = if (onLight) CameraInk else Color.White
    val valueInk = if (onLight) CameraAccentOnLight else CameraWarm
    val labelStyle = TextStyle(
        color = ink.copy(alpha = 0.86f),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
    )
    val valueStyle = TextStyle(
        color = valueInk,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
    )
    val valueLabel = formatZoomPrecise(ZoomMath.fromFraction(f, zoom.min, zoom.max))
    val angle = LocalControlAngle.current

    val boxModifier = if (vertical) {
        modifier.width(RULER_THICKNESS).height(RULER_LENGTH)
    } else {
        modifier.width(RULER_HORIZONTAL_WIDTH).height(RULER_HORIZONTAL_HEIGHT)
    }
    val canvasModifier = (
        if (vertical) {
            Modifier.fillMaxHeight().width(RULER_THICKNESS)
        } else {
            Modifier.fillMaxWidth().height(RULER_HORIZONTAL_HEIGHT)
        }
        ).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }

    Box(modifier = boxModifier) {
        Canvas(modifier = canvasModifier) {
            drawFadedBackground(vertical = vertical, onLight = onLight)

            val length = if (vertical) size.height else size.width
            val pixelsPerFraction = length / RULER_SPAN
            val majorLength = 14.dp.toPx()
            val minorLength = 7.dp.toPx()
            val labelGap = 6.dp.toPx()
            val edgeStart = length * 0.14f
            val edgeEnd = length * 0.86f

            ticks.forEach { value ->
                val offset = (ZoomMath.toFraction(value, zoom.min, zoom.max) - f) * pixelsPerFraction
                val position = (if (vertical) size.height / 2f - offset else size.width / 2f + offset)
                if (position < 0f || position > length) return@forEach
                val major = ZoomMath.isMajorRulerTick(value)
                val edgeFade = min(position / edgeStart, (length - position) / (length - edgeEnd)).coerceIn(0f, 1f)
                val tickColor = ink.copy(alpha = (if (major) 0.92f else 0.42f) * edgeFade)
                val tickLength = if (major) majorLength else minorLength
                val tickWidth = (if (major) 1.6.dp else 1.dp).toPx()

                if (vertical) {
                    val y = position
                    drawLine(
                        color = tickColor,
                        start = Offset(size.width, y),
                        end = Offset(size.width - tickLength, y),
                        strokeWidth = tickWidth,
                        cap = StrokeCap.Round,
                    )
                    if (major && abs(y - size.height / 2f) > 28.dp.toPx()) {
                        val layout = textMeasurer.measure(formatZoomShort(value), labelStyle)
                        drawRotatedText(
                            layout = layout,
                            topLeft = Offset(
                                size.width - tickLength - labelGap - layout.size.width,
                                y - layout.size.height / 2f,
                            ),
                            angle = angle,
                            alpha = edgeFade,
                        )
                    }
                } else {
                    val x = position
                    drawLine(
                        color = tickColor,
                        start = Offset(x, 0f),
                        end = Offset(x, tickLength),
                        strokeWidth = tickWidth,
                        cap = StrokeCap.Round,
                    )
                    if (major && abs(x - size.width / 2f) > 28.dp.toPx()) {
                        val layout = textMeasurer.measure(formatZoomShort(value), labelStyle)
                        drawRotatedText(
                            layout = layout,
                            topLeft = Offset(x - layout.size.width / 2f, tickLength + labelGap),
                            angle = angle,
                            alpha = edgeFade,
                        )
                    }
                }
            }

            if (vertical) {
                val centerY = size.height / 2f
                drawLine(
                    color = valueInk,
                    start = Offset(size.width - 26.dp.toPx(), centerY),
                    end = Offset(size.width, centerY),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(valueInk, radius = 2.2.dp.toPx(), center = Offset(size.width - 26.dp.toPx(), centerY))
                val value = textMeasurer.measure(valueLabel, valueStyle)
                drawRotatedText(
                    layout = value,
                    topLeft = Offset(
                        size.width - 34.dp.toPx() - value.size.width,
                        centerY - value.size.height / 2f,
                    ),
                    angle = angle,
                )
            } else {
                val centerX = size.width / 2f
                drawLine(
                    color = valueInk,
                    start = Offset(centerX, 0f),
                    end = Offset(centerX, 28.dp.toPx()),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(valueInk, radius = 2.2.dp.toPx(), center = Offset(centerX, 30.dp.toPx()))
                val value = textMeasurer.measure(valueLabel, valueStyle)
                drawRotatedText(
                    layout = value,
                    topLeft = Offset(
                        centerX - value.size.width / 2f,
                        size.height - value.size.height - 8.dp.toPx(),
                    ),
                    angle = angle,
                )
            }
        }
    }
}

/**
 * Glass background that fades away from every edge except the one the ruler
 * sits on: the right edge for a vertical ruler, the bottom edge for a horizontal one.
 */
private fun DrawScope.drawFadedBackground(vertical: Boolean, onLight: Boolean) {
    val glass = if (onLight) CameraGlassOnLight else CameraGlass
    if (vertical) {
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, glass),
                startX = 0f,
                endX = size.width,
            ),
        )
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                0.3f to Color.Black,
                0.7f to Color.Black,
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    } else {
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                0.32f to Color.Black,
                0.68f to Color.Black,
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
        drawRect(
            brush = Brush.horizontalGradient(
                0f to Color.Transparent,
                0.28f to glass,
                0.72f to glass,
                1f to Color.Transparent,
            ),
        )
    }
}

/** Draws text turned by [angle] around its own centre, so it reads upright with the device. */
private fun DrawScope.drawRotatedText(
    layout: TextLayoutResult,
    topLeft: Offset,
    angle: Float,
    alpha: Float = 1f,
) {
    val pivot = Offset(topLeft.x + layout.size.width / 2f, topLeft.y + layout.size.height / 2f)
    withTransform({ rotate(angle, pivot) }) {
        drawText(textLayoutResult = layout, topLeft = topLeft, alpha = alpha)
    }
}

internal fun formatZoomShort(ratio: Float): String =
    String.format(java.util.Locale.FRANCE, "%.1f", ratio).removeSuffix(",0")

internal fun formatZoomPrecise(ratio: Float): String =
    String.format(java.util.Locale.FRANCE, "%.1f", ratio) + "×"
