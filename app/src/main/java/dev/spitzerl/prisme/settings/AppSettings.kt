package dev.spitzerl.prisme.settings

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class FlashSetting { AUTO, ON, OFF }

enum class TimerSetting(val seconds: Int) {
    OFF(0),
    THREE(3),
    TEN(10),
}

/** Portrait aspect ratios: width / height. */
enum class PhotoRatio(val width: Int, val height: Int) {
    FOUR_THREE(3, 4),
    SQUARE(1, 1),
    SIXTEEN_NINE(9, 16),

    /** Whole screen framing; the sensor is still captured at 4:3 and not cropped. */
    FULL(3, 4);

    val widthOverHeight: Float get() = width.toFloat() / height.toFloat()
}

enum class MetadataMode {
    /** Re-encodes the photo, bakes orientation and writes no EXIF at all. */
    STRICT,

    /** Keeps the camera JPEG untouched when no crop is needed; location remains opt-in. */
    EXPERT,
}

enum class VideoQuality { FHD, UHD }

/** Launcher name shown on the home screen. */
enum class AppNameOption { PRISM_CAMERA, CAMERA }

/** Launcher icon shown on the home screen. */
enum class AppIconOption { PRISM, CAMERA }

/** Range offered by the zoom wheel sensitivity slider; 1 is the default feel. */
val ZOOM_SENSITIVITY_RANGE = 0.5f..2f

/** Quick privacy level of a photo, cycled from the viewfinder. */
enum class PhotoPrivacy {
    /** Strict: no metadata at all, the photo is re-encoded. */
    ANONYMOUS,

    /** Expert without location: device metadata is kept. */
    DEVICE,

    /** Expert with location: device metadata and GPS coordinates are kept. */
    DEVICE_LOCATION;

    fun next(): PhotoPrivacy = entries[(ordinal + 1) % entries.size]
}

val AppSettings.photoPrivacy: PhotoPrivacy
    get() = when {
        metadataMode == MetadataMode.STRICT -> PhotoPrivacy.ANONYMOUS
        effectiveLocationEnabled -> PhotoPrivacy.DEVICE_LOCATION
        else -> PhotoPrivacy.DEVICE
    }

/**
 * Single source of truth for every user-facing preference. Defaults are the
 * privacy-preserving baseline: no location, no metadata, 4:3 framing like a
 * classic camera viewfinder.
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val gridEnabled: Boolean = true,
    val photoRatio: PhotoRatio = PhotoRatio.FOUR_THREE,
    val timer: TimerSetting = TimerSetting.OFF,
    val flash: FlashSetting = FlashSetting.AUTO,
    val shutterSound: Boolean = true,
    val videoQuality: VideoQuality = VideoQuality.FHD,
    val recordAudio: Boolean = true,
    val metadataMode: MetadataMode = MetadataMode.STRICT,
    val saveLocation: Boolean = false,
    val zoomAdaptiveScroll: Boolean = true,
    val zoomSensitivity: Float = 1f,
    val appName: AppNameOption = AppNameOption.PRISM_CAMERA,
    val appIcon: AppIconOption = AppIconOption.PRISM,
    val photoFolderUri: String? = null,
    val videoFolderUri: String? = null,
    val hdrEnabled: Boolean = false,
    val imageStabilization: Boolean = true,
    val mirrorSelfie: Boolean = false,
) {
    /** Location can only be attached in Expert mode; Strict always wins. */
    val effectiveLocationEnabled: Boolean
        get() = metadataMode == MetadataMode.EXPERT && saveLocation

    /** Keeping the camera's original JPEG bytes is only allowed in Expert mode. */
    val keepsSourceMetadata: Boolean
        get() = metadataMode == MetadataMode.EXPERT
}
