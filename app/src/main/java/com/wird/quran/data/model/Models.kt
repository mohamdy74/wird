package com.wird.quran.data.model

import kotlinx.serialization.Serializable

@Serializable
data class SurahMeta(
    val number: Int,
    val nameAr: String,
    val nameEn: String,
    val ayahCount: Int,
    val revelationType: String,
    val startPage: Int,
    val juzStart: Int
)

@Serializable
data class JuzMeta(
    val number: Int,
    val startPage: Int,
    val startSurah: Int,
    val startAyah: Int,
    val labelAr: String
)

@Serializable
data class CityInfo(
    val id: String,
    val nameAr: String,
    val countryAr: String,
    val lat: Double,
    val lng: Double,
    val timeZoneId: String
)

@Serializable
data class AdhkarItem(
    val id: String,
    val textAr: String,
    val count: Int,
    val reference: String
)

@Serializable
data class AdhkarCategory(
    val id: String,
    val titleAr: String,
    val items: List<AdhkarItem>
)

@Serializable
data class PinnedHomeItem(
    val id: String,
    val type: String, // "SURAH" or "AYAH"
    val surahNumber: Int,
    val ayahNumber: Int? = null,
    val pageNumber: Int,
    val labelAr: String = ""
)

enum class ReadingTheme(val labelAr: String) {
    LIGHT("فاتح"),
    SEPIA("سيبيا"),
    DARK("ليلي"),
    OLED_BLACK("أسود OLED")
}

enum class MushafRenderMode(val labelAr: String) {
    TEXT_UTHMANI("نص عثماني"),
    IMAGES_MADINAH("صور مصحف المدينة (١٥ سطر)")
}

enum class CalcMethodOption(val labelAr: String) {
    EGYPTIAN("الهيئة المصرية العامة للمساحة"),
    UMM_AL_QURA("أم القرى"),
    MUSLIM_WORLD_LEAGUE("رابطة العالم الإسلامي"),
    KARACHI("جامعة العلوم الإسلامية بكراتشي")
}

enum class MadhabOption(val labelAr: String) {
    SHAFI("شافعي / مالكي / حنبلي"),
    HANAFI("حنفي")
}

enum class Reciter(
    val id: String,
    val nameAr: String,
    val shortNameAr: String,
    val everyAyahFolder: String,
    val styleAr: String,
    val bitrateKbps: Int = 128
) {
    HUSARY(
        id = "husary",
        nameAr = "محمود خليل الحصري",
        shortNameAr = "الحصري",
        everyAyahFolder = "Husary_128kbps",
        styleAr = "مرتل — 128 kbps",
        bitrateKbps = 128
    ),
    HUSARY_MUJAWWAD(
        id = "husary_mujawwad",
        nameAr = "محمود خليل الحصري (مجوّد)",
        shortNameAr = "الحصري مجوّد",
        everyAyahFolder = "Husary_128kbps_Mujawwad",
        styleAr = "مجوّد — 128 kbps",
        bitrateKbps = 128
    ),
    MINSHAWI(
        id = "minshawi",
        nameAr = "محمد صديق المنشاوي",
        shortNameAr = "المنشاوي",
        everyAyahFolder = "Minshawy_Murattal_128kbps",
        styleAr = "مرتل — 128 kbps",
        bitrateKbps = 128
    ),
    MINSHAWI_MUJAWWAD(
        id = "minshawi_mujawwad",
        nameAr = "محمد صديق المنشاوي (مجوّد)",
        shortNameAr = "المنشاوي مجوّد",
        everyAyahFolder = "Minshawy_Mujawwad_192kbps",
        styleAr = "مجوّد — 192 kbps",
        bitrateKbps = 192
    ),
    ABDULBASIT(
        id = "abdulbasit",
        nameAr = "عبد الباسط عبد الصمد",
        shortNameAr = "عبد الباسط",
        everyAyahFolder = "Abdul_Basit_Murattal_192kbps",
        styleAr = "مرتل — 192 kbps",
        bitrateKbps = 192
    ),
    DOSARI(
        id = "dosari",
        nameAr = "ياسر الدوسري",
        shortNameAr = "الدوسري",
        everyAyahFolder = "Yasser_Ad-Dussary_128kbps",
        styleAr = "مرتل — 128 kbps",
        bitrateKbps = 128
    ),
    ALAFASY(
        id = "alafasy",
        nameAr = "مشاري راشد العفاسي",
        shortNameAr = "العفاسي",
        everyAyahFolder = "Alafasy_128kbps",
        styleAr = "مرتل — 128 kbps",
        bitrateKbps = 128
    ),
    SUDAIS(
        id = "sudais",
        nameAr = "عبد الرحمن السديس",
        shortNameAr = "السديس",
        everyAyahFolder = "Abdurrahmaan_As-Sudais_192kbps",
        styleAr = "مرتل — 192 kbps",
        bitrateKbps = 192
    ),
    MAHER(
        id = "maher",
        nameAr = "ماهر المعيقلي",
        shortNameAr = "المعيقلي",
        everyAyahFolder = "MaherAlMuaiqly128kbps",
        styleAr = "مرتل — 128 kbps",
        bitrateKbps = 128
    );

    companion object {
        fun fromId(id: String): Reciter = entries.firstOrNull { it.id == id } ?: HUSARY
    }
}

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 3,
    val exportedAtEpochMs: Long,
    val lastReadPage: Int,
    val dailyPagesTarget: Int,
    val khatmahStartDateIso: String,
    val khatmahTargetDays: Int,
    val khatmahCurrentPage: Int,
    val khatmahDivisionMode: String = "BY_PAGES",
    val khatmahPacingStrategy: String = "EVEN",
    val splitAcrossPrayers: Boolean = false,
    val maxDailyPagesCap: Int = 40,
    val pinnedHomeItems: List<PinnedHomeItem> = emptyList(),
    val totalKhatmahsCompleted: Int,
    val ribbonPage: Int = 1,
    val ribbonSurah: Int = 1,
    val ribbonAyah: Int = 1,
    val reviewEnabled: Boolean = false,
    val reviewStartPage: Int = 1,
    val reviewPagesTarget: Int = 2,
    val readingTheme: String,
    val keepScreenOn: Boolean,
    val quranFontScale: Float,
    val selectedCityId: String,
    val selectedReciterId: String,
    val totalListeningMinutes: Int = 0,
    val completedDaysIso: List<String>,
    val bookmarks: List<BackupBookmark>
)

@Serializable
data class BackupBookmark(
    val pageNumber: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val note: String,
    val createdAtEpochMs: Long
)
