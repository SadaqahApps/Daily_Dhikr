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

    private enum class NativeState {
        IDLE,
        PREPARING,
        PREPARED,
        STARTED,
        PAUSED,
        COMPLETED,
        ERROR,
        RELEASED,
    }

    private var mediaPlayer: MediaPlayer? = null
    private var nativeState: NativeState = NativeState.RELEASED
    private var pendingStartAfterSeek: Boolean = false
    private var playbackToken: Long = 0L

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
        if (nativeState != NativeState.STARTED) return
        val positionBeforePause = runCatching { mp.currentPosition }.getOrDefault(_state.value.positionMs)
        pendingStartAfterSeek = false
        runCatching { mp.pause() }
            .onSuccess {
                nativeState = NativeState.PAUSED
                progressJob?.cancel()
                val pos = runCatching { mp.currentPosition }.getOrDefault(positionBeforePause)
                _state.value = _state.value.copy(
                    status = AudioPlaybackStatus.PAUSED,
                    positionMs = pos,
                )
            }
            .onFailure {
                progressJob?.cancel()
                releaseMediaPlayer()
                abandonAudioFocus()
                _state.value = _state.value.copy(
                    status = AudioPlaybackStatus.ERROR,
                    errorMessage = "Could not pause playback.",
                )
            }
    }

    fun resume() {
        val mp = mediaPlayer
        if (mp == null || nativeState == NativeState.ERROR || nativeState == NativeState.RELEASED || nativeState == NativeState.IDLE) {
            activeItem?.let { togglePlayPause(it) }
            return
        }
        if (nativeState == NativeState.PREPARING) return
        if (nativeState == NativeState.STARTED) {
            _state.value = _state.value.copy(
                status = AudioPlaybackStatus.PLAYING,
                errorMessage = null,
            )
            startProgressTicker()
            return
        }
        if (!requestAudioFocus()) {
            _state.value = _state.value.copy(
                status = AudioPlaybackStatus.ERROR,
                errorMessage = "Could not obtain audio focus.",
            )
            return
        }
        if (startPreparedPlayer(mp)) {
            _state.value = _state.value.copy(
                status = AudioPlaybackStatus.PLAYING,
                errorMessage = null,
            )
            startProgressTicker()
        } else {
            releaseMediaPlayer()
            abandonAudioFocus()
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
            when (nativeState) {
                NativeState.COMPLETED -> {
                    if (!requestAudioFocus()) return
                    // Per Android MediaPlayer state machine, start() from PlaybackCompleted
                    // restarts cleanly from position 0 without racing an async seekTo(0).
                    if (startPreparedPlayer(mp)) {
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
                NativeState.STARTED -> {
                    if (!requestAudioFocus()) return
                    pendingStartAfterSeek = false
                    runCatching { mp.seekTo(0) }.onSuccess {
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
                NativeState.PAUSED, NativeState.PREPARED -> {
                    if (!requestAudioFocus()) return
                    pendingStartAfterSeek = true
                    runCatching { mp.seekTo(0) }.onSuccess {
                        _state.value = current.copy(
                            status = AudioPlaybackStatus.PLAYING,
                            currentRepetition = 1,
                            positionMs = 0,
                            errorMessage = null,
                        )
                        return
                    }.onFailure {
                        pendingStartAfterSeek = false
                    }
                }
                else -> {}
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
        playbackToken++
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
        // Assigning playbackParams while paused or preparing can unexpectedly start or mismatch
        // native MediaPlayer state on Android. Only apply immediately while started.
        if (nativeState == NativeState.STARTED) {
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

    private fun startPreparedPlayer(mp: MediaPlayer): Boolean {
        if (mp !== mediaPlayer) return false
        if (nativeState != NativeState.PREPARED &&
            nativeState != NativeState.PAUSED &&
            nativeState != NativeState.COMPLETED &&
            nativeState != NativeState.STARTED
        ) {
            return false
        }
        return runCatching {
            mp.start()
            nativeState = NativeState.STARTED
            val speed = _state.value.playbackSpeed
            if (speed != 1.0f) applySpeed(mp, speed)
            true
        }.getOrElse {
            nativeState = NativeState.ERROR
            false
        }
    }

    private fun applySpeed(mp: MediaPlayer, speed: Float) {
        if (mp !== mediaPlayer || nativeState != NativeState.STARTED) return
        runCatching {
            val params = mp.playbackParams
            if (kotlin.math.abs(params.speed - speed) > 0.001f) {
                params.speed = speed
                mp.playbackParams = params
            }
        }
    }

    fun seekTo(positionMs: Int) {
        val mp = mediaPlayer ?: return
        if (nativeState != NativeState.PREPARED &&
            nativeState != NativeState.STARTED &&
            nativeState != NativeState.PAUSED &&
            nativeState != NativeState.COMPLETED
        ) {
            return
        }
        val clamped = positionMs.coerceIn(0, _state.value.durationMs.coerceAtLeast(0))
        pendingStartAfterSeek = false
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

        val token = ++playbackToken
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
            if (token != playbackToken || !isActive) return@launch

            val dataSource: String
            val fromCache: Boolean

            if (cachedFile != null) {
                dataSource = cachedFile.absolutePath
                fromCache = true
            } else {
                val resolved = repository.resolveRecording(ref)
                if (token != playbackToken || !isActive) return@launch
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

            if (token != playbackToken || !isActive) return@launch

            if (!requestAudioFocus()) {
                _state.value = _state.value.copy(
                    status = AudioPlaybackStatus.ERROR,
                    errorMessage = "Could not obtain audio focus.",
                )
                return@launch
            }

            var createdPlayer: MediaPlayer? = null
            try {
                val mp = MediaPlayer()
                createdPlayer = mp
                mediaPlayer = mp
                nativeState = NativeState.IDLE
                pendingStartAfterSeek = false

                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                mp.setOnSeekCompleteListener { seekedPlayer ->
                    if (token != playbackToken || seekedPlayer !== mediaPlayer) return@setOnSeekCompleteListener
                    if (pendingStartAfterSeek) {
                        pendingStartAfterSeek = false
                        if (startPreparedPlayer(seekedPlayer)) {
                            _state.value = _state.value.copy(
                                status = AudioPlaybackStatus.PLAYING,
                                positionMs = 0,
                                errorMessage = null,
                            )
                            startProgressTicker()
                        } else {
                            releaseMediaPlayer()
                            abandonAudioFocus()
                            _state.value = _state.value.copy(
                                status = AudioPlaybackStatus.ERROR,
                                errorMessage = "Audio playback failed. Please try again.",
                            )
                        }
                    }
                }
                mp.setOnPreparedListener { prepared ->
                    if (token != playbackToken || prepared !== mediaPlayer || nativeState != NativeState.PREPARING) {
                        return@setOnPreparedListener
                    }
                    nativeState = NativeState.PREPARED
                    val duration = runCatching { prepared.duration }.getOrDefault(0).coerceAtLeast(0)
                    if (startPreparedPlayer(prepared)) {
                        _state.value = _state.value.copy(
                            status = AudioPlaybackStatus.PLAYING,
                            durationMs = duration,
                            isPlayingFromCache = fromCache,
                            errorMessage = null,
                        )
                        startProgressTicker()
                    } else {
                        releaseMediaPlayer()
                        abandonAudioFocus()
                        _state.value = _state.value.copy(
                            status = AudioPlaybackStatus.ERROR,
                            errorMessage = "Audio playback failed. Please try again.",
                        )
                    }
                }
                mp.setOnCompletionListener { completedPlayer ->
                    if (token != playbackToken || completedPlayer !== mediaPlayer) return@setOnCompletionListener
                    handleTrackCompletion(completedPlayer)
                }
                mp.setOnErrorListener { errorPlayer, _, _ ->
                    if (token != playbackToken || errorPlayer !== mediaPlayer) return@setOnErrorListener true
                    nativeState = NativeState.ERROR
                    pendingStartAfterSeek = false
                    progressJob?.cancel()
                    releaseMediaPlayer()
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

                mp.setDataSource(dataSource)
                nativeState = NativeState.PREPARING
                mp.prepareAsync()
            } catch (e: Exception) {
                if (createdPlayer != null && createdPlayer === mediaPlayer) {
                    releaseMediaPlayer()
                } else {
                    createdPlayer?.let { runCatching { it.release() } }
                }
                abandonAudioFocus()
                if (token == playbackToken) {
                    _state.value = _state.value.copy(
                        status = AudioPlaybackStatus.ERROR,
                        errorMessage = "Audio playback failed. Please try again.",
                    )
                }
            }
        }
    }

    private fun handleTrackCompletion(mp: MediaPlayer) {
        if (mp !== mediaPlayer || nativeState == NativeState.RELEASED || nativeState == NativeState.ERROR) {
            return
        }
        nativeState = NativeState.COMPLETED
        pendingStartAfterSeek = false

        val current = _state.value
        if (current.currentRepetition < current.targetRepetitions) {
            // In PlaybackCompleted, calling start() directly restarts cleanly from position 0
            // without triggering an async seekTo(0) + start() native state mismatch.
            val nextRep = current.currentRepetition + 1
            if (startPreparedPlayer(mp)) {
                _state.value = current.copy(
                    currentRepetition = nextRep,
                    positionMs = 0,
                    status = AudioPlaybackStatus.PLAYING,
                )
                startProgressTicker()
            } else {
                progressJob?.cancel()
                releaseMediaPlayer()
                abandonAudioFocus()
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
                if (mp != null && nativeState == NativeState.STARTED) {
                    val pos = runCatching { mp.currentPosition }.getOrDefault(_state.value.positionMs)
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
        val mp = mediaPlayer ?: return
        mediaPlayer = null
        nativeState = NativeState.RELEASED
        pendingStartAfterSeek = false
        runCatching {
            mp.setOnPreparedListener(null)
            mp.setOnCompletionListener(null)
            mp.setOnErrorListener(null)
            mp.setOnSeekCompleteListener(null)
        }
        // Release directly without calling isPlaying/stop()/reset(), which can trigger
        // MediaPlayerNative internal/external state mismatch when tearing down from PREPARING or ERROR.
        runCatching { mp.release() }
    }

    fun release() {
        stop()
        scope.cancel()
    }
}
