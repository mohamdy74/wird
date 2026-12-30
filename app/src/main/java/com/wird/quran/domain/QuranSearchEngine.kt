package com.wird.quran.domain

import com.wird.quran.data.local.AyahEntity
import com.wird.quran.data.model.SurahMeta

enum class QuranSearchMode(val labelAr: String) {
    SMART("ذكي"),
    ALL_WORDS("كل الكلمات"),
    EXACT_PHRASE("عبارة مطابقة"),
    ANY_WORD("أي كلمة")
}

data class QuranSearchSummary(
    val results: List<AyahEntity> = emptyList(),
    val totalMatchingAyahs: Int = 0,
    val uniqueSurahsCount: Int = 0,
    val elapsedMs: Long = 0L
)

/**
 * High-speed, 100%-accurate offline search engine over the full 6,236-ayah
 * Tanzil Uthmani text mapped page-by-page (1..604) to Madinah Mushaf images.
 * Superior to ML OCR on calligraphic Quran images (zero diacritic/glyph errors).
 */
object QuranSearchEngine {

    fun search(
        allAyahs: List<AyahEntity>,
        surahMetaByNumber: Map<Int, SurahMeta>,
        rawQuery: String,
        mode: QuranSearchMode = QuranSearchMode.SMART,
        revelationFilter: String? = null, // "مكية" or "مدنية"
        juzFilter: Int? = null,
        surahFilter: Int? = null,
        limit: Int = 200
    ): QuranSearchSummary {
        val started = System.nanoTime()
        val normQuery = ArabicTextNormalizer.normalize(SurahSearchEngine.normalizeDigits(rawQuery))
        if (normQuery.length < 2 || allAyahs.isEmpty()) {
            return QuranSearchSummary()
        }

        val tokens = normQuery.split(' ').filter { it.isNotBlank() }.distinct()
        if (tokens.isEmpty()) return QuranSearchSummary()

        val scored = ArrayList<Pair<AyahEntity, Int>>(128)
        val matchedSurahs = HashSet<Int>(32)

        for (ayah in allAyahs) {
            if (surahFilter != null && ayah.surahNumber != surahFilter) continue
            if (juzFilter != null && ayah.juzNumber != juzFilter) continue
            if (revelationFilter != null) {
                val rev = surahMetaByNumber[ayah.surahNumber]?.revelationType
                if (rev != revelationFilter) continue
            }

            val text = ayah.textNormalized
            val exactPhraseHit = text.contains(normQuery)
            val matchedTokenCount = tokens.count { text.contains(it) }

            val qualifies = when (mode) {
                QuranSearchMode.EXACT_PHRASE -> exactPhraseHit
                QuranSearchMode.ALL_WORDS -> matchedTokenCount == tokens.size
                QuranSearchMode.ANY_WORD -> matchedTokenCount > 0
                QuranSearchMode.SMART -> exactPhraseHit || matchedTokenCount == tokens.size
            }
            if (!qualifies) continue

            var score = 0
            if (exactPhraseHit) {
                score += 100
                if (text.startsWith(normQuery) || text.contains(" $normQuery ")) {
                    score += 40
                }
            }
            score += matchedTokenCount * 20
            // Whole-word bonus
            for (tok in tokens) {
                if (containsWholeWord(text, tok)) {
                    score += 12
                }
            }
            // Prefer shorter ayahs when relevance ties (cleaner snippet match)
            score -= (text.length / 80).coerceAtMost(8)

            scored.add(ayah to score)
            matchedSurahs.add(ayah.surahNumber)
        }

        scored.sortWith(
            compareByDescending<Pair<AyahEntity, Int>> { it.second }
                .thenBy { it.first.globalNumber }
        )

        val elapsedMs = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(0L)
        return QuranSearchSummary(
            results = scored.take(limit).map { it.first },
            totalMatchingAyahs = scored.size,
            uniqueSurahsCount = matchedSurahs.size,
            elapsedMs = elapsedMs
        )
    }

    private fun containsWholeWord(text: String, word: String): Boolean {
        var idx = text.indexOf(word)
        while (idx >= 0) {
            val leftOk = idx == 0 || text[idx - 1] == ' '
            val end = idx + word.length
            val rightOk = end == text.length || text[end] == ' '
            if (leftOk && rightOk) return true
            idx = text.indexOf(word, idx + 1)
        }
        return false
    }
}
