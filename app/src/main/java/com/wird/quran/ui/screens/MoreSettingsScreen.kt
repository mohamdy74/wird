package com.wird.quran.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TrackChanges
import com.wird.quran.BuildConfig
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wird.quran.data.model.MushafRenderMode
import com.wird.quran.data.model.ReadingTheme
import com.wird.quran.data.repository.MushafImageRepository
import com.wird.quran.viewmodel.WirdViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MoreSettingsScreen(
    viewModel: WirdViewModel,
    onOpenPrayers: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenWirdSetup: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
                if (!raw.isNullOrBlank()) {
                    viewModel.importBackupJson(raw)
                }
            }
        }
    }
    val prefs by viewModel.prefsState.collectAsState()
    val logs by viewModel.dailyLogs.collectAsState()
    val imagesProgress by viewModel.mushafImagesProgress.collectAsState()
    val imagesCount by viewModel.mushafImagesCount.collectAsState()

    val today = LocalDate.now()
    val last7Dates = (6 downTo 0).map { today.minusDays(it.toLong()).toString() }.toSet()
    val last30Dates = (29 downTo 0).map { today.minusDays(it.toLong()).toString() }.toSet()
    val pages7 = logs.filter { it.completed && it.dateIso in last7Dates }.sumOf { it.pagesRead }
    val pages30 = logs.filter { it.completed && it.dateIso in last30Dates }.sumOf { it.pagesRead }
    val listenH = prefs.totalListeningMinutes / 60
    val listenM = prefs.totalListeningMinutes % 60

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("المزيد والإعدادات", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)

        // Navigation links
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SettingsRow(Icons.Default.TrackChanges, "خطة الورد والختمة الذكية", onOpenWirdSetup)
                SettingsRow(Icons.Default.AccessTime, "مواقيت الصلاة والأذان", onOpenPrayers)
                SettingsRow(Icons.Default.Explore, "اتجاه القبلة", onOpenQibla)
                SettingsRow(Icons.Default.SystemUpdate, "التحقق من وجود تحديثات (v${BuildConfig.VERSION_NAME})") { viewModel.checkForAppUpdate(manual = true) }
            }
        }

        // Local Reading & Listening Summary
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ملخص القراءة والاستماع", style = MaterialTheme.typography.titleMedium)
                Text(
                    "آخر 7 أيام: $pages7 صفحة • آخر 30 يوم: $pages30 صفحة",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    "إجمالي الاستماع: ${if (listenH > 0) "$listenH س $listenM د" else "$listenM د"} • الختمات المكتملة: ${prefs.totalKhatmahsCompleted}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
        }

        // Reading Themes (incl. True OLED Black) & Reading Controls
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("وضع القراءة", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReadingTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = prefs.readingTheme == theme,
                            onClick = { viewModel.setTheme(theme) },
                            label = { Text(theme.labelAr) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إبقاء الشاشة مضاءة أثناء القراءة", modifier = Modifier.weight(1f))
                    Switch(
                        checked = prefs.keepScreenOn,
                        onCheckedChange = { viewModel.setKeepScreenOn(it) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تقليب الصفحات بأزرار الصوت", modifier = Modifier.weight(1f))
                    Switch(
                        checked = prefs.volumeKeysTurnPage,
                        onCheckedChange = { viewModel.setVolumeKeysTurnPage(it) }
                    )
                }
                Text("حجم خط المصحف: ${(prefs.quranFontScale * 100).toInt()}%")
                Slider(
                    value = prefs.quranFontScale,
                    onValueChange = { viewModel.setFontScale(it) },
                    valueRange = 0.8f..1.6f,
                    thumb = {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                        )
                    },
                    track = { sliderState ->
                        SliderDefaults.Track(
                            sliderState = sliderState,
                            thumbTrackGapSize = 0.dp,
                            drawStopIndicator = null,
                            modifier = Modifier.height(6.dp)
                        )
                    }
                )
            }
        }

        // Optional Madinah Mushaf 15-Line Printed Page Images Pack
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("عرض المصحف", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MushafRenderMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.mushafRenderMode == mode,
                            onClick = { viewModel.setMushafRenderMode(mode) },
                            label = { Text(mode.labelAr) }
                        )
                    }
                }
                Text(
                    "حزمة صور مصحف المدينة (15 سطر — اختيارية): الحجم التقديري ~${MushafImageRepository.ESTIMATED_PACK_SIZE_MB} ميجا. تم تحميل $imagesCount من 604 صفحة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                imagesProgress?.let { (done, total) ->
                    LinearProgressIndicator(
                        progress = { done.toFloat() / total.coerceAtLeast(1).toFloat() },
                        drawStopIndicator = {},
                        gapSize = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("جاري التحميل: $done من $total صفحة (يدعم الاستكمال التلقائي)", style = MaterialTheme.typography.labelSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    val isComplete = imagesCount >= 604
                    Button(
                        onClick = { viewModel.downloadMadinahMushafImages() },
                        enabled = imagesProgress == null && !isComplete,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(if (isComplete) Icons.Default.Check else Icons.Default.Download, contentDescription = null)
                        Text(
                            when {
                                isComplete -> " مُحمّل بالكامل"
                                imagesCount in 1..603 -> " استكمال ($imagesCount/604)"
                                else -> " تحميل الصور"
                            }
                        )
                    }
                    if (imagesCount > 0) {
                        OutlinedButton(
                            onClick = { viewModel.deleteMadinahMushafImages() },
                            enabled = imagesProgress == null,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف الصور")
                        }
                    }
                }
            }
        }

        // JSON Backup Export
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("نسخة احتياطية (JSON محلي)", style = MaterialTheme.typography.titleMedium)
                Text(
                    "صدّر وردك والشريط الذهبي وعلاماتك وإعداداتك كملف JSON من غير أي حساب أو خادم.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            scope.launch {
                                val json = viewModel.exportBackupJson()
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_TEXT, json)
                                    putExtra(Intent.EXTRA_SUBJECT, "wird-backup.json")
                                }
                                context.startActivity(Intent.createChooser(send, "تصدير نسخة وِرد الاحتياطية"))
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Text(" تصدير")
                    }
                    OutlinedButton(
                        onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null)
                        Text(" استيراد")
                    }
                }
            }
        }

        // Sources & Privacy notice
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("عن تطبيق وِرد والخصوصية", style = MaterialTheme.typography.titleMedium)
                Text(
                    "• بدون إعلانات، بدون اشتراكات، بدون أي تتبّع أو حسابات.\n• النص العثماني: مشروع Tanzil (عبر AlQuran Cloud).\n• صور مصحف المدينة الاختيارية: android.quran.com.\n• التفسير الميسّر: AlQuran Cloud.\n• التلاوات: EveryAyah (الدوسري، الحصري، المنشاوي).\n• الأذكار: حصن المسلم.\n• المواقيت: حساب فلكي على الجهاز عبر مكتبة Adhan2 (MIT).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}
