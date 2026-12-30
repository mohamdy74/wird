package com.wird.quran

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class WirdApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return

            val wirdChannel = NotificationChannel(
                CHANNEL_WIRD,
                getString(R.string.notification_channel_wird),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.notification_channel_wird_desc)
            }

            val adhanChannel = NotificationChannel(
                CHANNEL_ADHAN,
                getString(R.string.notification_channel_adhan),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.notification_channel_adhan_desc)
                enableVibration(true)
            }

            manager.createNotificationChannel(wirdChannel)
            manager.createNotificationChannel(adhanChannel)
        }
    }

    companion object {
        const val CHANNEL_WIRD = "wird_daily_reminders"
        const val CHANNEL_ADHAN = "wird_prayer_adhan"
    }
}
