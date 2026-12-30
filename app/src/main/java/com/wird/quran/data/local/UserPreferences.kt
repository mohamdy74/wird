package com.wird.quran.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.wird.quran.data.model.CalcMethodOption
import com.wird.quran.data.model.MadhabOption
import com.wird.quran.data.model.MushafRenderMode
import com.wird.quran.data.model.PinnedHomeItem
import com.wird.quran.data.model.ReadingTheme
import com.wird.quran.data.model.Reciter
import com.wird.quran.domain.KhatmahPacingStrategy
import com.wird.quran.domain.WirdDivisionMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "wird_prefs")

data class UserPrefsState(
    val lastReadPage: Int = 1,
    val readingTheme: ReadingTheme = ReadingTheme.LIGHT,
    val keepScreenOn: Boolean = true,
    val quranFontScale: Float = 1.0f,
    val mushafRenderMode: MushafRenderMode = MushafRenderMode.TEXT_UTHMANI,
    val mushafBrightness: Float = -1f, // -1f means follow system brightness
    val volumeKeysTurnPage: Boolean = true,
    val autoScrollSpeed: Float = 0f, // 0f = off
    val ribbonPage: Int = 1,
    val ribbonSurah: Int = 1,
    val ribbonAyah: Int = 1,
    val dailyPagesTarget: Int = 20,
    val khatmahStartDateIso: String = LocalDate.now().toString(),
    val khatmahTargetDays: Int = 30,
    val khatmahCurrentPage: Int = 1,
    val khatmahDivisionMode: String = WirdDivisionMode.BY_PAGES.name,
    val khatmahPacingStrategy: String = KhatmahPacingStrategy.EVEN.name,
    val splitAcrossPrayers: Boolean = false,
    val maxDailyPagesCap: Int = 40,
    val totalKhatmahsCompleted: Int = 0,
    val restDayDateIso: String = "",
    val reviewEnabled: Boolean = false,
    val reviewStartPage: Int = 1,
    val reviewPagesTarget: Int = 2,
    val totalListeningMinutes: Int = 0,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 6,
    val reminderMinute: Int = 30,
    val gentleEveningReminder: Boolean = true,
    val selectedReciter: Reciter = Reciter.HUSARY,
    val pinnedHomeItems: List<PinnedHomeItem> = emptyList(),
    val selectedCityId: String = "cairo",
    val useCustomCoords: Boolean = false,
    val customLat: Double = 30.0444,
    val customLng: Double = 31.2357,
    val calcMethod: CalcMethodOption = CalcMethodOption.EGYPTIAN,
    val madhab: MadhabOption = MadhabOption.SHAFI,
    val offsetFajrMin: Int = 0,
    val offsetDhuhrMin: Int = 0,
    val offsetAsrMin: Int = 0,
    val offsetMaghribMin: Int = 0,
    val offsetIshaMin: Int = 0,
    val adhanNotificationsEnabled: Boolean = false,
    val adhanShortSoundEnabled: Boolean = true,
    val quranDataVersion: Int = 0,
    val tafsirLoaded: Boolean = false
)

class UserPreferences(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val LAST_PAGE = intPreferencesKey("last_read_page")
        val THEME = stringPreferencesKey("reading_theme")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val FONT_SCALE = floatPreferencesKey("quran_font_scale")
        val RENDER_MODE = stringPreferencesKey("mushaf_render_mode")
        val BRIGHTNESS = floatPreferencesKey("mushaf_brightness")
        val VOL_KEYS = booleanPreferencesKey("volume_keys_turn_page")
        val AUTO_SCROLL = floatPreferencesKey("auto_scroll_speed")
        val RIBBON_PAGE = intPreferencesKey("ribbon_page")
        val RIBBON_SURAH = intPreferencesKey("ribbon_surah")
        val RIBBON_AYAH = intPreferencesKey("ribbon_ayah")
        val DAILY_PAGES = intPreferencesKey("daily_pages_target")
        val KHATMAH_START = stringPreferencesKey("khatmah_start_date")
        val KHATMAH_DAYS = intPreferencesKey("khatmah_target_days")
        val KHATMAH_PAGE = intPreferencesKey("khatmah_current_page")
        val KHATMAH_DIVISION_MODE = stringPreferencesKey("khatmah_division_mode")
        val KHATMAH_PACING = stringPreferencesKey("khatmah_pacing_strategy")
        val SPLIT_PRAYERS = booleanPreferencesKey("split_across_prayers")
        val MAX_DAILY_CAP = intPreferencesKey("max_daily_pages_cap")
        val TOTAL_KHATMAHS = intPreferencesKey("total_khatmahs")
        val REST_DAY = stringPreferencesKey("rest_day_date_iso")
        val REVIEW_ENABLED = booleanPreferencesKey("review_enabled")
        val REVIEW_START = intPreferencesKey("review_start_page")
        val REVIEW_PAGES = intPreferencesKey("review_pages_target")
        val LISTENING_MINS = intPreferencesKey("total_listening_minutes")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MIN = intPreferencesKey("reminder_minute")
        val EVENING_REMINDER = booleanPreferencesKey("evening_reminder")
        val RECITER = stringPreferencesKey("selected_reciter")
        val PINNED_ITEMS = stringPreferencesKey("pinned_home_items_json")
        val CITY_ID = stringPreferencesKey("selected_city_id")
        val USE_GPS = booleanPreferencesKey("use_custom_coords")
        val CUSTOM_LAT = doublePreferencesKey("custom_lat")
        val CUSTOM_LNG = doublePreferencesKey("custom_lng")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val MADHAB = stringPreferencesKey("madhab")
        val OFF_FAJR = intPreferencesKey("offset_fajr")
        val OFF_DHUHR = intPreferencesKey("offset_dhuhr")
        val OFF_ASR = intPreferencesKey("offset_asr")
        val OFF_MAGHRIB = intPreferencesKey("offset_maghrib")
        val OFF_ISHA = intPreferencesKey("offset_isha")
        val ADHAN_ENABLED = booleanPreferencesKey("adhan_enabled")
        val ADHAN_SOUND = booleanPreferencesKey("adhan_short_sound")
        val QURAN_VER = intPreferencesKey("quran_data_ver")
        val TAFSIR_LOADED = booleanPreferencesKey("tafsir_loaded")
    }

    val prefsFlow: Flow<UserPrefsState> = context.dataStore.data.map { p ->
        val pinnedList = p[Keys.PINNED_ITEMS]?.let { raw ->
            runCatching { json.decodeFromString<List<PinnedHomeItem>>(raw) }.getOrNull()
        } ?: emptyList()

        UserPrefsState(
            lastReadPage = (p[Keys.LAST_PAGE] ?: 1).coerceIn(1, 604),
            readingTheme = p[Keys.THEME]?.let { runCatching { ReadingTheme.valueOf(it) }.getOrNull() } ?: ReadingTheme.LIGHT,
            keepScreenOn = p[Keys.KEEP_SCREEN_ON] ?: true,
            quranFontScale = (p[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.8f, 1.8f),
            mushafRenderMode = p[Keys.RENDER_MODE]?.let { runCatching { MushafRenderMode.valueOf(it) }.getOrNull() } ?: MushafRenderMode.TEXT_UTHMANI,
            mushafBrightness = p[Keys.BRIGHTNESS] ?: -1f,
            volumeKeysTurnPage = p[Keys.VOL_KEYS] ?: true,
            autoScrollSpeed = (p[Keys.AUTO_SCROLL] ?: 0f).coerceIn(0f, 3f),
            ribbonPage = (p[Keys.RIBBON_PAGE] ?: 1).coerceIn(1, 604),
            ribbonSurah = (p[Keys.RIBBON_SURAH] ?: 1).coerceIn(1, 114),
            ribbonAyah = (p[Keys.RIBBON_AYAH] ?: 1).coerceAtLeast(1),
            dailyPagesTarget = (p[Keys.DAILY_PAGES] ?: 20).coerceIn(1, 604),
            khatmahStartDateIso = p[Keys.KHATMAH_START] ?: LocalDate.now().toString(),
            khatmahTargetDays = (p[Keys.KHATMAH_DAYS] ?: 30).coerceIn(1, 365),
            khatmahCurrentPage = (p[Keys.KHATMAH_PAGE] ?: 1).coerceIn(1, 604),
            khatmahDivisionMode = p[Keys.KHATMAH_DIVISION_MODE] ?: WirdDivisionMode.BY_PAGES.name,
            khatmahPacingStrategy = p[Keys.KHATMAH_PACING] ?: KhatmahPacingStrategy.EVEN.name,
            splitAcrossPrayers = p[Keys.SPLIT_PRAYERS] ?: false,
            maxDailyPagesCap = (p[Keys.MAX_DAILY_CAP] ?: 40).coerceIn(4, 200),
            totalKhatmahsCompleted = p[Keys.TOTAL_KHATMAHS] ?: 0,
            restDayDateIso = p[Keys.REST_DAY] ?: "",
            reviewEnabled = p[Keys.REVIEW_ENABLED] ?: false,
            reviewStartPage = (p[Keys.REVIEW_START] ?: 1).coerceIn(1, 604),
            reviewPagesTarget = (p[Keys.REVIEW_PAGES] ?: 2).coerceIn(1, 40),
            totalListeningMinutes = p[Keys.LISTENING_MINS] ?: 0,
            reminderEnabled = p[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = p[Keys.REMINDER_HOUR] ?: 6,
            reminderMinute = p[Keys.REMINDER_MIN] ?: 30,
            gentleEveningReminder = p[Keys.EVENING_REMINDER] ?: true,
            selectedReciter = Reciter.fromId(p[Keys.RECITER] ?: Reciter.HUSARY.id),
            pinnedHomeItems = pinnedList,
            selectedCityId = p[Keys.CITY_ID] ?: "cairo",
            useCustomCoords = p[Keys.USE_GPS] ?: false,
            customLat = p[Keys.CUSTOM_LAT] ?: 30.0444,
            customLng = p[Keys.CUSTOM_LNG] ?: 31.2357,
            calcMethod = p[Keys.CALC_METHOD]?.let { runCatching { CalcMethodOption.valueOf(it) }.getOrNull() } ?: CalcMethodOption.EGYPTIAN,
            madhab = p[Keys.MADHAB]?.let { runCatching { MadhabOption.valueOf(it) }.getOrNull() } ?: MadhabOption.SHAFI,
            offsetFajrMin = p[Keys.OFF_FAJR] ?: 0,
            offsetDhuhrMin = p[Keys.OFF_DHUHR] ?: 0,
            offsetAsrMin = p[Keys.OFF_ASR] ?: 0,
            offsetMaghribMin = p[Keys.OFF_MAGHRIB] ?: 0,
            offsetIshaMin = p[Keys.OFF_ISHA] ?: 0,
            adhanNotificationsEnabled = p[Keys.ADHAN_ENABLED] ?: false,
            adhanShortSoundEnabled = p[Keys.ADHAN_SOUND] ?: true,
            quranDataVersion = p[Keys.QURAN_VER] ?: 0,
            tafsirLoaded = p[Keys.TAFSIR_LOADED] ?: false
        )
    }

    suspend fun setLastReadPage(page: Int) = context.dataStore.edit { it[Keys.LAST_PAGE] = page.coerceIn(1, 604) }
    suspend fun setReadingTheme(theme: ReadingTheme) = context.dataStore.edit { it[Keys.THEME] = theme.name }
    suspend fun setKeepScreenOn(enabled: Boolean) = context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    suspend fun setFontScale(scale: Float) = context.dataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.8f, 1.8f) }
    suspend fun setMushafRenderMode(mode: MushafRenderMode) = context.dataStore.edit { it[Keys.RENDER_MODE] = mode.name }
    suspend fun setMushafBrightness(value: Float) = context.dataStore.edit { it[Keys.BRIGHTNESS] = value }
    suspend fun setVolumeKeysTurnPage(enabled: Boolean) = context.dataStore.edit { it[Keys.VOL_KEYS] = enabled }
    suspend fun setAutoScrollSpeed(speed: Float) = context.dataStore.edit { it[Keys.AUTO_SCROLL] = speed.coerceIn(0f, 3f) }
    suspend fun setSelectedReciter(reciter: Reciter) = context.dataStore.edit { it[Keys.RECITER] = reciter.id }

    suspend fun setPinnedHomeItems(items: List<PinnedHomeItem>) {
        context.dataStore.edit {
            it[Keys.PINNED_ITEMS] = json.encodeToString(items.take(8))
        }
    }

    suspend fun setGoldenRibbon(page: Int, surah: Int, ayah: Int) = context.dataStore.edit {
        it[Keys.RIBBON_PAGE] = page.coerceIn(1, 604)
        it[Keys.RIBBON_SURAH] = surah.coerceIn(1, 114)
        it[Keys.RIBBON_AYAH] = ayah.coerceAtLeast(1)
    }

    suspend fun setRestDay(dateIso: String) = context.dataStore.edit { it[Keys.REST_DAY] = dateIso }

    suspend fun setDualWirdReview(enabled: Boolean, startPage: Int, pagesTarget: Int) = context.dataStore.edit {
        it[Keys.REVIEW_ENABLED] = enabled
        it[Keys.REVIEW_START] = startPage.coerceIn(1, 604)
        it[Keys.REVIEW_PAGES] = pagesTarget.coerceIn(1, 40)
    }

    suspend fun addListeningMinutes(minutes: Int) = context.dataStore.edit {
        it[Keys.LISTENING_MINS] = (it[Keys.LISTENING_MINS] ?: 0) + minutes.coerceAtLeast(0)
    }

    suspend fun updateWirdPlan(
        startDateIso: String,
        targetDays: Int,
        dailyPages: Int,
        currentPage: Int,
        divisionMode: String = WirdDivisionMode.BY_PAGES.name,
        pacingStrategy: String = KhatmahPacingStrategy.EVEN.name,
        splitAcrossPrayers: Boolean = false,
        maxDailyPagesCap: Int = 40
    ) {
        context.dataStore.edit {
            it[Keys.KHATMAH_START] = startDateIso
            it[Keys.KHATMAH_DAYS] = targetDays.coerceIn(1, 365)
            it[Keys.DAILY_PAGES] = dailyPages.coerceIn(1, 604)
            it[Keys.KHATMAH_PAGE] = currentPage.coerceIn(1, 604)
            it[Keys.KHATMAH_DIVISION_MODE] = divisionMode
            it[Keys.KHATMAH_PACING] = pacingStrategy
            it[Keys.SPLIT_PRAYERS] = splitAcrossPrayers
            it[Keys.MAX_DAILY_CAP] = maxDailyPagesCap.coerceIn(4, 200)
        }
    }

    suspend fun advanceKhatmahPage(nextPage: Int, completedKhatmah: Boolean) {
        context.dataStore.edit {
            if (completedKhatmah) {
                it[Keys.TOTAL_KHATMAHS] = (it[Keys.TOTAL_KHATMAHS] ?: 0) + 1
                it[Keys.KHATMAH_PAGE] = 1
                it[Keys.KHATMAH_START] = LocalDate.now().toString()
            } else {
                it[Keys.KHATMAH_PAGE] = nextPage.coerceIn(1, 604)
            }
        }
    }

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int, eveningGentle: Boolean) {
        context.dataStore.edit {
            it[Keys.REMINDER_ENABLED] = enabled
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MIN] = minute.coerceIn(0, 59)
            it[Keys.EVENING_REMINDER] = eveningGentle
        }
    }

    suspend fun setPrayerCity(cityId: String) = context.dataStore.edit {
        it[Keys.CITY_ID] = cityId
        it[Keys.USE_GPS] = false
    }

    suspend fun setCustomCoords(lat: Double, lng: Double) = context.dataStore.edit {
        it[Keys.USE_GPS] = true
        it[Keys.CUSTOM_LAT] = lat
        it[Keys.CUSTOM_LNG] = lng
    }

    suspend fun setCalcOptions(method: CalcMethodOption, madhab: MadhabOption) = context.dataStore.edit {
        it[Keys.CALC_METHOD] = method.name
        it[Keys.MADHAB] = madhab.name
    }

    suspend fun setPrayerOffsets(fajr: Int, dhuhr: Int, asr: Int, maghrib: Int, isha: Int) = context.dataStore.edit {
        it[Keys.OFF_FAJR] = fajr.coerceIn(-30, 30)
        it[Keys.OFF_DHUHR] = dhuhr.coerceIn(-30, 30)
        it[Keys.OFF_ASR] = asr.coerceIn(-30, 30)
        it[Keys.OFF_MAGHRIB] = maghrib.coerceIn(-30, 30)
        it[Keys.OFF_ISHA] = isha.coerceIn(-30, 30)
    }

    suspend fun setAdhanEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.ADHAN_ENABLED] = enabled }
    suspend fun setAdhanShortSound(enabled: Boolean) = context.dataStore.edit { it[Keys.ADHAN_SOUND] = enabled }
    suspend fun setQuranDataVersion(ver: Int) = context.dataStore.edit { it[Keys.QURAN_VER] = ver }
    suspend fun setTafsirLoaded(loaded: Boolean) = context.dataStore.edit { it[Keys.TAFSIR_LOADED] = loaded }
}
