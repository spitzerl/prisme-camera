@file:OptIn(ExperimentalMaterial3Api::class)

package dev.spitzerl.prisme.ui.camera

import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.camera.CaptureMode
import dev.spitzerl.prisme.camera.RecordingState
import dev.spitzerl.prisme.camera.ZoomMath
import dev.spitzerl.prisme.camera.ZoomRange
import dev.spitzerl.prisme.data.PhotoStore
import dev.spitzerl.prisme.settings.FlashSetting
import dev.spitzerl.prisme.settings.PhotoRatio
import dev.spitzerl.prisme.settings.TimerSetting
import dev.spitzerl.prisme.ui.components.labelRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

@Composable
internal fun CameraTopBar(
    mode: CaptureMode,
    flash: FlashSetting,
    timer: TimerSetting,
    ratio: PhotoRatio,
    audioEnabled: Boolean,
    recording: RecordingState,
    enabled: Boolean,
    onOpenSettings: () -> Unit,
    onCycleFlash: () -> Unit,
    onCycleTimer: () -> Unit,
    onCycleRatio: () -> Unit,
    onToggleAudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
    ) {
        GlassIconButton(
            icon = Icons.Rounded.Tune,
            contentDescription = stringResource(R.string.cd_settings),
            onClick = onOpenSettings,
            enabled = enabled,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        if (recording.isRecording) {
            RecordingPill(
                elapsedMillis = recording.elapsedMillis,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (mode) {
                CaptureMode.PHOTO -> {
                    GlassIconButton(
                        icon = flash.icon(),
                        contentDescription = stringResource(R.string.cd_flash, flash.label()),
                        onClick = onCycleFlash,
                        enabled = enabled,
                    )
                    Spacer(Modifier.width(4.dp))
                    GlassIconButton(
                        icon = Icons.Rounded.Timer,
                        contentDescription = stringResource(R.string.cd_timer, timer.label()),
                        onClick = onCycleTimer,
                        enabled = enabled,
                        badge = timer.badge(),
                    )
                    Spacer(Modifier.width(4.dp))
                    GlassIconButton(
                        icon = Icons.Rounded.AspectRatio,
                        contentDescription = stringResource(R.string.cd_ratio, stringResource(ratio.labelRes())),
                        onClick = onCycleRatio,
                        enabled = enabled,
                        badge = stringResource(ratio.labelRes()),
                    )
                }

                CaptureMode.VIDEO -> {
                    GlassIconButton(
                        icon = if (audioEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        contentDescription = stringResource(R.string.setting_record_audio_title),
                        onClick = onToggleAudio,
                        enabled = enabled,
                        dot = audioEnabled,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordingPill(
    elapsedMillis: Long,
    modifier: Modifier = Modifier,
) {
    val totalSeconds = (elapsedMillis / 1000L).coerceAtLeast(0L)
    val label = String.format(Locale.ROOT, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)
    Surface(
        shape = CircleShape,
        color = CameraGlassStrong,
        border = BorderStroke(1.dp, CameraStroke),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(RecordRed, CircleShape),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                color = CameraWhite,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
internal fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    dot: Boolean = false,
    badge: String? = null,
) {
    val badgeSize = with(LocalDensity.current) { 8.dp.toSp() }
    val badgeLineHeight = with(LocalDensity.current) { 10.dp.toSp() }
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = CameraGlass,
            border = BorderStroke(1.dp, CameraStroke),
            modifier = Modifier.size(42.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) CameraWhite else CameraWhite.copy(alpha = 0.4f),
                    modifier = Modifier.size(21.dp),
                )
                if (dot) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 8.dp)
                            .size(6.dp)
                            .background(CameraWarm, CircleShape),
                    )
                }
                if (badge != null) {
                    Text(
                        text = badge,
                        color = Color(0xFF0B0F0D),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = badgeSize,
                        lineHeight = badgeLineHeight,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 3.dp)
                            .background(CameraAccent, RoundedCornerShape(50))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun ZoomSelector(
    zoom: ZoomRange,
    enabled: Boolean,
    onSelect: (Float) -> Unit,
    onDialStart: (Float) -> Unit,
    onDialDrag: (Float) -> Unit,
    onDialEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val presets = remember(zoom.min, zoom.max) {
        listOf(0.5f, 1f, 2f, 5f).filter { it >= zoom.min - 0.05f && it <= zoom.max + 0.05f }
    }
    if (presets.isEmpty()) return
    val currentZoom by rememberUpdatedState(zoom)
    val selectPreset by rememberUpdatedState(onSelect)
    val startDial by rememberUpdatedState(onDialStart)
    val dragDial by rememberUpdatedState(onDialDrag)
    val endDial by rememberUpdatedState(onDialEnd)
    val density = LocalDensity.current
    val dragRangePx = with(density) { 260.dp.toPx() }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        presets.forEach { ratio ->
            val selected = abs(zoom.current - ratio) <= maxOf(0.08f, ratio * 0.09f)
            val background by animateColorAsState(
                targetValue = if (selected) CameraWhite else CameraGlass,
                label = "zoomChipBackground",
            )
            val foreground by animateColorAsState(
                targetValue = if (selected) Color(0xFF0B0F0D) else CameraWhite,
                label = "zoomChipForeground",
            )
            val ratioLabel = formatZoomShort(ratio) + "×"
            val zoomDescription = stringResource(R.string.cd_zoom_preset, ratioLabel)
            Surface(
                shape = CircleShape,
                color = background,
                border = if (selected) null else BorderStroke(1.dp, CameraStroke),
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(enabled = enabled, role = Role.Button) { selectPreset(ratio) }
                        .pointerInput(enabled, zoom.min, zoom.max) {
                            if (!enabled) return@pointerInput
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    val current = currentZoom
                                    startDial(ZoomMath.toFraction(current.current, current.min, current.max))
                                },
                                onDragEnd = { endDial() },
                                onDragCancel = { endDial() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragDial(dragAmount.x / dragRangePx)
                                },
                            )
                        }
                        .semantics { contentDescription = zoomDescription }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = ratioLabel,
                        color = if (enabled) foreground else foreground.copy(alpha = 0.45f),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ShutterButton(
    mode: CaptureMode,
    isRecording: Boolean,
    busy: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val innerSize by animateDpAsState(
        targetValue = if (isRecording) 34.dp else 62.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "shutterInnerSize",
    )
    val innerColor by animateColorAsState(
        targetValue = if (isRecording) RecordRed else CameraWhite,
        label = "shutterInnerColor",
    )
    val innerShape = if (isRecording) RoundedCornerShape(10.dp) else CircleShape
    val description = when {
        isRecording -> stringResource(R.string.cd_stop_video)
        mode == CaptureMode.VIDEO -> stringResource(R.string.cd_shutter_video)
        else -> stringResource(R.string.cd_shutter_photo)
    }
    Box(
        modifier = modifier
            .size(88.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled && !busy, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .border(3.5.dp, CameraWhite.copy(alpha = if (enabled) 0.96f else 0.4f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(innerSize)
                    .clip(innerShape)
                    .background(if (enabled) innerColor else innerColor.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = if (isRecording) CameraWhite else Color(0xFF0B0F0D),
                        strokeWidth = 3.dp,
                    )
                }
            }
        }
    }
}

@Composable
internal fun GalleryThumbnail(
    photoStore: PhotoStore,
    latestUri: Uri?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val galleryLabel = stringResource(R.string.cd_gallery)
    val thumbnail by produceState<ImageBitmap?>(initialValue = null, key1 = latestUri) {
        value = latestUri?.let { uri ->
            withContext(Dispatchers.IO) {
                runCatching { photoStore.loadBitmap(uri, maxDimension = 192)?.asImageBitmap() }.getOrNull()
            }
        }
    }
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = galleryLabel },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = CameraGlass,
            border = BorderStroke(1.5.dp, CameraWhite.copy(alpha = if (enabled) 0.55f else 0.2f)),
            modifier = Modifier.size(44.dp),
        ) {
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail!!,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape),
                )
            } else {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = CameraWhite.copy(alpha = if (enabled) 0.9f else 0.4f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun SwitchCameraButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassIconButton(
        icon = Icons.Rounded.Cameraswitch,
        contentDescription = stringResource(R.string.cd_switch_camera),
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
    )
}

@Composable
internal fun ModeSelector(
    selectedMode: CaptureMode,
    enabled: Boolean,
    onSelectMode: (CaptureMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = CameraGlass,
        border = BorderStroke(1.dp, CameraStroke),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ModeItem(
                label = stringResource(R.string.mode_photo),
                selected = selectedMode == CaptureMode.PHOTO,
                enabled = enabled,
                onClick = { onSelectMode(CaptureMode.PHOTO) },
            )
            ModeItem(
                label = stringResource(R.string.mode_video),
                selected = selectedMode == CaptureMode.VIDEO,
                enabled = enabled,
                onClick = { onSelectMode(CaptureMode.VIDEO) },
            )
        }
    }
}

@Composable
private fun ModeItem(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val background by animateColorAsState(
        targetValue = if (selected) CameraWhite else Color.Transparent,
        label = "modeBackground",
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) Color(0xFF0B0F0D) else CameraWhite,
        label = "modeForeground",
    )
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(background)
            .clickable(enabled = enabled, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (enabled) foreground else foreground.copy(alpha = 0.45f),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
        )
    }
}

@Composable
internal fun GridOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 0.7.dp.toPx()
        val color = Color.White.copy(alpha = 0.34f)
        for (i in 1..2) {
            val x = size.width * i / 3f
            val y = size.height * i / 3f
            drawLine(color, Offset(x, 0f), Offset(x, size.height), strokeWidth = stroke)
            drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = stroke)
        }
    }
}

@Composable
internal fun FocusRing(
    point: Offset,
    trigger: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = remember(trigger) { Animatable(1.35f) }
    val alpha = remember(trigger) { Animatable(1f) }
    LaunchedEffect(trigger) {
        scale.animateTo(1f, animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f))
        alpha.animateTo(0f, animationSpec = tween(durationMillis = 500, delayMillis = 450))
        onFinished()
    }
    Canvas(modifier = modifier) {
        val radius = 28.dp.toPx() * scale.value
        drawCircle(
            color = CameraWhite.copy(alpha = alpha.value.coerceIn(0f, 1f)),
            radius = radius,
            center = point,
            style = Stroke(width = 2.dp.toPx()),
        )
    }
}

@Composable
internal fun CountdownOverlay(
    seconds: Int,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.timer_accessibility, seconds)
    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.5f))
            .semantics {
                contentDescription = description
                liveRegion = LiveRegionMode.Assertive
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(210.dp)
                .background(CameraGlassStrong, CircleShape)
                .border(1.dp, CameraStroke, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = seconds.toString(),
                color = CameraWhite,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 112.sp, lineHeight = 112.sp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun FlashSetting.icon(): ImageVector = when (this) {
    FlashSetting.AUTO -> Icons.Rounded.FlashAuto
    FlashSetting.ON -> Icons.Rounded.FlashOn
    FlashSetting.OFF -> Icons.Rounded.FlashOff
}

@Composable
private fun FlashSetting.label(): String = stringResource(
    when (this) {
        FlashSetting.AUTO -> R.string.flash_auto
        FlashSetting.ON -> R.string.flash_on
        FlashSetting.OFF -> R.string.flash_off
    },
)

@Composable
private fun TimerSetting.label(): String = stringResource(
    when (this) {
        TimerSetting.OFF -> R.string.timer_off
        TimerSetting.THREE -> R.string.timer_3
        TimerSetting.TEN -> R.string.timer_10
    },
)

private fun TimerSetting.badge(): String? = when (this) {
    TimerSetting.OFF -> null
    TimerSetting.THREE -> "3"
    TimerSetting.TEN -> "10"
}
