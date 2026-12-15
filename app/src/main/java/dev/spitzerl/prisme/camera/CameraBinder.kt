package dev.spitzerl.prisme.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.ZoomState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import dev.spitzerl.prisme.privacy.CapturePayload
import dev.spitzerl.prisme.settings.FlashSetting
import dev.spitzerl.prisme.settings.PhotoRatio
import dev.spitzerl.prisme.settings.VideoQuality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class CaptureMode { PHOTO, VIDEO }

enum class LensFacing { BACK, FRONT }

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
    val mode: CaptureMode,
    val facing: LensFacing,
    val quality: VideoQuality,
    val withAudio: Boolean,
    val flash: FlashSetting,
    val ratio: PhotoRatio,
)

/**
 * Thin adapter around CameraX. It owns camera binding, still capture and video
 * recording, and exposes a small observable surface to the UI.
 */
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

    private val _zoom = MutableStateFlow(ZoomRange())
    val zoom: StateFlow<ZoomRange> = _zoom.asStateFlow()

    private val _recordingState = MutableStateFlow(RecordingState())
    val recordingState: StateFlow<RecordingState> = _recordingState.asStateFlow()

    private val _boundMode = MutableStateFlow<CaptureMode?>(null)
    val boundMode: StateFlow<CaptureMode?> = _boundMode.asStateFlow()

    suspend fun bind(
        mode: CaptureMode,
        facing: LensFacing,
        quality: VideoQuality,
        withAudio: Boolean,
        flash: FlashSetting,
        ratio: PhotoRatio,
    ) {
        bindMutex.withLock {
            val request = BindRequest(mode, facing, quality, withAudio, flash, ratio)
            if (request == boundRequest && camera != null) return
            withContext(Dispatchers.Main.immediate) {
                stopRecordingInternal()
                val cameraProvider = awaitProvider()
                provider = cameraProvider
                cameraProvider.unbindAll()
                detachZoomObserver()

                val cameraXAspectRatio = ratio.toCameraXAspectRatio()
                val preview = Preview.Builder()
                    .setTargetAspectRatio(cameraXAspectRatio)
                    .build()
                    .also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                val selector = when (facing) {
                    LensFacing.BACK -> CameraSelector.DEFAULT_BACK_CAMERA
                    LensFacing.FRONT -> CameraSelector.DEFAULT_FRONT_CAMERA
                }

                val useCase = when (mode) {
                    CaptureMode.PHOTO -> {
                        val capture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .setTargetAspectRatio(cameraXAspectRatio)
                            .setFlashMode(flash.toCameraX())
                            .build()
                        imageCapture = capture
                        videoCapture = null
                        capture
                    }

                    CaptureMode.VIDEO -> {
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
                        val capture = VideoCapture.withOutput(recorder)
                        videoCapture = capture
                        imageCapture = null
                        capture
                    }
                }

                val boundCamera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, useCase)
                camera = boundCamera
                _zoom.value = ZoomRange(
                    min = boundCamera.cameraInfo.zoomState.value?.minZoomRatio ?: 1f,
                    max = boundCamera.cameraInfo.zoomState.value?.maxZoomRatio ?: 1f,
                    current = boundCamera.cameraInfo.zoomState.value?.zoomRatio ?: 1f,
                )
                boundCamera.cameraInfo.zoomState.observeForever(zoomObserver)
                boundRequest = request
                _boundMode.value = mode
            }
        }
    }

    /** Re-applies flash without rebuilding the session. */
    fun updateFlash(flash: FlashSetting) {
        imageCapture?.flashMode = flash.toCameraX()
    }

    fun setZoomRatio(ratio: Float) {
        val current = _zoom.value
        val target = ratio.coerceIn(current.min, current.max)
        camera?.cameraControl?.setZoomRatio(target)
    }

    fun zoomBy(factor: Float) {
        val current = _zoom.value.current
        setZoomRatio(current * factor)
    }

    fun focusAt(x: Float, y: Float, onResult: (Boolean) -> Unit = {}) {
        val control = camera?.cameraControl ?: return
        val point = previewView.meteringPointFactory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(
            point,
            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AWB,
        ).setAutoCancelDuration(3, TimeUnit.SECONDS).build()
        val future = control.startFocusAndMetering(action)
        future.addListener(
            { onResult(runCatching { future.get().isFocusSuccessful }.getOrDefault(false)) },
            mainExecutor,
        )
    }

    @SuppressLint("MissingPermission")
    suspend fun takePhoto(flash: FlashSetting): CapturePayload {
        val capture = imageCapture ?: error("La photo n'est pas disponible dans ce mode")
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
        onSaved: (Uri) -> Unit,
        onError: (String) -> Unit,
    ) {
        val capture = videoCapture ?: run {
            onError("La vidéo n'est pas disponible dans ce mode")
            return
        }
        if (recording != null) return

        val now = LocalDateTime.now().format(STAMP)
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "PRISME_VIDEO_$now.mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "${VIDEO_DIRECTORY}/")
        }
        val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val outputOptions = MediaStoreOutputOptions.Builder(context.contentResolver, collection)
            .setContentValues(values)
            .build()

        var pending = capture.output.prepareRecording(context, outputOptions)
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
                    recording = null
                    _recordingState.value = RecordingState()
                    if (event.hasError()) {
                        runCatching { context.contentResolver.delete(event.outputResults.outputUri, null, null) }
                        onError("Enregistrement interrompu (code ${event.error})")
                    } else {
                        onSaved(event.outputResults.outputUri)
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
        _boundMode.value = null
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
        val future = ProcessCameraProvider.getInstance(context)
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
        const val VIDEO_DIRECTORY = "Movies/Prisme"
        private val STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
    }
}

internal fun PhotoRatio.toCameraXAspectRatio(): Int = when (this) {
    PhotoRatio.FOUR_THREE, PhotoRatio.SQUARE -> AspectRatio.RATIO_4_3
    PhotoRatio.SIXTEEN_NINE -> AspectRatio.RATIO_16_9
}

private fun FlashSetting.toCameraX(): Int = when (this) {
    FlashSetting.AUTO -> ImageCapture.FLASH_MODE_AUTO
    FlashSetting.ON -> ImageCapture.FLASH_MODE_ON
    FlashSetting.OFF -> ImageCapture.FLASH_MODE_OFF
}
