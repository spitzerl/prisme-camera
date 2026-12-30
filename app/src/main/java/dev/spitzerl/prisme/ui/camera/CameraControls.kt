@file:OptIn(ExperimentalMaterial3Api::class)

package dev.spitzerl.prisme.ui.camera

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.HdrOn
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Videocam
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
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
import dev.spitzerl.prisme.data.PhotoBitmapCache
import dev.spitzerl.prisme.data.PhotoStore
import dev.spitzerl.prisme.settings.FlashSetting
import dev.spitzerl.prisme.settings.PhotoPrivacy
import dev.spitzerl.prisme.settings.PhotoRatio
import dev.spitzerl.prisme.settings.QuickBarButton
import dev.spitzerl.prisme.settings.TimerSetting
import dev.spitzerl.prisme.settings.VideoQuality
import dev.spitzerl.prisme.ui.components.icon
import dev.spitzerl.prisme.ui.components.label
import dev.spitzerl.prisme.ui.components.labelRes
import dev.spitzerl.prisme.ui.components.title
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
    privacy: PhotoPrivacy,
    hdrEnabled: Boolean,
    stabilizationEnabled: Boolean,
    flashAvailable: Boolean,
    videoQuality: VideoQuality,
    audioEnabled: Boolean,
    recording: RecordingState,
    enabled: Boolean,
    quickBarButtons: List<QuickBarButton>,
    onOpenQuickSettings: () -> Unit,
    onCycleRatio: () -> Unit,
    onCycleFlash: () -> Unit,
    onCycleTimer: () -> Unit,
    onCyclePrivacy: () -> Unit,
    onOpenSetting: (QuickBarButton) -> Unit,
    onToggleHdr: () -> Unit,
    onToggleStabilization: () -> Unit,
    onToggleAudio: () -> Unit,
    onCycleVideoQuality: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onLight = LocalCameraLightBackground.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
    ) {
        QuickButton(
            icon = Icons.Rounded.Tune,
            label = stringResource(R.string.quick_settings_label),
            contentDescription = stringResource(R.string.cd_settings),
            enabled = enabled,
            onClick = onOpenQuickSettings,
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
            quickBarButtons
                .filter { it != QuickBarButton.FLASH || flashAvailable }
                .forEach { button ->
                    when (button) {
                        QuickBarButton.RATIO -> {
                            val ratioLabel = stringResource(ratio.labelRes())
                            QuickButton(
                                icon = Icons.Rounded.AspectRatio,
                                label = ratioLabel,
                                contentDescription = stringResource(R.string.cd_ratio, ratioLabel),
                                enabled = enabled,
                                onClick = onCycleRatio,
                                onLongClick = { onOpenSetting(QuickBarButton.RATIO) },
                            )
                        }

                        QuickBarButton.FLASH -> {
                            QuickButton(
                                icon = flash.icon(),
                                label = flash.label(),
                                contentDescription = stringResource(R.string.cd_flash, flash.label()),
                                active = flash != FlashSetting.AUTO,
                                enabled = enabled,
                                onClick = onCycleFlash,
                                onLongClick = { onOpenSetting(QuickBarButton.FLASH) },
                            )
                        }

                        QuickBarButton.TIMER -> {
                            QuickButton(
                                icon = Icons.Rounded.Timer,
                                label = timer.label(),
                                contentDescription = stringResource(R.string.cd_timer, timer.label()),
                                active = timer != TimerSetting.OFF,
                                enabled = enabled,
                                onClick = onCycleTimer,
                                onLongClick = { onOpenSetting(QuickBarButton.TIMER) },
                            )
                        }

                        QuickBarButton.HDR -> {
                            QuickButton(
                                icon = Icons.Rounded.HdrOn,
                                label = stringResource(R.string.setting_hdr_title),
                                contentDescription = stringResource(
                                    R.string.cd_hdr,
                                    stringResource(if (hdrEnabled) R.string.state_on else R.string.state_off),
                                ),
                                active = hdrEnabled,
                                enabled = enabled,
                                onClick = onToggleHdr,
                                onLongClick = { onOpenSetting(QuickBarButton.HDR) },
                            )
                        }

                        QuickBarButton.PRIVACY -> {
                            val privacyColor = when (privacy) {
                                PhotoPrivacy.ANONYMOUS -> null
                                PhotoPrivacy.DEVICE -> if (onLight) CameraAccentOnLight else CameraAccent
                                PhotoPrivacy.DEVICE_LOCATION -> if (onLight) CameraWarnOnLight else CameraWarm
                            }
                            QuickButton(
                                icon = privacy.icon(),
                                label = privacy.label(),
                                contentDescription = stringResource(R.string.cd_privacy, privacy.title()),
                                active = privacy != PhotoPrivacy.ANONYMOUS,
                                activeColor = privacyColor,
                                enabled = enabled,
                                onClick = onCyclePrivacy,
                                onLongClick = { onOpenSetting(QuickBarButton.PRIVACY) },
                            )
                        }

                        QuickBarButton.STABILIZATION -> {
                            QuickButton(
                                icon = Icons.Rounded.CenterFocusStrong,
                                label = stringResource(
                                    if (stabilizationEnabled) R.string.stabilization_on else R.string.stabilization_off,
                                ),
                                contentDescription = stringResource(
                                    R.string.cd_stabilization,
                                    stringResource(if (stabilizationEnabled) R.string.state_on else R.string.state_off),
                                ),
                                active = stabilizationEnabled,
                                enabled = enabled,
                                onClick = onToggleStabilization,
                                onLongClick = { onOpenSetting(QuickBarButton.STABILIZATION) },
                            )
                        }

                        QuickBarButton.AUDIO -> {
                            QuickButton(
                                icon = if (audioEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                label = stringResource(if (audioEnabled) R.string.audio_on else R.string.audio_off),
                                contentDescription = stringResource(R.string.setting_record_audio_title),
                                active = audioEnabled,
                                enabled = enabled,
                                onClick = onToggleAudio,
                                onLongClick = { onOpenSetting(QuickBarButton.AUDIO) },
                            )
                        }

                        QuickBarButton.QUALITY -> {
                            val qualityLabel = stringResource(
                                if (videoQuality == VideoQuality.UHD) R.string.quality_uhd else R.string.quality_fhd,
                            )
                            QuickButton(
                                icon = Icons.Rounded.HighQuality,
                                label = qualityLabel,
                                contentDescription = stringResource(R.string.cd_quality, qualityLabel),
                                active = videoQuality == VideoQuality.UHD,
                                enabled = enabled,
                                onClick = onCycleVideoQuality,
                                onLongClick = { onOpenSetting(QuickBarButton.QUALITY) },
                            )
                        }
                    }
                }
        }
    }
}

@Composable
private fun QuickButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    activeColor: Color? = null,
) {
    val onLight = LocalCameraLightBackground.current
    val ink = if (onLight) CameraInk else CameraWhite
    val accent = if (onLight) CameraAccentOnLight else CameraAccent
    val tint by animateColorAsState(
        targetValue = if (active) activeColor ?: accent else ink,
        label = "quickTint",
    )
    val alpha = if (enabled) 1f else 0.4f
    Column(
        modifier = modifier
            .controlRotation()
            .defaultMinSize(minWidth = 60.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = null,
                onLongClickLabel = if (onLongClick != null) stringResource(R.string.cd_open_setting) else null,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription }
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint.copy(alpha = alpha),
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = label,
            color = ink.copy(alpha = alpha),
            style = MaterialTheme.typography.labelSmall.copy(
                shadow = if (onLight) null else QuickShadow,
            ),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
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
) {
    val onLight = LocalCameraLightBackground.current
    val ink = if (onLight) CameraInk else CameraWhite
    Box(
        modifier = modifier
            .size(58.dp)
            .controlRotation()
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = if (onLight) CameraGlassOnLight else CameraGlass,
            border = BorderStroke(1.dp, if (onLight) CameraStrokeOnLight else CameraStroke),
            modifier = Modifier.size(54.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) ink else ink.copy(alpha = 0.4f),
                    modifier = Modifier.size(26.dp),
                )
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
    onDialDrag: (dragDp: Float, speedDp: Float) -> Unit,
    onDialEnd: () -> Unit,
    dragSign: Float,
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
    val onLight = LocalCameraLightBackground.current

    Row(
        modifier = modifier
            .pointerInput(enabled, zoom.min, zoom.max, dragSign) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = {
                        val current = currentZoom
                        startDial(ZoomMath.toFraction(current.current, current.min, current.max))
                    },
                    onDragEnd = { endDial() },
                    onDragCancel = { endDial() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        // The screen stays in portrait coordinates, so the finger
                        // axis is always the screen's horizontal one; only its sign
                        // follows the device rotation.
                        val dragDp = dragSign * dragAmount.x / density.density
                        val elapsedMillis = (change.uptimeMillis - change.previousUptimeMillis).coerceAtLeast(1L)
                        val speedDp = abs(dragDp) * 1000f / elapsedMillis
                        dragDial(dragDp, speedDp)
                    },
                )
            },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        presets.forEach { ratio ->
            val selected = abs(zoom.current - ratio) <= maxOf(0.08f, ratio * 0.09f)
            val background by animateColorAsState(
                targetValue = if (selected) {
                    if (onLight) CameraInk else CameraWhite
                } else {
                    Color.Transparent
                },
                label = "zoomChipBackground",
            )
            val foreground by animateColorAsState(
                targetValue = if (selected) {
                    if (onLight) CameraWhite else CameraInk
                } else {
                    if (onLight) CameraInk else CameraWhite
                },
                label = "zoomChipForeground",
            )
            val ratioLabel = formatZoomShort(ratio) + "×"
            val presetDescription = stringResource(R.string.cd_zoom_preset, ratioLabel)
            val presetInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .controlRotation()
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(background)
                    .clickable(
                        enabled = enabled,
                        role = Role.Button,
                        interactionSource = presetInteraction,
                        indication = null,
                    ) { selectPreset(ratio) }
                    .semantics { contentDescription = presetDescription }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = ratioLabel,
                    color = if (enabled) foreground else foreground.copy(alpha = 0.45f),
                    style = MaterialTheme.typography.labelLarge.copy(
                        shadow = if (onLight) null else QuickShadow,
                    ),
                    fontWeight = FontWeight.Bold,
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
    val onLight = LocalCameraLightBackground.current
    val ink = if (onLight) CameraInk else CameraWhite
    val innerSize by animateDpAsState(
        targetValue = if (isRecording) 34.dp else 62.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "shutterInnerSize",
    )
    val innerColor by animateColorAsState(
        targetValue = if (isRecording) RecordRed else ink,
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
                .border(3.5.dp, ink.copy(alpha = if (enabled) 0.96f else 0.4f), CircleShape),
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
                        color = if (isRecording || onLight) CameraWhite else CameraInk,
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
    revision: Int = 0,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val galleryLabel = stringResource(R.string.cd_gallery)
    val onLight = LocalCameraLightBackground.current
    val ink = if (onLight) CameraInk else CameraWhite
    val thumbnail by produceState<ImageBitmap?>(initialValue = null, key1 = latestUri, key2 = revision) {
        value = latestUri?.let { uri ->
            withContext(Dispatchers.IO) {
                runCatching {
                    PhotoBitmapCache.load(photoStore, uri, maxDimension = 192)?.asImageBitmap()
                }.getOrNull()
            }
        }
    }
    Box(
        modifier = modifier
            .size(58.dp)
            .controlRotation()
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = galleryLabel },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = if (onLight) CameraGlassOnLight else CameraGlass,
            border = BorderStroke(
                1.5.dp,
                ink.copy(alpha = if (enabled) 0.55f else 0.2f),
            ),
            modifier = Modifier.size(54.dp),
        ) {
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail!!,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape),
                )
            } else {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = ink.copy(alpha = if (enabled) 0.9f else 0.4f),
                        modifier = Modifier.size(26.dp),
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
internal fun PhotoModeSelector(
    selectedMode: CaptureMode,
    enabled: Boolean,
    onSelectMode: (CaptureMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.height(44.dp), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = selectedMode != CaptureMode.VIDEO,
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(120)),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PhotoModeText(
                    label = stringResource(R.string.mode_photo),
                    selected = selectedMode == CaptureMode.PHOTO,
                    enabled = enabled,
                    onClick = { onSelectMode(CaptureMode.PHOTO) },
                )
                PhotoModeText(
                    label = stringResource(R.string.mode_night),
                    selected = selectedMode == CaptureMode.NIGHT,
                    enabled = enabled,
                    onClick = { onSelectMode(CaptureMode.NIGHT) },
                )
            }
        }
    }
}

@Composable
private fun PhotoModeText(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val onLight = LocalCameraLightBackground.current
    val background by animateColorAsState(
        targetValue = if (selected) {
            if (onLight) CameraInk else CameraWhite
        } else {
            Color.Transparent
        },
        label = "photoModeBackground",
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) {
            if (onLight) CameraWhite else CameraInk
        } else {
            if (onLight) CameraInk else CameraWhite
        },
        label = "photoModeForeground",
    )
    // Text stays fixed on screen: it does not take the control rotation.
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(background)
            .clickable(enabled = enabled, role = Role.Tab, onClick = onClick)
            .semantics {
                contentDescription = label
                this.selected = selected
            }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (enabled) foreground else foreground.copy(alpha = 0.45f),
            style = MaterialTheme.typography.labelLarge.copy(
                shadow = if (selected || onLight) null else QuickShadow,
            ),
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
        )
    }
}

@Composable
internal fun CaptureTypeToggle(
    isVideo: Boolean,
    enabled: Boolean,
    onSelectType: (video: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onLight = LocalCameraLightBackground.current
    Surface(
        shape = CircleShape,
        color = if (onLight) CameraGlassOnLight else CameraGlass,
        border = BorderStroke(1.dp, if (onLight) CameraStrokeOnLight else CameraStroke),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TypeToggleItem(
                icon = Icons.Rounded.PhotoCamera,
                label = stringResource(R.string.mode_photo),
                selected = !isVideo,
                enabled = enabled,
                onClick = { onSelectType(false) },
            )
            TypeToggleItem(
                icon = Icons.Rounded.Videocam,
                label = stringResource(R.string.mode_video),
                selected = isVideo,
                enabled = enabled,
                onClick = { onSelectType(true) },
            )
        }
    }
}

@Composable
private fun TypeToggleItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val onLight = LocalCameraLightBackground.current
    val background by animateColorAsState(
        targetValue = if (selected) {
            if (onLight) CameraInk else CameraWhite
        } else {
            Color.Transparent
        },
        label = "captureTypeBackground",
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) {
            if (onLight) CameraWhite else CameraInk
        } else {
            if (onLight) CameraInk else CameraWhite
        },
        label = "captureTypeForeground",
    )
    Box(
        modifier = Modifier
            .controlRotation()
            .size(44.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(enabled = enabled, role = Role.Tab, onClick = onClick)
            .semantics {
                contentDescription = label
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) foreground else foreground.copy(alpha = 0.45f),
            modifier = Modifier.size(22.dp),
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
    val onLight = LocalCameraLightBackground.current
    val ink = if (onLight) CameraInk else CameraWhite
    Box(
        modifier = modifier
            .background(if (onLight) Color.White.copy(alpha = 0.88f) else Color.Black.copy(alpha = 0.5f))
            .semantics {
                contentDescription = description
                liveRegion = LiveRegionMode.Assertive
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(210.dp)
                .background(if (onLight) CameraGlassOnLight else CameraGlassStrong, CircleShape)
                .border(1.dp, if (onLight) CameraStrokeOnLight else CameraStroke, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = seconds.toString(),
                color = ink,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 112.sp, lineHeight = 112.sp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

internal fun FlashSetting.icon(): ImageVector = when (this) {
    FlashSetting.AUTO -> Icons.Rounded.FlashAuto
    FlashSetting.ON -> Icons.Rounded.FlashOn
    FlashSetting.OFF -> Icons.Rounded.FlashOff
}

@Composable
internal fun FlashSetting.label(): String = stringResource(
    when (this) {
        FlashSetting.AUTO -> R.string.flash_auto
        FlashSetting.ON -> R.string.flash_on
        FlashSetting.OFF -> R.string.flash_off
    },
)

@Composable
internal fun TimerSetting.label(): String = stringResource(
    when (this) {
        TimerSetting.OFF -> R.string.timer_off
        TimerSetting.THREE -> R.string.timer_3
        TimerSetting.TEN -> R.string.timer_10
    },
)

private val QuickShadow = Shadow(color = Color.Black.copy(alpha = 0.6f), blurRadius = 8f)
