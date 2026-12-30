package com.wird.quran.domain

/**
 * Normalizes Arabic text for diacritic-insensitive Quran search.
 * Never mutates the displayed Uthmani Quran text.
 */
object ArabicTextNormalizer {
    private val DIACRITICS_REGEX = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")
    private val TATWEEL = '\u0640'

    fun normalize(input: String): String {
        if (input.isBlank()) return ""
        val stripped = DIACRITICS_REGEX.replace(input, "")
        val sb = StringBuilder(stripped.length)
        for (ch in stripped) {
            when (ch) {
                TATWEEL -> continue
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ى' -> sb.append('ي')
                'ة' -> sb.append('ه')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                else -> sb.append(ch)
            }
        }
        return sb.toString().trim().replace(Regex("\\s+"), " ")
    }
}
