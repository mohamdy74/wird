package com.wird.quran.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wird.quran.data.local.AyahEntity
import com.wird.quran.ui.components.AyahShareImageGenerator
import com.wird.quran.ui.theme.LocalWirdColors
import com.wird.quran.ui.theme.WirdMushafFont
import com.wird.quran.viewmodel.WirdViewModel

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MushafScreen(
    viewModel: WirdViewModel,
    onOpenIndex: () -> Unit
) {
    val context = LocalContext.current
    val prefs by viewModel.prefsState.collectAsState()
    val quranReady by viewModel.quranReady.collectAsState()
    val audioState by viewModel.audioState.collectAsState()
    val currentTafsir by viewModel.currentTafsir.collectAsState()
    val extra = LocalWirdColors.current

    // Keep screen on while reading if user enabled it
    DisposableEffect(prefs.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (prefs.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val pagerState = rememberPagerState(
        initialPage = (prefs.lastReadPage - 1).coerceIn(0, 603),
        pageCount = { 604 }
    )

    // Auto-save last read page & track wird progress
    LaunchedEffect(pagerState.currentPage) {
        viewModel.onPageRead(pagerState.currentPage + 1)
    }

    // Auto page-flip with audio playback
    LaunchedEffect(audioState.currentPageNumber) {
        audioState.currentPageNumber?.let { targetPage ->
            val idx = (targetPage - 1).coerceIn(0, 603)
            if (idx != pagerState.currentPage) {
                pagerState.animateScrollToPage(idx)
            }
        }
    }

    var selectedAyah by remember { mutableStateOf<AyahEntity?>(null) }
    var bookmarkNote by remember { mutableStateOf("") }
    var showBookmarkDialog by remember { mutableStateOf(false) }

    val pageNumber = pagerState.currentPage + 1
    val surah = viewModel.quranRepository.getSurahForPage(pageNumber)
    val juz = viewModel.quranRepository.getJuzForPage(pageNumber)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Calm Top Reading Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "سورة ${surah.nameAr}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${juz.labelAr} • صفحة $pageNumber من ٦٠٤",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = { viewModel.playSurah(surah.number) }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "تشغيل السورة")
                    }
                    IconButton(onClick = { showBookmarkDialog = true }) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = "حفظ علامة")
                    }
                    IconButton(onClick = onOpenIndex) {
                        Icon(Icons.Default.List, contentDescription = "فهرس وبحث")
                    }
                }
            }
        }

        if (!quranReady) {
            Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "النص العثماني غير محمّل بعد",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "اضغط لتنزيل المصحف كاملًا (٦٠٤ صفحة) مرة واحدة للعمل أوفلاين بدون أي تعديل على النص.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = { viewModel.downloadQuranAndTafsir() }) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("تنزيل المصحف الآن")
                    }
                }
            }
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { pageIndex ->
                val pNum = pageIndex + 1
                var ayahs by remember(pNum) { mutableStateOf<List<AyahEntity>>(emptyList()) }
                var zoom by remember { mutableFloatStateOf(1f) }

                LaunchedEffect(pNum) {
                    ayahs = viewModel.quranRepository.getAyahsForPage(pNum)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .border(1.dp, extra.mushafFrame, RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, _, scaleChange, _ ->
                                zoom = (zoom * scaleChange).coerceIn(1f, 2.2f)
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 20.dp)
                            .graphicsLayer(scaleX = zoom, scaleY = zoom),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        var lastSurah = -1
                        ayahs.forEach { ayah ->
                            if (ayah.surahNumber != lastSurah) {
                                lastSurah = ayah.surahNumber
                                val sMeta = viewModel.quranRepository.getSurah(ayah.surahNumber)
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "سورة ${sMeta?.nameAr ?: ayah.surahNumber}",
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            val isPlayingThis =
                                audioState.currentSurahNumber == ayah.surahNumber &&
                                audioState.currentAyahNumber == ayah.ayahNumber

                            Text(
                                text = "${ayah.textUthmani} ﴿${ayah.ayahNumber}﴾",
                                fontFamily = WirdMushafFont,
                                fontSize = (21f * prefs.quranFontScale).sp,
                                lineHeight = (38f * prefs.quranFontScale).sp,
                                textAlign = TextAlign.Justify,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isPlayingThis) extra.ayahHighlight else MaterialTheme.colorScheme.surface,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        selectedAyah = ayah
                                        viewModel.loadTafsir(ayah.surahNumber, ayah.ayahNumber)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    // Ayah Tafsir & Actions Bottom Sheet
    selectedAyah?.let { ayah ->
        val sMeta = viewModel.quranRepository.getSurah(ayah.surahNumber)
        ModalBottomSheet(onDismissRequest = { selectedAyah = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "سورة ${sMeta?.nameAr ?: ""} — آية ${ayah.ayahNumber}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = ayah.textUthmani,
                    fontFamily = WirdMushafFont,
                    fontSize = 20.sp,
                    lineHeight = 34.sp
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("التفسير الميسّر", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = currentTafsir?.textAr ?: "التفسير الميسّر غير محمّل بعد — اضغط تنزيل المصحف والتفسير من الشاشة الرئيسية.",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.playSurah(ayah.surahNumber, ayah.ayahNumber) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("تشغيل")
                    }
                    TextButton(
                        onClick = {
                            AyahShareImageGenerator.shareAyahAsText(
                                context,
                                ayah.textUthmani,
                                sMeta?.nameAr ?: "",
                                ayah.ayahNumber
                            )
                        }
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("مشاركة")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showBookmarkDialog) {
        AlertDialog(
            onDismissRequest = { showBookmarkDialog = false },
            title = { Text("إضافة علامة مرجعية (صفحة $pageNumber)") },
            text = {
                OutlinedTextField(
                    value = bookmarkNote,
                    onValueChange = { bookmarkNote = it },
                    label = { Text("ملاحظة اختيارية") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addBookmark(pageNumber, surah.number, 1, bookmarkNote)
                    bookmarkNote = ""
                    showBookmarkDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showBookmarkDialog = false }) { Text("إلغاء") }
            }
        )
    }
}
