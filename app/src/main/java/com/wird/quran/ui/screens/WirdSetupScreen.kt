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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.Surface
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
import com.wird.quran.domain.KhatmahPacingStrategy
import com.wird.quran.domain.WirdCalculator
import com.wird.quran.domain.WirdDivisionMode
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

    var divisionMode by remember(prefs.khatmahDivisionMode) {
        mutableStateOf(WirdDivisionMode.fromName(prefs.khatmahDivisionMode))
    }
    var pacingStrategy by remember(prefs.khatmahPacingStrategy) {
        mutableStateOf(KhatmahPacingStrategy.fromName(prefs.khatmahPacingStrategy))
    }
    var splitAcrossPrayers by remember(prefs.splitAcrossPrayers) {
        mutableStateOf(prefs.splitAcrossPrayers)
    }
    var maxDailyCapText by remember(prefs.maxDailyPagesCap) {
        mutableStateOf(prefs.maxDailyPagesCap.toString())
    }

    var dailyPagesText by remember(prefs.dailyPagesTarget) { mutableStateOf(prefs.dailyPagesTarget.toString()) }
    var targetDaysText by remember(prefs.khatmahTargetDays) { mutableStateOf(prefs.khatmahTargetDays.toString()) }
    var startPageText by remember(prefs.khatmahCurrentPage) { mutableStateOf(prefs.khatmahCurrentPage.toString()) }
    var unitAmountText by remember { mutableStateOf("1") }

    var reminderEnabled by remember(prefs.reminderEnabled) { mutableStateOf(prefs.reminderEnabled) }
    var eveningGentle by remember(prefs.gentleEveningReminder) { mutableStateOf(prefs.gentleEveningReminder) }

    var reviewEnabled by remember(prefs.reviewEnabled) { mutableStateOf(prefs.reviewEnabled) }
    var reviewStartText by remember(prefs.reviewStartPage) { mutableStateOf(prefs.reviewStartPage.toString()) }
    var reviewPagesText by remember(prefs.reviewPagesTarget) { mutableStateOf(prefs.reviewPagesTarget.toString()) }

    val quickPresets = listOf(
        "ختمة ١٠ أيام" to 61,
        "ختمة ١٥ يوم" to 40,
        "جزء يوميًا (٣٠ يوم)" to 20,
        "حزب يوميًا (٦٠ يوم)" to 10,
        "ربعين يوميًا" to 5
    )
    val estDateText = plan.estimatedFinishDate.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ar")))
    val previewDailyPages = dailyPagesText.toIntOrNull()?.coerceIn(1, 604) ?: prefs.dailyPagesTarget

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
            // Smart Status & Realistic Finish Date Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("موعد الإنهاء الواقعي: $estDateText", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = plan.statusTagAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        "وقت القراءة المتوقع يوميًا: ~${plan.estimatedMinutesToday} دقيقة • المتبقي: ${plan.pagesRemainingInKhatmah} صفحة",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (splitAcrossPrayers) {
                        Text(
                            "التقسيم المقترح: ${WirdCalculator.prayerSplitSuggestion(previewDailyPages)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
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

            // Smart Division Mode Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("طريقة تقسيم الختمة", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WirdDivisionMode.entries) { mode ->
                        FilterChip(
                            selected = divisionMode == mode,
                            onClick = {
                                divisionMode = mode
                                val amt = unitAmountText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                val calcDaily = WirdCalculator.dailyPagesForUnit(mode, amt)
                                if (mode != WirdDivisionMode.BY_PAGES && mode != WirdDivisionMode.BY_DAYS) {
                                    dailyPagesText = calcDaily.toString()
                                    targetDaysText = WirdCalculator.suggestedDailyDays(calcDaily).toString()
                                }
                            },
                            label = { Text(mode.labelAr) }
                        )
                    }
                }
            }

            if (divisionMode == WirdDivisionMode.BY_RUB || divisionMode == WirdDivisionMode.BY_HIZB || divisionMode == WirdDivisionMode.BY_JUZ) {
                val unitLabel = when (divisionMode) {
                    WirdDivisionMode.BY_RUB -> "عدد الأرباع يوميًا"
                    WirdDivisionMode.BY_HIZB -> "عدد الأحزاب يوميًا"
                    else -> "عدد الأجزاء يوميًا"
                }
                OutlinedTextField(
                    value = unitAmountText,
                    onValueChange = { raw ->
                        unitAmountText = raw.filter(Char::isDigit)
                        val amt = unitAmountText.toIntOrNull()?.coerceAtLeast(1) ?: return@OutlinedTextField
                        val daily = WirdCalculator.dailyPagesForUnit(divisionMode, amt)
                        dailyPagesText = daily.toString()
                        targetDaysText = WirdCalculator.suggestedDailyDays(daily).toString()
                    },
                    label = { Text(unitLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Quick Smart Presets
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("خطط سريعة جاهزة", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickPresets) { (label, pages) ->
                        FilterChip(
                            selected = dailyPagesText == pages.toString(),
                            onClick = {
                                dailyPagesText = pages.toString()
                                targetDaysText = WirdCalculator.suggestedDailyDays(pages).toString()
                                divisionMode = WirdDivisionMode.BY_PAGES
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = dailyPagesText,
                    onValueChange = { raw ->
                        dailyPagesText = raw.filter(Char::isDigit)
                        val d = dailyPagesText.toIntOrNull()?.coerceIn(1, 604)
                        if (d != null) targetDaysText = WirdCalculator.suggestedDailyDays(d).toString()
                    },
                    label = { Text("صفحات يوميًا") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = targetDaysText,
                    onValueChange = { raw ->
                        targetDaysText = raw.filter(Char::isDigit)
                        val days = targetDaysText.toIntOrNull()?.coerceIn(1, 365)
                        if (days != null && divisionMode == WirdDivisionMode.BY_DAYS) {
                            dailyPagesText = WirdCalculator.dailyPagesForUnit(WirdDivisionMode.BY_DAYS, days).toString()
                        }
                    },
                    label = { Text("أيام الختمة") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = startPageText,
                    onValueChange = { startPageText = it.filter(Char::isDigit) },
                    label = { Text("صفحة البداية (١-٦٠٤)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = maxDailyCapText,
                    onValueChange = { maxDailyCapText = it.filter(Char::isDigit) },
                    label = { Text("سقف التعويض اليومي") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            // Smart Pacing & Prayer Split Options
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("خيارات ذكية لوتيرة القراءة", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(KhatmahPacingStrategy.entries) { strategy ->
                            FilterChip(
                                selected = pacingStrategy == strategy,
                                onClick = { pacingStrategy = strategy },
                                label = { Text(strategy.labelAr) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تقسيم الورد على الصلوات الخمس", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "يعرض اقتراحًا خفيفًا بعد كل صلاة في الرئيسية.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = splitAcrossPrayers,
                            onCheckedChange = { splitAcrossPrayers = it }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val daily = dailyPagesText.toIntOrNull()?.coerceIn(1, 604) ?: 20
                    val days = targetDaysText.toIntOrNull()?.coerceIn(1, 365) ?: 30
                    val page = startPageText.toIntOrNull()?.coerceIn(1, 604) ?: 1
                    val cap = maxDailyCapText.toIntOrNull()?.coerceIn(4, 200) ?: 40
                    viewModel.saveWirdPlan(
                        dailyPages = daily,
                        targetDays = days,
                        startPage = page,
                        divisionMode = divisionMode.name,
                        pacingStrategy = pacingStrategy.name,
                        splitAcrossPrayers = splitAcrossPrayers,
                        maxDailyPagesCap = cap
                    )
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("حفظ خطة الختمة الذكية")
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
                        "لو فاتك يوم، يعيد التطبيق توزيع الصفحات المتبقية بهدوء مع احترام سقف التعويض اليومي من غير تصفير أو لوم.",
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
