package dev.spitzerl.prisme.privacy

data class GeoPoint(val latitude: Double, val longitude: Double)

interface LocationSource {
    /**
     * Returns a position for a single geotagged photo, or null when disabled,
     * unavailable or timed out. Implementations must never track continuously.
     */
    suspend fun current(): GeoPoint?
}
