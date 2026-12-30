package com.wird.quran.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class WirdDivisionMode(val labelAr: String) {
    BY_PAGES("بالصفحات"),
    BY_RUB("بالأرباع"),
    BY_HIZB("بالأحزاب"),
    BY_JUZ("بالأجزاء"),
    BY_DAYS("بعدد الأيام");

    companion object {
        fun fromName(name: String): WirdDivisionMode =
            entries.firstOrNull { it.name == name } ?: BY_PAGES
    }
}

enum class KhatmahPacingStrategy(val labelAr: String) {
    EVEN("متوازن"),
    WEEKEND_LIGHT("خفيف الجمعة والسبت"),
    WEEKEND_HEAVY("أكثر في الجمعة والسبت");

    companion object {
        fun fromName(name: String): KhatmahPacingStrategy =
            entries.firstOrNull { it.name == name } ?: EVEN
    }
}

data class WirdTodayPlan(
    val startPage: Int,
    val endPage: Int,
    val pagesToday: Int,
    val pagesRemainingInKhatmah: Int,
    val daysRemaining: Int,
    val wasRedistributed: Boolean,
    val isRestDay: Boolean,
    val estimatedFinishDate: LocalDate,
    val gentleMessageAr: String?,
    val estimatedMinutesToday: Int = (pagesToday * 1.5).roundToInt().coerceAtLeast(if (pagesToday > 0) 2 else 0),
    val daysDeltaFromPlan: Int = 0,
    val statusTagAr: String = "في موعدك",
    val perPrayerSuggestionAr: String? = null
)

/**
 * Pure domain logic for the Daily Wird, Smart Khatmah Redistribution,
 * Weekend-aware pacing, Prayer split suggestion, Realistic Finish Date,
 * Daily Catch-up Cap, and Rest/Travel Day support.
 */
object WirdCalculator {
    const val TOTAL_MUSHAF_PAGES = 604
    const val PAGES_PER_JUZ = 20
    const val PAGES_PER_HIZB = 10
    const val PAGES_PER_RUB = 2.5

    fun computeTodayPlan(
        currentPage: Int,
        configuredDailyPages: Int,
        startDateIso: String,
        targetDays: Int,
        restDayDateIso: String = "",
        actualAvgPagesPerDay: Double? = null,
        pacingStrategy: KhatmahPacingStrategy = KhatmahPacingStrategy.EVEN,
        splitAcrossPrayers: Boolean = false,
        maxDailyPagesCap: Int = 40,
        today: LocalDate = LocalDate.now()
    ): WirdTodayPlan {
        val safeCurrent = currentPage.coerceIn(1, TOTAL_MUSHAF_PAGES)
        val remainingPages = (TOTAL_MUSHAF_PAGES - safeCurrent + 1).coerceAtLeast(0)
        val startDate = runCatching { LocalDate.parse(startDateIso) }.getOrDefault(today)
        val isRestDay = restDayDateIso == today.toString()

        val endDate = startDate.plusDays((targetDays - 1).coerceAtLeast(0).toLong())
        val daysRemaining = (ChronoUnit.DAYS.between(today, endDate) + 1).toInt().coerceAtLeast(1)

        val expectedElapsedDays = ChronoUnit.DAYS.between(startDate, today).toInt().coerceAtLeast(0)
        val safeBaseDaily = configuredDailyPages.coerceAtLeast(1)
        val expectedPage = (1 + expectedElapsedDays * safeBaseDaily).coerceAtMost(TOTAL_MUSHAF_PAGES)
        val pagesDelta = safeCurrent - expectedPage
        val daysDeltaFromPlan = (pagesDelta.toDouble() / safeBaseDaily.toDouble()).roundToInt()
        val behindSchedule = !isRestDay && safeCurrent < expectedPage

        val isWeekend = today.dayOfWeek == DayOfWeek.FRIDAY || today.dayOfWeek == DayOfWeek.SATURDAY
        val paceAdjustedDaily = when (pacingStrategy) {
            KhatmahPacingStrategy.EVEN -> safeBaseDaily
            KhatmahPacingStrategy.WEEKEND_LIGHT -> if (isWeekend) ceil(safeBaseDaily * 0.65).toInt().coerceAtLeast(1) else safeBaseDaily
            KhatmahPacingStrategy.WEEKEND_HEAVY -> if (isWeekend) ceil(safeBaseDaily * 1.4).toInt() else safeBaseDaily
        }

        val safeCap = maxDailyPagesCap.coerceAtLeast(safeBaseDaily)
        val redistributedTarget = if (behindSchedule && daysRemaining > 0) {
            ceil(remainingPages.toDouble() / daysRemaining.toDouble()).toInt().coerceAtMost(safeCap)
        } else {
            paceAdjustedDaily
        }

        val computedDaily = when {
            isRestDay -> 0
            behindSchedule -> redistributedTarget
            else -> paceAdjustedDaily
        }.coerceIn(0, remainingPages.coerceAtLeast(1))

        val endPage = if (isRestDay) safeCurrent else (safeCurrent + computedDaily - 1).coerceAtMost(TOTAL_MUSHAF_PAGES)
        val actualPagesToday = if (isRestDay) 0 else (endPage - safeCurrent + 1).coerceAtLeast(1)

        val effectivePace = (actualAvgPagesPerDay?.takeIf { it >= 1.0 } ?: safeBaseDaily.toDouble()).coerceAtLeast(1.0)
        val estDaysLeft = ceil(remainingPages.toDouble() / effectivePace).toLong().coerceAtLeast(0)
        val estimatedFinishDate = today.plusDays(estDaysLeft)

        val statusTag = when {
            isRestDay -> "يوم راحة"
            daysDeltaFromPlan >= 1 -> "متقدم ${daysDeltaFromPlan} يوم"
            behindSchedule -> "توزيع هادئ"
            else -> "في موعدك"
        }

        val wasCapped = behindSchedule &&
            ceil(remainingPages.toDouble() / daysRemaining.toDouble()).toInt() > safeCap

        val message = when {
            isRestDay ->
                "اليوم محسوب كيوم راحة أو سفر — وردك محفوظ كما هو من صفحة $safeCurrent من غير أي ضغط."
            wasCapped ->
                "حافظنا على الحد الأقصى ($actualPagesToday ص يوميًا) عشان القراءة تفضل مريحة، وتاريخ الإنهاء اتحدث تلقائيًا."
            behindSchedule && computedDaily > safeBaseDaily ->
                "وزّعنا الباقي بهدوء على الأيام المتبقية: $actualPagesToday صفحة النهاردة عشان تكمّل ختمتك في ميعادها."
            pacingStrategy == KhatmahPacingStrategy.WEEKEND_LIGHT && isWeekend && !isRestDay ->
                "ورد ويك إند خفيف النهاردة ($actualPagesToday صفحة) عشان تستمر بنفس الهمّة."
            pacingStrategy == KhatmahPacingStrategy.WEEKEND_HEAVY && isWeekend && !isRestDay ->
                "فرصة إجازة: زودنا ورد النهاردة إلى $actualPagesToday صفحة للاستفادة من الوقت الفاضي."
            daysRemaining == 1 && remainingPages > 0 ->
                "النهاردة آخر يوم في خطة الختمة — فاضل $remainingPages صفحة وتتمّها بإذن الله."
            else -> null
        }

        val prayerSplit = if (splitAcrossPrayers && actualPagesToday > 0) {
            prayerSplitSuggestion(actualPagesToday)
        } else null

        val estMinutes = (actualPagesToday * 1.5).roundToInt().coerceAtLeast(if (actualPagesToday > 0) 2 else 0)

        return WirdTodayPlan(
            startPage = safeCurrent,
            endPage = endPage,
            pagesToday = actualPagesToday,
            pagesRemainingInKhatmah = remainingPages,
            daysRemaining = daysRemaining,
            wasRedistributed = behindSchedule && computedDaily > safeBaseDaily,
            isRestDay = isRestDay,
            estimatedFinishDate = estimatedFinishDate,
            gentleMessageAr = message,
            estimatedMinutesToday = estMinutes,
            daysDeltaFromPlan = daysDeltaFromPlan,
            statusTagAr = statusTag,
            perPrayerSuggestionAr = prayerSplit
        )
    }

    fun prayerSplitSuggestion(pagesToday: Int): String {
        val base = pagesToday / 5
        val rem = pagesToday % 5
        return when {
            pagesToday < 5 -> "اقرأ $pagesToday صفحة بعد أي صلاة تريحك النهاردة."
            rem == 0 -> "$base صفحة بعد كل صلاة من الصلوات الخمس."
            else -> "$base صفحات بعد كل صلاة + $rem صفحة إضافية بعد الفجر أو المغرب."
        }
    }

    fun dailyPagesForUnit(mode: WirdDivisionMode, amount: Int): Int {
        val safe = amount.coerceAtLeast(1)
        return when (mode) {
            WirdDivisionMode.BY_PAGES -> safe.coerceIn(1, TOTAL_MUSHAF_PAGES)
            WirdDivisionMode.BY_RUB -> ceil(safe * PAGES_PER_RUB).toInt().coerceIn(1, TOTAL_MUSHAF_PAGES)
            WirdDivisionMode.BY_HIZB -> (safe * PAGES_PER_HIZB).coerceIn(1, TOTAL_MUSHAF_PAGES)
            WirdDivisionMode.BY_JUZ -> (safe * PAGES_PER_JUZ).coerceIn(1, TOTAL_MUSHAF_PAGES)
            WirdDivisionMode.BY_DAYS -> ceil(TOTAL_MUSHAF_PAGES.toDouble() / safe.toDouble()).toInt().coerceIn(1, TOTAL_MUSHAF_PAGES)
        }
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
