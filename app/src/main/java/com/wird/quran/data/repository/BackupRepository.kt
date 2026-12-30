package com.wird.quran.data.repository

import com.wird.quran.data.local.BookmarkEntity
import com.wird.quran.data.local.DailyLogEntity
import com.wird.quran.data.local.UserPreferences
import com.wird.quran.data.local.UserPrefsState
import com.wird.quran.data.local.WirdDao
import com.wird.quran.data.model.BackupBookmark
import com.wird.quran.data.model.BackupPayload
import com.wird.quran.data.model.ReadingTheme
import com.wird.quran.data.model.Reciter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class BackupRepository(
    private val dao: WirdDao,
    private val prefs: UserPreferences
) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    suspend fun exportToJson(state: UserPrefsState): String = withContext(Dispatchers.IO) {
        val logs = dao.getAllDailyLogs().filter { it.completed }.map { it.dateIso }
        val bookmarks = dao.getAllBookmarks().map {
            BackupBookmark(
                pageNumber = it.pageNumber,
                surahNumber = it.surahNumber,
                ayahNumber = it.ayahNumber,
                note = it.note,
                createdAtEpochMs = it.createdAtEpochMs
            )
        }
        val payload = BackupPayload(
            exportedAtEpochMs = System.currentTimeMillis(),
            lastReadPage = state.lastReadPage,
            dailyPagesTarget = state.dailyPagesTarget,
            khatmahStartDateIso = state.khatmahStartDateIso,
            khatmahTargetDays = state.khatmahTargetDays,
            khatmahCurrentPage = state.khatmahCurrentPage,
            khatmahDivisionMode = state.khatmahDivisionMode,
            khatmahPacingStrategy = state.khatmahPacingStrategy,
            splitAcrossPrayers = state.splitAcrossPrayers,
            maxDailyPagesCap = state.maxDailyPagesCap,
            pinnedHomeItems = state.pinnedHomeItems,
            totalKhatmahsCompleted = state.totalKhatmahsCompleted,
            ribbonPage = state.ribbonPage,
            ribbonSurah = state.ribbonSurah,
            ribbonAyah = state.ribbonAyah,
            reviewEnabled = state.reviewEnabled,
            reviewStartPage = state.reviewStartPage,
            reviewPagesTarget = state.reviewPagesTarget,
            readingTheme = state.readingTheme.name,
            keepScreenOn = state.keepScreenOn,
            quranFontScale = state.quranFontScale,
            selectedCityId = state.selectedCityId,
            selectedReciterId = state.selectedReciter.id,
            totalListeningMinutes = state.totalListeningMinutes,
            completedDaysIso = logs,
            bookmarks = bookmarks
        )
        json.encodeToString(payload)
    }

    suspend fun importFromJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val p = json.decodeFromString<BackupPayload>(rawJson)
            prefs.setLastReadPage(p.lastReadPage)
            prefs.updateWirdPlan(
                startDateIso = p.khatmahStartDateIso,
                targetDays = p.khatmahTargetDays,
                dailyPages = p.dailyPagesTarget,
                currentPage = p.khatmahCurrentPage,
                divisionMode = p.khatmahDivisionMode,
                pacingStrategy = p.khatmahPacingStrategy,
                splitAcrossPrayers = p.splitAcrossPrayers,
                maxDailyPagesCap = p.maxDailyPagesCap
            )
            if (p.pinnedHomeItems.isNotEmpty()) {
                prefs.setPinnedHomeItems(p.pinnedHomeItems)
            }
            prefs.setGoldenRibbon(p.ribbonPage, p.ribbonSurah, p.ribbonAyah)
            prefs.setDualWirdReview(p.reviewEnabled, p.reviewStartPage, p.reviewPagesTarget)
            if (p.totalListeningMinutes > 0) {
                prefs.addListeningMinutes(p.totalListeningMinutes)
            }
            runCatching { ReadingTheme.valueOf(p.readingTheme) }.getOrNull()?.let {
                prefs.setReadingTheme(it)
            }
            prefs.setKeepScreenOn(p.keepScreenOn)
            prefs.setFontScale(p.quranFontScale)
            prefs.setPrayerCity(p.selectedCityId)
            prefs.setSelectedReciter(Reciter.fromId(p.selectedReciterId))

            p.completedDaysIso.forEach { day ->
                dao.upsertDailyLog(
                    DailyLogEntity(
                        dateIso = day,
                        startPage = 1,
                        endPage = p.dailyPagesTarget,
                        pagesRead = p.dailyPagesTarget,
                        completed = true
                    )
                )
            }
            p.bookmarks.forEach { bm ->
                dao.insertBookmark(
                    BookmarkEntity(
                        pageNumber = bm.pageNumber,
                        surahNumber = bm.surahNumber,
                        ayahNumber = bm.ayahNumber,
                        note = bm.note,
                        createdAtEpochMs = bm.createdAtEpochMs
                    )
                )
            }
            p.bookmarks.size
        }
    }
}
