package dev.spitzerl.prisme.settings

import android.content.Context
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
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.prismeDataStore: DataStore<Preferences> by preferencesDataStore(name = "prisme_settings")

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun update(transform: (AppSettings) -> AppSettings)
    suspend fun reset()
}

class DataStoreSettingsRepository(context: Context) : SettingsRepository {
    private val dataStore = context.applicationContext.prismeDataStore

    override val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map(::toSettings)

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        dataStore.edit { preferences ->
            val current = toSettings(preferences)
            val next = transform(current)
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
        }
    }

    override suspend fun reset() {
        dataStore.edit { it.clear() }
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
    }
}
