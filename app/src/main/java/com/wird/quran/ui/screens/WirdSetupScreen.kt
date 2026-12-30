package com.wird.quran.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wird.quran.domain.WirdCalculator
import com.wird.quran.viewmodel.WirdViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WirdSetupScreen(
    viewModel: WirdViewModel,
    onBack: () -> Unit
) {
    val prefs by viewModel.prefsState.collectAsState()
    val logs by viewModel.dailyLogs.collectAsState()
    val plan = viewModel.currentWirdPlan(prefs, logs)

    var dailyPagesText by remember(prefs.dailyPagesTarget) { mutableStateOf(prefs.dailyPagesTarget.toString()) }
    var targetDaysText by remember(prefs.khatmahTargetDays) { mutableStateOf(prefs.khatmahTargetDays.toString()) }
    var startPageText by remember(prefs.khatmahCurrentPage) { mutableStateOf(prefs.khatmahCurrentPage.toString()) }
    var reminderEnabled by remember(prefs.reminderEnabled) { mutableStateOf(prefs.reminderEnabled) }
    var eveningGentle by remember(prefs.gentleEveningReminder) { mutableStateOf(prefs.gentleEveningReminder) }

    var reviewEnabled by remember(prefs.reviewEnabled) { mutableStateOf(prefs.reviewEnabled) }
    var reviewStartText by remember(prefs.reviewStartPage) { mutableStateOf(prefs.reviewStartPage.toString()) }
    var reviewPagesText by remember(prefs.reviewPagesTarget) { mutableStateOf(prefs.reviewPagesTarget.toString()) }

    val quickSuggestions = listOf(4, 10, 20, 40)
    val estDateText = plan.estimatedFinishDate.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ar")))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("خطة الورد والختمة الذكية") },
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Realistic finish date & Rest/Travel Day Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("موعد الإنهاء الواقعي: $estDateText", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "محسوب بناءً على معدل قراءتك الفعلي من السجل المحلي أو خطتك اليومية الحالية.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تفعيل يوم راحة / سفر اليوم", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = plan.isRestDay,
                            onCheckedChange = { viewModel.toggleRestDayToday() }
                        )
                    }
                }
            }

            Text("اختيار سريع لعدد الصفحات يوميًا", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                quickSuggestions.forEach { count ->
                    FilterChip(
                        selected = dailyPagesText == count.toString(),
                        onClick = {
                            dailyPagesText = count.toString()
                            targetDaysText = WirdCalculator.suggestedDailyDays(count).toString()
                        },
                        label = { Text("$count ص") }
                    )
                }
            }

            OutlinedTextField(
                value = dailyPagesText,
                onValueChange = { dailyPagesText = it.filter(Char::isDigit) },
                label = { Text("عدد صفحات الورد اليومي (إدخال حر)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = targetDaysText,
                onValueChange = { targetDaysText = it.filter(Char::isDigit) },
                label = { Text("هدف الختمة (عدد الأيام)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = startPageText,
                onValueChange = { startPageText = it.filter(Char::isDigit) },
                label = { Text("صفحة البداية الحالية (١ إلى ٦٠٤)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val daily = dailyPagesText.toIntOrNull()?.coerceIn(1, 604) ?: 20
                    val days = targetDaysText.toIntOrNull()?.coerceIn(1, 365) ?: 30
                    val page = startPageText.toIntOrNull()?.coerceIn(1, 604) ?: 1
                    viewModel.saveWirdPlan(daily, days, page)
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("حفظ خطة الختمة")
            }

            // Dual Wird — Independent Review Wird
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("الورد المزدوج (مراجعة مستقلة)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "تابع ورد مراجعة منفصل عن ورد القراءة اليومي.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = reviewEnabled,
                            onCheckedChange = {
                                reviewEnabled = it
                                val sp = reviewStartText.toIntOrNull()?.coerceIn(1, 604) ?: 1
                                val pt = reviewPagesText.toIntOrNull()?.coerceIn(1, 40) ?: 2
                                viewModel.saveDualWirdReview(it, sp, pt)
                            }
                        )
                    }
                    if (reviewEnabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = reviewStartText,
                                onValueChange = { reviewStartText = it.filter(Char::isDigit) },
                                label = { Text("بداية المراجعة (ص)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = reviewPagesText,
                                onValueChange = { reviewPagesText = it.filter(Char::isDigit) },
                                label = { Text("عدد الصفحات") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = {
                                val sp = reviewStartText.toIntOrNull()?.coerceIn(1, 604) ?: 1
                                val pt = reviewPagesText.toIntOrNull()?.coerceIn(1, 40) ?: 2
                                viewModel.saveDualWirdReview(true, sp, pt)
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("حفظ ورد المراجعة")
                        }
                    }
                }
            }

            // Reminders card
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تذكير يومي بالورد", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "إشعار لطيف الساعة ${prefs.reminderHour}:${prefs.reminderMinute.toString().padStart(2, '0')}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = {
                                reminderEnabled = it
                                viewModel.setReminder(it, prefs.reminderHour, prefs.reminderMinute, eveningGentle)
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تذكير لطيف آخر اليوم إذا لم يكتمل الورد", modifier = Modifier.weight(1f))
                        Switch(
                            checked = eveningGentle,
                            onCheckedChange = {
                                eveningGentle = it
                                viewModel.setReminder(reminderEnabled, prefs.reminderHour, prefs.reminderMinute, it)
                            }
                        )
                    }
                }
            }

            // 14-day calendar preview
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "تقويم الإنجاز (إجمالي الختمات: ${prefs.totalKhatmahsCompleted})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    val days = (13 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        days.take(7).forEach { DayDot(it, logs.any { l -> l.dateIso == it.toString() && l.completed }) }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        days.drop(7).forEach { DayDot(it, logs.any { l -> l.dateIso == it.toString() && l.completed }) }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "لو فاتك يوم، يعيد التطبيق توزيع الصفحات المتبقية بهدوء على الأيام اللي فاضلة من غير تصفير أو لوم.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DayDot(day: LocalDate, done: Boolean) {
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
