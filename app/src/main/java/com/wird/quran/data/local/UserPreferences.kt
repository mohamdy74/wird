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
import com.wird.quran.data.model.ReadingTheme
import com.wird.quran.data.model.Reciter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "wird_prefs")

data class UserPrefsState(
    val lastReadPage: Int = 1,
    val readingTheme: ReadingTheme = ReadingTheme.LIGHT,
    val keepScreenOn: Boolean = true,
    val quranFontScale: Float = 1.0f,
    val dailyPagesTarget: Int = 20,
    val khatmahStartDateIso: String = LocalDate.now().toString(),
    val khatmahTargetDays: Int = 30,
    val khatmahCurrentPage: Int = 1,
    val totalKhatmahsCompleted: Int = 0,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 6,
    val reminderMinute: Int = 30,
    val gentleEveningReminder: Boolean = true,
    val selectedReciter: Reciter = Reciter.HUSARY,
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
    val quranDataVersion: Int = 0,
    val tafsirLoaded: Boolean = false
)

class UserPreferences(private val context: Context) {
    private object Keys {
        val LAST_PAGE = intPreferencesKey("last_read_page")
        val THEME = stringPreferencesKey("reading_theme")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val FONT_SCALE = floatPreferencesKey("quran_font_scale")
        val DAILY_PAGES = intPreferencesKey("daily_pages_target")
        val KHATMAH_START = stringPreferencesKey("khatmah_start_date")
        val KHATMAH_DAYS = intPreferencesKey("khatmah_target_days")
        val KHATMAH_PAGE = intPreferencesKey("khatmah_current_page")
        val TOTAL_KHATMAHS = intPreferencesKey("total_khatmahs")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MIN = intPreferencesKey("reminder_minute")
        val EVENING_REMINDER = booleanPreferencesKey("evening_reminder")
        val RECITER = stringPreferencesKey("selected_reciter")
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
        val QURAN_VER = intPreferencesKey("quran_data_ver")
        val TAFSIR_LOADED = booleanPreferencesKey("tafsir_loaded")
    }

    val prefsFlow: Flow<UserPrefsState> = context.dataStore.data.map { p ->
        UserPrefsState(
            lastReadPage = (p[Keys.LAST_PAGE] ?: 1).coerceIn(1, 604),
            readingTheme = p[Keys.THEME]?.let { runCatching { ReadingTheme.valueOf(it) }.getOrNull() } ?: ReadingTheme.LIGHT,
            keepScreenOn = p[Keys.KEEP_SCREEN_ON] ?: true,
            quranFontScale = (p[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.8f, 1.8f),
            dailyPagesTarget = (p[Keys.DAILY_PAGES] ?: 20).coerceIn(1, 604),
            khatmahStartDateIso = p[Keys.KHATMAH_START] ?: LocalDate.now().toString(),
            khatmahTargetDays = (p[Keys.KHATMAH_DAYS] ?: 30).coerceIn(1, 365),
            khatmahCurrentPage = (p[Keys.KHATMAH_PAGE] ?: 1).coerceIn(1, 604),
            totalKhatmahsCompleted = p[Keys.TOTAL_KHATMAHS] ?: 0,
            reminderEnabled = p[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = p[Keys.REMINDER_HOUR] ?: 6,
            reminderMinute = p[Keys.REMINDER_MIN] ?: 30,
            gentleEveningReminder = p[Keys.EVENING_REMINDER] ?: true,
            selectedReciter = Reciter.fromId(p[Keys.RECITER] ?: Reciter.HUSARY.id),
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
            quranDataVersion = p[Keys.QURAN_VER] ?: 0,
            tafsirLoaded = p[Keys.TAFSIR_LOADED] ?: false
        )
    }

    suspend fun setLastReadPage(page: Int) = context.dataStore.edit { it[Keys.LAST_PAGE] = page.coerceIn(1, 604) }
    suspend fun setReadingTheme(theme: ReadingTheme) = context.dataStore.edit { it[Keys.THEME] = theme.name }
    suspend fun setKeepScreenOn(enabled: Boolean) = context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    suspend fun setFontScale(scale: Float) = context.dataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.8f, 1.8f) }
    suspend fun setSelectedReciter(reciter: Reciter) = context.dataStore.edit { it[Keys.RECITER] = reciter.id }

    suspend fun updateWirdPlan(startDateIso: String, targetDays: Int, dailyPages: Int, currentPage: Int) {
        context.dataStore.edit {
            it[Keys.KHATMAH_START] = startDateIso
            it[Keys.KHATMAH_DAYS] = targetDays.coerceIn(1, 365)
            it[Keys.DAILY_PAGES] = dailyPages.coerceIn(1, 604)
            it[Keys.KHATMAH_PAGE] = currentPage.coerceIn(1, 604)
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

    suspend fun setPrayerCity(cityId: String) {
        context.dataStore.edit {
            it[Keys.CITY_ID] = cityId
            it[Keys.USE_GPS] = false
        }
    }

    suspend fun setCustomCoords(lat: Double, lng: Double) {
        context.dataStore.edit {
            it[Keys.USE_GPS] = true
            it[Keys.CUSTOM_LAT] = lat
            it[Keys.CUSTOM_LNG] = lng
        }
    }

    suspend fun setCalcOptions(method: CalcMethodOption, madhab: MadhabOption) {
        context.dataStore.edit {
            it[Keys.CALC_METHOD] = method.name
            it[Keys.MADHAB] = madhab.name
        }
    }

    suspend fun setPrayerOffsets(fajr: Int, dhuhr: Int, asr: Int, maghrib: Int, isha: Int) {
        context.dataStore.edit {
            it[Keys.OFF_FAJR] = fajr.coerceIn(-30, 30)
            it[Keys.OFF_DHUHR] = dhuhr.coerceIn(-30, 30)
            it[Keys.OFF_ASR] = asr.coerceIn(-30, 30)
            it[Keys.OFF_MAGHRIB] = maghrib.coerceIn(-30, 30)
            it[Keys.OFF_ISHA] = isha.coerceIn(-30, 30)
        }
    }

    suspend fun setAdhanEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.ADHAN_ENABLED] = enabled }
    suspend fun setQuranDataVersion(ver: Int) = context.dataStore.edit { it[Keys.QURAN_VER] = ver }
    suspend fun setTafsirLoaded(loaded: Boolean) = context.dataStore.edit { it[Keys.TAFSIR_LOADED] = loaded }
}
