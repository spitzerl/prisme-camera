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

/** Privacy level of a photo, chosen from the viewfinder or settings. */
enum class PhotoPrivacy {
    /** Strict: no metadata at all, the photo is re-encoded. */
    ANONYMOUS,

    /** Expert without location: device metadata is kept. */
    DEVICE,

    /** Expert with location: device metadata and GPS coordinates are kept. */
    DEVICE_LOCATION;

    fun next(): PhotoPrivacy = entries[(ordinal + 1) % entries.size]
}

/** Buttons that can be shown in the camera top quick-access bar. */
enum class QuickBarButton(val photo: Boolean, val video: Boolean) {
    RATIO(photo = true, video = false),
    FLASH(photo = true, video = false),
    TIMER(photo = true, video = false),
    HDR(photo = true, video = false),
    PRIVACY(photo = true, video = false),
    STABILIZATION(photo = true, video = true),
    AUDIO(photo = false, video = true),
    QUALITY(photo = false, video = true);

    fun appliesTo(isVideo: Boolean): Boolean = if (isVideo) video else photo
}

val DEFAULT_PHOTO_QUICK_BAR_BUTTONS: List<QuickBarButton> = listOf(
    QuickBarButton.RATIO,
    QuickBarButton.FLASH,
    QuickBarButton.TIMER,
    QuickBarButton.HDR,
    QuickBarButton.PRIVACY,
)

val DEFAULT_VIDEO_QUICK_BAR_BUTTONS: List<QuickBarButton> = listOf(
    QuickBarButton.AUDIO,
    QuickBarButton.QUALITY,
)

fun encodeQuickBarButtons(buttons: List<QuickBarButton>): String =
    buttons.joinToString(",") { it.name }

/**
 * Unknown, duplicated or mode-mismatched names are dropped; a null value falls
 * back to the default order for that mode.
 */
fun decodeQuickBarButtons(
    raw: String?,
    default: List<QuickBarButton>,
    allowed: (QuickBarButton) -> Boolean,
): List<QuickBarButton> {
    if (raw == null) return default
    val seen = mutableSetOf<QuickBarButton>()
    return raw.split(',')
        .mapNotNull { name -> QuickBarButton.entries.firstOrNull { it.name == name.trim() } }
        .filter { allowed(it) && seen.add(it) }
}

/** Returns a copy where the item at [from] is moved to [to], keeping the other items in order. */
fun <T> List<T>.moved(from: Int, to: Int): List<T> {
    if (from == to || from !in indices || to !in indices) return this
    return toMutableList().apply { add(to, removeAt(from)) }
}

val AppSettings.photoPrivacy: PhotoPrivacy
    get() = when {
        metadataMode == MetadataMode.STRICT -> PhotoPrivacy.ANONYMOUS
        effectiveLocationEnabled -> PhotoPrivacy.DEVICE_LOCATION
        else -> PhotoPrivacy.DEVICE
    }

/** Maps a privacy choice back to the stored metadata mode. */
val PhotoPrivacy.metadataMode: MetadataMode
    get() = if (this == PhotoPrivacy.ANONYMOUS) MetadataMode.STRICT else MetadataMode.EXPERT

/** Whether the choice attaches GPS coordinates to photos. */
val PhotoPrivacy.usesLocation: Boolean
    get() = this == PhotoPrivacy.DEVICE_LOCATION

/** Applies a complete privacy choice, forcing location off for Strict and Expert. */
fun AppSettings.withPhotoPrivacy(privacy: PhotoPrivacy): AppSettings = copy(
    metadataMode = privacy.metadataMode,
    saveLocation = privacy.usesLocation,
)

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
    val quickBarPhotoButtons: List<QuickBarButton> = DEFAULT_PHOTO_QUICK_BAR_BUTTONS,
    val quickBarVideoButtons: List<QuickBarButton> = DEFAULT_VIDEO_QUICK_BAR_BUTTONS,
) {
    /** Location can only be attached in Expert mode; Strict always wins. */
    val effectiveLocationEnabled: Boolean
        get() = metadataMode == MetadataMode.EXPERT && saveLocation

    /** Keeping the camera's original JPEG bytes is only allowed in Expert mode. */
    val keepsSourceMetadata: Boolean
        get() = metadataMode == MetadataMode.EXPERT
}
