package com.wird.quran.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wird.quran.audio.AudioPlayerController
import com.wird.quran.audio.AudioUiState
import com.wird.quran.data.local.AyahEntity
import com.wird.quran.data.local.BookmarkEntity
import com.wird.quran.data.local.DailyLogEntity
import com.wird.quran.data.local.DownloadedAudioEntity
import com.wird.quran.data.local.TafsirEntity
import com.wird.quran.data.local.UserPreferences
import com.wird.quran.data.local.UserPrefsState
import com.wird.quran.data.local.WirdDatabase
import com.wird.quran.data.model.AdhkarCategory
import com.wird.quran.data.model.CalcMethodOption
import com.wird.quran.data.model.CityInfo
import com.wird.quran.data.model.JuzMeta
import com.wird.quran.data.model.MadhabOption
import com.wird.quran.data.model.ReadingTheme
import com.wird.quran.data.model.Reciter
import com.wird.quran.data.model.SurahMeta
import com.wird.quran.data.repository.AdhkarRepository
import com.wird.quran.data.repository.AudioRepository
import com.wird.quran.data.repository.BackupRepository
import com.wird.quran.data.repository.QuranRepository
import com.wird.quran.domain.DayPrayerTimes
import com.wird.quran.domain.PrayerTimesCalculator
import com.wird.quran.domain.QiblaCalculator
import com.wird.quran.domain.WirdCalculator
import com.wird.quran.domain.WirdTodayPlan
import com.wird.quran.notifications.AdhanScheduler
import com.wird.quran.notifications.WirdReminderWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class WirdViewModel(application: Application) : AndroidViewModel(application) {
    private val db = WirdDatabase.getInstance(application)
    private val dao = db.wirdDao()
    private val prefs = UserPreferences(application)
    val quranRepository = QuranRepository(application, dao)
    val audioRepository = AudioRepository(application, dao)
    val adhkarRepository = AdhkarRepository(application)
    private val backupRepository = BackupRepository(dao, prefs)

    val prefsState: StateFlow<UserPrefsState> = prefs.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPrefsState())

    val bookmarks: StateFlow<List<BookmarkEntity>> = dao.observeBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyLogs: StateFlow<List<DailyLogEntity>> = dao.observeDailyLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedAudio: StateFlow<List<DownloadedAudioEntity>> = dao.observeDownloadedAudio()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val surahs: List<SurahMeta> get() = quranRepository.surahs
    val juzList: List<JuzMeta> get() = quranRepository.juzList
    val cities: List<CityInfo> get() = quranRepository.cities
    val adhkarCategories: List<AdhkarCategory> get() = adhkarRepository.categories

    private val _quranReady = MutableStateFlow(false)
    val quranReady: StateFlow<Boolean> = _quranReady.asStateFlow()

    private val _tafsirReady = MutableStateFlow(false)
    val tafsirReady: StateFlow<Boolean> = _tafsirReady.asStateFlow()

    private val _isDownloadingData = MutableStateFlow(false)
    val isDownloadingData: StateFlow<Boolean> = _isDownloadingData.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _pagesVisitedToday = MutableStateFlow<Set<Int>>(emptySet())
    val pagesVisitedToday: StateFlow<Set<Int>> = _pagesVisitedToday.asStateFlow()

    private val _searchResults = MutableStateFlow<List<AyahEntity>>(emptyList())
    val searchResults: StateFlow<List<AyahEntity>> = _searchResults.asStateFlow()

    private val _currentTafsir = MutableStateFlow<TafsirEntity?>(null)
    val currentTafsir: StateFlow<TafsirEntity?> = _currentTafsir.asStateFlow()

    private val _audioDownloadProgress = MutableStateFlow<Pair<Int, Int>?>(null)
    val audioDownloadProgress: StateFlow<Pair<Int, Int>?> = _audioDownloadProgress.asStateFlow()

    private val _adhkarProgress = MutableStateFlow<Map<String, Int>>(emptyMap())
    val adhkarProgress: StateFlow<Map<String, Int>> = _adhkarProgress.asStateFlow()

    val audioController = AudioPlayerController(
        context = application,
        audioRepository = audioRepository,
        onActiveAyahChanged = { _, _, page ->
            viewModelScope.launch {
                prefs.setLastReadPage(page)
            }
        }
    )
    val audioState: StateFlow<AudioUiState> = audioController.state

    init {
        viewModelScope.launch {
            _quranReady.value = quranRepository.hasQuranDownloaded()
            _tafsirReady.value = quranRepository.hasTafsirDownloaded()
        }
    }

    fun currentWirdPlan(state: UserPrefsState): WirdTodayPlan =
        WirdCalculator.computeTodayPlan(
            currentPage = state.khatmahCurrentPage,
            configuredDailyPages = state.dailyPagesTarget,
            startDateIso = state.khatmahStartDateIso,
            targetDays = state.khatmahTargetDays
        )

    fun currentCity(state: UserPrefsState): CityInfo =
        cities.firstOrNull { it.id == state.selectedCityId } ?: cities.first()

    fun currentPrayerTimes(state: UserPrefsState): DayPrayerTimes {
        val city = currentCity(state)
        val lat = if (state.useCustomCoords) state.customLat else city.lat
        val lng = if (state.useCustomCoords) state.customLng else city.lng
        return PrayerTimesCalculator.calculate(
            lat = lat,
            lng = lng,
            timeZoneId = city.timeZoneId,
            methodOption = state.calcMethod,
            madhabOption = state.madhab,
            offsetFajrMin = state.offsetFajrMin,
            offsetDhuhrMin = state.offsetDhuhrMin,
            offsetAsrMin = state.offsetAsrMin,
            offsetMaghribMin = state.offsetMaghribMin,
            offsetIshaMin = state.offsetIshaMin
        )
    }

    fun qiblaBearing(state: UserPrefsState): Double {
        val city = currentCity(state)
        val lat = if (state.useCustomCoords) state.customLat else city.lat
        val lng = if (state.useCustomCoords) state.customLng else city.lng
        return QiblaCalculator.bearingDegrees(lat, lng)
    }

    fun downloadQuranAndTafsir() {
        if (_isDownloadingData.value) return
        viewModelScope.launch {
            _isDownloadingData.value = true
            _statusMessage.value = "جاري تنزيل النص العثماني (Tanzil) وتقسيم الـ ٦٠٤ صفحة..."
            val qRes = quranRepository.downloadFullQuranUthmani()
            if (qRes.isSuccess) {
                _quranReady.value = true
                prefs.setQuranDataVersion(1)
                _statusMessage.value = "تم تنزيل المصحف كاملًا أوفلاين. جاري تنزيل التفسير الميسّر..."
                val tRes = quranRepository.downloadTafsirMuyassar()
                if (tRes.isSuccess) {
                    _tafsirReady.value = true
                    prefs.setTafsirLoaded(true)
                    _statusMessage.value = "تم تجهيز المصحف والتفسير الميسّر بالكامل للعمل أوفلاين."
                } else {
                    _statusMessage.value = "تم تنزيل المصحف بنجاح، وتأجل التفسير — يمكنك تحميله لاحقًا."
                }
            } else {
                _statusMessage.value = "تعذّر التنزيل الآن — تأكد من الاتصال بالإنترنت وحاول مرة أخرى."
            }
            _isDownloadingData.value = false
        }
    }

    fun onPageRead(page: Int) {
        val safePage = page.coerceIn(1, 604)
        viewModelScope.launch {
            prefs.setLastReadPage(safePage)
            val updated = _pagesVisitedToday.value + safePage
            _pagesVisitedToday.value = updated
            val state = prefsState.value
            val plan = currentWirdPlan(state)
            if (WirdCalculator.isPageRangeCompleted(updated, plan.startPage, plan.endPage)) {
                markTodayWirdComplete(plan)
            }
        }
    }

    fun markTodayWirdComplete(plan: WirdTodayPlan = currentWirdPlan(prefsState.value)) {
        viewModelScope.launch {
            val todayIso = LocalDate.now().toString()
            dao.upsertDailyLog(
                DailyLogEntity(
                    dateIso = todayIso,
                    startPage = plan.startPage,
                    endPage = plan.endPage,
                    pagesRead = plan.pagesToday,
                    completed = true
                )
            )
            val completedKhatmah = plan.endPage >= WirdCalculator.TOTAL_MUSHAF_PAGES
            val nextPage = if (completedKhatmah) 1 else (plan.endPage + 1)
            prefs.advanceKhatmahPage(nextPage, completedKhatmah)
            _pagesVisitedToday.value = emptySet()
            _statusMessage.value = if (completedKhatmah) {
                "مبارك إتمام الختمة! تقبّل الله منك."
            } else {
                "تم تسجيل ورد النهاردة كمكتمل — بارك الله فيك."
            }
        }
    }

    fun saveWirdPlan(dailyPages: Int, targetDays: Int, startPage: Int) {
        viewModelScope.launch {
            prefs.updateWirdPlan(
                startDateIso = LocalDate.now().toString(),
                targetDays = targetDays,
                dailyPages = dailyPages,
                currentPage = startPage
            )
            _statusMessage.value = "تم تحديث خطة الورد والختمة."
        }
    }

    fun addBookmark(page: Int, surahNumber: Int, ayahNumber: Int, note: String) {
        viewModelScope.launch {
            dao.insertBookmark(
                BookmarkEntity(
                    pageNumber = page,
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    note = note.trim()
                )
            )
            _statusMessage.value = "تم حفظ العلامة المرجعية."
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { dao.deleteBookmark(id) }
    }

    fun search(query: String) {
        viewModelScope.launch { _searchResults.value = quranRepository.searchAyahs(query) }
    }

    fun loadTafsir(surahNumber: Int, ayahNumber: Int) {
        viewModelScope.launch {
            _currentTafsir.value = quranRepository.getTafsir(surahNumber, ayahNumber)
        }
    }

    fun setTheme(theme: ReadingTheme) = viewModelScope.launch { prefs.setReadingTheme(theme) }
    fun setKeepScreenOn(enabled: Boolean) = viewModelScope.launch { prefs.setKeepScreenOn(enabled) }
    fun setFontScale(scale: Float) = viewModelScope.launch { prefs.setFontScale(scale) }
    fun setReciter(reciter: Reciter) = viewModelScope.launch { prefs.setSelectedReciter(reciter) }

    fun playSurah(surahNumber: Int, startAyah: Int = 1) {
        viewModelScope.launch {
            val ayahs = quranRepository.getAyahsForSurah(surahNumber)
            if (ayahs.isEmpty()) {
                _statusMessage.value = "حمّل نص المصحف أولًا من الشاشة الرئيسية أو المصحف لتشغيل التلاوة."
                return@launch
            }
            val startIdx = ayahs.indexOfFirst { it.ayahNumber >= startAyah }.coerceAtLeast(0)
            val surahName = quranRepository.getSurah(surahNumber)?.nameAr ?: ""
            audioController.playAyahs(ayahs, startIdx, prefsState.value.selectedReciter, surahName)
        }
    }

    fun downloadSurahOffline(surah: SurahMeta, reciter: Reciter) {
        viewModelScope.launch {
            _audioDownloadProgress.value = 0 to surah.ayahCount
            val res = audioRepository.downloadSurahOffline(reciter, surah.number, surah.ayahCount) { done, total ->
                _audioDownloadProgress.value = done to total
            }
            _audioDownloadProgress.value = null
            _statusMessage.value = if (res.isSuccess) {
                "تم تحميل سورة ${surah.nameAr} بصوت ${reciter.shortNameAr} أوفلاين."
            } else {
                "تعذّر تحميل سورة ${surah.nameAr} — تحقق من الإنترنت."
            }
        }
    }

    fun deleteDownloadedSurah(item: DownloadedAudioEntity) {
        viewModelScope.launch { audioRepository.deleteDownloadedSurah(item.reciterId, item.surahNumber) }
    }

    fun incrementDhikr(id: String, maxCount: Int) {
        val current = _adhkarProgress.value[id] ?: 0
        if (current < maxCount) {
            _adhkarProgress.value = _adhkarProgress.value + (id to (current + 1))
        }
    }

    fun resetDhikrCategory(category: AdhkarCategory) {
        val next = _adhkarProgress.value.toMutableMap()
        category.items.forEach { next.remove(it.id) }
        _adhkarProgress.value = next
    }

    fun setReminder(enabled: Boolean, hour: Int, minute: Int, eveningGentle: Boolean) {
        viewModelScope.launch {
            prefs.setReminder(enabled, hour, minute, eveningGentle)
            if (enabled) {
                WirdReminderWorker.scheduleDaily(getApplication(), hour, minute)
            } else {
                WirdReminderWorker.cancel(getApplication())
            }
        }
    }

    fun setCity(cityId: String) = viewModelScope.launch {
        prefs.setPrayerCity(cityId)
        rescheduleAdhanIfEnabled()
    }

    fun setCustomCoords(lat: Double, lng: Double) = viewModelScope.launch {
        prefs.setCustomCoords(lat, lng)
        rescheduleAdhanIfEnabled()
    }

    fun setCalcOptions(method: CalcMethodOption, madhab: MadhabOption) = viewModelScope.launch {
        prefs.setCalcOptions(method, madhab)
        rescheduleAdhanIfEnabled()
    }

    fun setOffsets(fajr: Int, dhuhr: Int, asr: Int, maghrib: Int, isha: Int) = viewModelScope.launch {
        prefs.setPrayerOffsets(fajr, dhuhr, asr, maghrib, isha)
        rescheduleAdhanIfEnabled()
    }

    fun setAdhanEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.setAdhanEnabled(enabled)
        if (enabled) {
            rescheduleAdhanIfEnabled()
        } else {
            AdhanScheduler.cancelAll(getApplication())
        }
    }

    private fun rescheduleAdhanIfEnabled() {
        val state = prefsState.value
        if (!state.adhanNotificationsEnabled) return
        val city = currentCity(state)
        AdhanScheduler.scheduleDayPrayers(getApplication(), currentPrayerTimes(state), city.timeZoneId)
    }

    suspend fun exportBackupJson(): String = backupRepository.exportToJson(prefsState.value)

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            val res = backupRepository.importFromJson(rawJson)
            _statusMessage.value = if (res.isSuccess) {
                "تم استعادة النسخة الاحتياطية بنجاح (${res.getOrNull() ?: 0} علامة)."
            } else {
                "ملف النسخة الاحتياطية غير صالح."
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    override fun onCleared() {
        audioController.release()
        super.onCleared()
    }
}
