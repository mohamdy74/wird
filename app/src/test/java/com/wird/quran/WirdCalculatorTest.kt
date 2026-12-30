package com.wird.quran

import com.wird.quran.domain.WirdCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WirdCalculatorTest {

    @Test
    fun onTrackPlanReturnsConfiguredDailyPages() {
        val today = LocalDate.of(2026, 12, 30)
        val plan = WirdCalculator.computeTodayPlan(
            currentPage = 1,
            configuredDailyPages = 20,
            startDateIso = today.toString(),
            targetDays = 30,
            today = today
        )
        assertEquals(1, plan.startPage)
        assertEquals(20, plan.endPage)
        assertEquals(20, plan.pagesToday)
        assertFalse(plan.wasRedistributed)
        assertFalse(plan.isRestDay)
        assertEquals(today.plusDays(31), plan.estimatedFinishDate)
    }

    @Test
    fun behindScheduleRedistributesRemainingPagesCalmly() {
        val today = LocalDate.of(2026, 12, 30)
        val start = today.minusDays(5)
        val plan = WirdCalculator.computeTodayPlan(
            currentPage = 41,
            configuredDailyPages = 20,
            startDateIso = start.toString(),
            targetDays = 30,
            today = today
        )
        assertTrue(plan.wasRedistributed)
        assertTrue(plan.pagesToday > 20)
        assertEquals(564, plan.pagesRemainingInKhatmah)
    }

    @Test
    fun restDayPausesTodayWithoutResettingPage() {
        val today = LocalDate.of(2026, 12, 30)
        val plan = WirdCalculator.computeTodayPlan(
            currentPage = 105,
            configuredDailyPages = 20,
            startDateIso = today.minusDays(5).toString(),
            targetDays = 30,
            restDayDateIso = today.toString(),
            today = today
        )
        assertTrue(plan.isRestDay)
        assertEquals(0, plan.pagesToday)
        assertEquals(105, plan.startPage)
        assertEquals(105, plan.endPage)
        assertFalse(plan.wasRedistributed)
    }

    @Test
    fun estimatedFinishDateUsesActualAveragePace() {
        val today = LocalDate.of(2026, 12, 30)
        val plan = WirdCalculator.computeTodayPlan(
            currentPage = 505, // 100 pages remaining
            configuredDailyPages = 20,
            startDateIso = today.minusDays(10).toString(),
            targetDays = 30,
            actualAvgPagesPerDay = 10.0,
            today = today
        )
        assertEquals(100, plan.pagesRemainingInKhatmah)
        assertEquals(today.plusDays(10), plan.estimatedFinishDate)
    }

    @Test
    fun completionRequiresEveryPageInRange() {
        assertTrue(WirdCalculator.isPageRangeCompleted(setOf(1, 2, 3), 1, 3))
        assertFalse(WirdCalculator.isPageRangeCompleted(setOf(1, 3), 1, 3))
    }
}
