package dev.spitzerl.prisme.settings

import dev.spitzerl.prisme.imaging.FilterId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSettingsTest {

    @Test
    fun defaultsArePrivacyPreserving() {
        val settings = AppSettings()
        assertEquals(MetadataMode.STRICT, settings.metadataMode)
        assertFalse(settings.saveLocation)
        assertFalse(settings.effectiveLocationEnabled)
        assertFalse(settings.keepsSourceMetadata)
        assertEquals(FilterId.NONE, settings.defaultFilter)
        assertEquals(1f, settings.defaultFilterIntensity, 0f)
        assertTrue(settings.shutterSound)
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
}
