package com.wird.quran.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ayahs",
    indices = [
        Index(value = ["pageNumber"]),
        Index(value = ["surahNumber", "ayahNumber"], unique = true)
    ]
)
data class AyahEntity(
    @PrimaryKey val globalNumber: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val pageNumber: Int,
    val juzNumber: Int,
    val textUthmani: String,
    val textNormalized: String
)

@Entity(
    tableName = "tafsir",
    primaryKeys = ["surahNumber", "ayahNumber"]
)
data class TafsirEntity(
    val surahNumber: Int,
    val ayahNumber: Int,
    val textAr: String,
    val sourceName: String = "التفسير الميسّر"
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pageNumber: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val note: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_wird_logs")
data class DailyLogEntity(
    @PrimaryKey val dateIso: String,
    val startPage: Int,
    val endPage: Int,
    val pagesRead: Int,
    val completed: Boolean
)

@Entity(
    tableName = "downloaded_audio",
    primaryKeys = ["reciterId", "surahNumber"]
)
data class DownloadedAudioEntity(
    val reciterId: String,
    val surahNumber: Int,
    val localDirPath: String,
    val ayahCount: Int,
    val sizeBytes: Long,
    val downloadedAtEpochMs: Long = System.currentTimeMillis()
)
