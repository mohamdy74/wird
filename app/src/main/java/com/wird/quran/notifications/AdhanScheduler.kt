package com.wird.quran.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.wird.quran.domain.DayPrayerTimes
import java.time.LocalDateTime
import java.time.ZoneId

object AdhanScheduler {
    fun canScheduleExactAlarms(context: Context): Boolean {
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else true
    }

    fun scheduleDayPrayers(context: Context, dayTimes: DayPrayerTimes, timeZoneId: String) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val zone = runCatching { ZoneId.of(timeZoneId) }.getOrDefault(ZoneId.of("Africa/Cairo"))
        val nowMs = System.currentTimeMillis()

        dayTimes.entries.filter { it.id != "sunrise" }.forEachIndexed { idx, entry ->
            val triggerAt = LocalDateTime.of(dayTimes.date, entry.time)
                .atZone(zone)
                .toInstant()
                .toEpochMilli()
            if (triggerAt <= nowMs) return@forEachIndexed

            val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
                putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_NAME, entry.nameAr)
                putExtra(AdhanAlarmReceiver.EXTRA_IS_TEST, false)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                1000 + idx,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                } else {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                }
            }
        }
    }

    fun sendTestAlert(context: Context) {
        val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
            putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_NAME, "الظهر")
            putExtra(AdhanAlarmReceiver.EXTRA_IS_TEST, true)
        }
        context.sendBroadcast(intent)
    }

    fun cancelAll(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        for (idx in 0..5) {
            val intent = Intent(context, AdhanAlarmReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                1000 + idx,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
            )
            if (pi != null) am.cancel(pi)
        }
    }
}
