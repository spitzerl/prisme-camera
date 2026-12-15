package dev.spitzerl.prisme.ui.camera

import android.view.OrientationEventListener
import android.view.Surface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext

/**
 * Device orientation for the camera. [surfaceRotation] orients captures, and
 * [controlAngle] is the angle the on-screen controls turn to stay upright.
 */
internal data class DeviceRotation(
    val surfaceRotation: Int,
    val controlAngle: Float,
)

/** Angle applied to controls; provided once by the camera screen. */
internal val LocalControlAngle = compositionLocalOf { 0f }

@Composable
internal fun rememberDeviceRotation(): DeviceRotation {
    val context = LocalContext.current
    var surfaceRotation by remember { mutableIntStateOf(Surface.ROTATION_0) }
    DisposableEffect(context) {
        val listener = object : OrientationEventListener(context) {
            override fun onOrientationChanged(orientation: Int) {
                if (orientation == ORIENTATION_UNKNOWN) return
                val next = surfaceRotationFor(orientation)
                if (next != surfaceRotation) surfaceRotation = next
            }
        }
        if (listener.canDetectOrientation()) listener.enable()
        onDispose { listener.disable() }
    }

    val angle = remember { Animatable(0f) }
    LaunchedEffect(surfaceRotation) {
        val target = surfaceDegrees(surfaceRotation).toFloat()
        val shortest = ((target - angle.value) % 360f + 540f) % 360f - 180f
        angle.animateTo(angle.value + shortest, animationSpec = tween(durationMillis = 280))
    }
    return DeviceRotation(surfaceRotation, angle.value)
}

private fun surfaceRotationFor(orientation: Int): Int = when (orientation) {
    in 45..134 -> Surface.ROTATION_270
    in 135..224 -> Surface.ROTATION_180
    in 225..314 -> Surface.ROTATION_90
    else -> Surface.ROTATION_0
}

private fun surfaceDegrees(rotation: Int): Int = when (rotation) {
    Surface.ROTATION_90 -> 90
    Surface.ROTATION_180 -> 180
    Surface.ROTATION_270 -> 270
    else -> 0
}

/** Turns a control in place with the device, so its icon and label stay upright. */
@Composable
internal fun Modifier.controlRotation(): Modifier {
    val angle = LocalControlAngle.current
    return graphicsLayer { rotationZ = angle }
}
