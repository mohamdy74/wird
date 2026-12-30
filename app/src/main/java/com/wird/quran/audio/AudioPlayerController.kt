package com.wird.quran.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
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
    val currentReciter: Reciter = Reciter.HUSARY,
    val currentSurahNumber: Int? = null,
    val currentAyahNumber: Int? = null,
    val currentPageNumber: Int? = null,
    val playbackSpeed: Float = 1.0f,
    val repeatAyahCount: Int = 1,
    val remainingRepeats: Int = 0,
    val sleepTimerMinutesLeft: Int? = null,
    val errorAr: String? = null
)

class AudioPlayerController(
    private val context: Context,
    private val audioRepository: AudioRepository,
    private val onActiveAyahChanged: (surah: Int, ayah: Int, page: Int) -> Unit = { _, _, _ -> },
    private val onListeningMinuteCompleted: () -> Unit = {}
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaController: MediaController? = null
    private var playlist: List<AyahEntity> = emptyList()
    private var currentIndex: Int = 0
    private var currentRepeatLeft: Int = 0
    private var sleepJob: Job? = null
    private var statsJob: Job? = null

    private val _state = MutableStateFlow(AudioUiState())
    val state: StateFlow<AudioUiState> = _state.asStateFlow()

    suspend fun ensureConnected(): MediaController {
        mediaController?.let { return it }
        val token = SessionToken(context, ComponentName(context, QuranAudioService::class.java))
        val controller = MediaController.Builder(context, token).buildAsync().await()
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.value = _state.value.copy(isPlaying = isPlaying)
                if (isPlaying) startListeningTracker() else statsJob?.cancel()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    handleAyahEnded()
                }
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

    fun playAyahs(
        ayahs: List<AyahEntity>,
        startIndex: Int = 0,
        reciter: Reciter,
        surahNameAr: String
    ) {
        if (ayahs.isEmpty()) return
        playlist = ayahs
        currentIndex = startIndex.coerceIn(0, ayahs.lastIndex)
        currentRepeatLeft = (_state.value.repeatAyahCount - 1).coerceAtLeast(0)
        _state.value = _state.value.copy(currentReciter = reciter, errorAr = null)
        scope.launch {
            runCatching {
                playCurrentIndex(surahNameAr)
            }.onFailure {
                _state.value = _state.value.copy(errorAr = "تعذّر تشغيل التلاوة — تأكد من الاتصال بالإنترنت أو تحميل السورة أوفلاين.")
            }
        }
    }

    private suspend fun playCurrentIndex(surahNameAr: String = "") {
        val ayah = playlist.getOrNull(currentIndex) ?: return
        val reciter = _state.value.currentReciter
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
            currentAyahNumber = ayah.ayahNumber,
            currentPageNumber = ayah.pageNumber,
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
            } else {
                _state.value = _state.value.copy(isPlaying = false, remainingRepeats = 0)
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
        _state.value = _state.value.copy(isPlaying = false, sleepTimerMinutesLeft = null)
    }

    fun nextAyah() {
        if (currentIndex < playlist.lastIndex) {
            currentIndex++
            currentRepeatLeft = (_state.value.repeatAyahCount - 1).coerceAtLeast(0)
            scope.launch { playCurrentIndex() }
        }
    }

    fun previousAyah() {
        if (currentIndex > 0) {
            currentIndex--
            currentRepeatLeft = (_state.value.repeatAyahCount - 1).coerceAtLeast(0)
            scope.launch { playCurrentIndex() }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val safe = speed.coerceIn(0.75f, 1.5f)
        _state.value = _state.value.copy(playbackSpeed = safe)
        mediaController?.playbackParameters = PlaybackParameters(safe)
    }

    fun setRepeatAyahCount(count: Int) {
        val safe = count.coerceIn(1, 20)
        _state.value = _state.value.copy(repeatAyahCount = safe)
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
            // Smooth 10-second fade-out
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
        mediaController?.release()
        mediaController = null
    }
}
