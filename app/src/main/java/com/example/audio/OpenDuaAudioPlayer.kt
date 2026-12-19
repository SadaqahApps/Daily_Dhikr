package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.opendua.AudioPlaybackState
import com.example.data.opendua.AudioPlaybackStatus
import com.example.data.opendua.AudioPlayerUiMode
import com.example.data.opendua.OpenDuaAudioRepository
import com.example.data.opendua.OpenDuaMapping
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Lifecycle-safe MediaPlayer controller for OpenDua recitations by Muhammad Jumah.
 *
 * - Never auto-plays on launch or navigation; playback starts strictly from user action.
 * - Plays cached local MP3 files first for offline use, otherwise streams from OpenDua.
 * - Respects the app's repetition count for individual recordings and supports Play All
 *   for Morning and Evening adhkar in their exact configured order.
 */
class OpenDuaAudioPlayer(
    context: Context,
    private val repository: OpenDuaAudioRepository,
    private val onDhikrCompletedForStreak: ((DhikrItem) -> Unit)? = null,
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var loadJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var focusRequest: AudioFocusRequest? = null

    private var playAllQueue: List<DhikrItem> = emptyList()
    private var playAllIndex: Int = 0
    private var activeItem: DhikrItem? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            -> {
                if (_state.value.status == AudioPlaybackStatus.PLAYING) {
                    pause()
                }
            }
        }
    }

    fun togglePlayPause(item: DhikrItem) {
        val current = _state.value
        if (current.currentDhikrId == item.id && !current.isPlayAllActive) {
            when (current.status) {
                AudioPlaybackStatus.PLAYING -> {
                    pause()
                    return
                }
                AudioPlaybackStatus.PAUSED -> {
                    resume()
                    return
                }
                AudioPlaybackStatus.LOADING -> return
                else -> {}
            }
        } else if (current.currentDhikrId == item.id && current.isPlayAllActive) {
            when (current.status) {
                AudioPlaybackStatus.PLAYING -> {
                    pause()
                    return
                }
                AudioPlaybackStatus.PAUSED -> {
                    resume()
                    return
                }
                AudioPlaybackStatus.LOADING -> return
                else -> {}
            }
        }

        // Start playing this single dhikr (exiting Play All queue)
        playAllQueue = emptyList()
        playAllIndex = 0
        startItem(item = item, isPlayAll = false, category = null, qIndex = 0, qTotal = 0)
    }

    fun startPlayAll(category: DhikrCategory, items: List<DhikrItem>) {
        val queue = OpenDuaMapping.buildPlayAllQueue(items)
        if (queue.isEmpty()) {
            _state.value = AudioPlaybackState(
                status = AudioPlaybackStatus.ERROR,
                errorMessage = "No OpenDua recordings are available for this session.",
            )
            return
        }
        playAllQueue = queue
        playAllIndex = 0
        startItem(
            item = queue[0],
            isPlayAll = true,
            category = category,
            qIndex = 0,
            qTotal = queue.size,
        )
    }

    fun pause() {
        val mp = mediaPlayer ?: return
        if (runCatching { mp.isPlaying }.getOrDefault(false)) {
            runCatching { mp.pause() }
            progressJob?.cancel()
            _state.value = _state.value.copy(
                status = AudioPlaybackStatus.PAUSED,
                positionMs = runCatching { mp.currentPosition }.getOrDefault(_state.value.positionMs),
            )
        }
    }

    fun resume() {
        val mp = mediaPlayer ?: run {
            activeItem?.let { togglePlayPause(it) }
            return
        }
        if (!requestAudioFocus()) {
            _state.value = _state.value.copy(
                status = AudioPlaybackStatus.ERROR,
                errorMessage = "Could not obtain audio focus.",
            )
            return
        }
        runCatching {
            mp.start()
            val speed = _state.value.playbackSpeed
            if (speed != 1.0f) applySpeed(mp, speed)
        }
            .onSuccess {
                _state.value = _state.value.copy(
                    status = AudioPlaybackStatus.PLAYING,
                    errorMessage = null,
                )
                startProgressTicker()
            }
            .onFailure {
                _state.value = _state.value.copy(
                    status = AudioPlaybackStatus.ERROR,
                    errorMessage = "Could not resume playback.",
                )
            }
    }

    fun replay() {
        val item = activeItem ?: return
        val current = _state.value
        val mp = mediaPlayer
        if (mp != null && current.status != AudioPlaybackStatus.ERROR && current.status != AudioPlaybackStatus.LOADING) {
            if (!requestAudioFocus()) return
            runCatching {
                mp.seekTo(0)
                mp.start()
                val speed = _state.value.playbackSpeed
                if (speed != 1.0f) applySpeed(mp, speed)
            }.onSuccess {
                _state.value = current.copy(
                    status = AudioPlaybackStatus.PLAYING,
                    currentRepetition = 1,
                    positionMs = 0,
                    errorMessage = null,
                )
                startProgressTicker()
                return
            }
        }
        startItem(
            item = item,
            isPlayAll = current.isPlayAllActive,
            category = current.playAllCategory,
            qIndex = current.queueIndex,
            qTotal = current.queueTotal,
        )
    }

    fun stop() {
        loadJob?.cancel()
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        releaseMediaPlayer()
        abandonAudioFocus()
        playAllQueue = emptyList()
        playAllIndex = 0
        activeItem = null
        val prev = _state.value
        _state.value = AudioPlaybackState(
            playbackSpeed = prev.playbackSpeed,
            repeatToFullCount = prev.repeatToFullCount,
            countTowardStreak = prev.countTowardStreak,
        )
    }

    fun setUiMode(mode: AudioPlayerUiMode) {
        _state.value = _state.value.copy(uiMode = mode)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _state.value = _state.value.copy(playbackSpeed = clamped)
        val mp = mediaPlayer ?: return
        // Assigning playbackParams while paused can unexpectedly start MediaPlayer on Android.
        // Only apply immediately if playing; resume() / onPreparedListener apply it otherwise.
        if (runCatching { mp.isPlaying }.getOrDefault(false)) {
            applySpeed(mp, clamped)
        }
    }

    fun setRepeatToFullCount(enabled: Boolean) {
        val item = activeItem
        val target = if (enabled && item != null) {
            val ref = OpenDuaMapping.refFor(item.id)
            if (ref?.isCombinedRecording == true) 1 else item.targetCount.coerceAtLeast(1)
        } else {
            1
        }
        _state.value = _state.value.copy(
            repeatToFullCount = enabled,
            targetRepetitions = target,
        )
    }

    fun setCountTowardStreak(enabled: Boolean) {
        _state.value = _state.value.copy(countTowardStreak = enabled)
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _state.value = _state.value.copy(sleepTimerRemainingSec = null)
            return
        }
        var remaining = minutes * 60
        _state.value = _state.value.copy(sleepTimerRemainingSec = remaining)
        sleepTimerJob = scope.launch {
            while (remaining > 0 && isActive) {
                delay(1_000L)
                remaining--
                _state.value = _state.value.copy(sleepTimerRemainingSec = remaining)
            }
            if (isActive && remaining <= 0) {
                _state.value = _state.value.copy(sleepTimerRemainingSec = null)
                pause()
            }
        }
    }

    private fun applySpeed(mp: MediaPlayer, speed: Float) {
        runCatching {
            val params = mp.playbackParams
            params.speed = speed
            mp.playbackParams = params
        }
    }

    fun seekTo(positionMs: Int) {
        val mp = mediaPlayer ?: return
        val clamped = positionMs.coerceIn(0, _state.value.durationMs.coerceAtLeast(0))
        runCatching { mp.seekTo(clamped) }
        _state.value = _state.value.copy(positionMs = clamped)
    }

    fun skipNextInQueue() {
        val current = _state.value
        if (!current.isPlayAllActive || playAllQueue.isEmpty()) return
        if (playAllIndex < playAllQueue.lastIndex) {
            playAllIndex++
            startItem(
                item = playAllQueue[playAllIndex],
                isPlayAll = true,
                category = current.playAllCategory,
                qIndex = playAllIndex,
                qTotal = playAllQueue.size,
            )
        } else {
            stop()
        }
    }

    fun skipPrevInQueue() {
        val current = _state.value
        if (!current.isPlayAllActive || playAllQueue.isEmpty()) return
        if (playAllIndex > 0) {
            playAllIndex--
            startItem(
                item = playAllQueue[playAllIndex],
                isPlayAll = true,
                category = current.playAllCategory,
                qIndex = playAllIndex,
                qTotal = playAllQueue.size,
            )
        } else {
            replay()
        }
    }

    private fun startItem(
        item: DhikrItem,
        isPlayAll: Boolean,
        category: DhikrCategory?,
        qIndex: Int,
        qTotal: Int,
    ) {
        val ref = OpenDuaMapping.refFor(item.id)
        if (ref == null) {
            _state.value = AudioPlaybackState(
                status = AudioPlaybackStatus.ERROR,
                currentDhikrId = item.id,
                currentDhikrTitle = item.title,
                errorMessage = "No Muhammad Jumah recording is available for this dhikr.",
            )
            return
        }

        loadJob?.cancel()
        progressJob?.cancel()
        releaseMediaPlayer()

        activeItem = item
        val prev = _state.value
        val effectiveReps = if (!prev.repeatToFullCount || ref.isCombinedRecording) 1 else item.targetCount.coerceAtLeast(1)
        val nextUiMode = if (prev.uiMode == AudioPlayerUiMode.HIDDEN) AudioPlayerUiMode.MINI_BAR else prev.uiMode

        _state.value = AudioPlaybackState(
            status = AudioPlaybackStatus.LOADING,
            currentDhikrId = item.id,
            currentDhikrTitle = item.title,
            currentStorageKey = ref.storageKey,
            currentRepetition = 1,
            targetRepetitions = effectiveReps,
            isCombinedRecording = ref.isCombinedRecording,
            combinedNote = ref.combinedNote,
            positionMs = 0,
            durationMs = 0,
            isPlayingFromCache = false,
            isPlayAllActive = isPlayAll,
            playAllCategory = category,
            queueIndex = qIndex,
            queueTotal = qTotal,
            errorMessage = null,
            uiMode = nextUiMode,
            playbackSpeed = prev.playbackSpeed,
            repeatToFullCount = prev.repeatToFullCount,
            countTowardStreak = prev.countTowardStreak,
            sleepTimerRemainingSec = prev.sleepTimerRemainingSec,
        )

        loadJob = scope.launch {
            val cachedFile = repository.getLocalFileIfCached(ref)
            val dataSource: String
            val fromCache: Boolean

            if (cachedFile != null) {
                dataSource = cachedFile.absolutePath
                fromCache = true
            } else {
                val resolved = repository.resolveRecording(ref)
                if (resolved.isFailure) {
                    _state.value = _state.value.copy(
                        status = AudioPlaybackStatus.ERROR,
                        errorMessage = resolved.exceptionOrNull()?.message
                            ?: "Unable to load recording from OpenDua.",
                    )
                    return@launch
                }
                dataSource = resolved.getOrThrow().audioUrl
                fromCache = false
            }

            if (!requestAudioFocus()) {
                _state.value = _state.value.copy(
                    status = AudioPlaybackStatus.ERROR,
                    errorMessage = "Could not obtain audio focus.",
                )
                return@launch
            }

            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build(),
                    )
                    setDataSource(dataSource)
                    setOnPreparedListener { prepared ->
                        val duration = runCatching { prepared.duration }.getOrDefault(0).coerceAtLeast(0)
                        _state.value = _state.value.copy(
                            status = AudioPlaybackStatus.PLAYING,
                            durationMs = duration,
                            isPlayingFromCache = fromCache,
                            errorMessage = null,
                        )
                        runCatching {
                            prepared.start()
                            val speed = _state.value.playbackSpeed
                            if (speed != 1.0f) applySpeed(prepared, speed)
                        }
                        startProgressTicker()
                    }
                    setOnCompletionListener { completedPlayer ->
                        handleTrackCompletion(completedPlayer)
                    }
                    setOnErrorListener { _, _, _ ->
                        progressJob?.cancel()
                        abandonAudioFocus()
                        _state.value = _state.value.copy(
                            status = AudioPlaybackStatus.ERROR,
                            errorMessage = if (fromCache) {
                                "Cached audio could not be played. Try removing and re-downloading it."
                            } else {
                                "Could not stream this recording. Please check your internet connection."
                            },
                        )
                        true
                    }
                    prepareAsync()
                }
                mediaPlayer = mp
            } catch (e: Exception) {
                abandonAudioFocus()
                _state.value = _state.value.copy(
                    status = AudioPlaybackStatus.ERROR,
                    errorMessage = "Audio playback failed. Please try again.",
                )
            }
        }
    }

    private fun handleTrackCompletion(mp: MediaPlayer) {
        val current = _state.value
        if (current.currentRepetition < current.targetRepetitions) {
            // Respect the app's repetition count by replaying seamlessly until target reached.
            val nextRep = current.currentRepetition + 1
            _state.value = current.copy(
                currentRepetition = nextRep,
                positionMs = 0,
                status = AudioPlaybackStatus.PLAYING,
            )
            runCatching {
                mp.seekTo(0)
                mp.start()
                val speed = _state.value.playbackSpeed
                if (speed != 1.0f) applySpeed(mp, speed)
            }.onFailure {
                _state.value = _state.value.copy(
                    status = AudioPlaybackStatus.ERROR,
                    errorMessage = "Failed to repeat recitation.",
                )
            }
            return
        }

        if (current.countTowardStreak) {
            activeItem?.let { completedItem ->
                onDhikrCompletedForStreak?.invoke(completedItem)
            }
        }

        if (current.isPlayAllActive && playAllIndex < playAllQueue.lastIndex) {
            playAllIndex++
            startItem(
                item = playAllQueue[playAllIndex],
                isPlayAll = true,
                category = current.playAllCategory,
                qIndex = playAllIndex,
                qTotal = playAllQueue.size,
            )
        } else {
            progressJob?.cancel()
            abandonAudioFocus()
            _state.value = current.copy(
                status = AudioPlaybackStatus.PAUSED,
                positionMs = current.durationMs,
                isPlayAllActive = false,
            )
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
                    val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                    val dur = runCatching { mp.duration }.getOrDefault(_state.value.durationMs).coerceAtLeast(0)
                    _state.value = _state.value.copy(positionMs = pos, durationMs = dur)
                }
                delay(250L)
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        val mgr = audioManager ?: return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
                .also { focusRequest = it }
            mgr.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            mgr.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN,
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonAudioFocus() {
        val mgr = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { mgr.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            mgr.abandonAudioFocus(focusChangeListener)
        }
    }

    private fun releaseMediaPlayer() {
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        mediaPlayer = null
    }

    fun release() {
        stop()
        scope.cancel()
    }
}
