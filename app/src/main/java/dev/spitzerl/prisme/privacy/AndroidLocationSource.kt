package dev.spitzerl.prisme.privacy

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Resolves one location for a single photo. It prefers a recent last-known fix
 * and otherwise requests a single fresh fix with a short timeout. Prisme never
 * registers a continuous listener and never keeps a location history.
 */
class AndroidLocationSource(context: Context) : LocationSource {
    private val appContext = context.applicationContext

    override suspend fun current(): GeoPoint? {
        val fine = ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) return null

        val manager = appContext.getSystemService(LocationManager::class.java) ?: return null
        val lastKnown = lastKnown(manager, fine)?.let { it to it.time }
        val now = System.currentTimeMillis()
        if (lastKnown != null && now - lastKnown.second <= RECENT_FIX_MILLIS) {
            return lastKnown.first.toGeoPoint()
        }

        val providers = buildList {
            if (fine && manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) add(LocationManager.GPS_PROVIDER)
            if (manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) add(LocationManager.NETWORK_PROVIDER)
        }
        for (provider in providers) {
            val fresh = withTimeoutOrNull(SINGLE_FIX_TIMEOUT_MILLIS) {
                requestSingleFix(manager, provider)
            }
            if (fresh != null) return fresh.toGeoPoint()
        }
        return lastKnown?.first?.toGeoPoint()
    }

    @SuppressLint("MissingPermission")
    private fun lastKnown(manager: LocationManager, fine: Boolean): Location? {
        val providers = buildList {
            if (fine) add(LocationManager.GPS_PROVIDER)
            if (fine || ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                add(LocationManager.NETWORK_PROVIDER)
            }
            add(LocationManager.PASSIVE_PROVIDER)
        }
        return providers
            .asSequence()
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(manager: LocationManager, provider: String): Location? =
        suspendCancellableCoroutine { continuation ->
            val cancelSignal = CancellationSignal()
            continuation.invokeOnCancellation { cancelSignal.cancel() }
            try {
                manager.getCurrentLocation(
                    provider,
                    cancelSignal,
                    ContextCompat.getMainExecutor(appContext),
                ) { location ->
                    if (continuation.isActive) continuation.resume(location)
                }
            } catch (_: SecurityException) {
                if (continuation.isActive) continuation.resume(null)
            } catch (_: IllegalArgumentException) {
                if (continuation.isActive) continuation.resume(null)
            }
        }

    private fun Location.toGeoPoint() = GeoPoint(latitude, longitude)

    companion object {
        private const val RECENT_FIX_MILLIS = 10 * 60 * 1000L
        private const val SINGLE_FIX_TIMEOUT_MILLIS = 2_500L
    }
}
