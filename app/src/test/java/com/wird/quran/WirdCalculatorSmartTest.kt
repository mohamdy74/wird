package com.wird.quran

import com.wird.quran.domain.KhatmahPacingStrategy
import com.wird.quran.domain.WirdCalculator
import com.wird.quran.domain.WirdDivisionMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WirdCalculatorSmartTest {

    @Test
    fun divisionModesCalculateExpectedDailyPages() {
        assertEquals(20, WirdCalculator.dailyPagesForUnit(WirdDivisionMode.BY_JUZ, 1))
        assertEquals(10, WirdCalculator.dailyPagesForUnit(WirdDivisionMode.BY_HIZB, 1))
        assertEquals(3, WirdCalculator.dailyPagesForUnit(WirdDivisionMode.BY_RUB, 1))
        assertEquals(21, WirdCalculator.dailyPagesForUnit(WirdDivisionMode.BY_DAYS, 30))
    }

    @Test
    fun weekendLightReducesPagesOnFriday() {
        val friday = LocalDate.of(2026, 12, 25) // Friday
        val plan = WirdCalculator.computeTodayPlan(
            currentPage = 1,
            configuredDailyPages = 20,
            startDateIso = friday.toString(),
            targetDays = 30,
            pacingStrategy = KhatmahPacingStrategy.WEEKEND_LIGHT,
            today = friday
        )
        assertTrue(plan.pagesToday < 20)
        assertNotNull(plan.gentleMessageAr)
    }

    @Test
    fun catchUpCapPreventsOverloadingBehindReader() {
        val today = LocalDate.of(2026, 12, 30)
        val plan = WirdCalculator.computeTodayPlan(
            currentPage = 1,
            configuredDailyPages = 20,
            startDateIso = today.minusDays(25).toString(),
            targetDays = 30,
            maxDailyPagesCap = 35,
            today = today
        )
        assertEquals(35, plan.pagesToday)
    }

    @Test
    fun prayerSplitSuggestionFormatsCleanly() {
        val s20 = WirdCalculator.prayerSplitSuggestion(20)
        assertTrue(s20.contains("4"))
        val s22 = WirdCalculator.prayerSplitSuggestion(22)
        assertTrue(s22.contains("4") && s22.contains("2"))
    }
}
