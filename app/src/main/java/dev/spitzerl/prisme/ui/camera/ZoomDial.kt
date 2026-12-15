package dev.spitzerl.prisme.ui.camera

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.camera.ZoomRange
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val DialBackground = Color(0xFF0E1512).copy(alpha = 0.92f)

/**
 * Half-circle precision zoom dial. It opens while a zoom preset is held and
 * follows horizontal drag movement on a logarithmic scale.
 */
@Composable
internal fun ZoomDial(
    zoom: ZoomRange,
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    val f = fraction.coerceIn(0f, 1f)
    val valueLabel = formatZoomPrecise(zoom.current)
    val description = stringResource(R.string.zoom_dial_cd, valueLabel)
    val minLabel = formatZoomShort(zoom.min) + "×"
    val maxLabel = formatZoomShort(zoom.max) + "×"

    Surface(
        shape = RoundedCornerShape(34.dp),
        color = DialBackground,
        border = BorderStroke(1.dp, CameraStroke),
        modifier = modifier
            .size(width = 280.dp, height = 170.dp)
            .semantics { contentDescription = description },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 7.dp.toPx()
                val radius = 94.dp.toPx()
                val center = Offset(size.width / 2f, 132.dp.toPx())
                val arcTopLeft = Offset(center.x - radius, center.y - radius)
                val arcSize = Size(radius * 2f, radius * 2f)

                drawArc(
                    color = Color.White.copy(alpha = 0.20f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )

                for (index in 0..8) {
                    val tickFraction = index / 8f
                    val radians = PI * (1.0 + tickFraction)
                    val direction = Offset(cos(radians).toFloat(), sin(radians).toFloat())
                    val outerRadius = radius - 10.dp.toPx()
                    val tickLength = if (index % 2 == 0) 8.dp.toPx() else 5.dp.toPx()
                    drawLine(
                        color = Color.White.copy(alpha = 0.36f),
                        start = Offset(
                            center.x + direction.x * (outerRadius - tickLength),
                            center.y + direction.y * (outerRadius - tickLength),
                        ),
                        end = Offset(
                            center.x + direction.x * outerRadius,
                            center.y + direction.y * outerRadius,
                        ),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                if (f > 0.001f) {
                    drawArc(
                        color = CameraAccent,
                        startAngle = 180f,
                        sweepAngle = 180f * f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }

                val radians = PI * (1.0 + f)
                val thumb = Offset(
                    center.x + cos(radians).toFloat() * radius,
                    center.y + sin(radians).toFloat() * radius,
                )
                drawCircle(Color.Black.copy(alpha = 0.6f), radius = 15.dp.toPx(), center = thumb)
                drawCircle(CameraAccent, radius = 10.dp.toPx(), center = thumb)
                drawCircle(Color(0xFF0B0F0D), radius = 4.dp.toPx(), center = thumb)
            }

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 62.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = valueLabel,
                    color = CameraWhite,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = stringResource(R.string.zoom_dial_hint),
                    color = CameraWhite.copy(alpha = 0.62f),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Text(
                text = minLabel,
                color = CameraWhite.copy(alpha = 0.56f),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 24.dp, bottom = 9.dp),
            )
            Text(
                text = maxLabel,
                color = CameraWhite.copy(alpha = 0.56f),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = 9.dp),
            )
        }
    }
}

internal fun formatZoomShort(ratio: Float): String =
    String.format(Locale.FRANCE, "%.1f", ratio).removeSuffix(",0")

internal fun formatZoomPrecise(ratio: Float): String =
    String.format(Locale.FRANCE, "%.1f", ratio) + "×"
