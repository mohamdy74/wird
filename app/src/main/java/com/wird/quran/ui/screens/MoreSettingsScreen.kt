package com.wird.quran.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import com.wird.quran.data.model.ReadingTheme
import com.wird.quran.viewmodel.WirdViewModel
import kotlinx.coroutines.launch

@Composable
fun MoreSettingsScreen(
    viewModel: WirdViewModel,
    onOpenPrayers: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenWirdSetup: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by viewModel.prefsState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("المزيد والإعدادات", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)

        // Navigation links
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SettingsRow(Icons.Default.TrackChanges, "خطة الورد والختمة الذكية", onOpenWirdSetup)
                SettingsRow(Icons.Default.AccessTime, "مواقيت الصلاة والأذان", onOpenPrayers)
                SettingsRow(Icons.Default.Explore, "اتجاه القبلة", onOpenQibla)
            }
        }

        // Reading Themes
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("وضع القراءة", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Text("إبقاء الشاشة مضاءة أثناء القراءة")
                    Switch(
                        checked = prefs.keepScreenOn,
                        onCheckedChange = { viewModel.setKeepScreenOn(it) }
                    )
                }
                Text("حجم خط المصحف: ${(prefs.quranFontScale * 100).toInt()}%")
                Slider(
                    value = prefs.quranFontScale,
                    onValueChange = { viewModel.setFontScale(it) },
                    valueRange = 0.8f..1.6f
                )
            }
        }

        // JSON Backup Export
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("نسخة احتياطية (JSON محلي)", style = MaterialTheme.typography.titleMedium)
                Text(
                    "صدّر وردك وعلاماتك وإعداداتك كملف JSON من غير أي حساب أو خادم.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Text(" تصدير النسخة الاحتياطية")
                }
            }
        }

        // Sources & Privacy notice
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("عن تطبيق وِرد والخصوصية", style = MaterialTheme.typography.titleMedium)
                Text(
                    "• بدون إعلانات، بدون اشتراكات، بدون أي تتبّع أو حسابات.\n• النص العثماني: مشروع Tanzil (عبر AlQuran Cloud).\n• التفسير الميسّر: AlQuran Cloud.\n• التلاوات: EveryAyah (الدوسري، الحصري، المنشاوي).\n• الأذكار: حصن المسلم.\n• المواقيت: حساب فلكي على الجهاز عبر مكتبة Adhan2 (MIT).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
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
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}
