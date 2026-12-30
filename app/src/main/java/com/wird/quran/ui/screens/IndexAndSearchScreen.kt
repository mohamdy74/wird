package com.wird.quran.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.wird.quran.domain.ArabicTextNormalizer
import com.wird.quran.domain.QuranSearchMode
import com.wird.quran.domain.SurahSearchEngine
import com.wird.quran.domain.UnifiedJumpParser
import com.wird.quran.domain.UnifiedJumpTarget
import com.wird.quran.viewmodel.WirdViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IndexAndSearchScreen(
    viewModel: WirdViewModel,
    onJumpToPage: (Int) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var unifiedQuery by remember { mutableStateOf("") }
    var searchMode by remember { mutableStateOf(QuranSearchMode.SMART) }
    var revelationFilter by remember { mutableStateOf<String?>(null) }

    val searchSummary by viewModel.searchSummary.collectAsState()
    val recentSearches by viewModel.recentSearches.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()

    val tabs = listOf("السور", "الأجزاء", "البحث الشامل", "العلامات")
    val quickTopics = listOf("الرحمة", "التوكل", "الرزق", "الصبر", "الجنة", "آية الكرسي")

    val triggerAyahSearch: (String, QuranSearchMode, String?) -> Unit = { q, mode, rev ->
        viewModel.searchAdvanced(query = q, mode = mode, revelationFilter = rev)
    }

    val executeUnifiedJump: () -> Unit = {
        val target = UnifiedJumpParser.parse(unifiedQuery)
        if (target is UnifiedJumpTarget.TextQuery) {
            searchQuery = target.query
            selectedTab = 2
            triggerAyahSearch(target.query, searchMode, revelationFilter)
        }
        viewModel.handleUnifiedJump(unifiedQuery, onJumpToPage)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الفهرس والبحث") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Unified Jump / Search Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = unifiedQuery,
                    onValueChange = { unifiedQuery = it },
                    label = { Text("اكتب: 293 أو ص ٢٩٣ أو ١٨:١٠ أو نص آية") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { executeUnifiedJump() }),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = executeUnifiedJump,
                    enabled = unifiedQuery.isNotBlank(),
                    modifier = Modifier.heightIn(min = 52.dp)
                ) {
                    Icon(Icons.Default.ArrowForward, contentDescription = "انتقال")
                }
            }

            val quickSurahs = remember(unifiedQuery) {
                if (unifiedQuery.isNotBlank()) SurahSearchEngine.search(viewModel.surahs, unifiedQuery).take(5)
                else emptyList()
            }
            if (quickSurahs.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quickSurahs) { s ->
                        AssistChip(
                            onClick = { onJumpToPage(s.startPage) },
                            label = { Text("سورة ${s.nameAr} (ص ${s.startPage})") }
                        )
                    }
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title) }
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    val filtered = remember(searchQuery) {
                        SurahSearchEngine.search(viewModel.surahs, searchQuery)
                    }
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("ابحث بالعربي أو الإنجليزي أو الرقم أو ص 293 أو مكية/مدنية") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filtered) { surah ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().clickable { onJumpToPage(surah.startPage) },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("${surah.number}. سورة ${surah.nameAr}", style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${surah.revelationType} • ${surah.ayahCount} آية",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "ص ${surah.startPage}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            IconButton(
                                                onClick = { viewModel.pinSurahToHome(surah) },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.PushPin,
                                                    contentDescription = "تثبيت بالرئيسية",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(viewModel.juzList) { juz ->
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable { onJumpToPage(juz.startPage) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(juz.labelAr, style = MaterialTheme.typography.titleMedium)
                                    Text("ص ${juz.startPage}", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                triggerAyahSearch(it, searchMode, revelationFilter)
                            },
                            label = { Text("ابحث في الـ 6,236 آية (مربوطة بصفحات مصحف المدينة)") },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = {
                                        searchQuery = ""
                                        triggerAyahSearch("", searchMode, revelationFilter)
                                    }) {
                                        Icon(Icons.Default.Close, contentDescription = "مسح")
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Search mode chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(QuranSearchMode.entries) { mode ->
                                FilterChip(
                                    selected = searchMode == mode,
                                    onClick = {
                                        searchMode = mode
                                        triggerAyahSearch(searchQuery, mode, revelationFilter)
                                    },
                                    label = { Text(mode.labelAr) }
                                )
                            }
                        }

                        // Revelation type filter chips
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(null to "الكل", "مكية" to "مكية", "مدنية" to "مدنية").forEach { (value, label) ->
                                FilterChip(
                                    selected = revelationFilter == value,
                                    onClick = {
                                        revelationFilter = value
                                        triggerAyahSearch(searchQuery, searchMode, value)
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }

                        // Quick topics / recent searches when empty
                        if (searchQuery.isBlank()) {
                            if (recentSearches.isNotEmpty()) {
                                Text("عمليات البحث الأخيرة", style = MaterialTheme.typography.labelLarge)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(recentSearches) { recent ->
                                        AssistChip(
                                            onClick = {
                                                searchQuery = recent
                                                triggerAyahSearch(recent, searchMode, revelationFilter)
                                            },
                                            label = { Text(recent) }
                                        )
                                    }
                                }
                            }
                            Text("بحث سريع مقترح", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(quickTopics) { topic ->
                                    AssistChip(
                                        onClick = {
                                            searchQuery = topic
                                            triggerAyahSearch(topic, searchMode, revelationFilter)
                                        },
                                        label = { Text(topic) }
                                    )
                                }
                            }
                        } else if (searchSummary.totalMatchingAyahs > 0) {
                            Text(
                                text = "وُجدت في ${searchSummary.totalMatchingAyahs} آية عبر ${searchSummary.uniqueSurahsCount} سورة (${searchSummary.elapsedMs} مللي ثانية)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Text(
                                text = "لا توجد نتائج مطابقة لـ \"$searchQuery\". جرّب نمط «أي كلمة» أو كلمة أبسط بدون تشكيل.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }

                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(searchSummary.results, key = { it.globalNumber }) { ayah ->
                                val sMeta = viewModel.quranRepository.getSurah(ayah.surahNumber)
                                Card(
                                    modifier = Modifier.fillMaxWidth().clickable { onJumpToPage(ayah.pageNumber) },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        val highlightBg = MaterialTheme.colorScheme.secondaryContainer
                                        val highlightFg = MaterialTheme.colorScheme.onSecondaryContainer
                                        Text(
                                            text = remember(ayah.textUthmani, searchQuery, highlightBg, highlightFg) {
                                                buildHighlightedAyahText(ayah.textUthmani, searchQuery, highlightBg, highlightFg)
                                            },
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "سورة ${sMeta?.nameAr ?: ayah.surahNumber} • آية ${ayah.ayahNumber} • ص ${ayah.pageNumber} • جزء ${ayah.juzNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    viewModel.pinAyahToHome(
                                                        surahNumber = ayah.surahNumber,
                                                        ayahNumber = ayah.ayahNumber,
                                                        pageNumber = ayah.pageNumber,
                                                        snippet = ayah.textUthmani
                                                    )
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.PushPin,
                                                    contentDescription = "تثبيت الآية بالرئيسية",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    if (bookmarks.isEmpty()) {
                        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("لا توجد علامات مرجعية بعد", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "أضف علامة من أيقونة الحفظ داخل المصحف، أو اضغط مطولًا على أي آية لنقل الشريط الذهبي.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(bookmarks) { bm ->
                                val sName = viewModel.quranRepository.getSurah(bm.surahNumber)?.nameAr ?: ""
                                Card(
                                    modifier = Modifier.fillMaxWidth().clickable { onJumpToPage(bm.pageNumber) },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("سورة $sName — صفحة ${bm.pageNumber}", style = MaterialTheme.typography.titleMedium)
                                            if (bm.note.isNotBlank()) {
                                                Text(bm.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        IconButton(onClick = { viewModel.deleteBookmark(bm.id) }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف العلامة")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


private fun buildHighlightedAyahText(
    uthmaniText: String,
    rawQuery: String,
    bgColor: androidx.compose.ui.graphics.Color,
    fgColor: androidx.compose.ui.graphics.Color
): AnnotatedString {
    val normQuery = ArabicTextNormalizer.normalize(SurahSearchEngine.normalizeDigits(rawQuery))
    val tokens = normQuery.split(' ').filter { it.length >= 2 }.toSet()
    if (tokens.isEmpty()) return AnnotatedString(uthmaniText)

    return buildAnnotatedString {
        var cursor = 0
        while (cursor < uthmaniText.length) {
            val nextSpace = uthmaniText.indexOf(' ', cursor).let { if (it < 0) uthmaniText.length else it }
            val word = uthmaniText.substring(cursor, nextSpace)
            val normWord = ArabicTextNormalizer.normalize(word)
            val isMatch = tokens.any { tok -> normWord.contains(tok) }
            if (isMatch) {
                pushStyle(SpanStyle(background = bgColor, color = fgColor, fontWeight = FontWeight.SemiBold))
                append(word)
                pop()
            } else {
                append(word)
            }
            if (nextSpace < uthmaniText.length) {
                append(' ')
            }
            cursor = nextSpace + 1
        }
    }
}
