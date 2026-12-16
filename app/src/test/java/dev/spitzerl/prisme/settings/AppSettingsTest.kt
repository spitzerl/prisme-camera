package dev.spitzerl.prisme.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSettingsTest {

    @Test
    fun defaultsArePrivacyPreservingAndUseFourThreeFraming() {
        val settings = AppSettings()
        assertEquals(MetadataMode.STRICT, settings.metadataMode)
        assertFalse(settings.saveLocation)
        assertFalse(settings.effectiveLocationEnabled)
        assertFalse(settings.keepsSourceMetadata)
        assertEquals(PhotoRatio.FOUR_THREE, settings.photoRatio)
        assertTrue(settings.gridEnabled)
        assertTrue(settings.shutterSound)
        assertFalse(settings.mirrorSelfie)
    }

    @Test
    fun strictModeAlwaysDisablesLocationEvenIfStoredFlagIsTrue() {
        val settings = AppSettings(metadataMode = MetadataMode.STRICT, saveLocation = true)
        assertFalse(settings.effectiveLocationEnabled)
        assertFalse(settings.keepsSourceMetadata)
    }

    @Test
    fun expertModeWithoutLocationKeepsSourceButNeverAttachesGps() {
        val settings = AppSettings(metadataMode = MetadataMode.EXPERT, saveLocation = false)
        assertTrue(settings.keepsSourceMetadata)
        assertFalse(settings.effectiveLocationEnabled)
    }

    @Test
    fun expertModeWithLocationOptInEnablesBoth() {
        val settings = AppSettings(metadataMode = MetadataMode.EXPERT, saveLocation = true)
        assertTrue(settings.keepsSourceMetadata)
        assertTrue(settings.effectiveLocationEnabled)
    }

    @Test
    fun timerSecondsMatchLabels() {
        assertEquals(0, TimerSetting.OFF.seconds)
        assertEquals(3, TimerSetting.THREE.seconds)
        assertEquals(10, TimerSetting.TEN.seconds)
    }

    @Test
    fun portraitPhotoRatiosMatchTheirWidthOverHeight() {
        assertEquals(0.75f, PhotoRatio.FOUR_THREE.widthOverHeight, 0.0001f)
        assertEquals(1f, PhotoRatio.SQUARE.widthOverHeight, 0.0001f)
        assertEquals(0.5625f, PhotoRatio.SIXTEEN_NINE.widthOverHeight, 0.0001f)
    }
}
