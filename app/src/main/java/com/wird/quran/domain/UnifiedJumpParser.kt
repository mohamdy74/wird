package com.wird.quran.domain

sealed class UnifiedJumpTarget {
    data class Page(val pageNumber: Int) : UnifiedJumpTarget()
    data class SurahAyah(val surahNumber: Int, val ayahNumber: Int) : UnifiedJumpTarget()
    data class TextQuery(val query: String) : UnifiedJumpTarget()
}

/**
 * Parses a single unified jump/search box supporting both Western and Eastern Arabic digits:
 * - Page number: "293", "ص 293", "ص ٢٩٣", "صفحة 293"
 * - Surah:Ayah: "18:10", "١٨:١٠", or "2:255"
 * - Arabic text / Surah search (no diacritics required)
 */
object UnifiedJumpParser {
    private val PAGE_REGEX = Regex("^(?:ص|صفحة|صفحه|p)?\\s*(\\d{1,3})$", RegexOption.IGNORE_CASE)
    private val SURAH_AYAH_REGEX = Regex("^(\\d{1,3})\\s*[:\\-/]\\s*(\\d{1,3})$")

    fun parse(rawInput: String): UnifiedJumpTarget {
        val trimmed = SurahSearchEngine.normalizeDigits(rawInput).trim()
        SURAH_AYAH_REGEX.matchEntire(trimmed)?.let { m ->
            val surah = m.groupValues[1].toIntOrNull()
            val ayah = m.groupValues[2].toIntOrNull()
            if (surah != null && surah in 1..114 && ayah != null && ayah >= 1) {
                return UnifiedJumpTarget.SurahAyah(surah, ayah)
            }
        }
        PAGE_REGEX.matchEntire(trimmed)?.let { m ->
            val page = m.groupValues[1].toIntOrNull()
            if (page != null && page in 1..604) {
                return UnifiedJumpTarget.Page(page)
            }
        }
        return UnifiedJumpTarget.TextQuery(trimmed)
    }
}
