package com.wird.quran.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.wird.quran.data.local.UserPreferences
import com.wird.quran.data.local.WirdDatabase
import com.wird.quran.data.repository.QuranRepository
import com.wird.quran.domain.PrayerTimesCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Reschedules daily prayer alarms after reboot, clock changes, or Egypt Daylight Saving Time transitions.
 */
class BootReceiver : BroadcastReceiver() {
    private val handledActions = setOf(
        Intent.ACTION_BOOT_COMPLETED,
        Intent.ACTION_TIME_CHANGED,
        Intent.ACTION_TIMEZONE_CHANGED
    )

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in handledActions) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferences(context).prefsFlow.first()
                if (prefs.adhanNotificationsEnabled) {
                    val repo = QuranRepository(context, WirdDatabase.getInstance(context).wirdDao())
                    val city = repo.cities.firstOrNull { it.id == prefs.selectedCityId } ?: repo.cities.first()
                    val lat = if (prefs.useCustomCoords) prefs.customLat else city.lat
                    val lng = if (prefs.useCustomCoords) prefs.customLng else city.lng
                    val times = PrayerTimesCalculator.calculate(
                        lat = lat,
                        lng = lng,
                        timeZoneId = city.timeZoneId,
                        methodOption = prefs.calcMethod,
                        madhabOption = prefs.madhab,
                        offsetFajrMin = prefs.offsetFajrMin,
                        offsetDhuhrMin = prefs.offsetDhuhrMin,
                        offsetAsrMin = prefs.offsetAsrMin,
                        offsetMaghribMin = prefs.offsetMaghribMin,
                        offsetIshaMin = prefs.offsetIshaMin
                    )
                    AdhanScheduler.scheduleDayPrayers(context, times, city.timeZoneId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
