package com.wird.quran.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil

data class WirdTodayPlan(
    val startPage: Int,
    val endPage: Int,
    val pagesToday: Int,
    val pagesRemainingInKhatmah: Int,
    val daysRemaining: Int,
    val wasRedistributed: Boolean,
    val gentleMessageAr: String?
)

/**
 * Pure domain logic for the Daily Wird & Smart Khatmah Redistribution.
 * When a user misses a day, remaining pages are gently redistributed across remaining days
 * with zero guilt messaging and zero progress reset.
 */
object WirdCalculator {
    const val TOTAL_MUSHAF_PAGES = 604

    fun computeTodayPlan(
        currentPage: Int,
        configuredDailyPages: Int,
        startDateIso: String,
        targetDays: Int,
        today: LocalDate = LocalDate.now()
    ): WirdTodayPlan {
        val safeCurrent = currentPage.coerceIn(1, TOTAL_MUSHAF_PAGES)
        val remainingPages = (TOTAL_MUSHAF_PAGES - safeCurrent + 1).coerceAtLeast(0)
        val startDate = runCatching { LocalDate.parse(startDateIso) }.getOrDefault(today)
        val endDate = startDate.plusDays((targetDays - 1).coerceAtLeast(0).toLong())
        val daysRemaining = (ChronoUnit.DAYS.between(today, endDate) + 1).toInt().coerceAtLeast(1)

        val expectedElapsedDays = ChronoUnit.DAYS.between(startDate, today).toInt().coerceAtLeast(0)
        val expectedPage = (1 + expectedElapsedDays * configuredDailyPages.coerceAtLeast(1))
            .coerceAtMost(TOTAL_MUSHAF_PAGES)
        val behindSchedule = safeCurrent < expectedPage

        val computedDaily = if (behindSchedule && daysRemaining > 0) {
            ceil(remainingPages.toDouble() / daysRemaining.toDouble()).toInt()
        } else {
            configuredDailyPages
        }.coerceIn(1, remainingPages.coerceAtLeast(1))

        val endPage = (safeCurrent + computedDaily - 1).coerceAtMost(TOTAL_MUSHAF_PAGES)
        val actualPagesToday = (endPage - safeCurrent + 1).coerceAtLeast(1)

        val message = when {
            behindSchedule && computedDaily > configuredDailyPages ->
                "وزّعنا الباقي بهدوء على الأيام المتبقية: $actualPagesToday صفحة النهاردة عشان تكمّل ختمتك في ميعادها."
            daysRemaining == 1 && remainingPages > 0 ->
                "النهاردة آخر يوم في خطة الختمة — فاضل $remainingPages صفحة وتتمّها بإذن الله."
            else -> null
        }

        return WirdTodayPlan(
            startPage = safeCurrent,
            endPage = endPage,
            pagesToday = actualPagesToday,
            pagesRemainingInKhatmah = remainingPages,
            daysRemaining = daysRemaining,
            wasRedistributed = behindSchedule && computedDaily > configuredDailyPages,
            gentleMessageAr = message
        )
    }

    fun isPageRangeCompleted(pagesVisitedToday: Set<Int>, startPage: Int, endPage: Int): Boolean {
        if (endPage < startPage) return false
        for (page in startPage..endPage) {
            if (page !in pagesVisitedToday) return false
        }
        return true
    }

    fun todayProgressRatio(pagesVisitedToday: Set<Int>, startPage: Int, endPage: Int): Float {
        val total = (endPage - startPage + 1).coerceAtLeast(1)
        val done = (startPage..endPage).count { it in pagesVisitedToday }
        return (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }

    fun khatmahProgressRatio(currentPage: Int): Float {
        val completedPages = (currentPage - 1).coerceIn(0, TOTAL_MUSHAF_PAGES)
        return (completedPages.toFloat() / TOTAL_MUSHAF_PAGES.toFloat()).coerceIn(0f, 1f)
    }

    fun suggestedDailyDays(dailyPages: Int): Int =
        ceil(TOTAL_MUSHAF_PAGES.toDouble() / dailyPages.coerceAtLeast(1).toDouble()).toInt()
}
