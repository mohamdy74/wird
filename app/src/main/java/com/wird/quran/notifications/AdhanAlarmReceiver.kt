package com.wird.quran.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.wird.quran.MainActivity
import com.wird.quran.R
import com.wird.quran.WirdApplication

class AdhanAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
        val isTest = intent.getBooleanExtra(EXTRA_IS_TEST, false)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            prayerName.hashCode(),
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = if (isTest) "تنبيه تجريبي — حان موعد $prayerName" else "حان الآن موعد صلاة $prayerName"
        val body = if (isTest) {
            "التنبيهات الدقيقة شغّالة كويس على جهازك."
        } else {
            "حيّ على الصلاة — بارك الله لك في وقتك ووردك."
        }

        val notification = NotificationCompat.Builder(context, WirdApplication.CHANNEL_ADHAN)
            .setSmallIcon(R.drawable.ic_notification_wird)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.notify(prayerName.hashCode(), notification)
    }

    companion object {
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_IS_TEST = "extra_is_test"
    }
}
