package com.wird.quran.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.wird.quran.data.remote.OpenDataClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.Locale

/**
 * Optional Madinah Mushaf 15-line printed page images pack (~85 MB estimated).
 * Features:
 * - Strict 8-byte PNG magic signature validation
 * - In-memory LRU Bitmap cache (zero flicker on swipe)
 * - Memory-safe inSampleSize decoding
 * - Adjacent page preloading (prev/next)
 * - Single-page re-download & resumable full pack download
 */
class MushafImageRepository(private val context: Context) {
    private val imagesDir: File
        get() = File(context.filesDir, "mushaf_pages_15line").apply { mkdirs() }

    private val maxCacheKb = ((Runtime.getRuntime().maxMemory() / 1024L) / 8L).toInt().coerceIn(8_192, 65_536)
    private val bitmapCache = object : LruCache<Int, Bitmap>(maxCacheKb) {
        override fun sizeOf(key: Int, value: Bitmap): Int = value.byteCount / 1024
    }

    fun pageImageFile(pageNumber: Int): File {
        val safe = pageNumber.coerceIn(1, 604)
        return File(imagesDir, String.format(Locale.US, "page%03d.png", safe))
    }

    private fun isValidPng(file: File): Boolean {
        if (!file.exists() || file.length() <= 4_096L) return false
        return runCatching {
            val header = ByteArray(8)
            val read = FileInputStream(file).use { it.read(header) }
            read == 8 && header.contentEquals(PNG_SIGNATURE)
        }.getOrDefault(false)
    }

    fun hasPageImage(pageNumber: Int): Boolean = isValidPng(pageImageFile(pageNumber))

    fun getCachedBitmap(pageNumber: Int): Bitmap? = bitmapCache.get(pageNumber.coerceIn(1, 604))

    suspend fun loadPageBitmap(pageNumber: Int, reqWidthPx: Int = 1080): Bitmap? = withContext(Dispatchers.IO) {
        val safe = pageNumber.coerceIn(1, 604)
        bitmapCache.get(safe)?.let { return@withContext it }

        val file = pageImageFile(safe)
        if (!isValidPng(file)) return@withContext null

        val decoded = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val sample = calculateInSampleSize(bounds.outWidth, reqWidthPx)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()

        if (decoded != null) {
            bitmapCache.put(safe, decoded)
        }
        decoded
    }

    suspend fun preloadAdjacentPages(currentPage: Int, reqWidthPx: Int = 1080) = withContext(Dispatchers.IO) {
        listOf(currentPage - 1, currentPage + 1)
            .filter { it in 1..604 }
            .forEach { p ->
                if (bitmapCache.get(p) == null && hasPageImage(p)) {
                    loadPageBitmap(p, reqWidthPx)
                }
            }
    }

    private fun calculateInSampleSize(rawWidth: Int, reqWidth: Int): Int {
        var sample = 1
        if (rawWidth > reqWidth && reqWidth > 0) {
            var halfWidth = rawWidth / 2
            while (halfWidth / sample >= reqWidth) {
                sample *= 2
            }
        }
        return sample.coerceAtLeast(1)
    }

    fun countDownloadedPages(): Int = (1..604).count { hasPageImage(it) }

    fun totalSizeBytes(): Long =
        imagesDir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

    fun pageImageUrl(pageNumber: Int): String {
        val safe = pageNumber.coerceIn(1, 604)
        return "https://android.quran.com/data/width_1024/page${String.format(Locale.US, "%03d", safe)}.png"
    }

    suspend fun downloadSinglePage(pageNumber: Int): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val safe = pageNumber.coerceIn(1, 604)
            val target = pageImageFile(safe)
            bitmapCache.remove(safe)
            if (target.exists()) target.delete()
            OpenDataClient.downloadFile(
                urlString = pageImageUrl(safe),
                destination = target,
                minValidBytes = 4_096L,
                maxRetries = 2
            )
            if (!isValidPng(target)) {
                target.delete()
                error("Invalid PNG image received for page $safe")
            }
            target
        }
    }

    suspend fun downloadAllPages(
        onProgress: (done: Int, total: Int) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            var completed = 0
            for (page in 1..604) {
                val target = pageImageFile(page)
                if (!isValidPng(target)) {
                    downloadSinglePage(page).getOrThrow()
                }
                completed++
                onProgress(completed, 604)
            }
            completed
        }
    }

    suspend fun deleteAllPages() = withContext(Dispatchers.IO) {
        bitmapCache.evictAll()
        imagesDir.deleteRecursively()
        imagesDir.mkdirs()
    }

    companion object {
        const val ESTIMATED_PACK_SIZE_MB = 85
        private val PNG_SIGNATURE = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
        )
    }
}
