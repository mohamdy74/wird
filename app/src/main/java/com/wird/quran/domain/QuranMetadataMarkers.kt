package com.wird.quran.domain

/**
 * Standard 15 places of Sajdah Tilawah (سجدة تلاوة) for subtle margin indicators.
 * Never modifies the Quran text itself.
 */
object QuranMetadataMarkers {
    val SAJDAH_VERSES: Set<Pair<Int, Int>> = setOf(
        7 to 206,   // الأعراف
        13 to 15,   // الرعد
        16 to 50,   // النحل
        17 to 109,  // الإسراء
        19 to 58,   // مريم
        22 to 18,   // الحج (الأولى)
        22 to 77,   // الحج (الثانية)
        25 to 60,   // الفرقان
        27 to 26,   // النمل
        32 to 15,   // السجدة
        38 to 24,   // ص
        41 to 38,   // فصلت
        53 to 62,   // النجم
        84 to 21,   // الانشقاق
        96 to 19    // العلق
    )

    fun isSajdahVerse(surahNumber: Int, ayahNumber: Int): Boolean =
        (surahNumber to ayahNumber) in SAJDAH_VERSES
}
