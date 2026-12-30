package com.wird.quran

import com.wird.quran.data.model.CalcMethodOption
import com.wird.quran.data.model.MadhabOption
import com.wird.quran.domain.PrayerTimesCalculator
import com.wird.quran.domain.QiblaCalculator
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class PrayerTimesCalculatorTest {

    @Test
    fun cairoEgyptianTimes_dec30_2026_areOrderedAndPlausible() {
        val result = PrayerTimesCalculator.calculate(
            lat = 30.0444,
            lng = 31.2357,
            date = LocalDate.of(2026, 12, 30),
            timeZoneId = "Africa/Cairo",
            methodOption = CalcMethodOption.EGYPTIAN,
            madhabOption = MadhabOption.SHAFI,
            nowTime = LocalTime.of(10, 0)
        )
        val times = result.entries.map { it.time }
        for (i in 0 until times.lastIndex) {
            assertTrue("Prayer times must be strictly increasing", times[i].isBefore(times[i + 1]))
        }
        // In late December in Cairo, Fajr is ~5:15-5:30 AM and Maghrib is ~5:00-5:15 PM
        assertTrue(times[0].hour in 4..6)
        assertTrue(times[4].hour in 16..18)
    }

    @Test
    fun qiblaBearingFromCairo_pointsSouthEastAround136Degrees() {
        val bearing = QiblaCalculator.bearingDegrees(30.0444, 31.2357)
        assertTrue("Expected Cairo Qibla ~136°, got $bearing", bearing in 134.0..138.0)
    }
}
