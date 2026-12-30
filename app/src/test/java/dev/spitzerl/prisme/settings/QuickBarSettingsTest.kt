package dev.spitzerl.prisme.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickBarSettingsTest {

    @Test
    fun defaultOrdersMatchTheOriginalTopBarForEachMode() {
        val settings = AppSettings()
        assertEquals(
            listOf(
                QuickBarButton.RATIO,
                QuickBarButton.FLASH,
                QuickBarButton.TIMER,
                QuickBarButton.HDR,
                QuickBarButton.PRIVACY,
            ),
            settings.quickBarPhotoButtons,
        )
        assertEquals(
            listOf(QuickBarButton.AUDIO, QuickBarButton.QUALITY),
            settings.quickBarVideoButtons,
        )
        assertFalse(QuickBarButton.STABILIZATION in settings.quickBarPhotoButtons)
        assertFalse(QuickBarButton.STABILIZATION in settings.quickBarVideoButtons)
    }

    @Test
    fun encodeThenDecodePreservesCustomOrderAndEmptyList() {
        val photo = listOf(QuickBarButton.HDR, QuickBarButton.RATIO, QuickBarButton.PRIVACY)
        assertEquals(
            photo,
            decodeQuickBarButtons(encodeQuickBarButtons(photo), DEFAULT_PHOTO_QUICK_BAR_BUTTONS) { it.photo },
        )
        assertEquals(
            emptyList<QuickBarButton>(),
            decodeQuickBarButtons(encodeQuickBarButtons(emptyList()), DEFAULT_VIDEO_QUICK_BAR_BUTTONS) { it.video },
        )
    }

    @Test
    fun decodeFallsBackToDefaultWhenMissingAndSanitizesStoredValue() {
        assertEquals(
            DEFAULT_PHOTO_QUICK_BAR_BUTTONS,
            decodeQuickBarButtons(null, DEFAULT_PHOTO_QUICK_BAR_BUTTONS) { it.photo },
        )
        assertEquals(
            listOf(QuickBarButton.FLASH, QuickBarButton.HDR),
            decodeQuickBarButtons("FLASH,UNKNOWN,AUDIO,FLASH,HDR, ", DEFAULT_PHOTO_QUICK_BAR_BUTTONS) { it.photo },
        )
    }

    @Test
    fun movedReordersAndIgnoresOutOfBounds() {
        val list = listOf("a", "b", "c", "d")
        assertEquals(listOf("b", "c", "a", "d"), list.moved(0, 2))
        assertEquals(listOf("a", "d", "b", "c"), list.moved(3, 1))
        assertEquals(list, list.moved(1, 1))
        assertEquals(list, list.moved(-1, 2))
        assertEquals(list, list.moved(0, 10))
    }

    @Test
    fun buttonsOnlyApplyToTheirCaptureMode() {
        assertTrue(QuickBarButton.RATIO.appliesTo(isVideo = false))
        assertTrue(QuickBarButton.PRIVACY.appliesTo(isVideo = false))
        assertFalse(QuickBarButton.RATIO.appliesTo(isVideo = true))
        assertTrue(QuickBarButton.AUDIO.appliesTo(isVideo = true))
        assertTrue(QuickBarButton.QUALITY.appliesTo(isVideo = true))
        assertFalse(QuickBarButton.QUALITY.appliesTo(isVideo = false))
        assertTrue(QuickBarButton.STABILIZATION.appliesTo(isVideo = false))
        assertTrue(QuickBarButton.STABILIZATION.appliesTo(isVideo = true))
    }
}
