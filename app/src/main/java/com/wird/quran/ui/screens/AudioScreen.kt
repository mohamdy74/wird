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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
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
import com.wird.quran.viewmodel.WirdViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioScreen(viewModel: WirdViewModel) {
    val prefs by viewModel.prefsState.collectAsState()
    val audioState by viewModel.audioState.collectAsState()
    val downloaded by viewModel.downloadedAudio.collectAsState()
    val dlProgress by viewModel.audioDownloadProgress.collectAsState()

    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
    val repeats = listOf(1, 3, 5)
    val timers = listOf<Int?>(null, 15, 30, 60)
    var selectedSleepMin by remember { mutableStateOf<Int?>(null) }
    var showAudioOptionsSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("الاستماع والتلاوات", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)

        // Reciter Selector (strictly the 3 requested reciters)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Reciter.entries.forEach { reciter ->
                FilterChip(
                    selected = prefs.selectedReciter == reciter,
                    onClick = { viewModel.setReciter(reciter) },
                    label = { Text(reciter.shortNameAr) }
                )
            }
        }

        // Compact Now Playing Card — leaves generous room for the Surah list
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = prefs.selectedReciter.nameAr,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        val playingSurah = audioState.currentSurahNumber?.let { viewModel.quranRepository.getSurah(it)?.nameAr }
                        val metaLine = buildString {
                            append(if (playingSurah != null) "سورة $playingSurah — آية ${audioState.currentAyahNumber ?: 1}" else "اختر سورة لبدء التلاوة")
                            if (audioState.playbackSpeed != 1.0f) append(" • ${audioState.playbackSpeed}x")
                            if (audioState.repeatAyahCount > 1) append(" • تكرار ${audioState.repeatAyahCount}×")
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
                audioState.errorAr?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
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
                        IconButton(onClick = { viewModel.audioController.togglePlayPause() }, modifier = Modifier.size(48.dp)) {
                            Icon(
                                if (audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "تشغيل أو إيقاف"
                            )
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
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("جاري التنزيل: $done من $total آية", style = MaterialTheme.typography.labelSmall)
                LinearProgressIndicator(
                    progress = { (done.toFloat() / total.coerceAtLeast(1).toFloat()) },
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Text("السور (بث مباشر أو تنزيل أوفلاين)", style = MaterialTheme.typography.titleMedium)

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(viewModel.surahs) { surah ->
                val dl = downloaded.firstOrNull {
                    it.reciterId == prefs.selectedReciter.id && it.surahNumber == surah.number
                }
                val estMb = String.format(Locale.US, "%.1f", viewModel.audioRepository.estimateSurahSizeMb(surah.ayahCount))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                                else "${surah.ayahCount} آية • الحجم التقديري ~$estMb ميجا",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (dl != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(onClick = { viewModel.playSurah(surah.number) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "تشغيل")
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("خيارات التلاوة", style = MaterialTheme.typography.titleLarge)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("السرعة", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        speeds.forEach { sp ->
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeats.forEach { rep ->
                            FilterChip(
                                selected = audioState.repeatAyahCount == rep,
                                onClick = { viewModel.audioController.setRepeatAyahCount(rep) },
                                label = { Text("${rep}×") }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("مؤقت النوم (خفض صوت تدريجي 10 ثوانٍ)", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        timers.forEach { min ->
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
