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

    fun listImages(context: Context, treeUriString: String, limit: Int): List<Uri> {
        if (limit <= 0) return emptyList()
        val treeUri = Uri.parse(treeUriString)
        val resolver = context.contentResolver
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            DocumentsContract.getTreeDocumentId(treeUri),
        )
        val entries = mutableListOf<Pair<String, Long>>()
        resolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val mimeColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val modifiedColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            while (cursor.moveToNext()) {
                val mime = cursor.getString(mimeColumn)
                if (mime != null && mime.startsWith("image/")) {
                    val modified = if (cursor.isNull(modifiedColumn)) 0L else cursor.getLong(modifiedColumn)
                    entries += cursor.getString(idColumn) to modified
                }
            }
        }
        return entries
            .sortedByDescending { it.second }
            .take(limit)
            .map { (documentId, _) -> DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId) }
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
