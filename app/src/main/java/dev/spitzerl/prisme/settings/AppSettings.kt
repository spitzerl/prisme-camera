package dev.spitzerl.prisme.settings

import dev.spitzerl.prisme.imaging.FilterId

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class FlashSetting { AUTO, ON, OFF }

enum class TimerSetting(val seconds: Int) {
    OFF(0),
    THREE(3),
    TEN(10),
}

enum class MetadataMode {
    /** Re-encodes the photo, bakes orientation and writes no EXIF at all. */
    STRICT,

    /** Keeps the camera JPEG untouched when no filter is applied; location remains opt-in. */
    EXPERT,
}

enum class VideoQuality { FHD, UHD }

/**
 * Single source of truth for every user-facing preference. Defaults are the
 * privacy-preserving baseline: no location, no metadata, no sound surprises.
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val gridEnabled: Boolean = true,
    val timer: TimerSetting = TimerSetting.OFF,
    val flash: FlashSetting = FlashSetting.AUTO,
    val defaultFilter: FilterId = FilterId.NONE,
    val defaultFilterIntensity: Float = 1f,
    val shutterSound: Boolean = true,
    val videoQuality: VideoQuality = VideoQuality.FHD,
    val recordAudio: Boolean = true,
    val metadataMode: MetadataMode = MetadataMode.STRICT,
    val saveLocation: Boolean = false,
) {
    /** Location can only be attached in Expert mode; Strict always wins. */
    val effectiveLocationEnabled: Boolean
        get() = metadataMode == MetadataMode.EXPERT && saveLocation

    /** Keeping the camera's original JPEG bytes is only allowed in Expert mode. */
    val keepsSourceMetadata: Boolean
        get() = metadataMode == MetadataMode.EXPERT
}
