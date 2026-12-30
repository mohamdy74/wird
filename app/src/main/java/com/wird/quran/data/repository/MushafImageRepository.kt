package com.wird.quran.data.repository

import android.content.Context
import com.wird.quran.data.remote.OpenDataClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * Optional Madinah Mushaf 15-line printed page images pack (~85 MB estimated).
 * Supports clean resume (skips already-downloaded valid pages) and full deletion.
 */
class MushafImageRepository(private val context: Context) {
    private val imagesDir: File
        get() = File(context.filesDir, "mushaf_pages_15line").apply { mkdirs() }

    fun pageImageFile(pageNumber: Int): File {
        val safe = pageNumber.coerceIn(1, 604)
        return File(imagesDir, String.format(Locale.US, "page%03d.png", safe))
    }

    fun hasPageImage(pageNumber: Int): Boolean {
        val f = pageImageFile(pageNumber)
        return f.exists() && f.length() > 4_096L
    }

    fun countDownloadedPages(): Int = (1..604).count { hasPageImage(it) }

    fun totalSizeBytes(): Long =
        imagesDir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

    fun pageImageUrl(pageNumber: Int): String {
        val safe = pageNumber.coerceIn(1, 604)
        // Open Madinah Mushaf 15-line page images mirror (documented in README.md)
        return "https://android.quran.com/data/width_1024/page${String.format(Locale.US, "%03d", safe)}.png"
    }

    suspend fun downloadAllPages(
        onProgress: (done: Int, total: Int) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            var completed = 0
            for (page in 1..604) {
                val target = pageImageFile(page)
                if (!target.exists() || target.length() <= 4_096L) {
                    OpenDataClient.downloadFile(
                        urlString = pageImageUrl(page),
                        destination = target,
                        minValidBytes = 4_096L,
                        maxRetries = 2
                    )
                }
                completed++
                onProgress(completed, 604)
            }
            completed
        }
    }

    suspend fun deleteAllPages() = withContext(Dispatchers.IO) {
        imagesDir.deleteRecursively()
        imagesDir.mkdirs()
    }

    companion object {
        const val ESTIMATED_PACK_SIZE_MB = 85
    }
}
