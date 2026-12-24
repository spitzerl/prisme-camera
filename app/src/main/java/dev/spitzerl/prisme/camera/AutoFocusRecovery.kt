package dev.spitzerl.prisme.camera

/**
 * Watches Camera2 focus metadata and decides when the app should nudge the
 * camera back to continuous autofocus. On devices with a macro-capable
 * ultrawide lens, the logical camera
 * switches to the ultrawide lens for close-up macro shots; when the subject
 * moves away, a focused lock or a stuck macro lens can leave the preview
 * blurry until another focus scan is triggered.
 */
internal object AutoFocusRecovery {
    enum class Action { NONE, RELEASE_LOCK, REFOCUS }

    // Values from android.hardware.camera2.CameraMetadata.
    const val AF_MODE_AUTO = 1
    const val AF_MODE_MACRO = 2
    const val AF_MODE_CONTINUOUS_VIDEO = 3
    const val AF_MODE_CONTINUOUS_PICTURE = 4

    const val AF_STATE_INACTIVE = 0
    const val AF_STATE_PASSIVE_SCAN = 1
    const val AF_STATE_ACTIVE_SCAN = 3
    const val AF_STATE_NOT_FOCUSED_LOCKED = 5
    const val AF_STATE_PASSIVE_UNFOCUSED = 6

    /** Below this zoom the ultrawide lens was chosen on purpose (0,5x), not for macro. */
    const val MACRO_MIN_ZOOM_RATIO = 0.98f

    const val UNFOCUSED_GRACE_MILLIS = 700L
    const val SCAN_GRACE_MILLIS = 2_000L
    const val REFOCUS_COOLDOWN_MILLIS = 2_500L
    const val RELEASE_COOLDOWN_MILLIS = 1_200L

    class Decider(
        private val macroPhysicalIds: Set<String>,
        private val mainPhysicalId: String?,
    ) {
        private var stuckSince: Long? = null
        private var lastRefocusMillis: Long? = null
        private var lastReleaseMillis: Long? = null

        fun onCapture(
            activePhysicalId: String?,
            zoomRatio: Float?,
            afMode: Int?,
            afState: Int?,
            focusLockActive: Boolean,
            nowMillis: Long,
        ): Action {
            // CameraX normally restores continuous AF when the tap-to-focus action
            // finishes. If the camera is still in a one-shot mode outside our own
            // focus window, cancel the stale lock.
            if (!focusLockActive && (afMode == AF_MODE_AUTO || afMode == AF_MODE_MACRO)) {
                stuckSince = null
                val last = lastReleaseMillis
                if (last != null && nowMillis - last < RELEASE_COOLDOWN_MILLIS) return Action.NONE
                lastReleaseMillis = nowMillis
                return Action.RELEASE_LOCK
            }

            val macroLensActive = activePhysicalId != null &&
                activePhysicalId in macroPhysicalIds &&
                activePhysicalId != mainPhysicalId &&
                (zoomRatio == null || zoomRatio >= MACRO_MIN_ZOOM_RATIO)
            if (!macroLensActive || focusLockActive) {
                stuckSince = null
                return Action.NONE
            }

            val continuousMode = afMode == AF_MODE_CONTINUOUS_PICTURE || afMode == AF_MODE_CONTINUOUS_VIDEO
            val stuckUnfocused = afState == AF_STATE_PASSIVE_UNFOCUSED ||
                afState == AF_STATE_NOT_FOCUSED_LOCKED
            val stuckInactive = afState == AF_STATE_INACTIVE && continuousMode
            val stuckScanning = afState == AF_STATE_PASSIVE_SCAN || afState == AF_STATE_ACTIVE_SCAN
            if (!stuckUnfocused && !stuckInactive && !stuckScanning) {
                stuckSince = null
                return Action.NONE
            }

            val since = stuckSince ?: nowMillis.also { stuckSince = it }
            val grace = if (stuckScanning) SCAN_GRACE_MILLIS else UNFOCUSED_GRACE_MILLIS
            if (nowMillis - since < grace) return Action.NONE
            val last = lastRefocusMillis
            if (last != null && nowMillis - last < REFOCUS_COOLDOWN_MILLIS) return Action.NONE
            lastRefocusMillis = nowMillis
            stuckSince = null
            return Action.REFOCUS
        }
    }
}
