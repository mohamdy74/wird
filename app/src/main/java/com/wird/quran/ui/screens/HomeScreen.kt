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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wird.quran.domain.PrayerTimesCalculator
import com.wird.quran.domain.WirdCalculator
import com.wird.quran.ui.theme.EmeraldHeroEnd
import com.wird.quran.ui.theme.EmeraldHeroStart
import com.wird.quran.ui.theme.GoldBrushed
import com.wird.quran.ui.theme.LocalWirdColors
import com.wird.quran.viewmodel.WirdViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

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

    val today = LocalDate.now()
    val todayIso = today.toString()
    val plan = viewModel.currentWirdPlan(prefs, logs)
    val todayProgress = WirdCalculator.todayProgressRatio(visited, plan.startPage, plan.endPage)
    val khatmahProgress = WirdCalculator.khatmahProgressRatio(prefs.khatmahCurrentPage)
    val prayerTimes = viewModel.currentPrayerTimes(prefs)
    val city = viewModel.currentCity(prefs)
    val completedToday = logs.any { it.dateIso == todayIso && it.completed }
    val ribbonSurah = viewModel.quranRepository.getSurah(prefs.ribbonSurah)

    val isFriday = today.dayOfWeek == DayOfWeek.FRIDAY
    val ishaTime = prayerTimes.entries.firstOrNull { it.id == "isha" }?.time
    val isAfterIsha = ishaTime != null && !LocalTime.now().isBefore(ishaTime)

    val finishDateFormatter = DateTimeFormatter.ofPattern("d MMMM", Locale("ar"))
    val estFinishText = plan.estimatedFinishDate.format(finishDateFormatter)

    val last7Dates = (6 downTo 0).map { today.minusDays(it.toLong()).toString() }.toSet()
    val pagesLast7 = logs.filter { it.completed && it.dateIso in last7Dates }.sumOf { it.pagesRead }
    val listeningHours = prefs.totalListeningMinutes / 60
    val listeningRemMins = prefs.totalListeningMinutes % 60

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
                    text = "وِردك اليومي من القرآن",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onOpenIndex, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Search, contentDescription = "فهرس وبحث")
                }
                IconButton(onClick = onOpenWirdSetup, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Settings, contentDescription = "خطة الورد")
                }
            }
        }

        // One-time data setup card
        if (!quranReady) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        modifier = Modifier.heightIn(min = 48.dp),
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

        // Hero Card — Today's Wird
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(EmeraldHeroStart, EmeraldHeroEnd)))
                .padding(20.dp)
        ) {
            val heroText = MaterialTheme.colorScheme.onPrimary
            val heroMuted = heroText.copy(alpha = 0.85f)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (plan.isRestDay) "يوم راحة / سفر" else "وِرد النهاردة",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldBrushed
                    )
                    when {
                        completedToday -> {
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
                        }
                        else -> {
                            Text(
                                text = "إنهاء متوقع: $estFinishText",
                                color = heroMuted,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                Text(
                    text = if (plan.isRestDay) {
                        "وردك محفوظ من صفحة ${plan.startPage}"
                    } else {
                        "من صفحة ${plan.startPage} إلى صفحة ${plan.endPage}"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = heroText
                )

                Text(
                    text = if (plan.isRestDay) {
                        "الختمة ${(khatmahProgress * 100).toInt()}% • استراحة هادئة بدون تصفير"
                    } else {
                        "${plan.pagesToday} صفحة اليوم • الختمة ${(khatmahProgress * 100).toInt()}% • فاضل ${plan.daysRemaining} يوم"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = heroMuted
                )

                plan.gentleMessageAr?.let { msg ->
                    Surface(
                        color = GoldBrushed.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = msg,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = heroText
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
                    trackColor = heroText.copy(alpha = 0.22f),
                    drawStopIndicator = {},
                    gapSize = 0.dp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onStartWird(plan.startPage) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldBrushed,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (plan.isRestDay) "تصفّح المصحف" else "ابدأ الورد", fontWeight = FontWeight.Bold)
                    }
                    if (!completedToday && !plan.isRestDay) {
                        OutlinedButton(
                            onClick = { viewModel.markTodayWirdComplete(plan) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = heroText)
                        ) {
                            Text("أتممت")
                        }
                    }
                    IconButton(
                        onClick = { viewModel.toggleRestDayToday() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(heroText.copy(alpha = if (plan.isRestDay) 0.24f else 0.12f))
                    ) {
                        Icon(
                            Icons.Default.Hotel,
                            contentDescription = if (plan.isRestDay) "إلغاء يوم الراحة" else "يوم راحة أو سفر",
                            tint = if (plan.isRestDay) GoldBrushed else heroText
                        )
                    }
                }
            }
        }

        // Golden Silk Ribbon quick jump card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onStartWird(prefs.ribbonPage) },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        Icons.Default.Bookmark,
                        contentDescription = null,
                        tint = extra.goldAccent
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "الشريط الذهبي",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "سورة ${ribbonSurah?.nameAr ?: prefs.ribbonSurah} • آية ${prefs.ribbonAyah} • ص ${prefs.ribbonPage}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "متابعة",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Dual Wird — Independent Review/Memorization Wird
        if (prefs.reviewEnabled) {
            val revEnd = (prefs.reviewStartPage + prefs.reviewPagesTarget - 1).coerceAtMost(604)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onStartWird(prefs.reviewStartPage) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("وِرد المراجعة", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "من صفحة ${prefs.reviewStartPage} إلى صفحة $revEnd (${prefs.reviewPagesTarget} صفحة)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "افتح",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Contextual quiet cards: Friday Al-Kahf & Post-Isha Al-Mulk
        if (isFriday) {
            ContextualSurahCard(
                icon = Icons.Default.WbSunny,
                title = "نور الجمعة — سورة الكهف",
                subtitle = "تُقرأ من صفحة ٢٩٣ بهدوء",
                onClick = { onStartWird(293) }
            )
        }
        if (isAfterIsha) {
            ContextualSurahCard(
                icon = Icons.Default.NightlightRound,
                title = "قبل النوم — سورة الملك",
                subtitle = "تُقرأ من صفحة ٥٦٢ قبل المنام",
                onClick = { onStartWird(562) }
            )
        }

        // Next Prayer Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenPrayers),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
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

        // Quick shortcuts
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
                label = "الأذكار\nحسب الوقت",
                onClick = onOpenAdhkar
            )
        }

        // Honest local reading summary & last 7 days strip
        val last7 = (6 downTo 0).map { today.minusDays(it.toLong()) }
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenWirdSetup),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("التزام آخر 7 أيام", style = MaterialTheme.typography.titleMedium)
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
                        Box(
                            modifier = Modifier
                                .size(36.dp)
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
                val listenText = if (listeningHours > 0) {
                    "$listeningHours س $listeningRemMins د"
                } else {
                    "$listeningRemMins د"
                }
                Text(
                    text = "المقروء آخر ٧ أيام: $pagesLast7 صفحة • الاستماع الإجمالي: $listenText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ContextualSurahCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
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
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 84.dp)
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                text = label,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
