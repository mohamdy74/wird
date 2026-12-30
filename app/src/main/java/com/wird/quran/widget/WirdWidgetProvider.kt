package com.wird.quran.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.wird.quran.MainActivity
import com.wird.quran.R
import com.wird.quran.data.local.UserPreferences
import com.wird.quran.data.local.WirdDatabase
import com.wird.quran.data.repository.QuranRepository
import com.wird.quran.domain.PrayerTimesCalculator
import com.wird.quran.domain.WirdCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class WirdWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferences(context).prefsFlow.first()
                val plan = WirdCalculator.computeTodayPlan(
                    currentPage = prefs.khatmahCurrentPage,
                    configuredDailyPages = prefs.dailyPagesTarget,
                    startDateIso = prefs.khatmahStartDateIso,
                    targetDays = prefs.khatmahTargetDays
                )
                val repo = QuranRepository(context, WirdDatabase.getInstance(context).wirdDao())
                val city = repo.cities.firstOrNull { it.id == prefs.selectedCityId } ?: repo.cities.first()
                val lat = if (prefs.useCustomCoords) prefs.customLat else city.lat
                val lng = if (prefs.useCustomCoords) prefs.customLng else city.lng
                val prayerTimes = PrayerTimesCalculator.calculate(
                    lat = lat,
                    lng = lng,
                    timeZoneId = city.timeZoneId,
                    methodOption = prefs.calcMethod,
                    madhabOption = prefs.madhab
                )
                val nextText = prayerTimes.nextPrayer?.let {
                    "الصلاة الجاية: ${it.nameAr} ${it.formatted}"
                } ?: "اضغط لفتح التطبيق"

                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_wird)
                    views.setTextViewText(
                        R.id.widget_wird_range,
                        "من ص ${plan.startPage} إلى ص ${plan.endPage}"
                    )
                    views.setTextViewText(R.id.widget_next_prayer, nextText)

                    val openIntent = Intent(context, MainActivity::class.java).apply {
                        putExtra("open_route", "mushaf")
                        putExtra("open_page", plan.startPage)
                    }
                    val pi = PendingIntent.getActivity(
                        context,
                        widgetId,
                        openIntent,
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                    views.setOnClickPendingIntent(R.id.widget_root, pi)
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
