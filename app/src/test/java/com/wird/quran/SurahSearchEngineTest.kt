package com.wird.quran

import com.wird.quran.data.model.SurahMeta
import com.wird.quran.domain.SurahSearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SurahSearchEngineTest {
    private val sampleSurahs = listOf(
        SurahMeta(1, "الفاتحة", "Al-Fatihah", 7, "مكية", 1, 1),
        SurahMeta(2, "البقرة", "Al-Baqarah", 286, "مدنية", 2, 1),
        SurahMeta(18, "الكهف", "Al-Kahf", 110, "مكية", 293, 15),
        SurahMeta(36, "يس", "Ya-Sin", 83, "مكية", 440, 22),
        SurahMeta(67, "الملك", "Al-Mulk", 30, "مكية", 562, 29)
    )

    @Test
    fun findsByNormalizedArabicWithPrefixAndTaMarbuta() {
        val res = SurahSearchEngine.search(sampleSurahs, "سوره البقره")
        assertEquals(2, res.first().number)
    }

    @Test
    fun findsByBareNameWithoutAlPrefix() {
        val res = SurahSearchEngine.search(sampleSurahs, "كهف")
        assertEquals(18, res.first().number)
    }

    @Test
    fun findsByEasternAndWesternNumerals() {
        assertEquals(18, SurahSearchEngine.search(sampleSurahs, "١٨").first().number)
        assertEquals(18, SurahSearchEngine.search(sampleSurahs, "18").first().number)
        assertEquals(18, SurahSearchEngine.search(sampleSurahs, "ص ٢٩٣").first().number)
    }

    @Test
    fun findsByEnglishTransliteration() {
        assertEquals(67, SurahSearchEngine.search(sampleSurahs, "mulk").first().number)
        assertEquals(18, SurahSearchEngine.search(sampleSurahs, "kahf").first().number)
    }

    @Test
    fun findsWithSingleCharacterTypo() {
        val res = SurahSearchEngine.search(sampleSurahs, "الباقر")
        assertTrue(res.any { it.number == 2 })
    }
}
