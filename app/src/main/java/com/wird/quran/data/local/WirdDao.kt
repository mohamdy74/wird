package com.wird.quran.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WirdDao {
    // Ayahs
    @Query("SELECT COUNT(*) FROM ayahs")
    suspend fun countAyahs(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(items: List<AyahEntity>)

    @Query("SELECT * FROM ayahs WHERE pageNumber = :pageNumber ORDER BY globalNumber ASC")
    suspend fun getAyahsForPage(pageNumber: Int): List<AyahEntity>

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    suspend fun getAyahsForSurah(surahNumber: Int): List<AyahEntity>

    @Query("SELECT * FROM ayahs WHERE textNormalized LIKE '%' || :query || '%' ORDER BY globalNumber ASC LIMIT 120")
    suspend fun searchAyahs(query: String): List<AyahEntity>

    @Query("SELECT * FROM ayahs ORDER BY globalNumber ASC")
    suspend fun getAllAyahs(): List<AyahEntity>

    // Tafsir
    @Query("SELECT COUNT(*) FROM tafsir")
    suspend fun countTafsir(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTafsir(items: List<TafsirEntity>)

    @Query("SELECT * FROM tafsir WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber LIMIT 1")
    suspend fun getTafsir(surahNumber: Int, ayahNumber: Int): TafsirEntity?

    // Bookmarks & Notes
    @Query("SELECT * FROM bookmarks ORDER BY createdAtEpochMs DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAtEpochMs DESC")
    suspend fun getAllBookmarks(): List<BookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    // Daily Wird Logs
    @Query("SELECT * FROM daily_wird_logs ORDER BY dateIso DESC")
    fun observeDailyLogs(): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_wird_logs ORDER BY dateIso DESC")
    suspend fun getAllDailyLogs(): List<DailyLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLog(log: DailyLogEntity)

    @Query("DELETE FROM daily_wird_logs")
    suspend fun clearDailyLogs()

    // Downloaded Audio
    @Query("SELECT * FROM downloaded_audio ORDER BY downloadedAtEpochMs DESC")
    fun observeDownloadedAudio(): Flow<List<DownloadedAudioEntity>>

    @Query("SELECT * FROM downloaded_audio WHERE reciterId = :reciterId AND surahNumber = :surahNumber LIMIT 1")
    suspend fun getDownloadedSurah(reciterId: String, surahNumber: Int): DownloadedAudioEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownloadedAudio(item: DownloadedAudioEntity)

    @Query("DELETE FROM downloaded_audio WHERE reciterId = :reciterId AND surahNumber = :surahNumber")
    suspend fun deleteDownloadedAudio(reciterId: String, surahNumber: Int)
}
