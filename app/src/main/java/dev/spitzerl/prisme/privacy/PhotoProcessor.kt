package dev.spitzerl.prisme.privacy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import dev.spitzerl.prisme.settings.AppSettings
import dev.spitzerl.prisme.settings.MetadataMode
import dev.spitzerl.prisme.settings.PhotoRatio
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.min

data class CapturePayload(
    val jpeg: ByteArray,
    val rotationDegrees: Int,
)

/**
 * Owns the photo privacy contract. Strict mode never lets source bytes reach
 * MediaStore: the frame is decoded, oriented, cropped to the chosen ratio when
 * needed, then encoded without any EXIF segment. Expert mode may keep source
 * bytes for 4:3 / 16:9 captures or attach a single opt-in GPS fix.
 */
class PhotoProcessor(private val context: Context) {

    fun processCapture(
        capture: CapturePayload,
        settings: AppSettings,
        ratio: PhotoRatio,
        location: GeoPoint?,
    ): ByteArray {
        val strict = settings.metadataMode == MetadataMode.STRICT
        val squareCrop = ratio == PhotoRatio.SQUARE

        if (!strict && !squareCrop) {
            return if (settings.effectiveLocationEnabled && location != null) {
                attachLocation(capture.jpeg, location)
            } else {
                capture.jpeg
            }
        }

        val bitmap = decodeJpeg(capture.jpeg)
            ?: error("Impossible de décoder la photo capturée")
        val oriented = rotate(bitmap, capture.rotationDegrees)
        val framed = if (squareCrop) centerCropSquare(oriented) else oriented
        val encoded = encodeJpeg(framed)
        return if (settings.effectiveLocationEnabled && location != null) {
            attachLocation(encoded, location)
        } else {
            encoded
        }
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

    private fun centerCropSquare(source: Bitmap): Bitmap {
        val side = min(source.width, source.height)
        if (side == source.width && side == source.height) return source
        val left = (source.width - side) / 2
        val top = (source.height - side) / 2
        val cropped = Bitmap.createBitmap(source, left, top, side, side)
        if (cropped !== source) source.recycle()
        return cropped
    }

    private fun encodeJpeg(bitmap: Bitmap): ByteArray =
        ByteArrayOutputStream().use { stream ->
            check(bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, stream)) {
                "Échec de l'encodage JPEG"
            }
            stream.toByteArray()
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
