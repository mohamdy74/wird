package com.wird.quran.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
    val searchResults by viewModel.searchResults.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()

    val tabs = listOf("السور", "الأجزاء", "البحث", "العلامات")

    val executeUnifiedJump: () -> Unit = {
        val target = UnifiedJumpParser.parse(unifiedQuery)
        if (target is UnifiedJumpTarget.TextQuery) {
            searchQuery = target.query
            selectedTab = 2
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
            // Unified Jump / Search Bar (page number, surah:ayah, or Arabic text)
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
                    label = { Text("اكتب: 293 أو ص 293 أو 18:10 أو نص آية") },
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
                    val filtered = viewModel.surahs.filter {
                        searchQuery.isBlank() ||
                            it.nameAr.contains(searchQuery) ||
                            it.number.toString() == searchQuery.trim()
                    }
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("تصفية باسم السورة أو رقمها") },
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
                                        Text(
                                            "ص ${surah.startPage}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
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
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                viewModel.search(it)
                            },
                            label = { Text("ابحث في آيات القرآن (بدون تشكيل)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (searchQuery.isNotBlank() && searchResults.isEmpty()) {
                            Text(
                                text = "لا توجد نتائج مطابقة لـ \"$searchQuery\". جرّب كلمة أبسط بدون تشكيل.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(searchResults) { ayah ->
                                val sName = viewModel.quranRepository.getSurah(ayah.surahNumber)?.nameAr ?: ""
                                Card(
                                    modifier = Modifier.fillMaxWidth().clickable { onJumpToPage(ayah.pageNumber) },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(ayah.textUthmani, style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            "سورة $sName • آية ${ayah.ayahNumber} • ص ${ayah.pageNumber}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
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
