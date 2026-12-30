package com.wird.quran

import com.wird.quran.data.local.AyahEntity
import com.wird.quran.data.model.SurahMeta
import com.wird.quran.domain.ArabicTextNormalizer
import com.wird.quran.domain.QuranSearchEngine
import com.wird.quran.domain.QuranSearchMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranSearchEngineTest {
    private val surahs = mapOf(
        1 to SurahMeta(1, "الفاتحة", "Al-Fatiha", 7, "مكية", 1, 1),
        2 to SurahMeta(2, "البقرة", "Al-Baqara", 286, "مدنية", 2, 1),
        112 to SurahMeta(112, "الإخلاص", "Al-Ikhlas", 4, "مكية", 604, 30)
    )

    private val ayahs = listOf(
        ayah(1, 1, 1, 1, 1, "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"),
        ayah(2, 1, 2, 1, 1, "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ"),
        ayah(262, 2, 255, 42, 3, "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ"),
        ayah(6222, 112, 1, 604, 30, "قُلْ هُوَ اللَّهُ أَحَدٌ")
    )

    private fun ayah(global: Int, surah: Int, num: Int, page: Int, juz: Int, text: String) =
        AyahEntity(
            globalNumber = global,
            surahNumber = surah,
            ayahNumber = num,
            pageNumber = page,
            juzNumber = juz,
            textUthmani = text,
            textNormalized = ArabicTextNormalizer.normalize(text)
        )

    @Test
    fun exactPhraseFindsAyatAlKursiWithoutTashkeel() {
        val summary = QuranSearchEngine.search(
            allAyahs = ayahs,
            surahMetaByNumber = surahs,
            rawQuery = "الله لا اله الا هو",
            mode = QuranSearchMode.EXACT_PHRASE
        )
        assertEquals(1, summary.totalMatchingAyahs)
        assertEquals(255, summary.results.first().ayahNumber)
        assertEquals(42, summary.results.first().pageNumber)
    }

    @Test
    fun allWordsMatchesRegardlessOfOrder() {
        val summary = QuranSearchEngine.search(
            allAyahs = ayahs,
            surahMetaByNumber = surahs,
            rawQuery = "القيوم الحي",
            mode = QuranSearchMode.ALL_WORDS
        )
        assertEquals(1, summary.totalMatchingAyahs)
        assertEquals(2, summary.results.first().surahNumber)
    }

    @Test
    fun revelationFilterSeparatesMeccanAndMedinan() {
        val meccan = QuranSearchEngine.search(
            allAyahs = ayahs,
            surahMetaByNumber = surahs,
            rawQuery = "الله",
            mode = QuranSearchMode.ANY_WORD,
            revelationFilter = "مكية"
        )
        assertTrue(meccan.results.all { surahs[it.surahNumber]?.revelationType == "مكية" })
        assertEquals(2, meccan.uniqueSurahsCount)
    }

    @Test
    fun shortQueryReturnsEmpty() {
        val summary = QuranSearchEngine.search(ayahs, surahs, "ا")
        assertEquals(0, summary.totalMatchingAyahs)
    }
}
