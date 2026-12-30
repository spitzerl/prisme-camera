package dev.spitzerl.prisme.data

import android.content.IntentSender
import android.net.Uri

enum class PhotoStorageKind { MEDIA_STORE, SAF }

data class GalleryItem(
    val uri: Uri,
    val displayName: String?,
    val mimeType: String?,
    val dateMillis: Long,
    val sizeBytes: Long?,
    val width: Int?,
    val height: Int?,
    val storage: PhotoStorageKind,
    val ownedByApp: Boolean = false,
)

/** Editable subset of the EXIF fields exposed in the gallery. */
data class PhotoExif(
    val dateTimeOriginal: String? = null,
    val make: String? = null,
    val model: String? = null,
    val lensModel: String? = null,
    val artist: String? = null,
    val description: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val hasAnyMetadata: Boolean = false,
) {
    val hasLocation: Boolean get() = latitude != null && longitude != null
}

data class ExifEdit(
    val dateTimeOriginal: String? = null,
    val make: String? = null,
    val model: String? = null,
    val lensModel: String? = null,
    val artist: String? = null,
    val description: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

sealed interface PhotoWriteResult {
    data object Success : PhotoWriteResult
    data class NeedsConsent(val intentSender: IntentSender) : PhotoWriteResult
    data class Failure(val message: String? = null) : PhotoWriteResult
}
