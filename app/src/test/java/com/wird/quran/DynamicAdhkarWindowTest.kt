package com.wird.quran

import com.wird.quran.domain.DynamicAdhkarWindow
import com.wird.quran.domain.PrayerEntry
import com.wird.quran.domain.DayPrayerTimes
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class DynamicAdhkarWindowTest {

    private val sampleTimes = DayPrayerTimes(
        entries = listOf(
            PrayerEntry("fajr", "الفجر", LocalTime.of(5, 10), "05:10", false),
            PrayerEntry("dhuhr", "الظهر", LocalTime.of(12, 0), "12:00", false),
            PrayerEntry("asr", "العصر", LocalTime.of(14, 55), "02:55", false),
            PrayerEntry("maghrib", "المغرب", LocalTime.of(17, 5), "05:05", false),
            PrayerEntry("isha", "العشاء", LocalTime.of(18, 25), "06:25", false)
        ),
        nextPrayer = null,
        minutesUntilNext = 0
    )

    @Test
    fun selectsAfterPrayerWithin30Minutes() {
        assertEquals("after_prayer", DynamicAdhkarWindow.suggestCategoryId(sampleTimes, LocalTime.of(12, 15)))
        assertEquals("after_prayer", DynamicAdhkarWindow.suggestCategoryId(sampleTimes, LocalTime.of(18, 30)))
    }

    @Test
    fun selectsMorningBetweenFajrAndDhuhr() {
        assertEquals("morning", DynamicAdhkarWindow.suggestCategoryId(sampleTimes, LocalTime.of(7, 30)))
    }

    @Test
    fun selectsEveningBetweenAsrAndMaghrib() {
        assertEquals("evening", DynamicAdhkarWindow.suggestCategoryId(sampleTimes, LocalTime.of(16, 0)))
    }
}
