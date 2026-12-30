package com.wird.quran.data.repository

import android.content.Context
import com.wird.quran.data.model.AdhkarCategory
import kotlinx.serialization.json.Json

class AdhkarRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    val categories: List<AdhkarCategory> by lazy {
        val raw = context.assets.open("adhkar.json").bufferedReader().use { it.readText() }
        json.decodeFromString(raw)
    }
}
