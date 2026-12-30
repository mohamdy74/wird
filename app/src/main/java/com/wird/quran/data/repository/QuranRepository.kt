package com.wird.quran.data.repository

import android.content.Context
import com.wird.quran.data.local.AyahEntity
import com.wird.quran.data.local.TafsirEntity
import com.wird.quran.data.local.WirdDao
import com.wird.quran.data.model.CityInfo
import com.wird.quran.data.model.JuzMeta
import com.wird.quran.data.model.SurahMeta
import com.wird.quran.data.remote.OpenDataClient
import com.wird.quran.domain.ArabicTextNormalizer
import com.wird.quran.domain.QuranSearchEngine
import com.wird.quran.domain.QuranSearchMode
import com.wird.quran.domain.QuranSearchSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class QuranRepository(
    private val context: Context,
    private val dao: WirdDao
) {
    private val json = Json { ignoreUnknownKeys = true }
    @Volatile private var cachedAllAyahs: List<AyahEntity>? = null
    private val surahMetaMap: Map<Int, SurahMeta> by lazy { surahs.associateBy { it.number } }

    val surahs: List<SurahMeta> by lazy {
        val raw = context.assets.open("surah_meta.json").bufferedReader().use { it.readText() }
        json.decodeFromString(raw)
    }

    val juzList: List<JuzMeta> by lazy {
        val raw = context.assets.open("juz_meta.json").bufferedReader().use { it.readText() }
        json.decodeFromString(raw)
    }

    val cities: List<CityInfo> by lazy {
        val raw = context.assets.open("egypt_cities.json").bufferedReader().use { it.readText() }
        json.decodeFromString(raw)
    }

    fun getSurah(number: Int): SurahMeta? = surahs.firstOrNull { it.number == number }

    fun getSurahForPage(page: Int): SurahMeta {
        return surahs.lastOrNull { it.startPage <= page } ?: surahs.first()
    }

    fun getJuzForPage(page: Int): JuzMeta {
        return juzList.lastOrNull { it.startPage <= page } ?: juzList.first()
    }

    suspend fun hasQuranDownloaded(): Boolean = withContext(Dispatchers.IO) {
        dao.countAyahs() >= 6236
    }

    suspend fun hasTafsirDownloaded(): Boolean = withContext(Dispatchers.IO) {
        dao.countTafsir() >= 6236
    }

    suspend fun getAyahsForPage(page: Int): List<AyahEntity> = withContext(Dispatchers.IO) {
        dao.getAyahsForPage(page.coerceIn(1, 604))
    }

    suspend fun getAyahsForSurah(surahNumber: Int): List<AyahEntity> = withContext(Dispatchers.IO) {
        dao.getAyahsForSurah(surahNumber)
    }

    suspend fun getAllAyahsCached(): List<AyahEntity> = withContext(Dispatchers.IO) {
        cachedAllAyahs?.takeIf { it.isNotEmpty() } ?: dao.getAllAyahs().also {
            if (it.isNotEmpty()) cachedAllAyahs = it
        }
    }

    suspend fun searchAyahs(rawQuery: String): List<AyahEntity> =
        searchAyahsAdvanced(rawQuery).results

    suspend fun searchAyahsAdvanced(
        rawQuery: String,
        mode: QuranSearchMode = QuranSearchMode.SMART,
        revelationFilter: String? = null,
        juzFilter: Int? = null,
        surahFilter: Int? = null
    ): QuranSearchSummary = withContext(Dispatchers.IO) {
        val all = getAllAyahsCached()
        QuranSearchEngine.search(
            allAyahs = all,
            surahMetaByNumber = surahMetaMap,
            rawQuery = rawQuery,
            mode = mode,
            revelationFilter = revelationFilter,
            juzFilter = juzFilter,
            surahFilter = surahFilter
        )
    }

    suspend fun getTafsir(surahNumber: Int, ayahNumber: Int): TafsirEntity? =
        withContext(Dispatchers.IO) { dao.getTafsir(surahNumber, ayahNumber) }

    /**
     * One-time download of the unmodified Uthmani Quran text (Tanzil via AlQuran Cloud)
     * with exact Madinah Mushaf 604-page mapping. Stored permanently in Room for offline use.
     */
    suspend fun downloadFullQuranUthmani(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val response = OpenDataClient.fetchText(QURAN_UTHMANI_URL, readTimeoutMs = 45_000)
            val root = json.parseToJsonElement(response).jsonObject
            val surahArray = root["data"]!!.jsonObject["surahs"]!!.jsonArray
            val entities = ArrayList<AyahEntity>(6236)

            for (surahEl in surahArray) {
                val surahObj = surahEl.jsonObject
                val surahNumber = surahObj["number"]!!.jsonPrimitive.int
                val ayahs = surahObj["ayahs"]!!.jsonArray
                for (ayahEl in ayahs) {
                    val a = ayahEl.jsonObject
                    val text = a["text"]!!.jsonPrimitive.content
                    entities.add(
                        AyahEntity(
                            globalNumber = a["number"]!!.jsonPrimitive.int,
                            surahNumber = surahNumber,
                            ayahNumber = a["numberInSurah"]!!.jsonPrimitive.int,
                            pageNumber = a["page"]!!.jsonPrimitive.int,
                            juzNumber = a["juz"]!!.jsonPrimitive.int,
                            textUthmani = text,
                            textNormalized = ArabicTextNormalizer.normalize(text)
                        )
                    )
                }
            }
            require(entities.size == 6236) { "Unexpected ayah count: ${entities.size}" }
            dao.insertAyahs(entities)
            cachedAllAyahs = entities
            entities.size
        }
    }

    /**
     * One-time download of Tafseer Al-Muyassar (التفسير الميسّر) for full offline reading.
     */
    suspend fun downloadTafsirMuyassar(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val response = OpenDataClient.fetchText(TAFSIR_MUYASSAR_URL, readTimeoutMs = 45_000)
            val root = json.parseToJsonElement(response).jsonObject
            val surahArray = root["data"]!!.jsonObject["surahs"]!!.jsonArray
            val entities = ArrayList<TafsirEntity>(6236)

            for (surahEl in surahArray) {
                val surahObj = surahEl.jsonObject
                val surahNumber = surahObj["number"]!!.jsonPrimitive.int
                val ayahs = surahObj["ayahs"]!!.jsonArray
                for (ayahEl in ayahs) {
                    val a = ayahEl.jsonObject
                    entities.add(
                        TafsirEntity(
                            surahNumber = surahNumber,
                            ayahNumber = a["numberInSurah"]!!.jsonPrimitive.int,
                            textAr = a["text"]!!.jsonPrimitive.content,
                            sourceName = "التفسير الميسّر"
                        )
                    )
                }
            }
            dao.insertTafsir(entities)
            entities.size
        }
    }

    companion object {
        // Authoritative free sources documented in README.md
        const val QURAN_UTHMANI_URL = "https://api.alquran.cloud/v1/quran/quran-uthmani"
        const val TAFSIR_MUYASSAR_URL = "https://api.alquran.cloud/v1/quran/ar.muyassar"
    }
}
