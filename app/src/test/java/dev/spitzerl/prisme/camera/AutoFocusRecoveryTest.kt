package dev.spitzerl.prisme.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoFocusRecoveryTest {
    private val decider = AutoFocusRecovery.Decider(
        macroPhysicalIds = setOf("2"),
        mainPhysicalId = "0",
    )

    @Test
    fun staleOneShotFocusLockIsReleased() {
        val action = decider.onCapture(
            activePhysicalId = "0",
            zoomRatio = 1f,
            afMode = AutoFocusRecovery.AF_MODE_AUTO,
            afState = AutoFocusRecovery.AF_STATE_NOT_FOCUSED_LOCKED,
            focusLockActive = false,
            nowMillis = 1_000L,
        )

        assertEquals(AutoFocusRecovery.Action.RELEASE_LOCK, action)
    }

    @Test
    fun focusLockDuringUserTapIsNotTreatedAsStale() {
        val action = decider.onCapture(
            activePhysicalId = "0",
            zoomRatio = 1f,
            afMode = AutoFocusRecovery.AF_MODE_AUTO,
            afState = AutoFocusRecovery.AF_STATE_NOT_FOCUSED_LOCKED,
            focusLockActive = true,
            nowMillis = 1_000L,
        )

        assertEquals(AutoFocusRecovery.Action.NONE, action)
    }

    @Test
    fun stuckMacroLensIsRefocusedAfterGracePeriod() {
        val first = decider.onCapture(
            activePhysicalId = "2",
            zoomRatio = 1f,
            afMode = AutoFocusRecovery.AF_MODE_CONTINUOUS_PICTURE,
            afState = AutoFocusRecovery.AF_STATE_PASSIVE_UNFOCUSED,
            focusLockActive = false,
            nowMillis = 1_000L,
        )
        assertEquals(AutoFocusRecovery.Action.NONE, first)

        val second = decider.onCapture(
            activePhysicalId = "2",
            zoomRatio = 1f,
            afMode = AutoFocusRecovery.AF_MODE_CONTINUOUS_PICTURE,
            afState = AutoFocusRecovery.AF_STATE_PASSIVE_UNFOCUSED,
            focusLockActive = false,
            nowMillis = 1_000L + AutoFocusRecovery.UNFOCUSED_GRACE_MILLIS,
        )
        assertEquals(AutoFocusRecovery.Action.REFOCUS, second)
    }

    @Test
    fun refocusIsRateLimited() {
        val start = 1_000L
        fun feed(now: Long) = decider.onCapture(
            activePhysicalId = "2",
            zoomRatio = 1f,
            afMode = AutoFocusRecovery.AF_MODE_CONTINUOUS_PICTURE,
            afState = AutoFocusRecovery.AF_STATE_INACTIVE,
            focusLockActive = false,
            nowMillis = now,
        )
        feed(start)
        assertEquals(
            AutoFocusRecovery.Action.REFOCUS,
            feed(start + AutoFocusRecovery.UNFOCUSED_GRACE_MILLIS),
        )
        feed(start + AutoFocusRecovery.UNFOCUSED_GRACE_MILLIS + 10L)
        assertEquals(
            AutoFocusRecovery.Action.NONE,
            feed(start + AutoFocusRecovery.UNFOCUSED_GRACE_MILLIS + 15L),
        )
        assertTrue(
            AutoFocusRecovery.REFOCUS_COOLDOWN_MILLIS > AutoFocusRecovery.UNFOCUSED_GRACE_MILLIS,
        )
    }


    @Test
    fun normalFocusScanIsNotInterrupted() {
        val first = decider.onCapture(
            activePhysicalId = "2",
            zoomRatio = 1f,
            afMode = AutoFocusRecovery.AF_MODE_CONTINUOUS_PICTURE,
            afState = AutoFocusRecovery.AF_STATE_PASSIVE_SCAN,
            focusLockActive = false,
            nowMillis = 1_000L,
        )
        val stillScanning = decider.onCapture(
            activePhysicalId = "2",
            zoomRatio = 1f,
            afMode = AutoFocusRecovery.AF_MODE_CONTINUOUS_PICTURE,
            afState = AutoFocusRecovery.AF_STATE_PASSIVE_SCAN,
            focusLockActive = false,
            nowMillis = 2_500L,
        )

        assertEquals(AutoFocusRecovery.Action.NONE, first)
        assertEquals(AutoFocusRecovery.Action.NONE, stillScanning)
    }

    @Test
    fun endlesslyHuntingMacroLensIsRefocused() {
        val start = 1_000L
        fun feed(now: Long) = decider.onCapture(
            activePhysicalId = "2",
            zoomRatio = 1f,
            afMode = AutoFocusRecovery.AF_MODE_CONTINUOUS_PICTURE,
            afState = AutoFocusRecovery.AF_STATE_PASSIVE_SCAN,
            focusLockActive = false,
            nowMillis = now,
        )
        feed(start)
        assertEquals(
            AutoFocusRecovery.Action.REFOCUS,
            feed(start + AutoFocusRecovery.SCAN_GRACE_MILLIS),
        )
    }

    @Test
    fun ultrawideChosenAtHalfZoomIsNotTreatedAsMacro() {
        val first = decider.onCapture(
            activePhysicalId = "2",
            zoomRatio = 0.5f,
            afMode = AutoFocusRecovery.AF_MODE_CONTINUOUS_PICTURE,
            afState = AutoFocusRecovery.AF_STATE_PASSIVE_UNFOCUSED,
            focusLockActive = false,
            nowMillis = 1_000L,
        )
        val second = decider.onCapture(
            activePhysicalId = "2",
            zoomRatio = 0.5f,
            afMode = AutoFocusRecovery.AF_MODE_CONTINUOUS_PICTURE,
            afState = AutoFocusRecovery.AF_STATE_PASSIVE_UNFOCUSED,
            focusLockActive = false,
            nowMillis = 5_000L,
        )

        assertEquals(AutoFocusRecovery.Action.NONE, first)
        assertEquals(AutoFocusRecovery.Action.NONE, second)
    }

    @Test
    fun focusedMacroShotIsLeftAlone() {
        val action = decider.onCapture(
            activePhysicalId = "2",
            zoomRatio = 1f,
            afMode = AutoFocusRecovery.AF_MODE_CONTINUOUS_PICTURE,
            afState = 2, // PASSIVE_FOCUSED
            focusLockActive = false,
            nowMillis = 5_000L,
        )

        assertEquals(AutoFocusRecovery.Action.NONE, action)
    }
}
