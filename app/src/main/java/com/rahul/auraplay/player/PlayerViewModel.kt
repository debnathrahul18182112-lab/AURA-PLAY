package com.rahul.auraplay.player

import android.app.Application
import android.net.Uri
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.rahul.auraplay.AuraPlayApp
import com.rahul.auraplay.data.AspectRatioMode
import com.rahul.auraplay.data.AuraThemeMode
import com.rahul.auraplay.data.DecoderMode
import com.rahul.auraplay.data.EqualizerUiState
import com.rahul.auraplay.data.LoopMode
import com.rahul.auraplay.data.TrackOption
import com.rahul.auraplay.data.VideoEnhanceConfig
import com.rahul.auraplay.data.VideoEnhancePreset
import com.rahul.auraplay.data.formatDuration
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class PlayerSheetType {
    NONE,
    VIDEO_ENHANCE,
    AUDIO_TRACKS,
    SUBTITLES,
    SPEED,
    AUDIO_BOOST_EQ,
    SLEEP_TIMER,
    THEME,
    DECODER
}

data class PlayerUiState(
    val title: String = "AuraPlay",
    val currentUri: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val playlistPositionLabel: String = "",
    val themeMode: AuraThemeMode = AuraThemeMode.LIQUID_GLASS,
    val adaptedGlowPrimaryArgb: Int = 0,
    val adaptedGlowSecondaryArgb: Int = 0,
    val decoderMode: DecoderMode = DecoderMode.HW_PLUS,
    val seekStepSeconds: Int = 10,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.FIT,
    val loopMode: LoopMode = LoopMode.OFF,
    val isShuffleEnabled: Boolean = false,
    val isMuted: Boolean = false,
    val isLocked: Boolean = false,
    val isMirrorHorizontal: Boolean = false,
    val isFlipVertical: Boolean = false,
    val isBackgroundPlayEnabled: Boolean = false,
    val isInPipMode: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val isHold2xActive: Boolean = false,
    val audioBoostPercent: Int = 100,
    val sleepTimerRemainingSec: Int = 0,
    val abRepeatAMs: Long? = null,
    val abRepeatBMs: Long? = null,
    val videoEnhance: VideoEnhanceConfig = VideoEnhanceConfig(),
    val subtitleLines: List<String> = emptyList(),
    val audioTracks: List<TrackOption> = emptyList(),
    val subtitleTracks: List<TrackOption> = emptyList(),
    val equalizerState: EqualizerUiState = EqualizerUiState(),
    val activeSheet: PlayerSheetType = PlayerSheetType.NONE,
    val videoWidth: Int = 16,
    val videoHeight: Int = 9,
    val statusBanner: String? = null,
    val errorMessage: String? = null
)

@OptIn(UnstableApi::class)
class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = (application as AuraPlayApp).preferencesRepository

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    val playerFlow: StateFlow<ExoPlayer?> = AuraPlayerEngine.playerFlow

    private var attachedPlayer: ExoPlayer? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var bannerJob: Job? = null
    private var preHoldSpeed: Float = 1.0f
    private var preMuteBoostPercent: Int = 100
    private var lastSavedTickMs: Long = 0L

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
            if (!isPlaying) {
                saveCurrentResumePosition()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _uiState.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = (attachedPlayer?.duration ?: 0L).coerceAtLeast(0L)
                )
            }
            if (playbackState == Player.STATE_READY) {
                attachedPlayer?.let { p ->
                    AuraPlayerEngine.ensureAudioEffectsAttached(p.audioSessionId)
                    refreshTracks(p)
                }
            }
            if (playbackState == Player.STATE_ENDED) {
                saveCurrentResumePosition(forceCompleted = true)
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            saveCurrentResumePosition()
            val p = attachedPlayer ?: return
            val title = mediaItem?.mediaMetadata?.title?.toString()?.takeIf { it.isNotBlank() }
                ?: mediaItem?.localConfiguration?.uri?.lastPathSegment
                ?: "AuraPlay Video"
            val uriStr = mediaItem?.localConfiguration?.uri?.toString().orEmpty()
            _uiState.update {
                it.copy(
                    title = title,
                    currentUri = uriStr,
                    abRepeatAMs = null,
                    abRepeatBMs = null,
                    hasNext = p.hasNextMediaItem(),
                    hasPrevious = p.hasPreviousMediaItem(),
                    playlistPositionLabel = if (p.mediaItemCount > 1) {
                        "${p.currentMediaItemIndex + 1} / ${p.mediaItemCount}"
                    } else "",
                    errorMessage = null
                )
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            attachedPlayer?.let { refreshTracks(it) }
        }

        override fun onCues(cueGroup: CueGroup) {
            val lines = cueGroup.cues.mapNotNull { cue ->
                cue.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            }
            _uiState.update { it.copy(subtitleLines = lines) }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            if (videoSize.width > 0 && videoSize.height > 0) {
                _uiState.update {
                    it.copy(videoWidth = videoSize.width, videoHeight = videoSize.height)
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _uiState.update {
                it.copy(
                    isBuffering = false,
                    errorMessage = "Playback error (${error.errorCodeName}). Tap HW+/SW decoder badge to try software decoding."
                )
            }
        }
    }

    init {
        viewModelScope.launch {
            prefsRepo.userPreferences.collect { prefs ->
                val primaryGlow = if (prefs.adaptGlowToPhoto) prefs.adaptedGlowPrimaryArgb else 0
                val secondaryGlow = if (prefs.adaptGlowToPhoto) prefs.adaptedGlowSecondaryArgb else 0
                _uiState.update {
                    it.copy(
                        themeMode = prefs.themeMode,
                        adaptedGlowPrimaryArgb = primaryGlow,
                        adaptedGlowSecondaryArgb = secondaryGlow,
                        seekStepSeconds = prefs.seekStepSeconds
                    )
                }
            }
        }
        viewModelScope.launch {
            AuraPlayerEngine.equalizerState.collect { eq ->
                _uiState.update { it.copy(equalizerState = eq) }
            }
        }
    }

    fun loadPlaylist(uris: List<Uri>, titles: List<String>, startIndex: Int) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val prefs = prefsRepo.userPreferences.first()
            val player = AuraPlayerEngine.getOrCreatePlayer(appContext, prefs.defaultDecoder)
            attachListenerTo(player)

            val safeIndex = startIndex.coerceIn(0, uris.lastIndex)
            val targetUri = uris[safeIndex].toString()
            val resumeMs = prefsRepo.getResumePosition(targetUri)

            val mediaItems = uris.mapIndexed { idx, uri ->
                val title = titles.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: "Video ${idx + 1}"
                AuraPlayerEngine.buildMediaItem(uri, title)
            }

            AuraPlayerEngine.setBackgroundPlayEnabled(prefs.backgroundPlayDefault)
            _uiState.update {
                it.copy(
                    title = titles.getOrNull(safeIndex) ?: "AuraPlay",
                    currentUri = targetUri,
                    decoderMode = AuraPlayerEngine.getCurrentDecoderMode(),
                    isBackgroundPlayEnabled = prefs.backgroundPlayDefault,
                    hasNext = safeIndex < uris.lastIndex,
                    hasPrevious = safeIndex > 0,
                    playlistPositionLabel = if (uris.size > 1) "${safeIndex + 1} / ${uris.size}" else "",
                    errorMessage = null
                )
            }

            player.setMediaItems(mediaItems, safeIndex, resumeMs)
            player.prepare()
            player.playWhenReady = true
            startProgressTicker()

            if (resumeMs > 3_000L) {
                showStatusBanner("Resumed from ${formatDuration(resumeMs)}")
            }
        }
    }

    fun reattachExistingPlayerIfAny() {
        val player = AuraPlayerEngine.playerFlow.value ?: return
        attachListenerTo(player)
        startProgressTicker()
        val item = player.currentMediaItem
        val title = item?.mediaMetadata?.title?.toString()?.takeIf { it.isNotBlank() } ?: _uiState.value.title
        _uiState.update {
            it.copy(
                title = title,
                currentUri = item?.localConfiguration?.uri?.toString() ?: it.currentUri,
                isPlaying = player.isPlaying,
                currentPositionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.coerceAtLeast(0L),
                playbackSpeed = player.playbackParameters.speed,
                decoderMode = AuraPlayerEngine.getCurrentDecoderMode(),
                isBackgroundPlayEnabled = AuraPlayerEngine.isBackgroundPlayActive(),
                hasNext = player.hasNextMediaItem(),
                hasPrevious = player.hasPreviousMediaItem(),
                playlistPositionLabel = if (player.mediaItemCount > 1) {
                    "${player.currentMediaItemIndex + 1} / ${player.mediaItemCount}"
                } else ""
            )
        }
        refreshTracks(player)
    }

    private fun attachListenerTo(player: ExoPlayer) {
        if (attachedPlayer === player) return
        attachedPlayer?.removeListener(playerListener)
        attachedPlayer = player
        player.addListener(playerListener)
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (isActive) {
                val p = attachedPlayer
                if (p != null) {
                    val pos = p.currentPosition.coerceAtLeast(0L)
                    val dur = p.duration.coerceAtLeast(0L)
                    val buf = p.bufferedPosition.coerceAtLeast(0L)

                    val a = _uiState.value.abRepeatAMs
                    val b = _uiState.value.abRepeatBMs
                    if (a != null && b != null && b > a && pos >= b) {
                        p.seekTo(a)
                    }

                    _uiState.update {
                        it.copy(
                            currentPositionMs = pos,
                            durationMs = dur,
                            bufferedPositionMs = buf,
                            isPlaying = p.isPlaying
                        )
                    }

                    val now = System.currentTimeMillis()
                    if (p.isPlaying && now - lastSavedTickMs >= 5_000L) {
                        lastSavedTickMs = now
                        saveCurrentResumePosition()
                    }
                }
                delay(250L)
            }
        }
    }

    private fun refreshTracks(player: ExoPlayer) {
        _uiState.update {
            it.copy(
                audioTracks = AuraPlayerEngine.extractTracks(player, C.TRACK_TYPE_AUDIO),
                subtitleTracks = AuraPlayerEngine.extractTracks(player, C.TRACK_TYPE_TEXT)
            )
        }
    }

    fun togglePlayPause() {
        val p = attachedPlayer ?: return
        if (p.isPlaying) {
            p.pause()
        } else {
            if (p.playbackState == Player.STATE_ENDED) {
                p.seekTo(0L)
            }
            p.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val p = attachedPlayer ?: return
        val maxDur = p.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
        val clamped = positionMs.coerceIn(0L, maxDur)
        p.seekTo(clamped)
        _uiState.update { it.copy(currentPositionMs = clamped) }
    }

    fun seekByDelta(deltaMs: Long) {
        val p = attachedPlayer ?: return
        seekTo(p.currentPosition + deltaMs)
    }

    fun skipNext() {
        val p = attachedPlayer ?: return
        if (p.hasNextMediaItem()) {
            p.seekToNextMediaItem()
        }
    }

    fun skipPrevious() {
        val p = attachedPlayer ?: return
        if (p.currentPosition > 4_000L || !p.hasPreviousMediaItem()) {
            p.seekTo(0L)
        } else {
            p.seekToPreviousMediaItem()
        }
    }

    fun switchTheme(mode: AuraThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
            showStatusBanner("Theme: ${mode.displayName}")
        }
    }

    fun switchDecoderMode(mode: DecoderMode) {
        val newPlayer = AuraPlayerEngine.switchDecoderMode(appContext, mode)
        attachListenerTo(newPlayer)
        _uiState.update { it.copy(decoderMode = mode, errorMessage = null) }
        showStatusBanner("Decoder: ${mode.title}")
    }

    fun cycleAspectRatio() {
        val next = _uiState.value.aspectRatioMode.next()
        _uiState.update { it.copy(aspectRatioMode = next) }
        showStatusBanner("Aspect Ratio: ${next.label}")
    }

    fun cycleLoopMode() {
        val next = _uiState.value.loopMode.next()
        attachedPlayer?.repeatMode = when (next) {
            LoopMode.OFF -> Player.REPEAT_MODE_OFF
            LoopMode.ONE -> Player.REPEAT_MODE_ONE
            LoopMode.ALL -> Player.REPEAT_MODE_ALL
        }
        _uiState.update { it.copy(loopMode = next) }
        showStatusBanner(next.label)
    }

    fun toggleShuffle() {
        val next = !_uiState.value.isShuffleEnabled
        attachedPlayer?.shuffleModeEnabled = next
        _uiState.update { it.copy(isShuffleEnabled = next) }
        showStatusBanner(if (next) "Shuffle On" else "Shuffle Off")
    }

    fun toggleMute() {
        val currentlyMuted = _uiState.value.isMuted
        if (!currentlyMuted) {
            preMuteBoostPercent = _uiState.value.audioBoostPercent.coerceAtLeast(25)
            AuraPlayerEngine.setAudioBoostPercent(0)
            _uiState.update { it.copy(isMuted = true, audioBoostPercent = 0) }
            showStatusBanner("Muted")
        } else {
            AuraPlayerEngine.setAudioBoostPercent(preMuteBoostPercent)
            _uiState.update { it.copy(isMuted = false, audioBoostPercent = preMuteBoostPercent) }
            showStatusBanner("Unmuted ($preMuteBoostPercent%)")
        }
    }

    fun setAudioBoostPercent(percent: Int) {
        val clamped = percent.coerceIn(0, 200)
        AuraPlayerEngine.setAudioBoostPercent(clamped)
        _uiState.update {
            it.copy(
                audioBoostPercent = clamped,
                isMuted = clamped == 0
            )
        }
    }

    fun toggleMirrorHorizontal() {
        val next = !_uiState.value.isMirrorHorizontal
        _uiState.update { it.copy(isMirrorHorizontal = next) }
        AuraPlayerEngine.setMirrorFlip(next, _uiState.value.isFlipVertical)
        showStatusBanner(if (next) "Mirror Mode On" else "Mirror Mode Off")
    }

    fun toggleFlipVertical() {
        val next = !_uiState.value.isFlipVertical
        _uiState.update { it.copy(isFlipVertical = next) }
        AuraPlayerEngine.setMirrorFlip(_uiState.value.isMirrorHorizontal, next)
        showStatusBanner(if (next) "Vertical Flip On" else "Vertical Flip Off")
    }

    fun toggleLock() {
        val next = !_uiState.value.isLocked
        _uiState.update { it.copy(isLocked = next, activeSheet = PlayerSheetType.NONE) }
    }

    fun toggleBackgroundPlay() {
        val next = !_uiState.value.isBackgroundPlayEnabled
        AuraPlayerEngine.setBackgroundPlayEnabled(next)
        _uiState.update { it.copy(isBackgroundPlayEnabled = next) }
        viewModelScope.launch {
            prefsRepo.setBackgroundPlayDefault(next)
        }
        showStatusBanner(if (next) "Background Play Enabled" else "Background Play Off")
    }

    fun cycleABRepeat() {
        val pos = attachedPlayer?.currentPosition ?: return
        val currentA = _uiState.value.abRepeatAMs
        val currentB = _uiState.value.abRepeatBMs
        when {
            currentA == null -> {
                _uiState.update { it.copy(abRepeatAMs = pos, abRepeatBMs = null) }
                showStatusBanner("A-B Repeat: Point A set at ${formatDuration(pos)}")
            }
            currentB == null -> {
                if (pos > currentA + 500L) {
                    _uiState.update { it.copy(abRepeatBMs = pos) }
                    attachedPlayer?.seekTo(currentA)
                    showStatusBanner("A-B Loop: ${formatDuration(currentA)} → ${formatDuration(pos)}")
                } else {
                    showStatusBanner("Point B must be after Point A")
                }
            }
            else -> {
                _uiState.update { it.copy(abRepeatAMs = null, abRepeatBMs = null) }
                showStatusBanner("A-B Repeat Cleared")
            }
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _uiState.update { it.copy(sleepTimerRemainingSec = 0) }
            showStatusBanner("Sleep Timer Off")
            return
        }
        var remaining = minutes * 60
        _uiState.update { it.copy(sleepTimerRemainingSec = remaining) }
        showStatusBanner("Sleep Timer: ${minutes}m")
        sleepTimerJob = viewModelScope.launch {
            while (remaining > 0 && isActive) {
                delay(1_000L)
                remaining--
                _uiState.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            if (remaining <= 0) {
                attachedPlayer?.pause()
                showStatusBanner("Sleep Timer finished — Paused")
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 4.0f)
        attachedPlayer?.setPlaybackSpeed(clamped)
        _uiState.update { it.copy(playbackSpeed = clamped) }
    }

    fun startHold2xSpeed() {
        if (_uiState.value.isHold2xActive) return
        preHoldSpeed = _uiState.value.playbackSpeed
        attachedPlayer?.setPlaybackSpeed(2.0f)
        _uiState.update { it.copy(isHold2xActive = true, playbackSpeed = 2.0f) }
    }

    fun stopHold2xSpeed() {
        if (!_uiState.value.isHold2xActive) return
        attachedPlayer?.setPlaybackSpeed(preHoldSpeed)
        _uiState.update { it.copy(isHold2xActive = false, playbackSpeed = preHoldSpeed) }
    }

    fun selectVideoEnhancePreset(preset: VideoEnhancePreset) {
        val config = VideoEnhanceConfig(
            preset = preset,
            brightness = preset.brightness,
            contrast = preset.contrast,
            saturation = preset.saturation,
            sharpness = preset.sharpness
        )
        AuraPlayerEngine.applyVideoEnhance(config)
        _uiState.update { it.copy(videoEnhance = config) }
    }

    fun updateVideoEnhanceSliders(
        brightness: Float,
        contrast: Float,
        saturation: Float,
        sharpness: Float
    ) {
        val config = _uiState.value.videoEnhance.copy(
            preset = VideoEnhancePreset.OFF,
            brightness = brightness.coerceIn(-0.35f, 0.35f),
            contrast = contrast.coerceIn(-0.45f, 0.45f),
            saturation = saturation.coerceIn(-0.60f, 0.60f),
            sharpness = sharpness.coerceIn(0f, 1.0f)
        )
        AuraPlayerEngine.applyVideoEnhance(config)
        _uiState.update { it.copy(videoEnhance = config) }
    }

    fun selectAudioTrack(option: TrackOption) {
        val p = attachedPlayer ?: return
        AuraPlayerEngine.selectTrack(p, C.TRACK_TYPE_AUDIO, option)
        refreshTracks(p)
        showStatusBanner("Audio: ${option.label}")
    }

    fun selectSubtitleTrack(option: TrackOption) {
        val p = attachedPlayer ?: return
        AuraPlayerEngine.selectTrack(p, C.TRACK_TYPE_TEXT, option)
        refreshTracks(p)
        showStatusBanner("Subtitles: ${option.label}")
    }

    fun attachExternalSubtitle(uri: Uri, fileName: String) {
        AuraPlayerEngine.attachExternalSubtitle(appContext, uri, fileName)
        showStatusBanner("Loaded subtitle: $fileName")
    }

    fun setEqualizerEnabled(enabled: Boolean) = AuraPlayerEngine.setEqualizerEnabled(enabled)
    fun selectEqualizerPreset(index: Int) = AuraPlayerEngine.selectEqualizerPreset(index)
    fun setEqualizerBandLevel(bandIndex: Int, levelMb: Int) =
        AuraPlayerEngine.setEqualizerBandLevel(bandIndex, levelMb)

    fun setActiveSheet(sheet: PlayerSheetType) {
        if (sheet == PlayerSheetType.AUDIO_BOOST_EQ) {
            attachedPlayer?.let { AuraPlayerEngine.ensureAudioEffectsAttached(it.audioSessionId) }
        }
        _uiState.update { it.copy(activeSheet = sheet) }
    }

    fun setPipMode(inPip: Boolean) {
        _uiState.update { it.copy(isInPipMode = inPip, activeSheet = PlayerSheetType.NONE) }
    }

    fun showStatusBanner(message: String) {
        bannerJob?.cancel()
        _uiState.update { it.copy(statusBanner = message) }
        bannerJob = viewModelScope.launch {
            delay(2_200L)
            _uiState.update { it.copy(statusBanner = null) }
        }
    }

    fun saveCurrentResumePosition(forceCompleted: Boolean = false) {
        val p = attachedPlayer ?: return
        val uri = _uiState.value.currentUri
        if (uri.isBlank()) return
        val dur = p.duration.coerceAtLeast(0L)
        val pos = if (forceCompleted) dur else p.currentPosition.coerceAtLeast(0L)
        viewModelScope.launch {
            prefsRepo.saveResumePosition(uri, pos, dur)
        }
    }

    fun pauseIfBackgroundDisabled(isSwitchingToPopup: Boolean = false) {
        saveCurrentResumePosition()
        if (!_uiState.value.isBackgroundPlayEnabled && !_uiState.value.isInPipMode && !isSwitchingToPopup) {
            attachedPlayer?.pause()
        }
    }

    override fun onCleared() {
        saveCurrentResumePosition()
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        attachedPlayer?.removeListener(playerListener)
        attachedPlayer = null
        super.onCleared()
    }
}
