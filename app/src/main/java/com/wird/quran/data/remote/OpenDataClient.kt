package com.wird.quran.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Minimal zero-SDK HTTP helper using standard Android HttpURLConnection.
 * Zero tracking headers, zero analytics, strictly used for open Quran/Tafsir/Audio downloads.
 */
object OpenDataClient {
    suspend fun fetchText(urlString: String, connectTimeoutMs: Int = 15_000, readTimeoutMs: Int = 30_000): String =
        withContext(Dispatchers.IO) {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("HTTP $code from $urlString")
                }
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }

    suspend fun downloadFile(urlString: String, destination: File): Long =
        withContext(Dispatchers.IO) {
            destination.parentFile?.mkdirs()
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) error("HTTP $code")
                var total = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(destination).use { output ->
                        val buf = ByteArray(8 * 1024)
                        while (true) {
                            val read = input.read(buf)
                            if (read == -1) break
                            output.write(buf, 0, read)
                            total += read
                        }
                    }
                }
                total
            } finally {
                conn.disconnect()
            }
        }
}
