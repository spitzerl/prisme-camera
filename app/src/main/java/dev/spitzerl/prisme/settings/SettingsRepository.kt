package dev.spitzerl.prisme.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import java.io.IOException

private val Context.prismeDataStore: DataStore<Preferences> by preferencesDataStore(name = "prisme_settings")

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun update(transform: (AppSettings) -> AppSettings)
    suspend fun reset()

    /** Last known settings, readable synchronously for the first frame. */
    fun peek(): AppSettings
}

class DataStoreSettingsRepository(context: Context) : SettingsRepository {
    private val appContext = context.applicationContext
    private val dataStore = appContext.prismeDataStore
    private val snapshot: SharedPreferences =
        appContext.getSharedPreferences("prisme_settings_snapshot", Context.MODE_PRIVATE)

    override val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map(::toSettings)

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        var updated: AppSettings? = null
        dataStore.edit { preferences ->
            val current = toSettings(preferences)
            val next = transform(current)
            updated = next
            preferences[Keys.THEME] = next.themeMode.name
            preferences[Keys.DYNAMIC_COLOR] = next.dynamicColor
            preferences[Keys.GRID] = next.gridEnabled
            preferences[Keys.PHOTO_RATIO] = next.photoRatio.name
            preferences[Keys.TIMER] = next.timer.name
            preferences[Keys.FLASH] = next.flash.name
            preferences[Keys.SHUTTER_SOUND] = next.shutterSound
            preferences[Keys.VIDEO_QUALITY] = next.videoQuality.name
            preferences[Keys.RECORD_AUDIO] = next.recordAudio
            preferences[Keys.METADATA_MODE] = next.metadataMode.name
            preferences[Keys.SAVE_LOCATION] = next.saveLocation
            preferences[Keys.ZOOM_ADAPTIVE] = next.zoomAdaptiveScroll
            preferences[Keys.ZOOM_SENSITIVITY] = next.zoomSensitivity
            preferences[Keys.APP_NAME] = next.appName.name
            preferences[Keys.APP_ICON] = next.appIcon.name
            next.photoFolderUri?.let { preferences[Keys.PHOTO_FOLDER] = it } ?: preferences.remove(Keys.PHOTO_FOLDER)
            next.videoFolderUri?.let { preferences[Keys.VIDEO_FOLDER] = it } ?: preferences.remove(Keys.VIDEO_FOLDER)
            preferences[Keys.HDR] = next.hdrEnabled
            preferences[Keys.STABILIZATION] = next.imageStabilization
            preferences[Keys.MIRROR_SELFIE] = next.mirrorSelfie
            preferences[Keys.QUICK_BAR_PHOTO] = encodeQuickBarButtons(next.quickBarPhotoButtons)
            preferences[Keys.QUICK_BAR_VIDEO] = encodeQuickBarButtons(next.quickBarVideoButtons)
        }
        updated?.let(::writeSnapshot)
    }

    override suspend fun reset() {
        dataStore.edit { it.clear() }
        writeSnapshot(AppSettings())
    }

    override fun peek(): AppSettings {
        if (!snapshot.getBoolean("seeded", false)) {
            val loaded = runBlocking { settings.first() }
            writeSnapshot(loaded)
            return loaded
        }
        return readSnapshot()
    }

    private fun writeSnapshot(settings: AppSettings) {
        snapshot.edit()
            .putBoolean("seeded", true)
            .putString("theme_mode", settings.themeMode.name)
            .putBoolean("dynamic_color", settings.dynamicColor)
            .putBoolean("grid_enabled", settings.gridEnabled)
            .putString("photo_ratio", settings.photoRatio.name)
            .putString("timer", settings.timer.name)
            .putString("flash", settings.flash.name)
            .putBoolean("shutter_sound", settings.shutterSound)
            .putString("video_quality", settings.videoQuality.name)
            .putBoolean("record_audio", settings.recordAudio)
            .putString("metadata_mode", settings.metadataMode.name)
            .putBoolean("save_location", settings.saveLocation)
            .putBoolean("zoom_adaptive_scroll", settings.zoomAdaptiveScroll)
            .putFloat("zoom_sensitivity", settings.zoomSensitivity)
            .putString("app_name", settings.appName.name)
            .putString("app_icon", settings.appIcon.name)
            .putString("photo_folder_uri", settings.photoFolderUri)
            .putString("video_folder_uri", settings.videoFolderUri)
            .putBoolean("hdr_enabled", settings.hdrEnabled)
            .putBoolean("image_stabilization", settings.imageStabilization)
            .putBoolean("mirror_selfie", settings.mirrorSelfie)
            .putString("quick_bar_photo_buttons", encodeQuickBarButtons(settings.quickBarPhotoButtons))
            .putString("quick_bar_video_buttons", encodeQuickBarButtons(settings.quickBarVideoButtons))
            .apply()
    }

    private fun readSnapshot(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            themeMode = snapshot.getString("theme_mode", null).enumOrDefault(defaults.themeMode),
            dynamicColor = snapshot.getBoolean("dynamic_color", defaults.dynamicColor),
            gridEnabled = snapshot.getBoolean("grid_enabled", defaults.gridEnabled),
            photoRatio = snapshot.getString("photo_ratio", null).enumOrDefault(defaults.photoRatio),
            timer = snapshot.getString("timer", null).enumOrDefault(defaults.timer),
            flash = snapshot.getString("flash", null).enumOrDefault(defaults.flash),
            shutterSound = snapshot.getBoolean("shutter_sound", defaults.shutterSound),
            videoQuality = snapshot.getString("video_quality", null).enumOrDefault(defaults.videoQuality),
            recordAudio = snapshot.getBoolean("record_audio", defaults.recordAudio),
            metadataMode = snapshot.getString("metadata_mode", null).enumOrDefault(defaults.metadataMode),
            saveLocation = snapshot.getBoolean("save_location", defaults.saveLocation),
            zoomAdaptiveScroll = snapshot.getBoolean("zoom_adaptive_scroll", defaults.zoomAdaptiveScroll),
            zoomSensitivity = snapshot.getFloat("zoom_sensitivity", defaults.zoomSensitivity),
            appName = snapshot.getString("app_name", null).enumOrDefault(defaults.appName),
            appIcon = snapshot.getString("app_icon", null).enumOrDefault(defaults.appIcon),
            photoFolderUri = snapshot.getString("photo_folder_uri", null),
            videoFolderUri = snapshot.getString("video_folder_uri", null),
            hdrEnabled = snapshot.getBoolean("hdr_enabled", defaults.hdrEnabled),
            imageStabilization = snapshot.getBoolean("image_stabilization", defaults.imageStabilization),
            mirrorSelfie = snapshot.getBoolean("mirror_selfie", defaults.mirrorSelfie),
            quickBarPhotoButtons = decodeQuickBarButtons(
                snapshot.getString("quick_bar_photo_buttons", null),
                defaults.quickBarPhotoButtons,
            ) { it.photo },
            quickBarVideoButtons = decodeQuickBarButtons(
                snapshot.getString("quick_bar_video_buttons", null),
                defaults.quickBarVideoButtons,
            ) { it.video },
        ).let { loaded ->
            if (loaded.metadataMode == MetadataMode.STRICT) loaded.copy(saveLocation = false) else loaded
        }
    }

    private fun toSettings(preferences: Preferences): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            themeMode = preferences[Keys.THEME].enumOrDefault(defaults.themeMode),
            dynamicColor = preferences[Keys.DYNAMIC_COLOR] ?: defaults.dynamicColor,
            gridEnabled = preferences[Keys.GRID] ?: defaults.gridEnabled,
            photoRatio = preferences[Keys.PHOTO_RATIO].enumOrDefault(defaults.photoRatio),
            timer = preferences[Keys.TIMER].enumOrDefault(defaults.timer),
            flash = preferences[Keys.FLASH].enumOrDefault(defaults.flash),
            shutterSound = preferences[Keys.SHUTTER_SOUND] ?: defaults.shutterSound,
            videoQuality = preferences[Keys.VIDEO_QUALITY].enumOrDefault(defaults.videoQuality),
            recordAudio = preferences[Keys.RECORD_AUDIO] ?: defaults.recordAudio,
            metadataMode = preferences[Keys.METADATA_MODE].enumOrDefault(defaults.metadataMode),
            saveLocation = preferences[Keys.SAVE_LOCATION] ?: defaults.saveLocation,
            zoomAdaptiveScroll = preferences[Keys.ZOOM_ADAPTIVE] ?: defaults.zoomAdaptiveScroll,
            zoomSensitivity = (preferences[Keys.ZOOM_SENSITIVITY] ?: defaults.zoomSensitivity)
                .coerceIn(ZOOM_SENSITIVITY_RANGE),
            appName = preferences[Keys.APP_NAME].enumOrDefault(defaults.appName),
            appIcon = preferences[Keys.APP_ICON].enumOrDefault(defaults.appIcon),
            photoFolderUri = preferences[Keys.PHOTO_FOLDER],
            videoFolderUri = preferences[Keys.VIDEO_FOLDER],
            hdrEnabled = preferences[Keys.HDR] ?: defaults.hdrEnabled,
            imageStabilization = preferences[Keys.STABILIZATION] ?: defaults.imageStabilization,
            mirrorSelfie = preferences[Keys.MIRROR_SELFIE] ?: defaults.mirrorSelfie,
            quickBarPhotoButtons = decodeQuickBarButtons(
                preferences[Keys.QUICK_BAR_PHOTO],
                defaults.quickBarPhotoButtons,
            ) { it.photo },
            quickBarVideoButtons = decodeQuickBarButtons(
                preferences[Keys.QUICK_BAR_VIDEO],
                defaults.quickBarVideoButtons,
            ) { it.video },
        ).let { loaded ->
            // Never allow a stored inconsistent state to leak location.
            if (loaded.metadataMode == MetadataMode.STRICT) loaded.copy(saveLocation = false) else loaded
        }
    }

    private inline fun <reified T : Enum<T>> String?.enumOrDefault(default: T): T =
        this?.let { stored -> enumValues<T>().firstOrNull { it.name == stored } } ?: default

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val GRID = booleanPreferencesKey("grid_enabled")
        val PHOTO_RATIO = stringPreferencesKey("photo_ratio")
        val TIMER = stringPreferencesKey("timer")
        val FLASH = stringPreferencesKey("flash")
        val SHUTTER_SOUND = booleanPreferencesKey("shutter_sound")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val RECORD_AUDIO = booleanPreferencesKey("record_audio")
        val METADATA_MODE = stringPreferencesKey("metadata_mode")
        val SAVE_LOCATION = booleanPreferencesKey("save_location")
        val ZOOM_ADAPTIVE = booleanPreferencesKey("zoom_adaptive_scroll")
        val ZOOM_SENSITIVITY = floatPreferencesKey("zoom_sensitivity")
        val APP_NAME = stringPreferencesKey("app_name")
        val APP_ICON = stringPreferencesKey("app_icon")
        val PHOTO_FOLDER = stringPreferencesKey("photo_folder_uri")
        val VIDEO_FOLDER = stringPreferencesKey("video_folder_uri")
        val HDR = booleanPreferencesKey("hdr_enabled")
        val STABILIZATION = booleanPreferencesKey("image_stabilization")
        val MIRROR_SELFIE = booleanPreferencesKey("mirror_selfie")
        val QUICK_BAR_PHOTO = stringPreferencesKey("quick_bar_photo_buttons")
        val QUICK_BAR_VIDEO = stringPreferencesKey("quick_bar_video_buttons")
    }
}
