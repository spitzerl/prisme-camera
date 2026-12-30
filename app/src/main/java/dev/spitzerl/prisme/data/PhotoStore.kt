package dev.spitzerl.prisme.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.MediaStore
import dev.spitzerl.prisme.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

interface PhotoStore {
    suspend fun saveJpeg(jpeg: ByteArray, folderUri: String? = null): Uri
    suspend fun latestPhoto(folderUri: String? = null): Uri?
    suspend fun recentPhotos(limit: Int = 60, folderUri: String? = null): List<Uri>
    suspend fun loadBitmap(uri: Uri, maxDimension: Int? = null): Bitmap?
}

class MediaStorePhotoStore(context: Context) : PhotoStore {
    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver

    override suspend fun saveJpeg(jpeg: ByteArray, folderUri: String?): Uri = withContext(Dispatchers.IO) {
        val now = LocalDateTime.now()
        val name = "PRISME_${now.format(FILE_STAMP)}.jpg"
        if (folderUri != null) {
            return@withContext DocumentTreeStorage.saveBytes(
                context = appContext,
                treeUriString = folderUri,
                mimeType = "image/jpeg",
                displayName = name,
                bytes = jpeg,
            )
        }
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${PICTURES_DIRECTORY}/")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, values) ?: throw IOException(appContext.getString(R.string.error_create_media))
        try {
            resolver.openOutputStream(uri)?.use { stream ->
                stream.write(jpeg)
                stream.flush()
            } ?: throw IOException(appContext.getString(R.string.error_output_file))
            val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
            uri
        } catch (error: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw error
        }
    }

    override suspend fun latestPhoto(folderUri: String?): Uri? = recentPhotos(limit = 1, folderUri = folderUri).firstOrNull()

    override suspend fun recentPhotos(limit: Int, folderUri: String?): List<Uri> = withContext(Dispatchers.IO) {
        if (limit <= 0) return@withContext emptyList()
        if (folderUri != null) {
            return@withContext runCatching {
                DocumentTreeStorage.listImages(appContext, folderUri, limit)
            }.getOrDefault(emptyList())
        }
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val projection = arrayOf(MediaStore.Images.Media._ID)
        val selection = "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ? AND ${MediaStore.Images.Media.DISPLAY_NAME} LIKE ?"
        val args = arrayOf("$PICTURES_DIRECTORY%", "PRISME%")
        val photos = ArrayList<Uri>(minOf(limit, 64))
        resolver.query(
            collection,
            projection,
            selection,
            args,
            "${MediaStore.Images.Media.DATE_ADDED} DESC",
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            while (cursor.moveToNext() && photos.size < limit) {
                photos += ContentUris.withAppendedId(collection, cursor.getLong(idColumn))
            }
        }
        photos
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
        const val PICTURES_DIRECTORY = "DCIM/Camera"
        private val FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
    }
}
