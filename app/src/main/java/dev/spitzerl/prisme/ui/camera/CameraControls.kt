@file:OptIn(ExperimentalMaterial3Api::class)

package dev.spitzerl.prisme.ui.camera

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.camera.CaptureMode
import dev.spitzerl.prisme.camera.RecordingState
import dev.spitzerl.prisme.camera.ZoomRange
import dev.spitzerl.prisme.data.PhotoStore
import dev.spitzerl.prisme.imaging.FilterEngine
import dev.spitzerl.prisme.imaging.FilterId
import dev.spitzerl.prisme.settings.FlashSetting
import dev.spitzerl.prisme.settings.MetadataMode
import dev.spitzerl.prisme.settings.TimerSetting
import dev.spitzerl.prisme.ui.components.FilterSwatch
import dev.spitzerl.prisme.ui.components.descriptionRes
import dev.spitzerl.prisme.ui.components.labelRes
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

private val CameraGlass = Color(0xFF0B0F0D).copy(alpha = 0.48f)
private val CameraGlassStrong = Color(0xFF0B0F0D).copy(alpha = 0.66f)
private val CameraStroke = Color.White.copy(alpha = 0.16f)
private val CameraWhite = Color(0xFFF7FAF7)
private val RecordRed = Color(0xFFFF5D63)

@Composable
internal fun CameraTopBar(
    mode: CaptureMode,
    metadataMode: MetadataMode,
    flash: FlashSetting,
    timer: TimerSetting,
    filterId: FilterId,
    audioEnabled: Boolean,
    recording: RecordingState,
    enabled: Boolean,
    onOpenSettings: () -> Unit,
    onCycleFlash: () -> Unit,
    onCycleTimer: () -> Unit,
    onOpenFilters: () -> Unit,
    onToggleAudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassIconButton(
            icon = Icons.Rounded.Tune,
            contentDescription = stringResourceCompat(R.string.cd_settings),
            onClick = onOpenSettings,
            enabled = enabled,
        )
        Spacer(Modifier.width(6.dp))
        if (recording.isRecording) {
            RecordingPill(recording.elapsedMillis)
        } else {
            PrivacyPill(metadataMode)
        }
        Spacer(Modifier.weight(1f))
        when (mode) {
            CaptureMode.PHOTO -> {
                GlassIconButton(
                    icon = flash.icon(),
                    contentDescription = stringResourceCompat(R.string.cd_flash, flash.label()),
                    onClick = onCycleFlash,
                    enabled = enabled,
                )
                Spacer(Modifier.width(4.dp))
                GlassIconButton(
                    icon = Icons.Rounded.Timer,
                    contentDescription = stringResourceCompat(R.string.cd_timer, timer.label()),
                    onClick = onCycleTimer,
                    enabled = enabled,
                    badge = timer.badge(),
                )
                Spacer(Modifier.width(4.dp))
                GlassIconButton(
                    icon = Icons.Rounded.AutoAwesome,
                    contentDescription = stringResourceCompat(R.string.cd_effects),
                    onClick = onOpenFilters,
                    enabled = enabled,
                    dot = filterId != FilterId.NONE,
                )
            }

            CaptureMode.VIDEO -> {
                GlassIconButton(
                    icon = if (audioEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                    contentDescription = stringResourceCompat(R.string.setting_record_audio_title),
                    onClick = onToggleAudio,
                    enabled = enabled,
                    dot = audioEnabled,
                )
            }
        }
    }
}

@Composable
private fun RecordingPill(elapsedMillis: Long) {
    val totalSeconds = (elapsedMillis / 1000L).coerceAtLeast(0L)
    val label = String.format(Locale.ROOT, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)
    Surface(
        shape = CircleShape,
        color = CameraGlassStrong,
        border = BorderStroke(1.dp, CameraStroke),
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
private fun PrivacyPill(metadataMode: MetadataMode) {
    val strict = metadataMode == MetadataMode.STRICT
    val tint = if (strict) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
    Surface(
        shape = CircleShape,
        color = CameraGlass,
        border = BorderStroke(1.dp, CameraStroke),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (strict) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResourceCompat(if (strict) R.string.privacy_chip_strict else R.string.privacy_chip_expert),
                color = CameraWhite,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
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
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            )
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
                            .background(MaterialTheme.colorScheme.secondary, CircleShape),
                    )
                }
                if (badge != null) {
                    Text(
                        text = badge,
                        color = CameraGlassStrong,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 3.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                            .padding(horizontal = 4.dp),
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
    modifier: Modifier = Modifier,
) {
    val presets = remember(zoom.min, zoom.max) {
        listOf(0.5f, 1f, 2f, 5f).filter { it >= zoom.min - 0.05f && it <= zoom.max + 0.05f }
    }
    if (presets.isEmpty()) return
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
            Surface(
                shape = CircleShape,
                color = background,
                border = if (selected) null else BorderStroke(1.dp, CameraStroke),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(
                        enabled = enabled,
                        role = Role.Button,
                        onClick = { onSelect(ratio) },
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ),
            ) {
                Text(
                    text = stringResourceCompat(
                        R.string.zoom_preset,
                        String.format(Locale.FRANCE, "%.1f", ratio).removeSuffix(",0"),
                    ),
                    color = if (enabled) foreground else foreground.copy(alpha = 0.45f),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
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
        isRecording -> stringResourceCompat(R.string.cd_stop_video)
        mode == CaptureMode.VIDEO -> stringResourceCompat(R.string.cd_shutter_video)
        else -> stringResourceCompat(R.string.cd_shutter_photo)
    }
    Box(
        modifier = modifier
            .size(88.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled && !busy,
                role = Role.Button,
                onClick = onClick,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            )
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
    val resources = LocalResources.current
    val thumbnail by produceState<ImageBitmap?>(initialValue = null, key1 = latestUri) {
        value = latestUri?.let { uri ->
            runCatching { photoStore.loadBitmap(uri, maxDimension = 192)?.asImageBitmap() }.getOrNull()
        }
    }
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            )
            .semantics { contentDescription = resources.getString(R.string.cd_gallery) },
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
        contentDescription = stringResourceCompat(R.string.cd_switch_camera),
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
    onSelectStudio: () -> Unit,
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
                label = stringResourceCompat(R.string.mode_photo),
                selected = selectedMode == CaptureMode.PHOTO,
                enabled = enabled,
                onClick = { onSelectMode(CaptureMode.PHOTO) },
            )
            ModeItem(
                label = stringResourceCompat(R.string.mode_video),
                selected = selectedMode == CaptureMode.VIDEO,
                enabled = enabled,
                onClick = { onSelectMode(CaptureMode.VIDEO) },
            )
            ModeItem(
                label = stringResourceCompat(R.string.mode_studio),
                selected = false,
                enabled = enabled,
                onClick = onSelectStudio,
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
            .clip(CircleShape)
            .background(background)
            .clickable(
                enabled = enabled,
                role = Role.Tab,
                onClick = onClick,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            )
            .padding(horizontal = 17.dp, vertical = 9.dp),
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
internal fun ActiveFilterIndicator(
    filterId: FilterId?,
    intensity: Float,
    modifier: Modifier = Modifier,
) {
    if (filterId == null || filterId == FilterId.NONE) return
    val percent = (intensity.coerceIn(0f, 1f) * 100f).toInt()
    Surface(
        shape = CircleShape,
        color = CameraGlass,
        border = BorderStroke(1.dp, CameraStroke),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterSwatch(id = filterId, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResourceCompat(R.string.active_filter_indicator, stringResourceCompat(filterId.labelRes()), percent),
                color = CameraWhite,
                style = MaterialTheme.typography.labelMedium,
            )
        }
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
    androidx.compose.runtime.LaunchedEffect(trigger) {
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
    val description = stringResourceCompat(R.string.timer_accessibility, seconds)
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

@Composable
internal fun FilterSheet(
    selected: FilterId,
    intensity: Float,
    onSelect: (FilterId) -> Unit,
    onIntensityCommit: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var localIntensity by remember(selected, intensity) { mutableFloatStateOf(intensity) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 22.dp),
        ) {
            Text(
                text = stringResourceCompat(R.string.filter_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResourceCompat(R.string.filter_sheet_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            FilterEngine.availableIds.forEach { id ->
                FilterRow(
                    id = id,
                    selected = id == selected,
                    onClick = { onSelect(id) },
                )
            }
            if (selected != FilterId.NONE) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResourceCompat(R.string.filter_intensity),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResourceCompat(R.string.filter_intensity_percent, (localIntensity * 100f).toInt()),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                val intensityState = rememberSliderState(localIntensity, 0, 0f..1f)
                LaunchedEffect(localIntensity) {
                    if (intensityState.value != localIntensity) intensityState.value = localIntensity
                }
                Slider(
                    state = intensityState,
                    onValueChange = { localIntensity = it },
                    onValueChangeFinished = { onIntensityCommit(localIntensity) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResourceCompat(R.string.filter_done))
            }
        }
    }
}

@Composable
private fun FilterRow(
    id: FilterId,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterSwatch(id = id, selected = selected)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResourceCompat(id.labelRes()),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResourceCompat(id.descriptionRes()),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selected) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@Composable
internal fun FilterSelectionStrip(
    selected: FilterId,
    onSelect: (FilterId) -> Unit,
    modifier: Modifier = Modifier,
    itemSize: Dp = 60.dp,
) {
    Row(
        modifier = modifier.horizontalScrollCompat(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FilterEngine.availableIds.forEach { id ->
            val isSelected = id == selected
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                label = "filterStripBorder",
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(itemSize + 4.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(
                        onClick = { onSelect(id) },
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    )
                    .padding(vertical = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .border(2.dp, borderColor, CircleShape)
                        .padding(3.dp),
                ) {
                    FilterSwatch(id = id, modifier = Modifier.size(itemSize - 10.dp))
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = stringResourceCompat(id.labelRes()),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun Modifier.horizontalScrollCompat(): Modifier =
    this.then(Modifier.horizontalScroll(rememberScrollState()))

private fun FlashSetting.icon(): ImageVector = when (this) {
    FlashSetting.AUTO -> Icons.Rounded.FlashAuto
    FlashSetting.ON -> Icons.Rounded.FlashOn
    FlashSetting.OFF -> Icons.Rounded.FlashOff
}

@Composable
private fun FlashSetting.label(): String = stringResourceCompat(
    when (this) {
        FlashSetting.AUTO -> R.string.flash_auto
        FlashSetting.ON -> R.string.flash_on
        FlashSetting.OFF -> R.string.flash_off
    },
)

@Composable
private fun TimerSetting.label(): String = stringResourceCompat(
    when (this) {
        TimerSetting.OFF -> R.string.timer_off
        TimerSetting.THREE -> R.string.timer_3
        TimerSetting.TEN -> R.string.timer_10
    },
)

@Composable
private fun TimerSetting.badge(): String? = when (this) {
    TimerSetting.OFF -> null
    TimerSetting.THREE -> "3"
    TimerSetting.TEN -> "10"
}

@Composable
internal fun stringResourceCompat(id: Int, vararg args: Any): String =
    androidx.compose.ui.res.stringResource(id, *args)
