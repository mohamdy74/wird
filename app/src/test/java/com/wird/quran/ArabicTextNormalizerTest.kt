package com.wird.quran

import com.wird.quran.domain.ArabicTextNormalizer
import org.junit.Assert.assertEquals
import org.junit.Test

class ArabicTextNormalizerTest {
    @Test
    fun stripsDiacriticsAndUnifiesHamzas() {
        val raw = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
        val normalized = ArabicTextNormalizer.normalize(raw)
        assertEquals("بسم الله الرحمن الرحيم", normalized)
    }

    @Test
    fun unifiesAlefAndTaMarbuta() {
        val raw = "إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ"
        assertEquals("انا اعطيناك الكوثر", ArabicTextNormalizer.normalize(raw))
    }
}
