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
import com.wird.quran.data.model.MushafRenderMode
import com.wird.quran.data.model.PinnedHomeItem
import com.wird.quran.data.model.ReadingTheme
import com.wird.quran.data.model.Reciter
import com.wird.quran.data.model.SurahMeta
import com.wird.quran.data.remote.AppUpdateInfo
import com.wird.quran.data.remote.AppUpdater
import com.wird.quran.data.remote.UpdateUiState
import com.wird.quran.data.repository.AdhkarRepository
import com.wird.quran.data.repository.AudioRepository
import com.wird.quran.data.repository.BackupRepository
import com.wird.quran.data.repository.MushafImageRepository
import com.wird.quran.data.repository.QuranRepository
import com.wird.quran.domain.DayPrayerTimes
import com.wird.quran.domain.DynamicAdhkarWindow
import com.wird.quran.domain.KhatmahPacingStrategy
import com.wird.quran.domain.PrayerTimesCalculator
import com.wird.quran.domain.QiblaCalculator
import com.wird.quran.domain.QuranSearchMode
import com.wird.quran.domain.QuranSearchSummary
import com.wird.quran.domain.UnifiedJumpParser
import com.wird.quran.domain.UnifiedJumpTarget
import com.wird.quran.domain.WirdCalculator
import com.wird.quran.domain.WirdDivisionMode
import com.wird.quran.domain.WirdTodayPlan
import com.wird.quran.notifications.AdhanScheduler
import com.wird.quran.notifications.WirdReminderWorker
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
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
    val mushafImageRepository = MushafImageRepository(application)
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

    private val _mushafImagesProgress = MutableStateFlow<Pair<Int, Int>?>(null)
    val mushafImagesProgress: StateFlow<Pair<Int, Int>?> = _mushafImagesProgress.asStateFlow()

    private val _mushafImagesCount = MutableStateFlow(0)
    val mushafImagesCount: StateFlow<Int> = _mushafImagesCount.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _pagesVisitedToday = MutableStateFlow<Set<Int>>(emptySet())
    val pagesVisitedToday: StateFlow<Set<Int>> = _pagesVisitedToday.asStateFlow()

    private val _searchResults = MutableStateFlow<List<AyahEntity>>(emptyList())
    val searchResults: StateFlow<List<AyahEntity>> = _searchResults.asStateFlow()

    private val _searchSummary = MutableStateFlow(QuranSearchSummary())
    val searchSummary: StateFlow<QuranSearchSummary> = _searchSummary.asStateFlow()

    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _currentTafsir = MutableStateFlow<TafsirEntity?>(null)
    val currentTafsir: StateFlow<TafsirEntity?> = _currentTafsir.asStateFlow()

    private val _audioDownloadProgress = MutableStateFlow<Pair<Int, Int>?>(null)
    val audioDownloadProgress: StateFlow<Pair<Int, Int>?> = _audioDownloadProgress.asStateFlow()

    private val _downloadingSurahNumber = MutableStateFlow<Int?>(null)
    val downloadingSurahNumber: StateFlow<Int?> = _downloadingSurahNumber.asStateFlow()

    @Volatile
    private var cancelAudioDownloadRequested: Boolean = false

    private val _adhkarProgress = MutableStateFlow<Map<String, Int>>(emptyMap())
    val adhkarProgress: StateFlow<Map<String, Int>> = _adhkarProgress.asStateFlow()

    // Volume keys page turn event stream (+1 next page, -1 previous page)
    private val _volumePageEvents = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val volumePageEvents = _volumePageEvents.asSharedFlow()

    val audioController = AudioPlayerController(
        context = application,
        audioRepository = audioRepository,
        onActiveAyahChanged = { _, _, page ->
            viewModelScope.launch { prefs.setLastReadPage(page) }
        },
        onListeningMinuteCompleted = {
            viewModelScope.launch { prefs.addListeningMinutes(1) }
        },
        onSurahCompleted = { finishedSurah ->
            if (finishedSurah in 1..113) {
                playSurah(finishedSurah + 1, 1)
            }
        }
    )
    val audioState: StateFlow<AudioUiState> = audioController.state

    init {
        viewModelScope.launch {
            _quranReady.value = quranRepository.hasQuranDownloaded()
            _tafsirReady.value = quranRepository.hasTafsirDownloaded()
            _mushafImagesCount.value = mushafImageRepository.countDownloadedPages()
            checkForAppUpdate(manual = false)
        }
    }

    fun emitVolumePageTurn(delta: Int) {
        _volumePageEvents.tryEmit(delta)
    }

    fun currentWirdPlan(state: UserPrefsState, logs: List<DailyLogEntity> = dailyLogs.value): WirdTodayPlan {
        val completedLogs = logs.filter { it.completed }
        val avgPages = if (completedLogs.isNotEmpty()) {
            completedLogs.map { it.pagesRead }.average()
        } else null
        return WirdCalculator.computeTodayPlan(
            currentPage = state.khatmahCurrentPage,
            configuredDailyPages = state.dailyPagesTarget,
            startDateIso = state.khatmahStartDateIso,
            targetDays = state.khatmahTargetDays,
            restDayDateIso = state.restDayDateIso,
            actualAvgPagesPerDay = avgPages,
            pacingStrategy = KhatmahPacingStrategy.fromName(state.khatmahPacingStrategy),
            splitAcrossPrayers = state.splitAcrossPrayers,
            maxDailyPagesCap = state.maxDailyPagesCap
        )
    }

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

    fun suggestedAdhkarCategoryId(state: UserPrefsState): String =
        DynamicAdhkarWindow.suggestCategoryId(currentPrayerTimes(state))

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
            _statusMessage.value = "جاري تنزيل النص العثماني (Tanzil) وتقسيم ٦٠٤ صفحة..."
            val qRes = quranRepository.downloadFullQuranUthmani()
            if (qRes.isSuccess) {
                _quranReady.value = true
                prefs.setQuranDataVersion(1)
                _statusMessage.value = "تم تنزيل المصحف أوفلاين. جاري تنزيل التفسير الميسّر..."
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

    fun downloadMadinahMushafImages() {
        if (_mushafImagesProgress.value != null) return
        viewModelScope.launch {
            _mushafImagesProgress.value = 0 to 604
            val res = mushafImageRepository.downloadAllPages { done, total ->
                _mushafImagesProgress.value = done to total
                _mushafImagesCount.value = done
            }
            _mushafImagesProgress.value = null
            _mushafImagesCount.value = mushafImageRepository.countDownloadedPages()
            _statusMessage.value = if (res.isSuccess) {
                "تم تحميل حزمة صور مصحف المدينة (١٥ سطر) بالكامل أوفلاين."
            } else {
                "توقف التحميل مؤقتًا — اضغط استكمال لاحقًا ولن يعيد من الأول."
            }
        }
    }

    fun redownloadMushafPage(pageNumber: Int, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val res = mushafImageRepository.downloadSinglePage(pageNumber)
            _mushafImagesCount.value = mushafImageRepository.countDownloadedPages()
            _statusMessage.value = if (res.isSuccess) {
                "تم إعادة تحميل صفحة $pageNumber بنجاح."
            } else {
                "تعذّر إعادة تحميل صفحة $pageNumber — تأكد من الإنترنت."
            }
            onDone(res.isSuccess)
        }
    }

    fun deleteMadinahMushafImages() {
        viewModelScope.launch {
            mushafImageRepository.deleteAllPages()
            _mushafImagesCount.value = 0
            prefs.setMushafRenderMode(MushafRenderMode.TEXT_UTHMANI)
            _statusMessage.value = "تم حذف صور المصحف وتوفير المساحة."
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
            if (!plan.isRestDay && WirdCalculator.isPageRangeCompleted(updated, plan.startPage, plan.endPage)) {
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
                    pagesRead = plan.pagesToday.coerceAtLeast(1),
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

    fun toggleRestDayToday() {
        viewModelScope.launch {
            val todayIso = LocalDate.now().toString()
            val currentlyRest = prefsState.value.restDayDateIso == todayIso
            prefs.setRestDay(if (currentlyRest) "" else todayIso)
            _statusMessage.value = if (currentlyRest) {
                "تم إلغاء يوم الراحة."
            } else {
                "تم تفعيل يوم راحة/سفر — وردك محفوظ بهدوء بدون ضغط."
            }
        }
    }

    fun moveGoldenRibbon(page: Int, surahNumber: Int, ayahNumber: Int) {
        viewModelScope.launch {
            prefs.setGoldenRibbon(page, surahNumber, ayahNumber)
            val sName = quranRepository.getSurah(surahNumber)?.nameAr ?: ""
            _statusMessage.value = "تم نقل الشريط الذهبي إلى سورة $sName — آية $ayahNumber."
        }
    }

    fun pinSurahToHome(surah: SurahMeta) {
        viewModelScope.launch {
            val id = "surah_${surah.number}"
            val current = prefsState.value.pinnedHomeItems
            if (current.any { it.id == id }) {
                _statusMessage.value = "سورة ${surah.nameAr} مثبتة بالفعل في الرئيسية."
                return@launch
            }
            val item = PinnedHomeItem(
                id = id,
                type = "SURAH",
                surahNumber = surah.number,
                ayahNumber = null,
                pageNumber = surah.startPage,
                labelAr = "سورة ${surah.nameAr}"
            )
            prefs.setPinnedHomeItems(listOf(item) + current)
            _statusMessage.value = "تم تثبيت سورة ${surah.nameAr} على الشاشة الرئيسية."
        }
    }

    fun pinAyahToHome(surahNumber: Int, ayahNumber: Int, pageNumber: Int, snippet: String = "") {
        viewModelScope.launch {
            val id = "ayah_${surahNumber}_${ayahNumber}"
            val current = prefsState.value.pinnedHomeItems
            if (current.any { it.id == id }) {
                _statusMessage.value = "الآية مثبتة بالفعل في الرئيسية."
                return@launch
            }
            val sName = quranRepository.getSurah(surahNumber)?.nameAr ?: ""
            val cleanSnippet = snippet.trim().take(70)
            val item = PinnedHomeItem(
                id = id,
                type = "AYAH",
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                pageNumber = pageNumber,
                labelAr = cleanSnippet.ifBlank { "سورة $sName — آية $ayahNumber" }
            )
            prefs.setPinnedHomeItems(listOf(item) + current)
            _statusMessage.value = "تم تثبيت آية $ayahNumber من سورة $sName على الرئيسية."
        }
    }

    fun unpinHomeItem(id: String) {
        viewModelScope.launch {
            val next = prefsState.value.pinnedHomeItems.filterNot { it.id == id }
            prefs.setPinnedHomeItems(next)
        }
    }

    fun saveWirdPlan(
        dailyPages: Int,
        targetDays: Int,
        startPage: Int,
        divisionMode: String = WirdDivisionMode.BY_PAGES.name,
        pacingStrategy: String = KhatmahPacingStrategy.EVEN.name,
        splitAcrossPrayers: Boolean = false,
        maxDailyPagesCap: Int = 40
    ) {
        viewModelScope.launch {
            prefs.updateWirdPlan(
                startDateIso = LocalDate.now().toString(),
                targetDays = targetDays,
                dailyPages = dailyPages,
                currentPage = startPage,
                divisionMode = divisionMode,
                pacingStrategy = pacingStrategy,
                splitAcrossPrayers = splitAcrossPrayers,
                maxDailyPagesCap = maxDailyPagesCap
            )
            _statusMessage.value = "تم تحديث خطة الورد والختمة الذكية."
        }
    }

    fun saveDualWirdReview(enabled: Boolean, startPage: Int, pagesTarget: Int) {
        viewModelScope.launch {
            prefs.setDualWirdReview(enabled, startPage, pagesTarget)
            _statusMessage.value = if (enabled) "تم تفعيل ورد المراجعة المستقل." else "تم إيقاف ورد المراجعة."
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

    fun handleUnifiedJump(rawQuery: String, onJumpToPage: (Int) -> Unit) {
        when (val target = UnifiedJumpParser.parse(rawQuery)) {
            is UnifiedJumpTarget.Page -> onJumpToPage(target.pageNumber)
            is UnifiedJumpTarget.SurahAyah -> {
                viewModelScope.launch {
                    val ayahs = quranRepository.getAyahsForSurah(target.surahNumber)
                    val matched = ayahs.firstOrNull { it.ayahNumber == target.ayahNumber }
                    val fallback = quranRepository.getSurah(target.surahNumber)?.startPage ?: 1
                    onJumpToPage(matched?.pageNumber ?: fallback)
                }
            }
            is UnifiedJumpTarget.TextQuery -> search(target.query)
        }
    }

    fun search(query: String) {
        searchAdvanced(query)
    }

    fun searchAdvanced(
        query: String,
        mode: QuranSearchMode = QuranSearchMode.SMART,
        revelationFilter: String? = null,
        juzFilter: Int? = null,
        surahFilter: Int? = null
    ) {
        viewModelScope.launch {
            val summary = quranRepository.searchAyahsAdvanced(
                rawQuery = query,
                mode = mode,
                revelationFilter = revelationFilter,
                juzFilter = juzFilter,
                surahFilter = surahFilter
            )
            _searchSummary.value = summary
            _searchResults.value = summary.results
            val trimmed = query.trim()
            if (trimmed.length >= 2 && summary.totalMatchingAyahs > 0) {
                val next = (listOf(trimmed) + _recentSearches.value.filterNot { it == trimmed }).take(6)
                _recentSearches.value = next
            }
        }
    }

    fun loadTafsir(surahNumber: Int, ayahNumber: Int) {
        viewModelScope.launch {
            _currentTafsir.value = quranRepository.getTafsir(surahNumber, ayahNumber)
        }
    }

    fun setTheme(theme: ReadingTheme) = viewModelScope.launch { prefs.setReadingTheme(theme) }
    fun setKeepScreenOn(enabled: Boolean) = viewModelScope.launch { prefs.setKeepScreenOn(enabled) }
    fun setFontScale(scale: Float) = viewModelScope.launch { prefs.setFontScale(scale) }
    fun setMushafRenderMode(mode: MushafRenderMode) = viewModelScope.launch { prefs.setMushafRenderMode(mode) }
    fun setMushafBrightness(value: Float) = viewModelScope.launch { prefs.setMushafBrightness(value) }
    fun setVolumeKeysTurnPage(enabled: Boolean) = viewModelScope.launch { prefs.setVolumeKeysTurnPage(enabled) }
    fun setAutoScrollSpeed(speed: Float) = viewModelScope.launch { prefs.setAutoScrollSpeed(speed) }

    fun setReciter(reciter: Reciter) {
        viewModelScope.launch { prefs.setSelectedReciter(reciter) }
        audioController.switchReciter(reciter)
    }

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
        if (_downloadingSurahNumber.value != null) return
        cancelAudioDownloadRequested = false
        viewModelScope.launch {
            _downloadingSurahNumber.value = surah.number
            _audioDownloadProgress.value = 0 to surah.ayahCount
            val res = audioRepository.downloadSurahOffline(
                reciter = reciter,
                surahNumber = surah.number,
                ayahCount = surah.ayahCount,
                isCancelled = { cancelAudioDownloadRequested }
            ) { done, total ->
                _audioDownloadProgress.value = done to total
            }
            _audioDownloadProgress.value = null
            _downloadingSurahNumber.value = null
            _statusMessage.value = when {
                res.isSuccess -> "تم تحميل سورة ${surah.nameAr} بصوت ${reciter.shortNameAr} أوفلاين."
                cancelAudioDownloadRequested -> "تم إيقاف تحميل سورة ${surah.nameAr} — يمكنك الاستكمال لاحقًا."
                else -> "توقف تحميل سورة ${surah.nameAr} — اضغط مجددًا للاستكمال من آخر آية."
            }
        }
    }

    fun cancelAudioDownload() {
        cancelAudioDownloadRequested = true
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
        if (enabled) rescheduleAdhanIfEnabled() else AdhanScheduler.cancelAll(getApplication())
    }

    fun setAdhanShortSound(enabled: Boolean) = viewModelScope.launch {
        prefs.setAdhanShortSound(enabled)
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

    fun checkForAppUpdate(manual: Boolean = true) {
        if (_updateState.value is UpdateUiState.Downloading) return
        viewModelScope.launch {
            if (manual) _updateState.value = UpdateUiState.Checking
            val res = AppUpdater.checkForUpdate()
            val info = res.getOrNull()
            when {
                info != null -> _updateState.value = UpdateUiState.Available(info)
                manual && com.wird.quran.BuildConfig.GITHUB_RELEASES_REPO.isBlank() -> {
                    _updateState.value = UpdateUiState.Idle
                    _statusMessage.value = "التحديث التلقائي جاهز — أضف رابط مستودع GitHub في build.gradle.kts لتفعيله."
                }
                manual && res.isSuccess -> {
                    _updateState.value = UpdateUiState.UpToDate
                    _statusMessage.value = "أنت تستخدم أحدث إصدار بالفعل (${com.wird.quran.BuildConfig.VERSION_NAME})."
                }
                manual -> {
                    _updateState.value = UpdateUiState.Error(
                        info = null,
                        messageAr = "تعذّر التحقق من التحديثات الآن — تأكد من الاتصال بالإنترنت وحاول مرة أخرى."
                    )
                }
                else -> _updateState.value = UpdateUiState.Idle
            }
        }
    }

    fun downloadAndInstallUpdate(info: AppUpdateInfo) {
        if (_updateState.value is UpdateUiState.Downloading) return
        viewModelScope.launch {
            _updateState.value = UpdateUiState.Downloading(info, 0L, info.apkSizeBytes)
            val res = AppUpdater.downloadApk(getApplication(), info) { done, total ->
                _updateState.value = UpdateUiState.Downloading(info, done, total)
            }
            if (res.isSuccess) {
                val apkFile = res.getOrThrow()
                _updateState.value = UpdateUiState.ReadyToInstall(info, apkFile)
                if (AppUpdater.canInstallPackages(getApplication())) {
                    AppUpdater.launchInAppInstaller(getApplication(), apkFile)
                }
            } else {
                _updateState.value = UpdateUiState.Error(
                    info = info,
                    messageAr = "توقف تحميل التحديث — تأكد من الاتصال وحاول مجددًا."
                )
            }
        }
    }

    fun dismissUpdateDialog() {
        _updateState.value = UpdateUiState.Idle
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    override fun onCleared() {
        audioController.release()
        super.onCleared()
    }
}
