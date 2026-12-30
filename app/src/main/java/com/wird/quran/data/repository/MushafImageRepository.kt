package com.wird.quran.data.repository

import android.content.Context
import com.wird.quran.data.remote.OpenDataClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.Locale

/**
 * Optional Madinah Mushaf 15-line printed page images pack (~85 MB estimated).
 * Supports clean resume (skips already-downloaded valid PNG pages), PNG magic-byte verification,
 * and full deletion.
 */
class MushafImageRepository(private val context: Context) {
    private val imagesDir: File
        get() = File(context.filesDir, "mushaf_pages_15line").apply { mkdirs() }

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

    fun countDownloadedPages(): Int = (1..604).count { hasPageImage(it) }

    fun totalSizeBytes(): Long =
        imagesDir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

    fun pageImageUrl(pageNumber: Int): String {
        val safe = pageNumber.coerceIn(1, 604)
        return "https://android.quran.com/data/width_1024/page${String.format(Locale.US, "%03d", safe)}.png"
    }

    suspend fun downloadAllPages(
        onProgress: (done: Int, total: Int) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            var completed = 0
            for (page in 1..604) {
                val target = pageImageFile(page)
                if (!isValidPng(target)) {
                    if (target.exists()) target.delete()
                    OpenDataClient.downloadFile(
                        urlString = pageImageUrl(page),
                        destination = target,
                        minValidBytes = 4_096L,
                        maxRetries = 2
                    )
                    if (!isValidPng(target)) {
                        target.delete()
                        error("Invalid PNG image received for page $page")
                    }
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
        private val PNG_SIGNATURE = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
        )
    }
}
