package dev.spitzerl.prisme.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import dev.spitzerl.prisme.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

interface PhotoStore {
    suspend fun saveJpeg(jpeg: ByteArray, folderUri: String? = null): Uri
    suspend fun latestPhoto(folderUri: String? = null): Uri?
    suspend fun galleryItems(folderUri: String? = null, offset: Int = 0, limit: Int = 60): List<GalleryItem>
    suspend fun loadBitmap(uri: Uri, maxDimension: Int? = null): Bitmap?
    suspend fun readBytes(uri: Uri): ByteArray?
    suspend fun readExif(uri: Uri): PhotoExif?
    suspend fun writeExif(uri: Uri, edit: ExifEdit): PhotoWriteResult
    suspend fun stripMetadata(uri: Uri): PhotoWriteResult
    suspend fun writeBytes(uri: Uri, bytes: ByteArray): PhotoWriteResult
    suspend fun copyMetadata(sourceUri: Uri, jpeg: ByteArray): ByteArray
    suspend fun deletePhoto(uri: Uri): Boolean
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

    override suspend fun latestPhoto(folderUri: String?): Uri? =
        galleryItems(folderUri = folderUri, offset = 0, limit = 1).firstOrNull()?.uri

    override suspend fun galleryItems(
        folderUri: String?,
        offset: Int,
        limit: Int,
    ): List<GalleryItem> = withContext(Dispatchers.IO) {
        if (limit <= 0 || offset < 0) return@withContext emptyList()
        if (folderUri != null) {
            return@withContext runCatching {
                DocumentTreeStorage.listGalleryImages(appContext, folderUri, offset, limit)
            }.getOrDefault(emptyList())
        }
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.DATE_MODIFIED,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.OWNER_PACKAGE_NAME,
        )
        // No DISPLAY_NAME filter: every image in the configured folder is shown.
        // Without READ_MEDIA_IMAGES, Android still scopes this query to Prisme's own files.
        val selection = "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
        val args = arrayOf("$PICTURES_DIRECTORY%")
        val items = ArrayList<GalleryItem>(minOf(limit, 64))
        var skipped = 0
        resolver.query(
            collection,
            projection,
            selection,
            args,
            "${MediaStore.Images.Media.DATE_ADDED} DESC",
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameColumn = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
            val mimeColumn = cursor.getColumnIndex(MediaStore.Images.Media.MIME_TYPE)
            val addedColumn = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
            val modifiedColumn = cursor.getColumnIndex(MediaStore.Images.Media.DATE_MODIFIED)
            val takenColumn = cursor.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN)
            val sizeColumn = cursor.getColumnIndex(MediaStore.Images.Media.SIZE)
            val widthColumn = cursor.getColumnIndex(MediaStore.Images.Media.WIDTH)
            val heightColumn = cursor.getColumnIndex(MediaStore.Images.Media.HEIGHT)
            val ownerColumn = cursor.getColumnIndex(MediaStore.Images.Media.OWNER_PACKAGE_NAME)
            while (cursor.moveToNext() && items.size < limit) {
                if (skipped < offset) {
                    skipped += 1
                    continue
                }
                val added = if (addedColumn >= 0 && !cursor.isNull(addedColumn)) cursor.getLong(addedColumn) else 0L
                val modified = if (modifiedColumn >= 0 && !cursor.isNull(modifiedColumn)) cursor.getLong(modifiedColumn) else 0L
                val taken = if (takenColumn >= 0 && !cursor.isNull(takenColumn)) cursor.getLong(takenColumn) else 0L
                val dateMillis = when {
                    taken > 0 -> taken
                    modified > 0 -> modified * 1000L
                    else -> added * 1000L
                }
                val id = cursor.getLong(idColumn)
                items += GalleryItem(
                    uri = ContentUris.withAppendedId(collection, id),
                    displayName = if (nameColumn >= 0 && !cursor.isNull(nameColumn)) cursor.getString(nameColumn) else null,
                    mimeType = if (mimeColumn >= 0 && !cursor.isNull(mimeColumn)) cursor.getString(mimeColumn) else null,
                    dateMillis = dateMillis,
                    sizeBytes = if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) cursor.getLong(sizeColumn) else null,
                    width = if (widthColumn >= 0 && !cursor.isNull(widthColumn)) cursor.getInt(widthColumn) else null,
                    height = if (heightColumn >= 0 && !cursor.isNull(heightColumn)) cursor.getInt(heightColumn) else null,
                    storage = PhotoStorageKind.MEDIA_STORE,
                    ownedByApp = ownerColumn >= 0 && !cursor.isNull(ownerColumn) &&
                        cursor.getString(ownerColumn) == appContext.packageName,
                )
            }
        }
        items
    }

    override suspend fun loadBitmap(uri: Uri, maxDimension: Int?): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val source = ImageDecoder.createSource(resolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = maxOf(info.size.width, info.size.height)
                if (maxDimension != null && longest > maxDimension) {
                    val scale = maxDimension.toFloat() / longest.toFloat()
                    val targetWidth = (info.size.width * scale).roundToInt().coerceAtLeast(1)
                    val targetHeight = (info.size.height * scale).roundToInt().coerceAtLeast(1)
                    decoder.setTargetSize(targetWidth, targetHeight)
                }
            }
        }.getOrNull()
    }

    override suspend fun readBytes(uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
        readBytesInternal(uri)
    }

    override suspend fun readExif(uri: Uri): PhotoExif? = withContext(Dispatchers.IO) {
        val bytes = readBytesInternal(uri) ?: return@withContext null
        val temp = File(appContext.cacheDir, "prisme-exif-read-${System.nanoTime()}.jpg")
        try {
            temp.writeBytes(bytes)
            val exif = ExifInterface(temp.absolutePath)
            val latLong = exif.latLong?.takeIf { it.size >= 2 }
            PhotoExif(
                dateTimeOriginal = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME),
                make = exif.getAttribute(ExifInterface.TAG_MAKE),
                model = exif.getAttribute(ExifInterface.TAG_MODEL),
                lensModel = exif.getAttribute(ExifInterface.TAG_LENS_MODEL),
                artist = exif.getAttribute(ExifInterface.TAG_ARTIST),
                description = exif.getAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION),
                latitude = latLong?.getOrNull(0),
                longitude = latLong?.getOrNull(1),
                hasAnyMetadata = looksLikeItHasMetadata(bytes),
            )
        } catch (_: Exception) {
            null
        } finally {
            temp.delete()
        }
    }

    override suspend fun writeExif(uri: Uri, edit: ExifEdit): PhotoWriteResult = withContext(Dispatchers.IO) {
        val bytes = readBytesInternal(uri) ?: return@withContext PhotoWriteResult.Failure()
        val temp = File(appContext.cacheDir, "prisme-exif-write-${System.nanoTime()}.jpg")
        try {
            temp.writeBytes(bytes)
            val exif = ExifInterface(temp.absolutePath)
            val date = edit.dateTimeOriginal.cleaned()
            exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, date)
            exif.setAttribute(ExifInterface.TAG_DATETIME_DIGITIZED, date)
            exif.setAttribute(ExifInterface.TAG_DATETIME, date)
            exif.setAttribute(ExifInterface.TAG_MAKE, edit.make.cleaned())
            exif.setAttribute(ExifInterface.TAG_MODEL, edit.model.cleaned())
            exif.setAttribute(ExifInterface.TAG_LENS_MODEL, edit.lensModel.cleaned())
            exif.setAttribute(ExifInterface.TAG_ARTIST, edit.artist.cleaned())
            exif.setAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION, edit.description.cleaned())
            if (edit.latitude != null && edit.longitude != null) {
                exif.setLatLong(edit.latitude, edit.longitude)
            } else {
                clearLocation(exif)
            }
            exif.saveAttributes()
            writeBytesInternal(uri, temp.readBytes())
        } catch (error: Exception) {
            PhotoWriteResult.Failure(error.message)
        } finally {
            temp.delete()
        }
    }

    override suspend fun stripMetadata(uri: Uri): PhotoWriteResult = withContext(Dispatchers.IO) {
        try {
            val bytes = readBytesInternal(uri) ?: return@withContext PhotoWriteResult.Failure()
            val source = ImageDecoder.createSource(ByteBuffer.wrap(bytes))
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
            val output = ByteArrayOutputStream()
            check(bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) { "JPEG encode failed" }
            bitmap.recycle()
            writeBytesInternal(uri, output.toByteArray())
        } catch (error: Exception) {
            PhotoWriteResult.Failure(error.message)
        }
    }

    override suspend fun writeBytes(uri: Uri, bytes: ByteArray): PhotoWriteResult = withContext(Dispatchers.IO) {
        writeBytesInternal(uri, bytes)
    }

    override suspend fun copyMetadata(sourceUri: Uri, jpeg: ByteArray): ByteArray = withContext(Dispatchers.IO) {
        val sourceBytes = readBytesInternal(sourceUri) ?: return@withContext jpeg
        val sourceTemp = File(appContext.cacheDir, "prisme-exif-src-${System.nanoTime()}.jpg")
        val destTemp = File(appContext.cacheDir, "prisme-exif-dst-${System.nanoTime()}.jpg")
        try {
            sourceTemp.writeBytes(sourceBytes)
            destTemp.writeBytes(jpeg)
            val sourceExif = ExifInterface(sourceTemp.absolutePath)
            val destExif = ExifInterface(destTemp.absolutePath)
            COPY_TAGS.forEach { tag ->
                val value = sourceExif.getAttribute(tag)
                if (value != null) destExif.setAttribute(tag, value)
            }
            sourceExif.latLong?.takeIf { it.size >= 2 }?.let { destExif.setLatLong(it[0], it[1]) }
            // The editor already baked orientation and crop into pixels.
            destExif.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
            destExif.saveAttributes()
            destTemp.readBytes()
        } catch (_: Exception) {
            jpeg
        } finally {
            sourceTemp.delete()
            destTemp.delete()
        }
    }

    override suspend fun deletePhoto(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            if (uri.authority != null && uri.authority != MediaStore.AUTHORITY) {
                DocumentsContract.deleteDocument(resolver, uri)
            } else {
                resolver.delete(uri, null, null) > 0
            }
        }.getOrDefault(false)
    }

    private fun readBytesInternal(uri: Uri): ByteArray? = runCatching {
        resolver.openInputStream(uri)?.use { it.readBytes() }
    }.getOrNull()

    private fun writeBytesInternal(uri: Uri, bytes: ByteArray): PhotoWriteResult {
        return try {
            resolver.openOutputStream(uri, "wt")?.use { stream ->
                stream.write(bytes)
                stream.flush()
            } ?: return PhotoWriteResult.Failure("output stream unavailable")
            PhotoWriteResult.Success
        } catch (error: SecurityException) {
            if (uri.authority == MediaStore.AUTHORITY) {
                runCatching {
                    PhotoWriteResult.NeedsConsent(
                        MediaStore.createWriteRequest(resolver, listOf(uri)).intentSender,
                    )
                }.getOrElse { PhotoWriteResult.Failure(it.message ?: error.message) }
            } else {
                PhotoWriteResult.Failure(error.message)
            }
        } catch (error: Exception) {
            PhotoWriteResult.Failure(error.message)
        }
    }

    private fun clearLocation(exif: ExifInterface) {
        GPS_TAGS.forEach { tag -> exif.setAttribute(tag, null) }
    }

    private fun String?.cleaned(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

    private fun looksLikeItHasMetadata(bytes: ByteArray): Boolean =
        containsTag(bytes, "Exif") ||
            containsTag(bytes, "http://ns.adobe.com/xap") ||
            containsTag(bytes, "Photoshop 3.0")

    private fun containsTag(bytes: ByteArray, text: String): Boolean {
        val needle = text.toByteArray(Charsets.US_ASCII)
        if (needle.isEmpty() || bytes.size < needle.size) return false
        outer@ for (i in 0..bytes.size - needle.size) {
            for (j in needle.indices) {
                if (bytes[i + j] != needle[j]) continue@outer
            }
            return true
        }
        return false
    }

    companion object {
        const val PICTURES_DIRECTORY = "DCIM/Camera"
        private const val JPEG_QUALITY = 95
        private val FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
        private val COPY_TAGS = listOf(
            ExifInterface.TAG_DATETIME_ORIGINAL,
            ExifInterface.TAG_DATETIME_DIGITIZED,
            ExifInterface.TAG_DATETIME,
            ExifInterface.TAG_MAKE,
            ExifInterface.TAG_MODEL,
            ExifInterface.TAG_LENS_MODEL,
            ExifInterface.TAG_LENS_MAKE,
            ExifInterface.TAG_ARTIST,
            ExifInterface.TAG_IMAGE_DESCRIPTION,
            ExifInterface.TAG_COPYRIGHT,
            ExifInterface.TAG_F_NUMBER,
            ExifInterface.TAG_EXPOSURE_TIME,
            ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
            ExifInterface.TAG_FOCAL_LENGTH,
            ExifInterface.TAG_FLASH,
            ExifInterface.TAG_WHITE_BALANCE,
            ExifInterface.TAG_SOFTWARE,
        )
        private val GPS_TAGS = listOf(
            "GPSLatitude",
            "GPSLatitudeRef",
            "GPSLongitude",
            "GPSLongitudeRef",
            "GPSAltitude",
            "GPSAltitudeRef",
            "GPSTimeStamp",
            "GPSDateStamp",
            "GPSProcessingMethod",
            "GPSVersionID",
            "GPSMapDatum",
            "GPSSpeed",
            "GPSSpeedRef",
            "GPSTrack",
            "GPSTrackRef",
            "GPSImgDirection",
            "GPSImgDirectionRef",
            "GPSDestLatitude",
            "GPSDestLatitudeRef",
            "GPSDestLongitude",
            "GPSDestLongitudeRef",
            "GPSDestBearing",
            "GPSDestBearingRef",
            "GPSDestDistance",
            "GPSDestDistanceRef",
            "GPSDOP",
            "GPSStatus",
            "GPSMeasureMode",
            "GPSAreaInformation",
            "GPSSatellites",
            "GPSHPositioningError",
        )
    }
}
