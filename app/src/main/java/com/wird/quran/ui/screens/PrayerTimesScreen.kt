package com.wird.quran.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wird.quran.data.model.CalcMethodOption
import com.wird.quran.data.model.MadhabOption
import com.wird.quran.domain.PrayerTimesCalculator
import com.wird.quran.notifications.AdhanScheduler
import com.wird.quran.viewmodel.WirdViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerTimesScreen(
    viewModel: WirdViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs by viewModel.prefsState.collectAsState()
    val city = viewModel.currentCity(prefs)
    val dayTimes = viewModel.currentPrayerTimes(prefs)
    var showCityMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("مواقيت الصلاة والأذان") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Next Prayer Summary
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "${dayTimes.nextPrayer?.nameAr ?: ""} — ${dayTimes.nextPrayer?.formatted ?: ""}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "${city.nameAr} • ${PrayerTimesCalculator.formatCountdown(dayTimes.minutesUntilNext)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // City Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("المدينة: ${city.nameAr}", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(
                    onClick = { showCityMenu = true },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("تغيير المدينة")
                }
                DropdownMenu(expanded = showCityMenu, onDismissRequest = { showCityMenu = false }) {
                    viewModel.cities.forEach { c ->
                        DropdownMenuItem(
                            text = { Text("${c.nameAr} (${c.countryAr})") },
                            onClick = {
                                viewModel.setCity(c.id)
                                showCityMenu = false
                            }
                        )
                    }
                }
            }

            // Prayer times list
            dayTimes.entries.forEach { entry ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (entry.isNext) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(entry.nameAr, style = MaterialTheme.typography.titleMedium)
                        Text(
                            entry.formatted,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Calculation Method & Madhab
            Text("طريقة الحساب والمذهب", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = prefs.calcMethod == CalcMethodOption.EGYPTIAN,
                    onClick = { viewModel.setCalcOptions(CalcMethodOption.EGYPTIAN, prefs.madhab) },
                    label = { Text("المصرية") }
                )
                FilterChip(
                    selected = prefs.calcMethod == CalcMethodOption.UMM_AL_QURA,
                    onClick = { viewModel.setCalcOptions(CalcMethodOption.UMM_AL_QURA, prefs.madhab) },
                    label = { Text("أم القرى") }
                )
                FilterChip(
                    selected = prefs.calcMethod == CalcMethodOption.MUSLIM_WORLD_LEAGUE,
                    onClick = { viewModel.setCalcOptions(CalcMethodOption.MUSLIM_WORLD_LEAGUE, prefs.madhab) },
                    label = { Text("الرابطة") }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MadhabOption.entries.forEach { m ->
                    FilterChip(
                        selected = prefs.madhab == m,
                        onClick = { viewModel.setCalcOptions(prefs.calcMethod, m) },
                        label = { Text(m.labelAr) }
                    )
                }
            }

            // Adhan Alerts, Optional Short Sound Toggle & Test
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تفعيل تنبيهات الأذان", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = prefs.adhanNotificationsEnabled,
                            onCheckedChange = { viewModel.setAdhanEnabled(it) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("صوت تنبيه أذان مختصر", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "عند الإيقاف يصبح التنبيه صامتًا / بنغمة النظام الافتراضية.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.adhanShortSoundEnabled,
                            onCheckedChange = { viewModel.setAdhanShortSound(it) }
                        )
                    }
                    Button(
                        onClick = { AdhanScheduler.sendTestAlert(context) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("إرسال تنبيه أذان تجريبي")
                    }
                    Text(
                        "يعاد جدولة الأذان تلقائيًا عند إعادة التشغيل أو تغيير الوقت/التوقيت الصيفي. لو اتأخر التنبيه، فعّل إذن التنبيهات الدقيقة واستثنِ التطبيق من تحسين البطارية.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
