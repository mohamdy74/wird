package com.wird.quran.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.wird.quran.MainActivity
import com.wird.quran.R
import com.wird.quran.WirdApplication
import com.wird.quran.data.local.UserPreferences
import com.wird.quran.data.local.WirdDatabase
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class WirdReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val isEveningCheck = inputData.getBoolean(KEY_EVENING, false)
        val prefs = UserPreferences(applicationContext).prefsFlow.first()
        if (isEveningCheck && !prefs.gentleEveningReminder) return Result.success()

        val dao = WirdDatabase.getInstance(applicationContext).wirdDao()
        val todayIso = LocalDate.now().toString()
        val doneToday = dao.getAllDailyLogs().any { it.dateIso == todayIso && it.completed }
        if (doneToday) return Result.success()

        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            putExtra("open_route", "mushaf")
        }
        val pi = PendingIntent.getActivity(
            applicationContext,
            if (isEveningCheck) 902 else 901,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = if (isEveningCheck) "باقي وقت لورد النهاردة" else "موعد وِردك اليومي"
        val body = if (isEveningCheck) {
            "لو عندك ٥ دقايق قبل نهاية اليوم، تقدر تبدأ من صفحة ${prefs.khatmahCurrentPage}."
        } else {
            "ابدأ يومك مع كتاب الله — وردك جاهز من صفحة ${prefs.khatmahCurrentPage}."
        }

        val notif = NotificationCompat.Builder(applicationContext, WirdApplication.CHANNEL_WIRD)
            .setSmallIcon(R.drawable.ic_notification_wird)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        applicationContext.getSystemService(NotificationManager::class.java)
            ?.notify(if (isEveningCheck) 902 else 901, notif)

        return Result.success()
    }

    companion object {
        const val KEY_EVENING = "is_evening"

        fun scheduleDaily(context: Context, hour: Int, minute: Int) {
            val now = LocalDateTime.now()
            var firstRun = now.with(LocalTime.of(hour, minute))
            if (!firstRun.isAfter(now)) firstRun = firstRun.plusDays(1)
            val delayMin = Duration.between(now, firstRun).toMinutes().coerceAtLeast(1)

            val request = PeriodicWorkRequestBuilder<WirdReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delayMin, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "wird_daily_reminder",
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork("wird_daily_reminder")
        }
    }
}
