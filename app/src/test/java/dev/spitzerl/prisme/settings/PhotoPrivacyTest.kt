package dev.spitzerl.prisme.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoPrivacyTest {

    @Test
    fun strictMetadataIsAnonymous() {
        assertEquals(PhotoPrivacy.ANONYMOUS, AppSettings(metadataMode = MetadataMode.STRICT).photoPrivacy)
    }

    @Test
    fun expertWithoutLocationIsDeviceOnly() {
        val settings = AppSettings(metadataMode = MetadataMode.EXPERT, saveLocation = false)
        assertEquals(PhotoPrivacy.DEVICE, settings.photoPrivacy)
    }

    @Test
    fun expertWithLocationIsDeviceAndLocation() {
        val settings = AppSettings(metadataMode = MetadataMode.EXPERT, saveLocation = true)
        assertEquals(PhotoPrivacy.DEVICE_LOCATION, settings.photoPrivacy)
    }

    @Test
    fun cycleWrapsAroundAllLevels() {
        assertEquals(PhotoPrivacy.DEVICE, PhotoPrivacy.ANONYMOUS.next())
        assertEquals(PhotoPrivacy.DEVICE_LOCATION, PhotoPrivacy.DEVICE.next())
        assertEquals(PhotoPrivacy.ANONYMOUS, PhotoPrivacy.DEVICE_LOCATION.next())
    }

    @Test
    fun choosingStrictDisablesLocationEvenFromLocationMode() {
        val settings = AppSettings(metadataMode = MetadataMode.EXPERT, saveLocation = true)
            .withPhotoPrivacy(PhotoPrivacy.ANONYMOUS)
        assertEquals(MetadataMode.STRICT, settings.metadataMode)
        assertFalse(settings.saveLocation)
        assertFalse(settings.effectiveLocationEnabled)
        assertEquals(PhotoPrivacy.ANONYMOUS, settings.photoPrivacy)
    }

    @Test
    fun choosingExpertKeepsMetadataButTurnsLocationOff() {
        val settings = AppSettings(metadataMode = MetadataMode.EXPERT, saveLocation = true)
            .withPhotoPrivacy(PhotoPrivacy.DEVICE)
        assertEquals(MetadataMode.EXPERT, settings.metadataMode)
        assertFalse(settings.saveLocation)
        assertTrue(settings.keepsSourceMetadata)
        assertEquals(PhotoPrivacy.DEVICE, settings.photoPrivacy)
    }

    @Test
    fun choosingPositionEnablesExpertModeAndLocation() {
        val settings = AppSettings().withPhotoPrivacy(PhotoPrivacy.DEVICE_LOCATION)
        assertEquals(MetadataMode.EXPERT, settings.metadataMode)
        assertTrue(settings.saveLocation)
        assertTrue(settings.effectiveLocationEnabled)
        assertTrue(PhotoPrivacy.DEVICE_LOCATION.usesLocation)
        assertEquals(PhotoPrivacy.DEVICE_LOCATION, settings.photoPrivacy)
    }
}
