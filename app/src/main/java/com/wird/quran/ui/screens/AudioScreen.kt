package com.wird.quran.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.wird.quran.data.model.Reciter
import com.wird.quran.domain.SurahSearchEngine
import com.wird.quran.viewmodel.WirdViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioScreen(viewModel: WirdViewModel) {
    val prefs by viewModel.prefsState.collectAsState()
    val audioState by viewModel.audioState.collectAsState()
    val downloaded by viewModel.downloadedAudio.collectAsState()
    val dlProgress by viewModel.audioDownloadProgress.collectAsState()
    val dlSurahNum by viewModel.downloadingSurahNumber.collectAsState()

    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f)
    val repeats = listOf(1, 3, 5, 10)
    val timers = listOf<Int?>(null, 15, 30, 45, 60)
    var selectedSleepMin by remember { mutableStateOf<Int?>(null) }
    var showAudioOptionsSheet by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var offlineOnly by remember { mutableStateOf(false) }

    val filteredSurahs = remember(searchQuery, offlineOnly, downloaded, prefs.selectedReciter) {
        val base = if (searchQuery.isBlank()) viewModel.surahs else SurahSearchEngine.search(viewModel.surahs, searchQuery)
        if (!offlineOnly) {
            base
        } else {
            val dlSet = downloaded
                .filter { it.reciterId == prefs.selectedReciter.id }
                .map { it.surahNumber }
                .toSet()
            base.filter { it.number in dlSet }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("الاستماع والتلاوات", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)

        // Reciter Selector (9 curated classic & Haramain reciters)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Reciter.entries) { reciter ->
                FilterChip(
                    selected = prefs.selectedReciter == reciter,
                    onClick = { viewModel.setReciter(reciter) },
                    label = { Text(reciter.shortNameAr) }
                )
            }
        }

        // Upgraded Now Playing Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = prefs.selectedReciter.nameAr,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (audioState.currentSurahNumber != null) {
                                Surface(
                                    color = if (audioState.isOfflinePlayback) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    } else {
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                                    },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = if (audioState.isOfflinePlayback) "أوفلاين" else "بث",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        val playingSurah = audioState.currentSurahNumber?.let { viewModel.quranRepository.getSurah(it)?.nameAr }
                        val metaLine = buildString {
                            append(if (playingSurah != null) "سورة $playingSurah — آية ${audioState.currentAyahNumber ?: 1}" else prefs.selectedReciter.styleAr)
                            if (audioState.playbackSpeed != 1.0f) append(" • ${audioState.playbackSpeed}x")
                            if (audioState.repeatAyahCount > 1) append(" • تكرار ${audioState.repeatAyahCount}×")
                            if (audioState.repeatSurahEnabled) append(" • إعادة السورة")
                            audioState.sleepTimerMinutesLeft?.let { append(" • نوم ${it} د") }
                        }
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    IconButton(
                        onClick = { showAudioOptionsSheet = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = "السرعة والتكرار ومؤقت النوم")
                    }
                }

                // Seekable progress slider when playing a track
                if (audioState.durationMs > 0L) {
                    val ratio = (audioState.positionMs.toFloat() / audioState.durationMs.toFloat()).coerceIn(0f, 1f)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Column {
                            Slider(
                                value = ratio,
                                onValueChange = { frac ->
                                    viewModel.audioController.seekTo((frac * audioState.durationMs).toLong())
                                },
                                modifier = Modifier.fillMaxWidth().height(28.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(formatTimeMs(audioState.positionMs), style = MaterialTheme.typography.labelSmall)
                                Text(formatTimeMs(audioState.durationMs), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                audioState.errorAr?.let { err ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            err,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.audioController.retryCurrentAyah() }) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إعادة")
                        }
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.audioController.previousAyah() }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "الآية السابقة")
                        }
                        if (audioState.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp).padding(horizontal = 4.dp),
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            IconButton(onClick = { viewModel.audioController.togglePlayPause() }, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    if (audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "تشغيل أو إيقاف"
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.audioController.stop() }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Stop, contentDescription = "إيقاف")
                        }
                        IconButton(onClick = { viewModel.audioController.nextAyah() }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.SkipNext, contentDescription = "الآية التالية")
                        }
                    }
                }
            }
        }

        dlProgress?.let { (done, total) ->
            val dlName = dlSurahNum?.let { viewModel.quranRepository.getSurah(it)?.nameAr }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "جاري تنزيل ${dlName?.let { "سورة $it: " } ?: ""}$done من $total آية",
                        style = MaterialTheme.typography.labelSmall
                    )
                    TextButton(onClick = { viewModel.cancelAudioDownload() }) {
                        Text("إيقاف", style = MaterialTheme.typography.labelSmall)
                    }
                }
                LinearProgressIndicator(
                    progress = { (done.toFloat() / total.coerceAtLeast(1).toFloat()) },
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Fast Surah search + Offline filter
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("ابحث عن سورة...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "مسح")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = offlineOnly,
                onClick = { offlineOnly = !offlineOnly },
                label = { Text("أوفلاين") }
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filteredSurahs, key = { it.number }) { surah ->
                val dl = downloaded.firstOrNull {
                    it.reciterId == prefs.selectedReciter.id && it.surahNumber == surah.number
                }
                val isCurrentlyPlaying = audioState.currentSurahNumber == surah.number && audioState.isPlaying
                val estMb = String.format(
                    Locale.US,
                    "%.1f",
                    viewModel.audioRepository.estimateSurahSizeMb(surah.ayahCount, prefs.selectedReciter)
                )
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCurrentlyPlaying) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${surah.number}. سورة ${surah.nameAr}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (dl != null) "متاح أوفلاين (${String.format(Locale.US, "%.1f", dl.sizeBytes / 1048576.0)} ميجا)"
                                else "${surah.ayahCount} آية • الحجم التقديري ~$estMb ميجا (${prefs.selectedReciter.bitrateKbps} kbps)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (dl != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    if (isCurrentlyPlaying) viewModel.audioController.togglePlayPause()
                                    else viewModel.playSurah(surah.number)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    if (isCurrentlyPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isCurrentlyPlaying) "إيقاف مؤقت" else "تشغيل"
                                )
                            }
                            if (dl != null) {
                                IconButton(onClick = { viewModel.deleteDownloadedSurah(dl) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف التحميل")
                                }
                            } else {
                                IconButton(onClick = { viewModel.downloadSurahOffline(surah, prefs.selectedReciter) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Default.Download, contentDescription = "تحميل أوفلاين")
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showAudioOptionsSheet) {
        ModalBottomSheet(onDismissRequest = { showAudioOptionsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("خيارات التلاوة", style = MaterialTheme.typography.titleLarge)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("السرعة", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(speeds) { sp ->
                            FilterChip(
                                selected = audioState.playbackSpeed == sp,
                                onClick = { viewModel.audioController.setPlaybackSpeed(sp) },
                                label = { Text("${sp}x") }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تكرار الآية", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(repeats) { rep ->
                            FilterChip(
                                selected = audioState.repeatAyahCount == rep,
                                onClick = { viewModel.audioController.setRepeatAyahCount(rep) },
                                label = { Text("${rep}×") }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تكرار السورة بالكامل", style = MaterialTheme.typography.titleMedium)
                    Switch(
                        checked = audioState.repeatSurahEnabled,
                        onCheckedChange = { viewModel.audioController.setRepeatSurahEnabled(it) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الانتقال التلقائي للسورة التالية", style = MaterialTheme.typography.titleMedium)
                    Switch(
                        checked = audioState.autoAdvanceSurah,
                        onCheckedChange = { viewModel.audioController.setAutoAdvanceSurah(it) }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("مؤقت النوم (خفض صوت تدريجي 10 ثوانٍ)", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(timers) { min ->
                            FilterChip(
                                selected = if (audioState.sleepTimerMinutesLeft == null) min == null else min == selectedSleepMin,
                                onClick = {
                                    selectedSleepMin = min
                                    viewModel.audioController.startSleepTimer(min)
                                },
                                label = { Text(if (min == null) "إيقاف" else "$min د") }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

private fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", min, sec)
}
