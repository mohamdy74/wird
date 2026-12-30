package com.wird.quran.domain

import java.time.Duration
import java.time.LocalTime

/**
 * Picks the most relevant Adhkar category based on local calculated prayer times:
 * - Within 30 minutes after any Fard prayer -> "after_prayer"
 * - Between Fajr and Dhuhr -> "morning"
 * - Between Asr and Maghrib -> "evening"
 */
object DynamicAdhkarWindow {
    fun suggestCategoryId(
        prayerTimes: DayPrayerTimes,
        now: LocalTime = LocalTime.now()
    ): String {
        val byId = prayerTimes.entries.associateBy { it.id }

        // 30 minutes after any Fard prayer
        val fardIds = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
        for (id in fardIds) {
            val pt = byId[id]?.time ?: continue
            val minsAfter = Duration.between(pt, now).toMinutes()
            if (minsAfter in 0..30) return "after_prayer"
        }

        val fajr = byId["fajr"]?.time
        val dhuhr = byId["dhuhr"]?.time
        val asr = byId["asr"]?.time
        val maghrib = byId["maghrib"]?.time

        if (fajr != null && dhuhr != null && !now.isBefore(fajr) && now.isBefore(dhuhr)) {
            return "morning"
        }
        if (asr != null && maghrib != null && !now.isBefore(asr) && now.isBefore(maghrib)) {
            return "evening"
        }
        return if (now.hour < 12) "morning" else "evening"
    }
}
