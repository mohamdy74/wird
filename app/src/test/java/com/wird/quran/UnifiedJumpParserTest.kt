package com.wird.quran

import com.wird.quran.domain.UnifiedJumpParser
import com.wird.quran.domain.UnifiedJumpTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnifiedJumpParserTest {

    @Test
    fun parsesPlainPageNumber() {
        assertEquals(UnifiedJumpTarget.Page(293), UnifiedJumpParser.parse("293"))
    }

    @Test
    fun parsesArabicPrefixedPageNumber() {
        assertEquals(UnifiedJumpTarget.Page(293), UnifiedJumpParser.parse("ص 293"))
        assertEquals(UnifiedJumpTarget.Page(1), UnifiedJumpParser.parse("صفحة 1"))
    }

    @Test
    fun parsesSurahAndAyah() {
        assertEquals(UnifiedJumpTarget.SurahAyah(18, 10), UnifiedJumpParser.parse("18:10"))
        assertEquals(UnifiedJumpTarget.SurahAyah(2, 255), UnifiedJumpParser.parse("2:255"))
    }

    @Test
    fun fallsBackToTextQueryForOutOfRangeOrArabicText() {
        assertTrue(UnifiedJumpParser.parse("الحمد لله") is UnifiedJumpTarget.TextQuery)
        assertTrue(UnifiedJumpParser.parse("999") is UnifiedJumpTarget.TextQuery)
    }
}
