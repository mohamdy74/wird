package com.wird.quran.ui.screens

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wird.quran.data.local.AyahEntity
import com.wird.quran.data.model.MushafRenderMode
import com.wird.quran.data.model.ReadingTheme
import com.wird.quran.domain.QuranMetadataMarkers
import com.wird.quran.ui.theme.LocalWirdColors
import com.wird.quran.ui.theme.WirdMushafFont
import com.wird.quran.viewmodel.WirdViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Two-finger-only pinch-to-zoom modifier so single-finger horizontal swipes
 * always pass straight through to HorizontalPager without getting swallowed.
 */
private fun Modifier.twoFingerZoomAndPan(
    isZoomed: Boolean,
    onTransform: (zoomFactor: Float, panDelta: Offset) -> Unit
): Modifier = pointerInput(isZoomed) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            val pressedCount = event.changes.count { it.pressed }
            if (pressedCount >= 2) {
                val zoomFactor = event.calculateZoom()
                val pan = event.calculatePan()
                if (zoomFactor != 1f || pan != Offset.Zero) {
                    onTransform(zoomFactor, pan)
                    event.changes.forEach { it.consume() }
                }
            } else if (isZoomed && pressedCount == 1) {
                val pan = event.calculatePan()
                if (pan != Offset.Zero) {
                    onTransform(1f, pan)
                    event.changes.forEach { it.consume() }
                }
            }
        } while (event.changes.any { it.pressed })
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MushafScreen(
    viewModel: WirdViewModel,
    focusMode: Boolean = false,
    onToggleFocusMode: () -> Unit = {},
    onOpenIndex: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val prefs by viewModel.prefsState.collectAsState()
    val quranReady by viewModel.quranReady.collectAsState()
    val audioState by viewModel.audioState.collectAsState()
    val currentTafsir by viewModel.currentTafsir.collectAsState()
    val extra = LocalWirdColors.current

    // Hide system bars cleanly in Zero-Distraction Focus Mode
    DisposableEffect(focusMode) {
        val window = (context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (focusMode && controller != null) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Soft inverted dim filter for Madinah Mushaf PNGs in Dark / OLED Black themes
    val nightPageColorFilter = remember(prefs.readingTheme) {
        if (prefs.readingTheme == ReadingTheme.DARK || prefs.readingTheme == ReadingTheme.OLED_BLACK) {
            val scale = if (prefs.readingTheme == ReadingTheme.OLED_BLACK) -0.86f else -0.82f
            val offset = if (prefs.readingTheme == ReadingTheme.OLED_BLACK) 220f else 218f
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        scale, 0f, 0f, 0f, offset,
                        0f, scale, 0f, 0f, offset,
                        0f, 0f, scale * 0.94f, 0f, offset * 0.96f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        } else null
    }

    // Keep screen on & per-screen brightness
    DisposableEffect(prefs.keepScreenOn, prefs.mushafBrightness) {
        val window = (context as? Activity)?.window
        if (prefs.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        window?.let { w ->
            val attrs = w.attributes
            attrs.screenBrightness = if (prefs.mushafBrightness in 0.05f..1f) prefs.mushafBrightness else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            w.attributes = attrs
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window?.let { w ->
                val attrs = w.attributes
                attrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                w.attributes = attrs
            }
        }
    }

    val pagerState = rememberPagerState(
        initialPage = (prefs.lastReadPage - 1).coerceIn(0, 603),
        pageCount = { 604 }
    )

    // Volume keys page turn listener
    LaunchedEffect(Unit) {
        viewModel.volumePageEvents.collect { delta ->
            val target = (pagerState.currentPage + delta).coerceIn(0, 603)
            if (target != pagerState.currentPage) {
                pagerState.animateScrollToPage(target)
            }
        }
    }

    // Auto-save last read page & track wird progress
    LaunchedEffect(pagerState.currentPage, prefs.mushafRenderMode) {
        val current = pagerState.currentPage + 1
        viewModel.onPageRead(current)
        if (prefs.mushafRenderMode == MushafRenderMode.IMAGES_MADINAH) {
            viewModel.mushafImageRepository.preloadAdjacentPages(current)
        }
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
    var showControlsSheet by remember { mutableStateOf(false) }
    var showPageTextSheet by remember { mutableStateOf(false) }

    val pageNumber = pagerState.currentPage + 1
    val surah = viewModel.quranRepository.getSurahForPage(pageNumber)
    val juz = viewModel.quranRepository.getJuzForPage(pageNumber)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Calm Top Reading Bar (hides in Zero-Distraction Focus Mode)
        AnimatedVisibility(visible = !focusMode, enter = fadeIn(), exit = fadeOut()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                        Text(
                            text = "سورة ${surah.nameAr}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${juz.labelAr} • ص $pageNumber من 604",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        IconButton(onClick = { showControlsSheet = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.BrightnessMedium, contentDescription = "إضاءة وتمرير تلقائي")
                        }
                        IconButton(onClick = { viewModel.playSurah(surah.number) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "تشغيل السورة")
                        }
                        IconButton(onClick = { showBookmarkDialog = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = "حفظ علامة")
                        }
                        IconButton(onClick = onOpenIndex, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.List, contentDescription = "فهرس وبحث")
                        }
                    }
                }
            }
        }

        if (!quranReady && prefs.mushafRenderMode == MushafRenderMode.TEXT_UTHMANI) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "النص العثماني غير محمّل بعد",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "اضغط لتنزيل المصحف كاملًا (604 صفحة) مرة واحدة للعمل أوفلاين بدون أي تعديل على النص.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { viewModel.downloadQuranAndTafsir() },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("تنزيل المصحف الآن")
                    }
                }
            }
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { pageIndex ->
                val pNum = pageIndex + 1
                var zoom by remember(pNum) { mutableFloatStateOf(1f) }
                var panX by remember(pNum) { mutableFloatStateOf(0f) }
                var panY by remember(pNum) { mutableFloatStateOf(0f) }
                var reloadKey by remember(pNum) { mutableStateOf(0) }
                val inImageMode = prefs.mushafRenderMode == MushafRenderMode.IMAGES_MADINAH

                if (inImageMode) {
                    var bitmap by remember(pNum, reloadKey) {
                        mutableStateOf(viewModel.mushafImageRepository.getCachedBitmap(pNum))
                    }
                    var loadingImg by remember(pNum, reloadKey) { mutableStateOf(bitmap == null) }

                    LaunchedEffect(pNum, reloadKey) {
                        if (bitmap == null) {
                            loadingImg = true
                            bitmap = viewModel.mushafImageRepository.loadPageBitmap(pNum)
                            loadingImg = false
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (focusMode) 4.dp else 12.dp)
                            .combinedClickable(
                                onClick = onToggleFocusMode,
                                onLongClick = { viewModel.moveGoldenRibbon(pNum, surah.number, 1) }
                            )
                            .twoFingerZoomAndPan(isZoomed = zoom > 1.05f) { factor, pan ->
                                val nextZoom = (zoom * factor).coerceIn(1f, 3.0f)
                                zoom = nextZoom
                                if (nextZoom <= 1.05f) {
                                    panX = 0f
                                    panY = 0f
                                } else {
                                    val maxOffset = (nextZoom - 1f) * 320f
                                    panX = (panX + pan.x).coerceIn(-maxOffset, maxOffset)
                                    panY = (panY + pan.y).coerceIn(-maxOffset, maxOffset)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            loadingImg -> CircularProgressIndicator()
                            bitmap != null -> {
                                Image(
                                    bitmap = bitmap!!.asImageBitmap(),
                                    contentDescription = "صفحة $pNum من مصحف المدينة",
                                    contentScale = ContentScale.Fit,
                                    colorFilter = nightPageColorFilter,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer(
                                            scaleX = zoom,
                                            scaleY = zoom,
                                            translationX = panX,
                                            translationY = panY
                                        )
                                )
                                if (zoom > 1.05f) {
                                    TextButton(
                                        onClick = { zoom = 1f; panX = 0f; panY = 0f },
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 12.dp)
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f), RoundedCornerShape(50))
                                    ) {
                                        Text("إعادة الضبط (1×)")
                                    }
                                }
                            }
                            else -> Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Text(
                                    text = "صورة صفحة $pNum غير محمّلة أو تالفة.",
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Button(
                                    onClick = {
                                        viewModel.redownloadMushafPage(pNum) { ok ->
                                            if (ok) reloadKey++
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("إعادة تحميل صفحة $pNum")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.setMushafRenderMode(MushafRenderMode.TEXT_UTHMANI) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("التبديل إلى النص العثماني")
                                }
                            }
                        }
                    }
                } else {
                    var ayahs by remember(pNum) { mutableStateOf<List<AyahEntity>>(emptyList()) }
                    val scrollState = rememberScrollState()

                    LaunchedEffect(pNum) {
                        ayahs = viewModel.quranRepository.getAyahsForPage(pNum)
                    }

                    // Gentle Auto-Scroll inside Mushaf when enabled
                    LaunchedEffect(prefs.autoScrollSpeed, pNum) {
                        val speed = prefs.autoScrollSpeed
                        if (speed > 0.05f) {
                            while (scrollState.value < scrollState.maxValue) {
                                scrollState.scrollTo((scrollState.value + (speed * 2f).toInt().coerceAtLeast(1)))
                                delay(60L)
                            }
                        }
                    }

                    // Subtle double frame inspired by Madinah Mushaf
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (focusMode) 4.dp else 12.dp)
                            .border(1.dp, extra.mushafFrame, RoundedCornerShape(16.dp))
                            .padding(3.dp)
                            .border(1.dp, extra.mushafFrame.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                            .combinedClickable(onClick = onToggleFocusMode)
                            .twoFingerZoomAndPan(isZoomed = false) { factor, _ ->
                                zoom = (zoom * factor).coerceIn(1f, 2.2f)
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                                .padding(horizontal = 16.dp, vertical = 20.dp)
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
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, extra.goldAccent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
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
                                val isRibbonHere =
                                    prefs.ribbonSurah == ayah.surahNumber &&
                                        prefs.ribbonAyah == ayah.ayahNumber
                                val isSajdah = QuranMetadataMarkers.isSajdahVerse(ayah.surahNumber, ayah.ayahNumber)

                                val bg = when {
                                    isPlayingThis -> extra.ayahHighlight
                                    isRibbonHere -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                    else -> MaterialTheme.colorScheme.surface
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(bg, RoundedCornerShape(8.dp))
                                        .combinedClickable(
                                            onClick = {
                                                selectedAyah = ayah
                                                viewModel.loadTafsir(ayah.surahNumber, ayah.ayahNumber)
                                            },
                                            onLongClick = {
                                                viewModel.moveGoldenRibbon(pNum, ayah.surahNumber, ayah.ayahNumber)
                                            }
                                        )
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    if (isRibbonHere) {
                                        Icon(
                                            Icons.Default.Bookmark,
                                            contentDescription = "الشريط الذهبي",
                                            tint = extra.goldAccent,
                                            modifier = Modifier.size(18.dp).padding(top = 4.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${ayah.textUthmani} ﴿${ayah.ayahNumber}﴾",
                                            fontFamily = WirdMushafFont,
                                            fontSize = (21f * prefs.quranFontScale).sp,
                                            lineHeight = (38f * prefs.quranFontScale).sp,
                                            textAlign = TextAlign.Justify,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isSajdah) {
                                            Text(
                                                text = "۩ موضع سجدة تلاوة",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = extra.goldAccent,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(24.dp))
                        }
                    }
                }
            }

            // Visible Prev / Next page controls alongside smooth finger swipe & volume keys
            AnimatedVisibility(visible = !focusMode, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                                }
                            },
                            enabled = pagerState.currentPage > 0,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = null)
                            Text("السابقة")
                        }
                        Text(
                            text = "صفحة $pageNumber / 604",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(603))
                                }
                            },
                            enabled = pagerState.currentPage < 603,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("التالية")
                            Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = null)
                        }
                    }
                }
            }
        }
    }

    // Per-screen Reading Controls Sheet (Brightness + Auto-Scroll + Focus Mode)
    if (showControlsSheet) {
        ModalBottomSheet(onDismissRequest = { showControlsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("أدوات القراءة الهادئة", style = MaterialTheme.typography.titleLarge)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val bLabel = if (prefs.mushafBrightness < 0f) "سطوع النظام" else "${(prefs.mushafBrightness * 100).toInt()}%"
                    Text("سطوع شاشة المصحف فقط: $bLabel", style = MaterialTheme.typography.bodyLarge)
                    Slider(
                        value = if (prefs.mushafBrightness < 0f) 0.5f else prefs.mushafBrightness,
                        onValueChange = { viewModel.setMushafBrightness(it) },
                        valueRange = 0.08f..1f,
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
                    TextButton(onClick = { viewModel.setMushafBrightness(-1f) }) {
                        Text("العودة لسطوع النظام")
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("التمرير التلقائي الهادئ", style = MaterialTheme.typography.bodyLarge)
                        TextButton(
                            onClick = {
                                viewModel.setAutoScrollSpeed(if (prefs.autoScrollSpeed > 0f) 0f else 1f)
                            }
                        ) {
                            Icon(
                                if (prefs.autoScrollSpeed > 0f) Icons.Default.Pause else Icons.Default.VerticalAlignBottom,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (prefs.autoScrollSpeed > 0f) "إيقاف" else "تشغيل")
                        }
                    }
                    Slider(
                        value = prefs.autoScrollSpeed,
                        onValueChange = { viewModel.setAutoScrollSpeed(it) },
                        valueRange = 0f..3f,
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

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val next = if (prefs.mushafRenderMode == MushafRenderMode.IMAGES_MADINAH) {
                                MushafRenderMode.TEXT_UTHMANI
                            } else {
                                MushafRenderMode.IMAGES_MADINAH
                            }
                            viewModel.setMushafRenderMode(next)
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text(if (prefs.mushafRenderMode == MushafRenderMode.IMAGES_MADINAH) "وضع النص العثماني" else "وضع صور المصحف")
                    }
                    OutlinedButton(
                        onClick = {
                            showControlsSheet = false
                            onToggleFocusMode()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text(if (focusMode) "إظهار الأشرطة" else "وضع التركيز")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Ayah Tafsir & Actions Bottom Sheet (NO share-as-image — explicitly excluded)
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
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "التفسير الميسّر",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = currentTafsir?.textAr ?: "التفسير الميسّر غير محمّل بعد — اضغط تنزيل المصحف والتفسير من الشاشة الرئيسية.",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { viewModel.playSurah(ayah.surahNumber, ayah.ayahNumber) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("تشغيل")
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.moveGoldenRibbon(ayah.pageNumber, ayah.surahNumber, ayah.ayahNumber)
                            selectedAyah = null
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Bookmark, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("الشريط الذهبي")
                    }
                }
                OutlinedButton(
                    onClick = {
                        viewModel.pinAyahToHome(
                            surahNumber = ayah.surahNumber,
                            ayahNumber = ayah.ayahNumber,
                            pageNumber = ayah.pageNumber,
                            snippet = ayah.textUthmani
                        )
                        selectedAyah = null
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.PushPin, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("تثبيت الآية على الشاشة الرئيسية")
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

    if (showPageTextSheet) {
        var pageTextAyahs by remember(pageNumber) { mutableStateOf<List<AyahEntity>>(emptyList()) }
        LaunchedEffect(pageNumber) {
            pageTextAyahs = viewModel.quranRepository.getAyahsForPage(pageNumber)
        }
        ModalBottomSheet(onDismissRequest = { showPageTextSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "نص صفحة $pageNumber — سورة ${surah.nameAr}",
                    style = MaterialTheme.typography.titleLarge
                )
                if (pageTextAyahs.isEmpty()) {
                    Text(
                        "حمّل النص العثماني مرة واحدة من الرئيسية لتظهر آيات الصفحة بدقة 100%.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(pageTextAyahs.size) { i ->
                            val a = pageTextAyahs[i]
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(a.textUthmani, style = MaterialTheme.typography.bodyLarge)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "آية ${a.ayahNumber}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row {
                                            TextButton(onClick = { viewModel.playSurah(a.surahNumber, a.ayahNumber) }) {
                                                Text("تشغيل")
                                            }
                                            TextButton(onClick = {
                                                showPageTextSheet = false
                                                selectedAyah = a
                                                viewModel.loadTafsir(a.surahNumber, a.ayahNumber)
                                            }) {
                                                Text("تفسير")
                                            }
                                            TextButton(onClick = {
                                                viewModel.pinAyahToHome(a.surahNumber, a.ayahNumber, a.pageNumber, a.textUthmani)
                                            }) {
                                                Text("تثبيت")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
