package dev.spitzerl.prisme.ui.gallery

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import java.io.ByteArrayOutputStream
import kotlin.math.min

enum class CropRatioOption { ORIGINAL, SQUARE, FOUR_THREE, SIXTEEN_NINE }

data class EditState(
    val rotationDegrees: Int = 0,
    val mirror: Boolean = false,
    val cropRatio: CropRatioOption = CropRatioOption.ORIGINAL,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
)

/** Center-crop size for a target ratio, using the image's own orientation. */
internal fun cropSizeForRatio(width: Int, height: Int, ratio: CropRatioOption): Pair<Int, Int> {
    val base: Float = when (ratio) {
        CropRatioOption.ORIGINAL -> return width to height
        CropRatioOption.SQUARE -> 1f
        CropRatioOption.FOUR_THREE -> 4f / 3f
        CropRatioOption.SIXTEEN_NINE -> 16f / 9f
    }
    val landscape = width >= height
    val target = if (landscape) base else 1f / base
    return if (width.toFloat() / height.toFloat() > target) {
        (height * target).toInt().coerceAtLeast(1) to height
    } else {
        width to (width / target).toInt().coerceAtLeast(1)
    }
}

object PhotoEditEngine {
    fun render(source: Bitmap, state: EditState): Bitmap {
        val normalizedRotation = ((state.rotationDegrees % 360) + 360) % 360
        val rotatedMatrix = Matrix()
        if (normalizedRotation != 0) rotatedMatrix.postRotate(normalizedRotation.toFloat())
        if (state.mirror) rotatedMatrix.postScale(-1f, 1f)
        val transformed = if (normalizedRotation == 0 && !state.mirror) {
            source
        } else {
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, rotatedMatrix, true)
        }

        val (cropWidth, cropHeight) = cropSizeForRatio(transformed.width, transformed.height, state.cropRatio)
        val left = (transformed.width - cropWidth) / 2
        val top = (transformed.height - cropHeight) / 2
        val cropped = if (cropWidth == transformed.width && cropHeight == transformed.height) {
            transformed
        } else {
            Bitmap.createBitmap(transformed, left, top, cropWidth, cropHeight)
        }
        if (cropped !== transformed && transformed !== source) transformed.recycle()

        val matrix = colorMatrix(state.brightness, state.contrast, state.saturation)
        val output = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(cropped, 0f, 0f, paint)
        if (cropped !== source) cropped.recycle()
        return output
    }

    fun encodeJpeg(bitmap: Bitmap, quality: Int = 95): ByteArray =
        ByteArrayOutputStream().use { stream ->
            check(bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)) { "JPEG encode failed" }
            stream.toByteArray()
        }

    fun colorMatrix(brightness: Float, contrast: Float, saturation: Float): ColorMatrix {
        val saturationMatrix = ColorMatrix().apply { setSaturation(saturation.coerceIn(0f, 2f)) }
        val c = contrast.coerceIn(0.4f, 1.8f)
        val offset = (1f - c) * 128f + brightness.coerceIn(-1f, 1f) * 100f
        val tone = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, offset,
                0f, c, 0f, 0f, offset,
                0f, 0f, c, 0f, offset,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        saturationMatrix.postConcat(tone)
        return saturationMatrix
    }
}
