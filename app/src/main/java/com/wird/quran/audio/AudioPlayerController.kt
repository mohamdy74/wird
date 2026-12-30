package com.wird.quran.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.wird.quran.data.local.AyahEntity
import com.wird.quran.data.model.Reciter
import com.wird.quran.data.repository.AudioRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch

data class AudioUiState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isOfflinePlayback: Boolean = false,
    val currentReciter: Reciter = Reciter.HUSARY,
    val currentSurahNumber: Int? = null,
    val currentSurahNameAr: String = "",
    val currentAyahNumber: Int? = null,
    val currentPageNumber: Int? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val repeatAyahCount: Int = 1,
    val repeatSurahEnabled: Boolean = false,
    val autoAdvanceSurah: Boolean = true,
    val remainingRepeats: Int = 0,
    val sleepTimerMinutesLeft: Int? = null,
    val errorAr: String? = null
)

class AudioPlayerController(
    private val context: Context,
    private val audioRepository: AudioRepository,
    private val onActiveAyahChanged: (surah: Int, ayah: Int, page: Int) -> Unit = { _, _, _ -> },
    private val onListeningMinuteCompleted: () -> Unit = {},
    private val onSurahCompleted: (finishedSurahNumber: Int) -> Unit = {}
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaController: MediaController? = null
    private var playlist: List<AyahEntity> = emptyList()
    private var currentSurahNameAr: String = ""
    private var currentIndex: Int = 0
    private var currentRepeatLeft: Int = 0
    private var transientRetryDone: Boolean = false
    private var sleepJob: Job? = null
    private var statsJob: Job? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(AudioUiState())
    val state: StateFlow<AudioUiState> = _state.asStateFlow()

    suspend fun ensureConnected(): MediaController {
        mediaController?.let { return it }
        val token = SessionToken(context, ComponentName(context, QuranAudioService::class.java))
        val controller = MediaController.Builder(context, token).buildAsync().await()
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.value = _state.value.copy(isPlaying = isPlaying)
                if (isPlaying) {
                    startListeningTracker()
                    startProgressTracker()
                } else {
                    statsJob?.cancel()
                    progressJob?.cancel()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _state.value = _state.value.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING
                )
                if (playbackState == Player.STATE_READY) {
                    transientRetryDone = false
                    _state.value = _state.value.copy(
                        durationMs = controller.duration.coerceAtLeast(0L),
                        errorAr = null
                    )
                } else if (playbackState == Player.STATE_ENDED) {
                    handleAyahEnded()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (!transientRetryDone && playlist.isNotEmpty()) {
                    transientRetryDone = true
                    scope.launch {
                        delay(800L)
                        playCurrentIndex(currentSurahNameAr)
                    }
                    return
                }
                _state.value = _state.value.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorAr = "تعذّر تشغيل التلاوة — تأكد من الاتصال بالإنترنت أو حمّل السورة أوفلاين."
                )
            }
        })
        mediaController = controller
        return controller
    }

    private fun startListeningTracker() {
        statsJob?.cancel()
        statsJob = scope.launch {
            while (_state.value.isPlaying) {
                delay(60_000L)
                if (_state.value.isPlaying) onListeningMinuteCompleted()
            }
        }
    }

    private fun startProgressTracker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (_state.value.isPlaying) {
                val controller = mediaController
                if (controller != null) {
                    _state.value = _state.value.copy(
                        positionMs = controller.currentPosition.coerceAtLeast(0L),
                        durationMs = controller.duration.coerceAtLeast(0L)
                    )
                }
                delay(500L)
            }
        }
    }

    fun playAyahs(
        ayahs: List<AyahEntity>,
        startIndex: Int = 0,
        reciter: Reciter,
        surahNameAr: String
    ) {
        if (ayahs.isEmpty()) return
        playlist = ayahs
        currentSurahNameAr = surahNameAr
        currentIndex = startIndex.coerceIn(0, ayahs.lastIndex)
        currentRepeatLeft = (_state.value.repeatAyahCount - 1).coerceAtLeast(0)
        transientRetryDone = false
        _state.value = _state.value.copy(
            currentReciter = reciter,
            currentSurahNameAr = surahNameAr,
            errorAr = null
        )
        scope.launch {
            runCatching {
                playCurrentIndex(surahNameAr)
            }.onFailure {
                _state.value = _state.value.copy(
                    isBuffering = false,
                    errorAr = "تعذّر تشغيل التلاوة — تأكد من الاتصال بالإنترنت أو تحميل السورة أوفلاين."
                )
            }
        }
    }

    /**
     * Switches reciter seamlessly while keeping the exact current surah & ayah.
     */
    fun switchReciter(newReciter: Reciter) {
        _state.value = _state.value.copy(currentReciter = newReciter, errorAr = null)
        if (playlist.isNotEmpty() && (_state.value.isPlaying || _state.value.currentAyahNumber != null)) {
            transientRetryDone = false
            scope.launch {
                runCatching { playCurrentIndex(currentSurahNameAr) }
            }
        }
    }

    fun retryCurrentAyah() {
        if (playlist.isEmpty()) return
        transientRetryDone = false
        _state.value = _state.value.copy(errorAr = null)
        scope.launch {
            runCatching { playCurrentIndex(currentSurahNameAr) }
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val clamped = positionMs.coerceIn(0L, controller.duration.coerceAtLeast(0L))
        controller.seekTo(clamped)
        _state.value = _state.value.copy(positionMs = clamped)
    }

    private suspend fun playCurrentIndex(surahNameAr: String = currentSurahNameAr) {
        val ayah = playlist.getOrNull(currentIndex) ?: return
        val reciter = _state.value.currentReciter
        val isOffline = audioRepository.isAyahDownloaded(reciter, ayah.surahNumber, ayah.ayahNumber)
        val uri = audioRepository.ayahPlayUri(reciter, ayah.surahNumber, ayah.ayahNumber)
        val controller = ensureConnected()

        controller.volume = 1f
        val metadata = MediaMetadata.Builder()
            .setTitle("سورة ${surahNameAr.ifBlank { ayah.surahNumber.toString() }} — آية ${ayah.ayahNumber}")
            .setArtist(reciter.nameAr)
            .build()

        val item = MediaItem.Builder()
            .setUri(Uri.parse(uri))
            .setMediaMetadata(metadata)
            .build()

        controller.setMediaItem(item)
        controller.playbackParameters = PlaybackParameters(_state.value.playbackSpeed)
        controller.prepare()
        controller.play()

        _state.value = _state.value.copy(
            currentSurahNumber = ayah.surahNumber,
            currentSurahNameAr = surahNameAr,
            currentAyahNumber = ayah.ayahNumber,
            currentPageNumber = ayah.pageNumber,
            isOfflinePlayback = isOffline,
            isBuffering = !isOffline,
            positionMs = 0L,
            remainingRepeats = currentRepeatLeft,
            errorAr = null
        )
        onActiveAyahChanged(ayah.surahNumber, ayah.ayahNumber, ayah.pageNumber)
    }

    private fun handleAyahEnded() {
        scope.launch {
            if (currentRepeatLeft > 0) {
                currentRepeatLeft--
                playCurrentIndex()
            } else if (currentIndex < playlist.lastIndex) {
                currentIndex++
                currentRepeatLeft = (_state.value.repeatAyahCount - 1).coerceAtLeast(0)
                playCurrentIndex()
            } else if (_state.value.repeatSurahEnabled && playlist.isNotEmpty()) {
                currentIndex = 0
                currentRepeatLeft = (_state.value.repeatAyahCount - 1).coerceAtLeast(0)
                playCurrentIndex()
            } else {
                val finishedSurah = playlist.lastOrNull()?.surahNumber
                _state.value = _state.value.copy(isPlaying = false, remainingRepeats = 0, positionMs = 0L)
                if (_state.value.autoAdvanceSurah && finishedSurah != null && finishedSurah < 114) {
                    onSurahCompleted(finishedSurah)
                }
            }
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        controller.volume = 1f
        if (controller.isPlaying) controller.pause() else controller.play()
    }

    fun stop() {
        mediaController?.apply {
            volume = 1f
            stop()
        }
        sleepJob?.cancel()
        statsJob?.cancel()
        progressJob?.cancel()
        _state.value = _state.value.copy(
            isPlaying = false,
            isBuffering = false,
            positionMs = 0L,
            sleepTimerMinutesLeft = null
        )
    }

    fun nextAyah() {
        if (currentIndex < playlist.lastIndex) {
            currentIndex++
            currentRepeatLeft = (_state.value.repeatAyahCount - 1).coerceAtLeast(0)
            transientRetryDone = false
            scope.launch { playCurrentIndex() }
        }
    }

    fun previousAyah() {
        if (currentIndex > 0) {
            currentIndex--
            currentRepeatLeft = (_state.value.repeatAyahCount - 1).coerceAtLeast(0)
            transientRetryDone = false
            scope.launch { playCurrentIndex() }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val safe = speed.coerceIn(0.75f, 1.75f)
        _state.value = _state.value.copy(playbackSpeed = safe)
        mediaController?.playbackParameters = PlaybackParameters(safe)
    }

    fun setRepeatAyahCount(count: Int) {
        val safe = count.coerceIn(1, 20)
        _state.value = _state.value.copy(repeatAyahCount = safe)
    }

    fun setRepeatSurahEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(repeatSurahEnabled = enabled)
    }

    fun setAutoAdvanceSurah(enabled: Boolean) {
        _state.value = _state.value.copy(autoAdvanceSurah = enabled)
    }

    /**
     * Gentle sleep timer with a smooth 10-second volume fade-out before pausing.
     */
    fun startSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        if (minutes == null || minutes <= 0) {
            mediaController?.volume = 1f
            _state.value = _state.value.copy(sleepTimerMinutesLeft = null)
            return
        }
        sleepJob = scope.launch {
            var left = minutes
            while (left > 1) {
                _state.value = _state.value.copy(sleepTimerMinutesLeft = left)
                delay(60_000L)
                left--
            }
            _state.value = _state.value.copy(sleepTimerMinutesLeft = 1)
            delay(50_000L)
            for (step in 10 downTo 1) {
                mediaController?.volume = step / 10f
                delay(1_000L)
            }
            mediaController?.pause()
            mediaController?.volume = 1f
            _state.value = _state.value.copy(sleepTimerMinutesLeft = null, isPlaying = false)
        }
    }

    fun release() {
        sleepJob?.cancel()
        statsJob?.cancel()
        progressJob?.cancel()
        mediaController?.release()
        mediaController = null
    }
}
