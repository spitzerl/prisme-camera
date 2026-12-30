@file:OptIn(ExperimentalMaterial3Api::class)

package dev.spitzerl.prisme.ui.camera

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaActionSound
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.camera.CameraBinder
import dev.spitzerl.prisme.camera.CaptureMode
import dev.spitzerl.prisme.camera.LensFacing
import dev.spitzerl.prisme.camera.PreviewLayout
import dev.spitzerl.prisme.camera.ZoomMath
import dev.spitzerl.prisme.camera.toCameraXAspectRatio
import dev.spitzerl.prisme.core.AppContainer
import dev.spitzerl.prisme.settings.AppSettings
import dev.spitzerl.prisme.settings.FlashSetting
import dev.spitzerl.prisme.settings.PhotoPrivacy
import dev.spitzerl.prisme.settings.PhotoRatio
import dev.spitzerl.prisme.settings.QuickBarButton
import dev.spitzerl.prisme.settings.TimerSetting
import dev.spitzerl.prisme.settings.VideoQuality
import dev.spitzerl.prisme.settings.photoPrivacy
import dev.spitzerl.prisme.settings.withPhotoPrivacy
import dev.spitzerl.prisme.ui.components.LOCATION_PERMISSIONS
import dev.spitzerl.prisme.ui.components.confirmationRes
import dev.spitzerl.prisme.ui.components.hasLocationPermission
import dev.spitzerl.prisme.ui.components.next
import dev.spitzerl.prisme.ui.gallery.GalleryScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun CameraScreen(
    container: AppContainer,
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenSettings: (QuickBarButton?) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var deniedOnce by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) deniedOnce = true
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (!hasCameraPermission) {
        PermissionGate(
            deniedOnce = deniedOnce,
            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onOpenSettings = {
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                )
                context.startActivity(intent)
            },
        )
    } else {
        CameraContent(
            container = container,
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            onOpenSettings = onOpenSettings,
        )
    }
}

@Composable
private fun CameraContent(
    container: AppContainer,
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenSettings: (QuickBarButton?) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    var mode by rememberSaveable { mutableStateOf(CaptureMode.PHOTO) }
    var lastPhotoMode by rememberSaveable { mutableStateOf(CaptureMode.PHOTO) }
    var facing by rememberSaveable { mutableStateOf(LensFacing.BACK) }
    var lastPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var mediaRevision by remember { mutableIntStateOf(0) }
    var showGallery by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var countdown by remember { mutableStateOf<Int?>(null) }
    var countdownJob by remember { mutableStateOf<Job?>(null) }
    var stopping by remember { mutableStateOf(false) }
    var screenFlashOn by remember { mutableStateOf(false) }
    var bindError by remember { mutableStateOf<String?>(null) }
    var bindNonce by remember { mutableIntStateOf(0) }
    var bindSucceededOnce by remember { mutableStateOf(false) }
    var dialFraction by remember { mutableStateOf<Float?>(null) }
    var dialOpen by rememberSaveable { mutableStateOf(false) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasMicPermission = granted
        if (!granted) {
            onUpdateSettings { it.copy(recordAudio = false) }
            scope.launch { snackbarHostState.showSnackbar(resources.getString(R.string.microphone_denied)) }
        }
    }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val binder = remember(lifecycleOwner, previewView) {
        CameraBinder(context, lifecycleOwner, previewView)
    }
    DisposableEffect(binder) {
        onDispose { binder.unbind() }
    }

    val zoom by binder.zoom.collectAsStateWithLifecycle()
    val capabilities by binder.capabilities.collectAsStateWithLifecycle()
    val recording by binder.recordingState.collectAsStateWithLifecycle()
    val bound by binder.bound.collectAsStateWithLifecycle()
    val isBound = bound && bindError == null

    val sound = remember { MediaActionSound() }
    DisposableEffect(sound) {
        onDispose { sound.release() }
    }

    var screenFlashBrightness by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(screenFlashOn) {
        val window = context.findActivity()?.window ?: return@LaunchedEffect
        if (screenFlashOn) {
            screenFlashBrightness = window.attributes.screenBrightness
            val attributes = window.attributes
            attributes.screenBrightness = 1f
            window.attributes = attributes
        } else {
            screenFlashBrightness?.let { previous ->
                val attributes = window.attributes
                attributes.screenBrightness = previous
                window.attributes = attributes
            }
            screenFlashBrightness = null
        }
    }

    LaunchedEffect(settings.photoFolderUri) {
        lastPhotoUri = container.photoStore.latestPhoto(settings.photoFolderUri)
    }

    LaunchedEffect(mode) {
        if (mode == CaptureMode.VIDEO && settings.recordAudio && !hasMicPermission) {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(mode) {
        binder.setNightBoost(mode == CaptureMode.NIGHT)
        binder.setVideoStabilizationActive(mode == CaptureMode.VIDEO)
    }

    val effectiveRatio = if (mode == CaptureMode.VIDEO) PhotoRatio.SIXTEEN_NINE else settings.photoRatio
    val captureAspect = settings.photoRatio.toCameraXAspectRatio()
    val bindQuality = settings.videoQuality
    val frontFillLight = facing == LensFacing.FRONT &&
        mode != CaptureMode.VIDEO &&
        settings.flash != FlashSetting.OFF

    LaunchedEffect(facing, captureAspect, bindQuality, settings.imageStabilization, bindNonce) {
        try {
            binder.bind(
                facing = facing,
                quality = bindQuality,
                aspectRatio = captureAspect,
                stabilization = settings.imageStabilization,
            )
            bindError = null
            bindSucceededOnce = true
        } catch (error: Exception) {
            bindError = error.message ?: error.javaClass.simpleName
            if (facing == LensFacing.FRONT && bindSucceededOnce) {
                facing = LensFacing.BACK
            }
        }
    }

    LaunchedEffect(recording.isRecording) {
        if (!recording.isRecording) stopping = false
    }

    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (result.values.any { it }) {
            onUpdateSettings { it.withPhotoPrivacy(PhotoPrivacy.DEVICE_LOCATION) }
            showMessage(resources.getString(R.string.privacy_changed_location))
        } else {
            onUpdateSettings { it.copy(saveLocation = false) }
            showMessage(resources.getString(R.string.location_denied))
        }
    }

    val busy = isCapturing || countdown != null
    val controlsEnabled = !busy && !recording.isRecording && !stopping
    val zoomEnabled = isBound && !busy && !stopping

    fun launchCapture() {
        if (isCapturing) return
        isCapturing = true
        val capturedSettings = settings
        val capturedMode = mode
        val useScreenFlash = facing == LensFacing.FRONT && capturedSettings.flash != FlashSetting.OFF
        val mirrorSelfie = facing == LensFacing.FRONT && capturedSettings.mirrorSelfie
        scope.launch {
            val payload = try {
                if (useScreenFlash) {
                    screenFlashOn = true
                    delay(SCREEN_FLASH_LEAD_MILLIS)
                }
                binder.takePhoto(if (useScreenFlash) FlashSetting.OFF else capturedSettings.flash)
            } catch (error: Exception) {
                isCapturing = false
                showMessage(resources.getString(R.string.capture_error, error.message ?: resources.getString(R.string.error_unknown)))
                return@launch
            } finally {
                if (useScreenFlash) screenFlashOn = false
            }
            // The shutter is free again as soon as the sensor returned the frame.
            isCapturing = false
            if (capturedSettings.shutterSound) sound.play(MediaActionSound.SHUTTER_CLICK)
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)

            container.processingScope.launch {
                try {
                    val location = if (capturedSettings.effectiveLocationEnabled) {
                        container.locationSource.current()
                    } else {
                        null
                    }
                    val jpeg = container.photoProcessor.processCapture(
                        capture = payload,
                        settings = capturedSettings,
                        ratio = capturedSettings.photoRatio,
                        location = location,
                        night = capturedMode == CaptureMode.NIGHT,
                        mirror = mirrorSelfie,
                    )
                    val uri = container.photoStore.saveJpeg(jpeg, capturedSettings.photoFolderUri)
                    withContext(Dispatchers.Main) {
                        lastPhotoUri = uri
                        showMessage(resources.getString(R.string.capture_saved))
                    }
                } catch (error: Exception) {
                    withContext(Dispatchers.Main) {
                        showMessage(resources.getString(R.string.capture_error, error.message ?: resources.getString(R.string.error_unknown)))
                    }
                }
            }
        }
    }

    fun onShutter() {
        if (mode != CaptureMode.VIDEO) {
            if (busy) return
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            val seconds = settings.timer.seconds
            if (seconds == 0) {
                launchCapture()
            } else {
                countdownJob = scope.launch {
                    try {
                        for (remaining in seconds downTo 1) {
                            countdown = remaining
                            delay(1_000)
                        }
                    } finally {
                        countdown = null
                    }
                    launchCapture()
                }
            }
        } else {
            if (recording.isRecording) {
                stopping = true
                binder.stopRecording()
                return
            }
            if (!isBound || stopping) return
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            if (settings.recordAudio && !hasMicPermission) {
                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                return
            }
            if (settings.shutterSound) sound.play(MediaActionSound.START_VIDEO_RECORDING)
            binder.startRecording(
                withAudio = settings.recordAudio && hasMicPermission,
                folderUri = settings.videoFolderUri,
                onSaved = {
                    if (settings.shutterSound) sound.play(MediaActionSound.STOP_VIDEO_RECORDING)
                    showMessage(resources.getString(R.string.video_saved))
                },
                onError = { message ->
                    stopping = false
                    showMessage(resources.getString(R.string.video_error, message))
                },
            )
        }
    }

    BackHandler(enabled = countdown != null) {
        countdownJob?.cancel()
        countdown = null
    }
    BackHandler(enabled = recording.isRecording) {
        stopping = true
        binder.stopRecording()
    }

    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var focusTrigger by remember { mutableIntStateOf(0) }

    val rotation = rememberDeviceRotation()
    val zoomDragSign = if (
        rotation.surfaceRotation == android.view.Surface.ROTATION_0 ||
        rotation.surfaceRotation == android.view.Surface.ROTATION_90
    ) {
        1f
    } else {
        -1f
    }
    LaunchedEffect(rotation.surfaceRotation) {
        binder.setTargetRotation(rotation.surfaceRotation)
    }

    val cycleRatio: () -> Unit = {
        onUpdateSettings { it.copy(photoRatio = it.photoRatio.next()) }
    }
    val cycleFlash: () -> Unit = {
        onUpdateSettings {
            it.copy(
                flash = when (it.flash) {
                    FlashSetting.AUTO -> FlashSetting.ON
                    FlashSetting.ON -> FlashSetting.OFF
                    FlashSetting.OFF -> FlashSetting.AUTO
                },
            )
        }
    }
    val cycleTimer: () -> Unit = {
        onUpdateSettings {
            it.copy(
                timer = when (it.timer) {
                    TimerSetting.OFF -> TimerSetting.THREE
                    TimerSetting.THREE -> TimerSetting.TEN
                    TimerSetting.TEN -> TimerSetting.OFF
                },
            )
        }
    }
    val applyPrivacy: (PhotoPrivacy) -> Unit = { privacy ->
        when {
            privacy == settings.photoPrivacy -> Unit

            privacy == PhotoPrivacy.DEVICE_LOCATION && !context.hasLocationPermission() -> {
                locationPermissionLauncher.launch(LOCATION_PERMISSIONS)
            }

            else -> {
                onUpdateSettings { it.withPhotoPrivacy(privacy) }
                showMessage(resources.getString(privacy.confirmationRes()))
            }
        }
    }
    val cyclePrivacy: () -> Unit = {
        applyPrivacy(settings.photoPrivacy.next())
    }
    val toggleAudio: () -> Unit = {
        onUpdateSettings { it.copy(recordAudio = !it.recordAudio) }
    }
    val cycleVideoQuality: () -> Unit = {
        onUpdateSettings {
            it.copy(
                videoQuality = if (it.videoQuality == VideoQuality.FHD) VideoQuality.UHD else VideoQuality.FHD,
            )
        }
    }

    CompositionLocalProvider(
        LocalControlAngle provides rotation.controlAngle,
        LocalCameraLightBackground provides frontFillLight,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(if (frontFillLight) Color.White else Color.Black),
        ) {
            val density = LocalDensity.current
            val screenWidthPx = constraints.maxWidth.toFloat()
            val screenHeightPx = constraints.maxHeight.toFloat()
            var topBarBottomPx by remember { mutableIntStateOf(0) }
            var bottomBarTopPx by remember { mutableIntStateOf(constraints.maxHeight) }

            val frame = PreviewLayout.frame(
                screenWidth = screenWidthPx,
                screenHeight = screenHeightPx,
                topBarBottom = topBarBottomPx.toFloat(),
                bottomBarTop = bottomBarTopPx.toFloat(),
                ratio = effectiveRatio,
            )
            val frameWidthDp = with(density) { frame.width.toDp() }
            val frameHeightDp = with(density) { frame.height.toDp() }
            val bottomBarHeightDp = with(density) { (screenHeightPx - bottomBarTopPx).coerceAtLeast(0f).toDp() }
            val controlsOverlayPreview = effectiveRatio == PhotoRatio.SIXTEEN_NINE || effectiveRatio == PhotoRatio.FULL

            // Viewfinder: sized to the selected aspect ratio, with pure black bars elsewhere.
            Box(
                modifier = Modifier
                    .offset { IntOffset(frame.left.roundToInt(), frame.top.roundToInt()) }
                    .size(width = frameWidthDp, height = frameHeightDp)
                    .clipToBounds(),
            ) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize(),
                )
                if (settings.gridEnabled) {
                    GridOverlay(modifier = Modifier.fillMaxSize())
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(binder, isBound, controlsEnabled) {
                            if (!isBound) return@pointerInput
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var moved = false
                                var pressed = true
                                while (pressed) {
                                    val event = awaitPointerEvent()
                                    val zoomChange = event.calculateZoom()
                                    if (event.changes.size > 1 && zoomChange != 1f) {
                                        binder.zoomBy(zoomChange)
                                        moved = true
                                        event.changes.forEach { it.consume() }
                                    }
                                    val maxTravel = event.changes.maxOfOrNull { change ->
                                        (change.position - change.previousPosition).getDistance()
                                    } ?: 0f
                                    if (maxTravel > viewConfiguration.touchSlop) moved = true
                                    pressed = event.changes.any { it.pressed }
                                }
                                if (!moved && controlsEnabled) {
                                    binder.focusAt(down.position.x, down.position.y)
                                    focusPoint = down.position
                                    focusTrigger += 1
                                }
                            }
                        },
                )
                if (focusPoint != null) {
                    FocusRing(
                        point = focusPoint!!,
                        trigger = focusTrigger,
                        onFinished = { focusPoint = null },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Scrims are only needed when controls sit on top of the image (16:9 / video).
            if (controlsOverlayPreview) {
                val topScrim = if (frontFillLight) {
                    listOf(
                        Color.White.copy(alpha = 0.92f),
                        Color.White.copy(alpha = 0.35f),
                        Color.Transparent,
                    )
                } else {
                    listOf(CameraGlassStrong, CameraGlass.copy(alpha = 0.3f), Color.Transparent)
                }
                val bottomScrim = if (frontFillLight) {
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.96f))
                } else {
                    listOf(Color.Transparent, CameraGlass, CameraGlassStrong)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(178.dp)
                        .align(Alignment.TopCenter)
                        .background(Brush.verticalGradient(topScrim)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(bottomScrim)),
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 8.dp)
                    .onGloballyPositioned { coordinates ->
                        topBarBottomPx = coordinates.boundsInRoot().bottom.roundToInt()
                    },
            ) {
                CameraTopBar(
                    mode = mode,
                    flash = settings.flash,
                    timer = settings.timer,
                    ratio = settings.photoRatio,
                    videoQuality = settings.videoQuality,
                    audioEnabled = settings.recordAudio && hasMicPermission,
                    recording = recording,
                    enabled = controlsEnabled,
                    quickBarButtons = if (mode == CaptureMode.VIDEO) {
                        settings.quickBarVideoButtons
                    } else {
                        settings.quickBarPhotoButtons
                    },
                    privacy = settings.photoPrivacy,
                    hdrEnabled = settings.hdrEnabled,
                    stabilizationEnabled = settings.imageStabilization,
                    flashAvailable = facing == LensFacing.FRONT || capabilities.hasFlash,
                    onOpenQuickSettings = { onOpenSettings(null) },
                    onCycleRatio = cycleRatio,
                    onCycleFlash = cycleFlash,
                    onCycleTimer = cycleTimer,
                    onCyclePrivacy = cyclePrivacy,
                    onOpenSetting = { button -> onOpenSettings(button) },
                    onToggleHdr = { onUpdateSettings { it.copy(hdrEnabled = !it.hdrEnabled) } },
                    onToggleStabilization = {
                        onUpdateSettings { it.copy(imageStabilization = !it.imageStabilization) }
                    },
                    onToggleAudio = toggleAudio,
                    onCycleVideoQuality = cycleVideoQuality,
                )
            }

            AnimatedVisibility(
                visible = dialOpen,
                enter = fadeIn(tween(140)) + scaleIn(
                    initialScale = 0.92f,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
                ),
                exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.92f, animationSpec = tween(120)),
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                ZoomDial(
                    zoom = zoom,
                    fraction = dialFraction ?: ZoomMath.toFraction(zoom.current, zoom.min, zoom.max),
                    vertical = true,
                )
            }

            if (bindError != null) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF16211C).copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 28.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.camera_unavailable, bindError.orEmpty()),
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        TextButton(onClick = { bindNonce += 1 }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CameraAccent)
                            Text(stringResource(R.string.camera_retry), color = CameraAccent)
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 10.dp)
                    .onGloballyPositioned { coordinates ->
                        bottomBarTopPx = coordinates.boundsInRoot().top.roundToInt()
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ZoomSelector(
                    zoom = zoom,
                    enabled = zoomEnabled,
                    onSelect = { ratio ->
                        dialFraction = null
                        binder.setZoomRatio(ratio)
                    },
                    onDialStart = { fraction ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        dialFraction = fraction
                        dialOpen = true
                    },
                    onDialDrag = { dragDp, speedDp ->
                        val current = zoom
                        val deltaFraction = ZoomMath.dragFractionDelta(
                            // Scroll direction is inverted relative to finger travel.
                            dragDp = -dragDp,
                            speedDpPerSecond = speedDp,
                            adaptive = settings.zoomAdaptiveScroll,
                            sensitivity = settings.zoomSensitivity,
                        )
                        val start = dialFraction ?: ZoomMath.toFraction(current.current, current.min, current.max)
                        val next = (start + deltaFraction).coerceIn(0f, 1f)
                        dialFraction = next
                        binder.setZoomRatio(ZoomMath.fromFraction(next, current.min, current.max))
                    },
                    onDialEnd = {
                        dialOpen = false
                        dialFraction = null
                    },
                    dragSign = zoomDragSign,
                )
                Spacer(Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 34.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    GalleryThumbnail(
                        photoStore = container.photoStore,
                        latestUri = lastPhotoUri,
                        revision = mediaRevision,
                        enabled = controlsEnabled,
                        onClick = { showGallery = true },
                        modifier = Modifier.align(Alignment.CenterStart),
                    )
                    ShutterButton(
                        mode = mode,
                        isRecording = recording.isRecording,
                        busy = isCapturing || stopping || countdown != null,
                        enabled = isBound && (recording.isRecording || controlsEnabled),
                        onClick = ::onShutter,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    SwitchCameraButton(
                        enabled = controlsEnabled,
                        onClick = {
                            facing = if (facing == LensFacing.BACK) LensFacing.FRONT else LensFacing.BACK
                        },
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }
                Spacer(Modifier.height(8.dp))
                PhotoModeSelector(
                    selectedMode = mode,
                    enabled = controlsEnabled,
                    onSelectMode = { selected ->
                        if (selected != mode) {
                            dialFraction = null
                            dialOpen = false
                            mode = selected
                            lastPhotoMode = selected
                        }
                    },
                )
                CaptureTypeToggle(
                    isVideo = mode == CaptureMode.VIDEO,
                    enabled = controlsEnabled,
                    onSelectType = { video ->
                        if (video && mode != CaptureMode.VIDEO) {
                            dialFraction = null
                            dialOpen = false
                            lastPhotoMode = mode
                            mode = CaptureMode.VIDEO
                        } else if (!video && mode == CaptureMode.VIDEO) {
                            dialFraction = null
                            dialOpen = false
                            mode = lastPhotoMode
                        }
                    },
                )
                Spacer(Modifier.height(4.dp))
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = bottomBarHeightDp + 10.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(18.dp),
                    containerColor = Color(0xFF1B2A23),
                    contentColor = Color(0xFFF4F7F2),
                )
            }

            if (countdown != null) {
                CountdownOverlay(
                    seconds = countdown!!,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            AnimatedVisibility(
                visible = screenFlashOn,
                enter = fadeIn(tween(40)),
                exit = fadeOut(tween(140)),
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White),
                )
            }

        }

    }
    if (showGallery) {
        GalleryScreen(
            photoStore = container.photoStore,
            photoFolderUri = settings.photoFolderUri,
            onDismiss = { showGallery = false },
            onMediaChanged = {
                scope.launch {
                    lastPhotoUri = container.photoStore.latestPhoto(settings.photoFolderUri)
                    mediaRevision += 1
                }
            },
        )
    }
}

private const val SCREEN_FLASH_LEAD_MILLIS = 320L

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

