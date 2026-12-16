package dev.spitzerl.prisme.core

import android.content.Context
import dev.spitzerl.prisme.data.MediaStorePhotoStore
import dev.spitzerl.prisme.data.PhotoStore
import dev.spitzerl.prisme.privacy.AndroidLocationSource
import dev.spitzerl.prisme.privacy.LocationSource
import dev.spitzerl.prisme.privacy.PhotoProcessor
import dev.spitzerl.prisme.settings.DataStoreSettingsRepository
import dev.spitzerl.prisme.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual dependency graph: small, explicit and easy to replace in tests. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val settingsRepository: SettingsRepository = DataStoreSettingsRepository(appContext)
    val photoStore: PhotoStore = MediaStorePhotoStore(appContext)
    val locationSource: LocationSource = AndroidLocationSource(appContext)
    val photoProcessor: PhotoProcessor = PhotoProcessor(appContext)

    /** Outlives the camera screen so photo processing finishes after capture. */
    val processingScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
