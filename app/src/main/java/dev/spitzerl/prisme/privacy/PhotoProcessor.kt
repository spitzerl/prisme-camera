package dev.spitzerl.prisme.privacy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import androidx.exifinterface.media.ExifInterface
import dev.spitzerl.prisme.R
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
        night: Boolean = false,
        mirror: Boolean = false,
    ): ByteArray {
        val strict = settings.metadataMode == MetadataMode.STRICT
        val squareCrop = ratio == PhotoRatio.SQUARE
        val hdr = settings.hdrEnabled
        val needsTonePass = hdr || night

        if (!strict && !squareCrop && !mirror && !needsTonePass) {
            return if (settings.effectiveLocationEnabled && location != null) {
                attachLocation(capture.jpeg, location)
            } else {
                capture.jpeg
            }
        }

        val bitmap = decodeJpeg(capture.jpeg)
            ?: error(context.getString(R.string.error_decode_photo))
        val oriented = rotate(bitmap, capture.rotationDegrees)
        val mirrored = if (mirror) mirrorHorizontal(oriented) else oriented
        var framed = if (squareCrop) centerCropSquare(mirrored) else mirrored
        if (hdr) framed = applyHdrTone(framed)
        if (night) framed = applyNightTone(framed)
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

    private fun mirrorHorizontal(source: Bitmap): Bitmap {
        val matrix = Matrix().apply {
            postScale(-1f, 1f, source.width / 2f, source.height / 2f)
        }
        val mirrored = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        if (mirrored !== source) source.recycle()
        return mirrored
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

    /**
     * Single-shot HDR look: lifts shadows slightly, adds a touch of contrast and
     * vibrance. It is a colour/tone pass on the captured frame, not multi-exposure.
     */
    private fun applyHdrTone(source: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val matrix = ColorMatrix().apply { setSaturation(HDR_SATURATION) }
        val tone = ColorMatrix(
            floatArrayOf(
                HDR_CONTRAST, 0f, 0f, 0f, HDR_LIFT,
                0f, HDR_CONTRAST, 0f, 0f, HDR_LIFT,
                0f, 0f, HDR_CONTRAST, 0f, HDR_LIFT,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        matrix.postConcat(tone)
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(matrix) }
        Canvas(output).drawBitmap(source, 0f, 0f, paint)
        if (output !== source) source.recycle()
        return output
    }

    /** Night mode brightens the frame with a gentle lift in shadows. */
    private fun applyNightTone(source: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val matrix = ColorMatrix(
            floatArrayOf(
                1.08f, 0f, 0f, 0f, NIGHT_LIFT,
                0f, 1.08f, 0f, 0f, NIGHT_LIFT,
                0f, 0f, 1.1f, 0f, NIGHT_BLUE_LIFT,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(matrix) }
        Canvas(output).drawBitmap(source, 0f, 0f, paint)
        if (output !== source) source.recycle()
        return output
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
        private const val HDR_SATURATION = 1.18f
        private const val HDR_CONTRAST = 1.04f
        private const val HDR_LIFT = 4f
        private const val NIGHT_LIFT = 8f
        private const val NIGHT_BLUE_LIFT = 6f
    }
}
