package dev.spitzerl.prisme.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import android.net.Uri
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Range
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.MeteringPoint
import androidx.camera.core.Preview
import androidx.camera.core.ZoomState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import com.google.common.util.concurrent.ListenableFuture
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.data.DocumentTreeStorage
import dev.spitzerl.prisme.privacy.CapturePayload
import dev.spitzerl.prisme.settings.FlashSetting
import dev.spitzerl.prisme.settings.PhotoRatio
import dev.spitzerl.prisme.settings.VideoQuality
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class CaptureMode { PHOTO, NIGHT, VIDEO }

enum class LensFacing { BACK, FRONT }

data class CameraCapabilities(
    val hasFlash: Boolean = false,
    val exposureCompensationSupported: Boolean = false,
    val lowLightBoostSupported: Boolean = false,
)

data class ZoomRange(
    val min: Float = 1f,
    val max: Float = 1f,
    val current: Float = 1f,
)

data class RecordingState(
    val isRecording: Boolean = false,
    val elapsedMillis: Long = 0L,
)

private data class BindRequest(
    val facing: LensFacing,
    val quality: VideoQuality,
    val aspectRatio: Int,
    val stabilization: Boolean,
)

/**
 * Thin adapter around CameraX. It owns camera binding, still capture and video
 * recording, and exposes a small observable surface to the UI.
 */
@OptIn(ExperimentalCamera2Interop::class)
class CameraBinder(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val previewView: PreviewView,
) {
    private val mainExecutor = ContextCompat.getMainExecutor(context)
    private val bindMutex = Mutex()
    private val zoomObserver = Observer<ZoomState> { state ->
        _zoom.value = ZoomRange(state.minZoomRatio, state.maxZoomRatio, state.zoomRatio)
    }

    private var provider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var recording: Recording? = null
    private var boundRequest: BindRequest? = null
    private var targetRotation: Int = android.view.Surface.ROTATION_0
    private var recordingTempFile: File? = null
    private val copyScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var boundCameraInfo: CameraInfo? = null
    private var boundFrameRateRange: Range<Int>? = null
    private var boundStabilization: Boolean = false
    private var boundVideoStabilizationSupported: Boolean = false
    private var videoStabilizationActive: Boolean = false
    private var focusRecoveryDecider: AutoFocusRecovery.Decider? = null
    @Volatile
    private var focusLockUntil: Long = 0L
    @Volatile
    private var focusSuppressStaleUntil: Long = 0L
    private var focusRequestGeneration: Int = 0
    private var activeMeteringPoint: MeteringPoint? = null

    private val _zoom = MutableStateFlow(ZoomRange())
    val zoom: StateFlow<ZoomRange> = _zoom.asStateFlow()

    private val _capabilities = MutableStateFlow(CameraCapabilities())
    val capabilities: StateFlow<CameraCapabilities> = _capabilities.asStateFlow()

    private val _recordingState = MutableStateFlow(RecordingState())
    val recordingState: StateFlow<RecordingState> = _recordingState.asStateFlow()

    private val _bound = MutableStateFlow(false)
    val bound: StateFlow<Boolean> = _bound.asStateFlow()

    /**
     * Binds preview, still capture and video capture in one session, so switching
     * between photo and video or changing flash never tears the camera down.
     */
    suspend fun bind(
        facing: LensFacing,
        quality: VideoQuality,
        aspectRatio: Int,
        stabilization: Boolean,
    ) {
        bindMutex.withLock {
            val request = BindRequest(facing, quality, aspectRatio, stabilization)
            if (request == boundRequest && camera != null) return
            withContext(Dispatchers.Main.immediate) {
                stopRecordingInternal()
                val cameraProvider = awaitProvider()
                provider = cameraProvider
                cameraProvider.unbindAll()
                detachZoomObserver()

                val selector = when (facing) {
                    LensFacing.BACK -> CameraSelector.DEFAULT_BACK_CAMERA
                    LensFacing.FRONT -> CameraSelector.DEFAULT_FRONT_CAMERA
                }
                val cameraInfo = runCatching {
                    selector.filter(cameraProvider.availableCameraInfos).firstOrNull()
                }.getOrNull()
                val frameRateRange = cameraInfo?.let { maxFrameRateRange(it) }
                val videoStabilizationSupported = cameraInfo != null && runCatching {
                    Recorder.getVideoCapabilities(cameraInfo).isStabilizationSupported
                }.getOrDefault(false)

                // Preview stabilization is intentionally left off: on zoomed photo
                // framing it lags behind finger movement and crops the preview.
                // Video stabilization and optical stabilization remain available.
                val previewBuilder = Preview.Builder().setTargetAspectRatio(aspectRatio)
                frameRateRange?.let { previewBuilder.setTargetFrameRate(it) }
                val recoveryDecider = buildFocusRecoveryDecider(cameraInfo)
                attachFocusRecoveryCallback(previewBuilder, recoveryDecider)
                val preview = previewBuilder.build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setTargetAspectRatio(aspectRatio)
                    .setTargetRotation(targetRotation)
                    .build()
                val selectorQuality = QualitySelector.fromOrderedList(
                    listOf(
                        if (quality == VideoQuality.UHD) Quality.UHD else Quality.FHD,
                        Quality.FHD,
                        Quality.HD,
                        Quality.SD,
                    ),
                )
                val recorder = Recorder.Builder()
                    .setQualitySelector(selectorQuality)
                    .build()
                val videoBuilder = VideoCapture.Builder(recorder)
                    .setTargetRotation(targetRotation)
                frameRateRange?.let { videoBuilder.setTargetFrameRate(it) }
                val video = videoBuilder.build()
                boundVideoStabilizationSupported = videoStabilizationSupported
                imageCapture = capture
                videoCapture = video
                focusRecoveryDecider = recoveryDecider
                focusLockUntil = 0L
                focusSuppressStaleUntil = 0L
                focusRequestGeneration += 1
                activeMeteringPoint = null

                val boundCamera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture, video)
                camera = boundCamera
                _zoom.value = ZoomRange(
                    min = boundCamera.cameraInfo.zoomState.value?.minZoomRatio ?: 1f,
                    max = boundCamera.cameraInfo.zoomState.value?.maxZoomRatio ?: 1f,
                    current = boundCamera.cameraInfo.zoomState.value?.zoomRatio ?: 1f,
                )
                boundCamera.cameraInfo.zoomState.observeForever(zoomObserver)
                boundRequest = request
                boundCameraInfo = cameraInfo
                boundFrameRateRange = frameRateRange
                boundStabilization = stabilization
                _capabilities.value = CameraCapabilities(
                    hasFlash = runCatching { boundCamera.cameraInfo.hasFlashUnit() }.getOrDefault(false),
                    exposureCompensationSupported = runCatching {
                        boundCamera.cameraInfo.exposureState.isExposureCompensationSupported
                    }.getOrDefault(false),
                    lowLightBoostSupported = runCatching {
                        boundCamera.cameraInfo.isLowLightBoostSupported()
                    }.getOrDefault(false),
                )
                applyCamera2Tuning(boundCamera)
                applyNightBoost()
                _bound.value = true
            }
        }
    }

    /** Orients the saved photo and video to the device, using a [android.view.Surface] rotation. */
    fun setTargetRotation(rotation: Int) {
        if (rotation == targetRotation) return
        targetRotation = rotation
        imageCapture?.targetRotation = rotation
        videoCapture?.targetRotation = rotation
    }

    private var nightBoost = false

    private fun maxFrameRateRange(info: CameraInfo): Range<Int>? {
        val ranges = info.supportedFrameRateRanges
        if (ranges.isEmpty()) return null
        val standard = ranges.filter { it.upper <= 60 }
        val pool = standard.ifEmpty { ranges }
        return pool.maxWithOrNull(compareBy<Range<Int>> { it.upper }.thenBy { it.lower })
    }

    private fun applyCamera2Tuning(boundCamera: Camera) {
        val options = CaptureRequestOptions.Builder()
        boundFrameRateRange?.let {
            options.setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, it)
        }
        val info = boundCameraInfo
        val oisModes = info?.let {
            runCatching {
                Camera2CameraInfo.from(it)
                    .getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)
            }.getOrNull()
        }
        if (oisModes != null) {
            val desired = if (boundStabilization && oisModes.contains(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON)) {
                CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON
            } else if (oisModes.contains(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_OFF)) {
                CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_OFF
            } else {
                null
            }
            if (desired != null) {
                options.setCaptureRequestOption(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE, desired)
            }
        }
        val videoStabModes = info?.let {
            runCatching {
                Camera2CameraInfo.from(it)
                    .getCameraCharacteristic(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)
            }.getOrNull()
        }
        if (videoStabModes != null) {
            val desired = if (
                boundStabilization && videoStabilizationActive && boundVideoStabilizationSupported &&
                videoStabModes.contains(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON)
            ) {
                CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON
            } else {
                CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF
            }
            if (videoStabModes.contains(desired)) {
                options.setCaptureRequestOption(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE, desired)
            }
        }
        runCatching {
            Camera2CameraControl.from(boundCamera.cameraControl)
                .setCaptureRequestOptions(options.build())
        }
    }

    /**
     * Electronic stabilization is only active while filming: in photo mode it
     * crops the preview and makes zoom/pan feel sluggish, with no benefit to stills.
     */
    fun setVideoStabilizationActive(active: Boolean) {
        if (videoStabilizationActive == active) return
        videoStabilizationActive = active
        camera?.let { applyCamera2Tuning(it) }
    }

    /** Night mode uses low-light boost and exposure compensation when the camera exposes them. */
    fun setNightBoost(enabled: Boolean) {
        if (nightBoost == enabled) return
        nightBoost = enabled
        applyNightBoost()
    }

    private fun applyNightBoost() {
        applyExposureBoost()
        val boundCamera = camera ?: return
        if (!runCatching { boundCamera.cameraInfo.isLowLightBoostSupported() }.getOrDefault(false)) return
        runCatching { boundCamera.cameraControl.enableLowLightBoostAsync(nightBoost) }
    }

    private fun applyExposureBoost() {
        val boundCamera = camera ?: return
        val state = boundCamera.cameraInfo.exposureState
        if (!state.isExposureCompensationSupported) return
        val range = state.exposureCompensationRange
        val target = (if (nightBoost) range.upper.coerceAtMost(NIGHT_EXPOSURE_INDEX) else 0)
            .coerceIn(range.lower, range.upper)
        runCatching { boundCamera.cameraControl.setExposureCompensationIndex(target) }
    }

    fun setZoomRatio(ratio: Float) {
        val current = _zoom.value
        val target = ratio.coerceIn(current.min, current.max)
        activeMeteringPoint = null
        releaseFocusLock()
        camera?.cameraControl?.setZoomRatio(target)
    }

    fun zoomBy(factor: Float) {
        val current = _zoom.value.current
        setZoomRatio(current * factor)
    }

    fun focusAt(x: Float, y: Float, onResult: (Boolean) -> Unit = {}) {
        val control = camera?.cameraControl ?: return
        val point = previewView.meteringPointFactory.createPoint(x, y)
        activeMeteringPoint = point
        val action = FocusMeteringAction.Builder(point, METERING_FLAGS)
            .setAutoCancelDuration(FOCUS_LOCK_MILLIS, TimeUnit.MILLISECONDS)
            .build()
        val generation = ++focusRequestGeneration
        focusLockUntil = SystemClock.elapsedRealtime() + FOCUS_LOCK_MILLIS
        val future = control.startFocusAndMetering(action)
        future.addListener(
            {
                onResult(runCatching { future.get().isFocusSuccessful }.getOrDefault(false))
                // Release the one-shot AF lock as soon as the scan completes, then
                // keep metering/focusing around the tapped point while staying CAF.
                if (generation == focusRequestGeneration) releaseFocusLock(activeMeteringPoint)
            },
            mainExecutor,
        )
    }

    private fun buildFocusRecoveryDecider(cameraInfo: CameraInfo?): AutoFocusRecovery.Decider {
        val physicalInfos = cameraInfo?.let {
            runCatching { it.physicalCameraInfos }.getOrNull()
        }.orEmpty()
        val physicalId: (CameraInfo) -> String? = { info ->
            runCatching { Camera2CameraInfo.from(info).cameraId }.getOrNull()
        }
        val mainPhysicalId = physicalInfos
            .filter { kotlin.math.abs(it.intrinsicZoomRatio - 1f) <= 0.05f }
            .mapNotNull(physicalId)
            .firstOrNull()
        val macroPhysicalIds = physicalInfos
            .filter { it.intrinsicZoomRatio in 0.01f..0.95f }
            .mapNotNull(physicalId)
            .toSet()
        return AutoFocusRecovery.Decider(macroPhysicalIds, mainPhysicalId)
    }

    private fun attachFocusRecoveryCallback(
        previewBuilder: Preview.Builder,
        decider: AutoFocusRecovery.Decider,
    ) {
        Camera2Interop.Extender(previewBuilder).setSessionCaptureCallback(
            object : CameraCaptureSession.CaptureCallback() {
                override fun onCaptureCompleted(
                    session: CameraCaptureSession,
                    request: CaptureRequest,
                    result: TotalCaptureResult,
                ) {
                    val now = SystemClock.elapsedRealtime()
                    val action = decider.onCapture(
                        activePhysicalId = result.get(CaptureResult.LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID),
                        zoomRatio = result.get(CaptureResult.CONTROL_ZOOM_RATIO),
                        afMode = result.get(CaptureResult.CONTROL_AF_MODE),
                        afState = result.get(CaptureResult.CONTROL_AF_STATE),
                        focusLockActive = now < focusLockUntil || now < focusSuppressStaleUntil,
                        nowMillis = now,
                    )
                    if (action != AutoFocusRecovery.Action.NONE) {
                        mainExecutor.execute {
                            if (focusRecoveryDecider === decider) handleFocusRecovery(action)
                        }
                    }
                }
            },
        )
    }

    private fun handleFocusRecovery(action: AutoFocusRecovery.Action) {
        val control = camera?.cameraControl ?: return
        when (action) {
            AutoFocusRecovery.Action.NONE -> Unit
            AutoFocusRecovery.Action.RELEASE_LOCK -> cancelFocusLock(activeMeteringPoint)
            AutoFocusRecovery.Action.REFOCUS -> {
                val point = activeMeteringPoint ?: centerMeteringPoint() ?: return
                val action = FocusMeteringAction.Builder(point, METERING_FLAGS)
                    .setAutoCancelDuration(REFOCUS_LOCK_MILLIS, TimeUnit.MILLISECONDS)
                    .build()
                val generation = ++focusRequestGeneration
                focusLockUntil = SystemClock.elapsedRealtime() + REFOCUS_LOCK_MILLIS
                val future = runCatching { control.startFocusAndMetering(action) }.getOrNull() ?: run {
                    focusLockUntil = 0L
                    return
                }
                future.addListener(
                    {
                        if (generation == focusRequestGeneration) releaseFocusLock(activeMeteringPoint)
                    },
                    mainExecutor,
                )
            }
        }
    }

    private fun centerMeteringPoint(): MeteringPoint? {
        val width = previewView.width.toFloat()
        val height = previewView.height.toFloat()
        if (width <= 0f || height <= 0f) return null
        return previewView.meteringPointFactory.createPoint(width / 2f, height / 2f)
    }

    private fun releaseFocusLock(restorePoint: MeteringPoint? = null) {
        if (focusLockUntil == 0L) return
        cancelFocusLock(restorePoint)
    }

    private fun cancelFocusLock(restorePoint: MeteringPoint? = null) {
        focusLockUntil = 0L
        // Ignore capture results still reporting the one-shot AF mode while the
        // cancel request propagates to the camera device.
        focusSuppressStaleUntil = SystemClock.elapsedRealtime() + CANCEL_GRACE_MILLIS
        val generation = ++focusRequestGeneration
        val control = camera?.cameraControl ?: return
        val cancelled = runCatching { control.cancelFocusAndMetering() }.getOrNull()
        if (restorePoint == null || cancelled == null) return
        cancelled.addListener(
            {
                if (generation != focusRequestGeneration) return@addListener
                val regionAction = FocusMeteringAction.Builder(restorePoint, METERING_FLAGS)
                    .setLockingMode(0)
                    .disableAutoCancel()
                    .build()
                runCatching { control.startFocusAndMetering(regionAction) }
            },
            mainExecutor,
        )
    }

    @SuppressLint("MissingPermission")
    suspend fun takePhoto(flash: FlashSetting): CapturePayload {
        val capture = imageCapture ?: error(context.getString(R.string.error_photo_unavailable))
        capture.flashMode = flash.toCameraX()
        return withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { continuation ->
                capture.takePicture(mainExecutor, object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        try {
                            val buffer = image.planes.first().buffer
                            val bytes = ByteArray(buffer.remaining()).also { buffer.get(it) }
                            val payload = CapturePayload(bytes, image.imageInfo.rotationDegrees)
                            if (continuation.isActive) continuation.resume(payload)
                        } catch (error: Exception) {
                            if (continuation.isActive) continuation.resumeWithException(error)
                        } finally {
                            image.close()
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        if (continuation.isActive) continuation.resumeWithException(exception)
                    }
                })
            }
        }
    }

    fun startRecording(
        withAudio: Boolean,
        folderUri: String?,
        onSaved: (Uri) -> Unit,
        onError: (String) -> Unit,
    ) {
        val capture = videoCapture ?: run {
            onError(context.getString(R.string.error_video_unavailable))
            return
        }
        if (recording != null) return

        val now = LocalDateTime.now().format(STAMP)
        val fileName = "PRISME_VIDEO_$now.mp4"
        val tempFile = folderUri?.let { File(context.cacheDir, fileName) }
        recordingTempFile = tempFile
        var pending = if (tempFile != null) {
            capture.output.prepareRecording(
                context,
                FileOutputOptions.Builder(tempFile).build(),
            )
        } else {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${VIDEO_DIRECTORY}/")
            }
            val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            capture.output.prepareRecording(
                context,
                MediaStoreOutputOptions.Builder(context.contentResolver, collection)
                    .setContentValues(values)
                    .build(),
            )
        }
        val audioAllowed = withAudio &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (audioAllowed) {
            pending = pending.withAudioEnabled()
        }

        recording = pending.start(mainExecutor) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    _recordingState.value = RecordingState(isRecording = true)
                }

                is VideoRecordEvent.Status -> {
                    _recordingState.update {
                        it.copy(elapsedMillis = event.recordingStats.recordedDurationNanos / 1_000_000)
                    }
                }

                is VideoRecordEvent.Finalize -> {
                    val temp = recordingTempFile
                    recording = null
                    recordingTempFile = null
                    _recordingState.value = RecordingState()
                    when {
                        event.hasError() -> {
                            temp?.delete()
                            runCatching { context.contentResolver.delete(event.outputResults.outputUri, null, null) }
                            temp?.let { runCatching { it.delete() } }
                            onError(context.getString(R.string.error_recording_interrupted, event.error))
                        }

                        temp != null && folderUri != null -> {
                            copyScope.launch {
                                val result = runCatching {
                                    DocumentTreeStorage.saveFile(
                                        context = context,
                                        treeUriString = folderUri,
                                        mimeType = "video/mp4",
                                        displayName = fileName,
                                        source = temp,
                                    )
                                }
                                temp.delete()
                                mainExecutor.execute {
                                    result.fold(
                                        onSuccess = onSaved,
                                        onFailure = { onError(it.message ?: context.getString(R.string.error_unknown)) },
                                    )
                                }
                            }
                        }

                        else -> onSaved(event.outputResults.outputUri)
                    }
                }
            }
        }
    }

    fun stopRecording() {
        recording?.stop()
    }

    fun unbind() {
        stopRecordingInternal()
        detachZoomObserver()
        provider?.unbindAll()
        camera = null
        imageCapture = null
        videoCapture = null
        boundRequest = null
        focusRecoveryDecider = null
        focusLockUntil = 0L
        focusSuppressStaleUntil = 0L
        focusRequestGeneration += 1
        activeMeteringPoint = null
        _capabilities.value = CameraCapabilities()
        _bound.value = false
        _zoom.value = ZoomRange()
    }

    private fun stopRecordingInternal() {
        runCatching { recording?.stop() }
        recording = null
        _recordingState.value = RecordingState()
    }

    private fun detachZoomObserver() {
        val info = camera?.cameraInfo ?: return
        runCatching { info.zoomState.removeObserver(zoomObserver) }
    }

    private suspend fun awaitProvider(): ProcessCameraProvider = suspendCancellableCoroutine { continuation ->
        val future = cachedProviderFuture ?: ProcessCameraProvider.getInstance(context).also {
            cachedProviderFuture = it
        }
        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { if (continuation.isActive) continuation.resume(it) }
                    .onFailure { if (continuation.isActive) continuation.resumeWithException(it) }
            },
            mainExecutor,
        )
    }

    companion object {
        const val VIDEO_DIRECTORY = "DCIM/Camera"
        private const val NIGHT_EXPOSURE_INDEX = 6
        private const val FOCUS_LOCK_MILLIS = 1_500L
        private const val REFOCUS_LOCK_MILLIS = 1_500L
        private const val CANCEL_GRACE_MILLIS = 500L
        private const val METERING_FLAGS = FocusMeteringAction.FLAG_AF or
            FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AWB

        @Volatile
        private var cachedProviderFuture: ListenableFuture<ProcessCameraProvider>? = null

        /** Starts CameraX initialization as early as Application.onCreate. */
        fun warmUp(context: Context) {
            if (cachedProviderFuture == null) {
                runCatching {
                    cachedProviderFuture = ProcessCameraProvider.getInstance(context.applicationContext)
                }
            }
        }
        private val STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
    }
}

internal fun PhotoRatio.toCameraXAspectRatio(): Int = when (this) {
    PhotoRatio.FOUR_THREE, PhotoRatio.SQUARE, PhotoRatio.FULL -> AspectRatio.RATIO_4_3
    PhotoRatio.SIXTEEN_NINE -> AspectRatio.RATIO_16_9
}

private fun FlashSetting.toCameraX(): Int = when (this) {
    FlashSetting.AUTO -> ImageCapture.FLASH_MODE_AUTO
    FlashSetting.ON -> ImageCapture.FLASH_MODE_ON
    FlashSetting.OFF -> ImageCapture.FLASH_MODE_OFF
}
