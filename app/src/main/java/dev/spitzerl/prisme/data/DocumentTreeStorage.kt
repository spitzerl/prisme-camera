package dev.spitzerl.prisme.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import dev.spitzerl.prisme.R
import java.io.File
import java.io.IOException

/** Reads and writes media inside a user-picked Storage Access Framework folder tree. */
object DocumentTreeStorage {
    fun folderName(context: Context, treeUri: Uri): String? = runCatching {
        val parent = parentDocumentUri(treeUri)
        context.contentResolver.query(
            parent,
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()

    fun saveBytes(
        context: Context,
        treeUriString: String,
        mimeType: String,
        displayName: String,
        bytes: ByteArray,
    ): Uri = saveStream(context, treeUriString, mimeType, displayName) { output ->
        output.write(bytes)
    }

    fun saveFile(
        context: Context,
        treeUriString: String,
        mimeType: String,
        displayName: String,
        source: File,
    ): Uri = saveStream(context, treeUriString, mimeType, displayName) { output ->
        source.inputStream().use { input -> input.copyTo(output) }
    }

    /**
     * Lists every image in the selected folder tree, not only files created by
     * Prisme, most recently modified first. Pagination is applied after sorting.
     */
    fun listGalleryImages(
        context: Context,
        treeUriString: String,
        offset: Int,
        limit: Int,
    ): List<GalleryItem> {
        if (limit <= 0 || offset < 0) return emptyList()
        val treeUri = Uri.parse(treeUriString)
        val resolver = context.contentResolver
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            DocumentsContract.getTreeDocumentId(treeUri),
        )
        data class Entry(
            val documentId: String,
            val displayName: String?,
            val mimeType: String,
            val modified: Long,
            val size: Long?,
        )

        val entries = mutableListOf<Entry>()
        resolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                DocumentsContract.Document.COLUMN_SIZE,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val modifiedColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            val sizeColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            while (cursor.moveToNext()) {
                val mime = cursor.getString(mimeColumn)
                if (mime != null && mime.startsWith("image/")) {
                    val modified = if (cursor.isNull(modifiedColumn)) 0L else cursor.getLong(modifiedColumn)
                    val size = if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) cursor.getLong(sizeColumn) else null
                    entries += Entry(
                        documentId = cursor.getString(idColumn),
                        displayName = if (nameColumn >= 0 && !cursor.isNull(nameColumn)) cursor.getString(nameColumn) else null,
                        mimeType = mime,
                        modified = modified,
                        size = size,
                    )
                }
            }
        }
        return entries
            .sortedByDescending { it.modified }
            .drop(offset)
            .take(limit)
            .map { entry ->
                GalleryItem(
                    uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, entry.documentId),
                    displayName = entry.displayName,
                    mimeType = entry.mimeType,
                    dateMillis = entry.modified,
                    sizeBytes = entry.size,
                    width = null,
                    height = null,
                    storage = PhotoStorageKind.SAF,
                    ownedByApp = true,
                )
            }
    }

    private fun saveStream(
        context: Context,
        treeUriString: String,
        mimeType: String,
        displayName: String,
        write: (java.io.OutputStream) -> Unit,
    ): Uri {
        val resolver = context.contentResolver
        val treeUri = Uri.parse(treeUriString)
        val parent = parentDocumentUri(treeUri)
        val created = DocumentsContract.createDocument(resolver, parent, mimeType, displayName)
            ?: throw IOException(context.getString(R.string.error_create_file))
        try {
            resolver.openOutputStream(created)?.use(write)
                ?: throw IOException(context.getString(R.string.error_output_file))
            return created
        } catch (error: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, created) }
            throw error
        }
    }

    private fun parentDocumentUri(treeUri: Uri): Uri = DocumentsContract.buildDocumentUriUsingTree(
        treeUri,
        DocumentsContract.getTreeDocumentId(treeUri),
    )
}
