package dev.spitzerl.prisme.settings

import org.junit.Assert.assertEquals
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
}
