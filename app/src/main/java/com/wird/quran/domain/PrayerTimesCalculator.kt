@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.wird.quran.domain

import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.Prayer
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import com.wird.quran.data.model.CalcMethodOption
import com.wird.quran.data.model.MadhabOption
import kotlinx.datetime.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class PrayerTimeEntry(
    val id: String,
    val nameAr: String,
    val time: LocalTime,
    val formatted: String,
    val isNext: Boolean = false
)

data class DayPrayerTimes(
    val date: LocalDate,
    val entries: List<PrayerTimeEntry>,
    val nextPrayer: PrayerTimeEntry?,
    val minutesUntilNext: Long
)

object PrayerTimesCalculator {
    private val formatter = DateTimeFormatter.ofPattern("h:mm a", Locale("ar", "EG"))

    fun calculate(
        lat: Double,
        lng: Double,
        date: LocalDate = LocalDate.now(),
        timeZoneId: String = "Africa/Cairo",
        methodOption: CalcMethodOption = CalcMethodOption.EGYPTIAN,
        madhabOption: MadhabOption = MadhabOption.SHAFI,
        offsetFajrMin: Int = 0,
        offsetDhuhrMin: Int = 0,
        offsetAsrMin: Int = 0,
        offsetMaghribMin: Int = 0,
        offsetIshaMin: Int = 0,
        nowTime: LocalTime = LocalTime.now(ZoneId.of(timeZoneId))
    ): DayPrayerTimes {
        val zone = runCatching { ZoneId.of(timeZoneId) }.getOrDefault(ZoneId.of("Africa/Cairo"))
        val coords = Coordinates(lat, lng)
        val dateComponents = DateComponents(date.year, date.monthValue, date.dayOfMonth)
        val params = when (methodOption) {
            CalcMethodOption.EGYPTIAN -> CalculationMethod.EGYPTIAN.parameters
            CalcMethodOption.UMM_AL_QURA -> CalculationMethod.UMM_AL_QURA.parameters
            CalcMethodOption.MUSLIM_WORLD_LEAGUE -> CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
            CalcMethodOption.KARACHI -> CalculationMethod.KARACHI.parameters
        }.copy(
            madhab = when (madhabOption) {
                MadhabOption.SHAFI -> Madhab.SHAFI
                MadhabOption.HANAFI -> Madhab.HANAFI
            }
        )

        val times = PrayerTimes(coords, dateComponents, params)

        fun Instant.toLocal(offsetMin: Int): LocalTime =
            java.time.Instant.ofEpochMilli(this.toEpochMilliseconds())
                .atZone(zone)
                .toLocalTime()
                .plusMinutes(offsetMin.toLong())

        val fajr = times.fajr.toLocal(offsetFajrMin)
        val sunrise = times.sunrise.toLocal(0)
        val dhuhr = times.dhuhr.toLocal(offsetDhuhrMin)
        val asr = times.asr.toLocal(offsetAsrMin)
        val maghrib = times.maghrib.toLocal(offsetMaghribMin)
        val isha = times.isha.toLocal(offsetIshaMin)

        val raw = listOf(
            PrayerTimeEntry("fajr", "الفجر", fajr, fajr.format(formatter)),
            PrayerTimeEntry("sunrise", "الشروق", sunrise, sunrise.format(formatter)),
            PrayerTimeEntry("dhuhr", "الظهر", dhuhr, dhuhr.format(formatter)),
            PrayerTimeEntry("asr", "العصر", asr, asr.format(formatter)),
            PrayerTimeEntry("maghrib", "المغرب", maghrib, maghrib.format(formatter)),
            PrayerTimeEntry("isha", "العشاء", isha, isha.format(formatter))
        )

        val upcoming = raw.firstOrNull { it.id != "sunrise" && it.time.isAfter(nowTime) }
        val nextId = upcoming?.id ?: "fajr"
        val entries = raw.map { it.copy(isNext = it.id == nextId) }
        val nextEntry = entries.firstOrNull { it.isNext }

        val minutesUntil = if (upcoming != null) {
            java.time.Duration.between(nowTime, upcoming.time).toMinutes().coerceAtLeast(1)
        } else {
            val minsLeftToday = java.time.Duration.between(nowTime, LocalTime.MAX).toMinutes()
            val minsToFajr = java.time.Duration.between(LocalTime.MIN, fajr).toMinutes()
            (minsLeftToday + minsToFajr + 1).coerceAtLeast(1)
        }

        return DayPrayerTimes(
            date = date,
            entries = entries,
            nextPrayer = nextEntry,
            minutesUntilNext = minutesUntil
        )
    }

    fun formatCountdown(totalMinutes: Long): String {
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return when {
            h > 0 && m > 0 -> "بعد $h ساعة و $m دقيقة"
            h > 0 -> "بعد $h ساعة"
            else -> "بعد $m دقيقة"
        }
    }
}
