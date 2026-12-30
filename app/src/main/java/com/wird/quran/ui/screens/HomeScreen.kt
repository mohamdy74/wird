package com.wird.quran.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wird.quran.domain.PrayerTimesCalculator
import com.wird.quran.domain.WirdCalculator
import com.wird.quran.ui.theme.EmeraldHeroEnd
import com.wird.quran.ui.theme.EmeraldHeroStart
import com.wird.quran.ui.theme.GoldBrushed
import com.wird.quran.ui.theme.LocalWirdColors
import com.wird.quran.viewmodel.WirdViewModel
import java.time.LocalDate

@Composable
fun HomeScreen(
    viewModel: WirdViewModel,
    onStartWird: (Int) -> Unit,
    onOpenWirdSetup: () -> Unit,
    onOpenMushaf: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenPrayers: () -> Unit,
    onOpenIndex: () -> Unit
) {
    val prefs by viewModel.prefsState.collectAsState()
    val logs by viewModel.dailyLogs.collectAsState()
    val visited by viewModel.pagesVisitedToday.collectAsState()
    val quranReady by viewModel.quranReady.collectAsState()
    val isDownloading by viewModel.isDownloadingData.collectAsState()
    val extra = LocalWirdColors.current

    val plan = viewModel.currentWirdPlan(prefs)
    val todayProgress = WirdCalculator.todayProgressRatio(visited, plan.startPage, plan.endPage)
    val khatmahProgress = WirdCalculator.khatmahProgressRatio(prefs.khatmahCurrentPage)
    val prayerTimes = viewModel.currentPrayerTimes(prefs)
    val city = viewModel.currentCity(prefs)
    val todayIso = LocalDate.now().toString()
    val completedToday = logs.any { it.dateIso == todayIso && it.completed }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "وِرد",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "القرآن الكريم — أوفلاين بدون إعلانات",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                IconButton(onClick = onOpenIndex) {
                    Icon(Icons.Default.Search, contentDescription = "فهرس وبحث")
                }
                IconButton(onClick = onOpenWirdSetup) {
                    Icon(Icons.Default.Settings, contentDescription = "خطة الورد")
                }
            }
        }

        // One-time data setup card if Quran not downloaded yet
        if (!quranReady) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "تجهيز المصحف والتفسير أوفلاين (مرة واحدة)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "سيتم تنزيل النص العثماني الموثوق (Tanzil) وتقسيم ٦٠٤ صفحة مع التفسير الميسّر (~٣ ميجا تقريبًا) ليعمل التطبيق بدون إنترنت بعد ذلك.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { viewModel.downloadQuranAndTafsir() },
                        enabled = !isDownloading,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("جاري التنزيل...")
                        } else {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("تنزيل المصحف الآن")
                        }
                    }
                }
            }
        }

        // Hero Card — Today's Wird (Core of the App)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(EmeraldHeroStart, EmeraldHeroEnd)))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "وِرد النهاردة",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldBrushed
                    )
                    if (completedToday) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = GoldBrushed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("مكتمل", color = GoldBrushed, style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Text(
                            text = "فاضل ${plan.daysRemaining} يوم على الختمة",
                            color = Color(0xFFDCECE5),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                Text(
                    text = "من صفحة ${plan.startPage} إلى صفحة ${plan.endPage}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color(0xFFFAF7F2)
                )

                Text(
                    text = "${plan.pagesToday} صفحة اليوم • الختمة ${(khatmahProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFDCECE5)
                )

                plan.gentleMessageAr?.let { msg ->
                    Surface(
                        color = Color(0x26D9B266),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = msg,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFFAF7F2)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { if (completedToday) 1f else todayProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = GoldBrushed,
                    trackColor = Color(0x33FFFFFF)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onStartWird(plan.startPage) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldBrushed,
                            contentColor = Color(0xFF1A1405)
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("ابدأ الورد", fontWeight = FontWeight.Bold)
                    }
                    if (!completedToday) {
                        OutlinedButton(
                            onClick = { viewModel.markTodayWirdComplete(plan) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFAF7F2))
                        ) {
                            Text("أتممت اليوم")
                        }
                    }
                }
            }
        }

        // Next Prayer Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenPrayers),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "الصلاة الجاية — ${prayerTimes.nextPrayer?.nameAr ?: ""}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${city.nameAr} • ${PrayerTimesCalculator.formatCountdown(prayerTimes.minutesUntilNext)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = prayerTimes.nextPrayer?.formatted ?: "",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Shortcuts Row
        Text(
            text = "وصول سريع",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ShortcutTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.MenuBook,
                label = "المصحف\nص ${prefs.lastReadPage}",
                onClick = onOpenMushaf
            )
            ShortcutTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Headphones,
                label = "الاستماع\n${prefs.selectedReciter.shortNameAr}",
                onClick = onOpenAudio
            )
            ShortcutTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.AutoAwesome,
                label = "الأذكار\nالصباح والمساء",
                onClick = onOpenAdhkar
            )
        }

        // Last 7 days gentle commitment strip
        val last7 = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenWirdSetup),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("سجل الالتزام (آخر ٧ أيام)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "الختمات: ${prefs.totalKhatmahsCompleted}",
                        style = MaterialTheme.typography.labelLarge,
                        color = extra.goldAccent
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    last7.forEach { day ->
                        val done = logs.any { it.dateIso == day.toString() && it.completed }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (done) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (done) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
