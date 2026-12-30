package com.wird.quran.data.repository

import android.content.Context
import com.wird.quran.data.local.DownloadedAudioEntity
import com.wird.quran.data.local.WirdDao
import com.wird.quran.data.model.Reciter
import com.wird.quran.data.remote.OpenDataClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class AudioRepository(
    private val context: Context,
    private val dao: WirdDao
) {
    private val baseAudioDir: File
        get() = File(context.filesDir, "quran_audio").apply { mkdirs() }

    /**
     * Builds EveryAyah streaming URL for a single ayah.
     * Example: https://everyayah.com/data/Husary_128kbps/001001.mp3
     */
    fun ayahStreamUrl(reciter: Reciter, surahNumber: Int, ayahNumber: Int): String {
        val fileName = formatAyahFileName(surahNumber, ayahNumber)
        return "https://everyayah.com/data/${reciter.everyAyahFolder}/$fileName"
    }

    fun localAyahFile(reciter: Reciter, surahNumber: Int, ayahNumber: Int): File {
        val surahDir = File(baseAudioDir, "${reciter.id}/${String.format(Locale.US, "%03d", surahNumber)}")
        return File(surahDir, formatAyahFileName(surahNumber, ayahNumber))
    }

    fun isAyahDownloaded(reciter: Reciter, surahNumber: Int, ayahNumber: Int): Boolean {
        val local = localAyahFile(reciter, surahNumber, ayahNumber)
        return local.exists() && local.length() > 1024L
    }

    fun ayahPlayUri(reciter: Reciter, surahNumber: Int, ayahNumber: Int): String {
        val local = localAyahFile(reciter, surahNumber, ayahNumber)
        return if (local.exists() && local.length() > 1024L) {
            local.toURI().toString()
        } else {
            ayahStreamUrl(reciter, surahNumber, ayahNumber)
        }
    }

    fun estimateSurahSizeMb(ayahCount: Int, reciter: Reciter = Reciter.HUSARY): Double {
        val kbPerAyah = when {
            reciter.bitrateKbps >= 192 -> 205.0
            else -> 135.0
        }
        return (ayahCount * kbPerAyah) / 1024.0
    }

    suspend fun downloadSurahOffline(
        reciter: Reciter,
        surahNumber: Int,
        ayahCount: Int,
        isCancelled: () -> Boolean = { false },
        onProgress: (downloaded: Int, total: Int) -> Unit = { _, _ -> }
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val surahDir = File(baseAudioDir, "${reciter.id}/${String.format(Locale.US, "%03d", surahNumber)}")
            surahDir.mkdirs()
            var totalBytes = 0L
            for (ayah in 1..ayahCount) {
                if (isCancelled()) {
                    throw IllegalStateException("تم إلغاء التحميل بواسطة المستخدم")
                }
                val target = File(surahDir, formatAyahFileName(surahNumber, ayah))
                if (!target.exists() || target.length() < 1024L) {
                    val url = ayahStreamUrl(reciter, surahNumber, ayah)
                    totalBytes += OpenDataClient.downloadFile(url, target)
                } else {
                    totalBytes += target.length()
                }
                onProgress(ayah, ayahCount)
            }
            dao.upsertDownloadedAudio(
                DownloadedAudioEntity(
                    reciterId = reciter.id,
                    surahNumber = surahNumber,
                    localDirPath = surahDir.absolutePath,
                    ayahCount = ayahCount,
                    sizeBytes = totalBytes
                )
            )
            totalBytes
        }
    }

    suspend fun deleteDownloadedSurah(reciterId: String, surahNumber: Int) = withContext(Dispatchers.IO) {
        val dir = File(baseAudioDir, "$reciterId/${String.format(Locale.US, "%03d", surahNumber)}")
        if (dir.exists()) dir.deleteRecursively()
        dao.deleteDownloadedAudio(reciterId, surahNumber)
    }

    private fun formatAyahFileName(surah: Int, ayah: Int): String =
        String.format(Locale.US, "%03d%03d.mp3", surah, ayah)
}
