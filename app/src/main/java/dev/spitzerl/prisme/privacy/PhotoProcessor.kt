package dev.spitzerl.prisme.privacy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import dev.spitzerl.prisme.imaging.FilterEngine
import dev.spitzerl.prisme.imaging.FilterId
import dev.spitzerl.prisme.settings.AppSettings
import dev.spitzerl.prisme.settings.MetadataMode
import java.io.ByteArrayOutputStream
import java.io.File

data class CapturePayload(
    val jpeg: ByteArray,
    val rotationDegrees: Int,
)

/**
 * Owns the photo privacy contract. Strict mode never lets source bytes reach
 * MediaStore: the frame is decoded, oriented, optionally filtered, then encoded
 * without any EXIF segment. Expert mode may keep source bytes or attach a single
 * opt-in GPS fix.
 */
class PhotoProcessor(private val context: Context) {

    fun processCapture(
        capture: CapturePayload,
        settings: AppSettings,
        filterId: FilterId,
        filterIntensity: Float,
        location: GeoPoint?,
    ): ByteArray {
        val wantsFilter = filterId != FilterId.NONE && filterIntensity > 0f
        val strict = settings.metadataMode == MetadataMode.STRICT

        if (!strict && !wantsFilter) {
            val bytes = if (settings.effectiveLocationEnabled && location != null) {
                attachLocation(capture.jpeg, location)
            } else {
                capture.jpeg
            }
            return bytes
        }

        val bitmap = decodeJpeg(capture.jpeg)
            ?: error("Impossible de décoder la photo capturée")
        val oriented = rotate(bitmap, capture.rotationDegrees)
        val rendered = renderFilter(oriented, filterId, filterIntensity, recycleSource = true)
        val encoded = encodeJpeg(rendered)
        return if (settings.effectiveLocationEnabled && location != null) {
            attachLocation(encoded, location)
        } else {
            encoded
        }
    }

    /** Applies a colour grade to an existing bitmap and returns an oriented copy. */
    fun renderForExport(
        source: Bitmap,
        filterId: FilterId,
        intensity: Float,
    ): Bitmap = renderFilter(source, filterId, intensity, recycleSource = false)

    fun encodeJpeg(bitmap: Bitmap, quality: Int = JPEG_QUALITY): ByteArray =
        ByteArrayOutputStream().use { stream ->
            check(bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)) {
                "Échec de l'encodage JPEG"
            }
            stream.toByteArray()
        }

    fun decodeFile(bytes: ByteArray): Bitmap? = decodeJpeg(bytes)

    private fun renderFilter(
        source: Bitmap,
        filterId: FilterId,
        intensity: Float,
        recycleSource: Boolean,
    ): Bitmap {
        if (filterId == FilterId.NONE || intensity <= 0f) return source
        val width = source.width
        val height = source.height
        val pixels = IntArray(width * height)
        source.getPixels(pixels, 0, width, 0, 0, width, height)
        FilterEngine.render(pixels, width, height, filterId, intensity.coerceIn(0f, 1f))
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        output.setPixels(pixels, 0, width, 0, 0, width, height)
        if (recycleSource && output !== source) source.recycle()
        return output
    }

    private fun decodeJpeg(bytes: ByteArray): Bitmap? {
        val options = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

    private fun rotate(source: Bitmap, degrees: Int): Bitmap {
        val normalized = ((degrees % 360) + 360) % 360
        if (normalized == 0) return source
        val matrix = Matrix().apply { postRotate(normalized.toFloat()) }
        val rotated = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        if (rotated !== source) source.recycle()
        return rotated
    }

    private fun attachLocation(jpeg: ByteArray, location: GeoPoint): ByteArray {
        val temp = File.createTempFile("prisme-geo-", ".jpg", context.cacheDir)
        return try {
            temp.writeBytes(jpeg)
            val exif = ExifInterface(temp.absolutePath)
            exif.setLatLong(location.latitude, location.longitude)
            exif.saveAttributes()
            temp.readBytes()
        } finally {
            temp.delete()
        }
    }

    companion object {
        const val JPEG_QUALITY = 95
    }
}
