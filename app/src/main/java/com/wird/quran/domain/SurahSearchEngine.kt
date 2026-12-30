package com.wird.quran.domain

import com.wird.quran.data.model.SurahMeta
import kotlin.math.abs
import kotlin.math.min

/**
 * High-relevance, typo-tolerant offline Surah search engine.
 * Supports Arabic names (with/without diacritics, "سورة", "ال", ة/ه, أ/إ/آ/ا, ى/ي),
 * English transliteration, Western/Eastern numerals (18 / ١٨), start page (ص 293),
 * and revelation type (مكية / مدنية).
 */
object SurahSearchEngine {
    private val SURAH_PREFIX_REGEX = Regex("^(?:سوره|سورة|surah|sura)\\s+", RegexOption.IGNORE_CASE)
    private val PAGE_PREFIX_REGEX = Regex("^(?:ص|صفحه|صفحة|p)\\s*(\\d{1,3})$", RegexOption.IGNORE_CASE)

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
                in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun normalizeArabicForSurah(input: String): String {
        val cleaned = normalizeDigits(input)
            .replace(SURAH_PREFIX_REGEX, "")
            .trim()
        return ArabicTextNormalizer.normalize(cleaned)
    }

    private fun stripDefiniteArticle(norm: String): String =
        if (norm.startsWith("ال") && norm.length > 2) norm.substring(2) else norm

    private fun normalizeLatin(input: String): String =
        input.lowercase().replace(Regex("[^a-z0-9]"), "")

    fun search(surahs: List<SurahMeta>, rawQuery: String): List<SurahMeta> {
        val trimmed = normalizeDigits(rawQuery).trim()
        if (trimmed.isBlank()) return surahs

        // Direct page prefix filter (e.g. "ص 293")
        PAGE_PREFIX_REGEX.matchEntire(trimmed)?.let { m ->
            val targetPage = m.groupValues[1].toIntOrNull()
            if (targetPage != null && targetPage in 1..604) {
                val exact = surahs.filter { it.startPage == targetPage }
                if (exact.isNotEmpty()) return exact
                val owning = surahs.lastOrNull { it.startPage <= targetPage }
                if (owning != null) return listOf(owning)
            }
        }

        val normQuery = normalizeArabicForSurah(trimmed)
        val bareQuery = stripDefiniteArticle(normQuery)
        val latinQuery = normalizeLatin(trimmed)
        val numericQuery = trimmed.toIntOrNull()

        val scored = surahs.mapNotNull { surah ->
            val score = scoreSurah(surah, normQuery, bareQuery, latinQuery, numericQuery)
            if (score > 0) surah to score else null
        }

        return scored
            .sortedWith(compareByDescending<Pair<SurahMeta, Int>> { it.second }.thenBy { it.first.number })
            .map { it.first }
    }

    private fun scoreSurah(
        surah: SurahMeta,
        normQuery: String,
        bareQuery: String,
        latinQuery: String,
        numericQuery: Int?
    ): Int {
        var best = 0

        if (numericQuery != null) {
            if (surah.number == numericQuery) best = maxOf(best, 1000)
            if (surah.startPage == numericQuery) best = maxOf(best, 750)
            if (surah.number.toString().startsWith(numericQuery.toString())) best = maxOf(best, 500)
        }

        val normName = normalizeArabicForSurah(surah.nameAr)
        val bareName = stripDefiniteArticle(normName)

        if (normQuery.isNotBlank()) {
            when {
                normName == normQuery || bareName == bareQuery -> best = maxOf(best, 950)
                normName.startsWith(normQuery) || bareName.startsWith(bareQuery) -> best = maxOf(best, 850)
                normName.contains(normQuery) || bareName.contains(bareQuery) -> best = maxOf(best, 700)
                bareQuery.length >= 2 && isOrderedSubsequence(bareQuery, bareName) -> best = maxOf(best, 520)
                bareQuery.length >= 3 && editDistanceAtMostOne(bareQuery, bareName) -> best = maxOf(best, 480)
            }
        }

        // Revelation type matching (مكية / مدنية)
        val normRev = ArabicTextNormalizer.normalize(surah.revelationType)
        if (normQuery.length >= 3 && normRev.contains(normQuery)) {
            best = maxOf(best, 400)
        }

        // English transliteration matching (e.g. "kahf", "baqarah", "yasin")
        if (latinQuery.length >= 2) {
            val latinName = normalizeLatin(surah.nameEn)
            when {
                latinName == latinQuery -> best = maxOf(best, 900)
                latinName.startsWith(latinQuery) -> best = maxOf(best, 780)
                latinName.contains(latinQuery) -> best = maxOf(best, 620)
            }
        }

        return best
    }

    private fun isOrderedSubsequence(needle: String, haystack: String): Boolean {
        var i = 0
        for (ch in haystack) {
            if (i < needle.length && ch == needle[i]) i++
            if (i == needle.length) return true
        }
        return false
    }

    private fun editDistanceAtMostOne(a: String, b: String): Boolean {
        if (abs(a.length - b.length) > 1) return false
        var i = 0
        var j = 0
        var diffs = 0
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) {
                i++; j++
            } else {
                if (++diffs > 1) return false
                when {
                    a.length > b.length -> i++
                    b.length > a.length -> j++
                    else -> { i++; j++ }
                }
            }
        }
        if (i < a.length || j < b.length) diffs++
        return diffs <= 1
    }

    fun minOfTwo(a: Int, b: Int): Int = min(a, b)
}
