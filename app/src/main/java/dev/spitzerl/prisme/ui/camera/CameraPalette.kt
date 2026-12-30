package dev.spitzerl.prisme.ui.camera

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

internal val CameraGlass = Color(0xFF0B0F0D).copy(alpha = 0.48f)
internal val CameraGlassStrong = Color(0xFF0B0F0D).copy(alpha = 0.66f)
internal val CameraStroke = Color.White.copy(alpha = 0.16f)
internal val CameraInk = Color(0xFF0B0F0D)
internal val CameraGlassOnLight = Color.Black.copy(alpha = 0.06f)
internal val CameraStrokeOnLight = Color.Black.copy(alpha = 0.18f)
internal val CameraAccentOnLight = Color(0xFF1B5E43)
internal val CameraWarnOnLight = Color(0xFF9A5B00)
internal val LocalCameraLightBackground = staticCompositionLocalOf { false }
internal val CameraWhite = Color(0xFFF7FAF7)
internal val CameraAccent = Color(0xFF9BE8C4)
internal val CameraWarm = Color(0xFFFFD39A)
internal val RecordRed = Color(0xFFFF5D63)
