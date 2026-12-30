package com.wird.quran.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Minimal zero-SDK HTTP helper with automatic Retry & Resume support.
 * Zero tracking headers, zero analytics, strictly for open Quran/Tafsir/Image/Audio downloads.
 */
object OpenDataClient {
    suspend fun fetchText(urlString: String, connectTimeoutMs: Int = 15_000, readTimeoutMs: Int = 45_000): String =
        withContext(Dispatchers.IO) {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) error("HTTP $code from $urlString")
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }

    /**
     * Downloads a file safely with HTTP Range resume, up to [maxRetries] retries,
     * and basic non-corrupt minimum byte verification.
     */
    suspend fun downloadFile(
        urlString: String,
        destination: File,
        minValidBytes: Long = 1024L,
        maxRetries: Int = 2
    ): Long = withContext(Dispatchers.IO) {
        destination.parentFile?.mkdirs()
        if (destination.exists() && destination.length() >= minValidBytes) {
            return@withContext destination.length()
        }

        val partFile = File(destination.parentFile, "${destination.name}.part")
        var lastError: Throwable? = null

        for (attempt in 0..maxRetries) {
            try {
                val existingBytes = if (partFile.exists()) partFile.length() else 0L
                val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    if (existingBytes > 0L) {
                        setRequestProperty("Range", "bytes=$existingBytes-")
                    }
                }
                try {
                    val code = conn.responseCode
                    if (code !in listOf(200, 206)) error("HTTP $code")
                    val append = code == 206 && existingBytes > 0L
                    conn.inputStream.use { input ->
                        FileOutputStream(partFile, append).use { output ->
                            val buf = ByteArray(8 * 1024)
                            while (true) {
                                val read = input.read(buf)
                                if (read == -1) break
                                output.write(buf, 0, read)
                            }
                        }
                    }
                } finally {
                    conn.disconnect()
                }

                if (partFile.length() < minValidBytes) {
                    partFile.delete()
                    error("Downloaded file too small (${partFile.length()} bytes)")
                }
                if (destination.exists()) destination.delete()
                partFile.renameTo(destination)
                return@withContext destination.length()
            } catch (e: Throwable) {
                lastError = e
                if (attempt < maxRetries) delay(600L * (attempt + 1))
            }
        }
        throw lastError ?: IllegalStateException("Download failed for $urlString")
    }
}
