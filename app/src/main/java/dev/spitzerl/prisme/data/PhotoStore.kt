package dev.spitzerl.prisme.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

interface PhotoStore {
    suspend fun saveJpeg(jpeg: ByteArray, edited: Boolean = false): Uri
    suspend fun latestPhoto(): Uri?
    suspend fun loadBitmap(uri: Uri, maxDimension: Int? = null): Bitmap?
}

class MediaStorePhotoStore(context: Context) : PhotoStore {
    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver

    override suspend fun saveJpeg(jpeg: ByteArray, edited: Boolean): Uri = withContext(Dispatchers.IO) {
        val now = LocalDateTime.now()
        val prefix = if (edited) "PRISME_EDIT" else "PRISME"
        val name = "${prefix}_${now.format(FILE_STAMP)}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${PICTURES_DIRECTORY}/")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, values) ?: throw IOException("Impossible de créer le média")
        try {
            resolver.openOutputStream(uri)?.use { stream ->
                stream.write(jpeg)
                stream.flush()
            } ?: throw IOException("Impossible d'ouvrir le fichier de sortie")
            val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
            uri
        } catch (error: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw error
        }
    }

    override suspend fun latestPhoto(): Uri? = withContext(Dispatchers.IO) {
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val projection = arrayOf(MediaStore.Images.Media._ID)
        val selection = "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
        val args = arrayOf("$PICTURES_DIRECTORY%")
        resolver.query(
            collection,
            projection,
            selection,
            args,
            "${MediaStore.Images.Media.DATE_ADDED} DESC",
        )?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val id = cursor.getLong(0)
            ContentUris.withAppendedId(collection, id)
        }
    }

    override suspend fun loadBitmap(uri: Uri, maxDimension: Int?): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val source = ImageDecoder.createSource(resolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = maxOf(info.size.width, info.size.height)
                if (maxDimension != null && longest > maxDimension) {
                    val sample = (longest + maxDimension - 1) / maxDimension
                    decoder.setTargetSampleSize(sample)
                }
            }
        }.getOrNull()
    }

    companion object {
        const val PICTURES_DIRECTORY = "Pictures/Prisme"
        private val FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
    }
}
