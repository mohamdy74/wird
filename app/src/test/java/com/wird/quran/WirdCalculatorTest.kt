package com.wird.quran

import com.wird.quran.domain.WirdCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WirdCalculatorTest {

    @Test
    fun firstDay_startsAtPage1_andReturnsDailyTarget() {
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
    }

    @Test
    fun missedDays_gentlyRedistributesRemainingPages() {
        val start = LocalDate.of(2026, 12, 1)
        val today = LocalDate.of(2026, 12, 11) // Day 11 of 30 -> 20 days remaining
        val plan = WirdCalculator.computeTodayPlan(
            currentPage = 101, // 504 pages left instead of expected 201
            configuredDailyPages = 20,
            startDateIso = start.toString(),
            targetDays = 30,
            today = today
        )
        assertTrue(plan.wasRedistributed)
        assertEquals(20, plan.daysRemaining)
        assertEquals(26, plan.pagesToday) // ceil(504 / 20) = 26
        assertEquals(126, plan.endPage)
    }

    @Test
    fun pageRangeCompletion_requiresAllPagesVisited() {
        assertFalse(WirdCalculator.isPageRangeCompleted(setOf(1, 2, 4), 1, 4))
        assertTrue(WirdCalculator.isPageRangeCompleted(setOf(1, 2, 3, 4), 1, 4))
    }

    @Test
    fun khatmahProgressRatio_handlesStartAndEnd() {
        assertEquals(0f, WirdCalculator.khatmahProgressRatio(1), 0.001f)
        assertEquals(603f / 604f, WirdCalculator.khatmahProgressRatio(604), 0.001f)
    }
}
