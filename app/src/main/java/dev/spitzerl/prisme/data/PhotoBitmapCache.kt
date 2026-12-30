package dev.spitzerl.prisme.data

import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import java.util.concurrent.ConcurrentHashMap

/** Small in-memory bitmap cache shared by the camera thumbnail and the gallery. */
object PhotoBitmapCache {
    private const val MAX_BYTES = 32 * 1024 * 1024

    private val cache = object : LruCache<String, Bitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val versions = ConcurrentHashMap<String, Int>()

    private fun key(uri: Uri, maxDimension: Int?): String {
        val version = versions[uri.toString()] ?: 0
        return "$uri#$maxDimension#$version"
    }

    fun peek(uri: Uri, maxDimension: Int?): Bitmap? = cache.get(key(uri, maxDimension))

    fun invalidate(uri: Uri) {
        versions.compute(uri.toString()) { _, current -> (current ?: 0) + 1 }
    }

    fun clear() {
        cache.evictAll()
        versions.clear()
    }

    suspend fun load(photoStore: PhotoStore, uri: Uri, maxDimension: Int?): Bitmap? {
        peek(uri, maxDimension)?.let { return it }
        val bitmap = photoStore.loadBitmap(uri, maxDimension) ?: return null
        cache.put(key(uri, maxDimension), bitmap)
        return bitmap
    }
}
