package com.rahul.auraplay.player

import android.content.Context
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.session.MediaSession
import com.rahul.auraplay.data.DecoderMode
import com.rahul.auraplay.data.EqualizerBandUi
import com.rahul.auraplay.data.EqualizerUiState
import com.rahul.auraplay.data.TrackOption
import com.rahul.auraplay.data.VideoEnhanceConfig
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@OptIn(UnstableApi::class)
object AuraPlayerEngine {

    private const val TAG = "AuraPlayerEngine"

    @Volatile
    private var exoPlayer: ExoPlayer? = null
    private var trackSelector: DefaultTrackSelector? = null
    private var currentDecoderMode: DecoderMode = DecoderMode.HW_PLUS
    private var activeMediaSession: MediaSession? = null

    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var equalizer: Equalizer? = null
    private var attachedAudioSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var currentBoostPercent: Int = 100
    private var currentEnhanceConfig: VideoEnhanceConfig = VideoEnhanceConfig()
    private var currentMirrorHorizontal: Boolean = false
    private var currentFlipVertical: Boolean = false

    @Volatile
    private var isBackgroundPlayEnabled: Boolean = false

    private val _playerFlow = MutableStateFlow<ExoPlayer?>(null)
    val playerFlow: StateFlow<ExoPlayer?> = _playerFlow.asStateFlow()

    private val _equalizerState = MutableStateFlow(EqualizerUiState())
    val equalizerState: StateFlow<EqualizerUiState> = _equalizerState.asStateFlow()

    fun getCurrentDecoderMode(): DecoderMode = currentDecoderMode

    fun isBackgroundPlayActive(): Boolean = isBackgroundPlayEnabled

    fun setBackgroundPlayEnabled(enabled: Boolean) {
        isBackgroundPlayEnabled = enabled
    }

    fun attachMediaSession(session: MediaSession?) {
        activeMediaSession = session
        val current = exoPlayer
        if (session != null && current != null) {
            runCatching { session.player = current }
        }
    }

    @Synchronized
    fun getOrCreatePlayer(context: Context, decoderMode: DecoderMode = currentDecoderMode): ExoPlayer {
        val existing = exoPlayer
        if (existing != null) return existing
        currentDecoderMode = decoderMode
        return createPlayerInternal(context.applicationContext, decoderMode).also { created ->
            exoPlayer = created
            _playerFlow.value = created
            activeMediaSession?.let { session ->
                runCatching { session.player = created }
            }
        }
    }

    @Synchronized
    fun switchDecoderMode(context: Context, newMode: DecoderMode): ExoPlayer {
        val appContext = context.applicationContext
        val oldPlayer = exoPlayer
        if (oldPlayer != null && currentDecoderMode == newMode) {
            return oldPlayer
        }

        val items = mutableListOf<MediaItem>()
        var currentIndex = 0
        var currentPos = 0L
        var playWhenReady = true
        var playbackSpeed = 1f
        var repeatMode = Player.REPEAT_MODE_OFF
        var shuffleEnabled = false
        var volume = 1f

        if (oldPlayer != null) {
            for (i in 0 until oldPlayer.mediaItemCount) {
                items.add(oldPlayer.getMediaItemAt(i))
            }
            currentIndex = oldPlayer.currentMediaItemIndex.coerceAtLeast(0)
            currentPos = oldPlayer.currentPosition.coerceAtLeast(0L)
            playWhenReady = oldPlayer.playWhenReady
            playbackSpeed = oldPlayer.playbackParameters.speed
            repeatMode = oldPlayer.repeatMode
            shuffleEnabled = oldPlayer.shuffleModeEnabled
            volume = oldPlayer.volume
            releaseAudioEffects()
            oldPlayer.release()
        }

        currentDecoderMode = newMode
        val newPlayer = createPlayerInternal(appContext, newMode)
        exoPlayer = newPlayer
        _playerFlow.value = newPlayer
        activeMediaSession?.let { session ->
            runCatching { session.player = newPlayer }
        }

        if (items.isNotEmpty()) {
            newPlayer.setMediaItems(items, currentIndex.coerceIn(0, items.lastIndex), currentPos)
            newPlayer.repeatMode = repeatMode
            newPlayer.shuffleModeEnabled = shuffleEnabled
            newPlayer.setPlaybackSpeed(playbackSpeed)
            newPlayer.volume = volume
            applyVideoEffectsPipeline()
            newPlayer.playWhenReady = playWhenReady
            newPlayer.prepare()
        }

        return newPlayer
    }

    private fun createPlayerInternal(context: Context, mode: DecoderMode): ExoPlayer {
        // HW+ (EXTENSION_RENDERER_MODE_ON) is default for full hardware HDR/10-bit + FFmpeg fallback
        val extensionMode = when (mode) {
            DecoderMode.HW -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
            DecoderMode.HW_PLUS -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
            DecoderMode.SW -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
        }

        val renderersFactory = NextRenderersFactory(context)
            .setExtensionRendererMode(extensionMode)
            .setEnableDecoderFallback(true)

        val selector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setPreferredAudioLanguage(null)
                    .setSelectUndeterminedTextLanguage(true)
            )
        }
        trackSelector = selector

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        return ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(selector)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
    }

    fun buildMediaItem(
        uri: Uri,
        title: String,
        subtitleConfigurations: List<MediaItem.SubtitleConfiguration> = emptyList()
    ): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .build()
        return MediaItem.Builder()
            .setMediaId(uri.toString())
            .setUri(uri)
            .setMediaMetadata(metadata)
            .setSubtitleConfigurations(subtitleConfigurations)
            .build()
    }

    fun attachExternalSubtitle(context: Context, subtitleUri: Uri, fileName: String) {
        val player = exoPlayer ?: return
        val currentIdx = player.currentMediaItemIndex
        if (currentIdx !in 0 until player.mediaItemCount) return
        val currentItem = player.getMediaItemAt(currentIdx)
        val currentPos = player.currentPosition
        val wasPlaying = player.playWhenReady

        val mimeType = when {
            fileName.endsWith(".srt", ignoreCase = true) -> MimeTypes.APPLICATION_SUBRIP
            fileName.endsWith(".ass", ignoreCase = true) ||
                fileName.endsWith(".ssa", ignoreCase = true) -> MimeTypes.TEXT_SSA
            fileName.endsWith(".vtt", ignoreCase = true) -> MimeTypes.TEXT_VTT
            fileName.endsWith(".ttml", ignoreCase = true) ||
                fileName.endsWith(".xml", ignoreCase = true) -> MimeTypes.APPLICATION_TTML
            else -> MimeTypes.APPLICATION_SUBRIP
        }

        val subConfig = MediaItem.SubtitleConfiguration.Builder(subtitleUri)
            .setMimeType(mimeType)
            .setLabel(fileName)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()

        val existingSubs = currentItem.localConfiguration?.subtitleConfigurations ?: emptyList()
        val updatedItem = currentItem.buildUpon()
            .setSubtitleConfigurations(existingSubs + subConfig)
            .build()

        player.replaceMediaItem(currentIdx, updatedItem)
        player.seekTo(currentIdx, currentPos)
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .build()
        player.playWhenReady = wasPlaying
    }

    fun ensureAudioEffectsAttached(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) return
        if (attachedAudioSessionId == audioSessionId && loudnessEnhancer != null && equalizer != null) {
            return
        }
        releaseAudioEffects()
        attachedAudioSessionId = audioSessionId

        runCatching {
            loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                val boostGain = ((currentBoostPercent - 100).coerceAtLeast(0) * 20)
                setTargetGain(boostGain)
                enabled = currentBoostPercent > 100
            }
        }.onFailure { Log.w(TAG, "LoudnessEnhancer unavailable: ${it.message}") }

        runCatching {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            publishEqualizerState(eq)
        }.onFailure { Log.w(TAG, "Equalizer unavailable: ${it.message}") }
    }

    fun setAudioBoostPercent(percent: Int) {
        currentBoostPercent = percent.coerceIn(0, 200)
        val player = exoPlayer
        if (player != null) {
            ensureAudioEffectsAttached(player.audioSessionId)
            player.volume = (currentBoostPercent.coerceAtMost(100) / 100f)
        }
        runCatching {
            loudnessEnhancer?.let { enhancer ->
                val gainMb = ((currentBoostPercent - 100).coerceAtLeast(0) * 20)
                enhancer.setTargetGain(gainMb)
                enhancer.enabled = currentBoostPercent > 100
            }
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        val player = exoPlayer
        if (player != null) {
            ensureAudioEffectsAttached(player.audioSessionId)
        }
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = enabled
                publishEqualizerState(eq)
            }
        }
    }

    fun selectEqualizerPreset(presetIndex: Int) {
        runCatching {
            equalizer?.let { eq ->
                if (presetIndex in 0 until eq.numberOfPresets) {
                    eq.enabled = true
                    eq.usePreset(presetIndex.toShort())
                    publishEqualizerState(eq, forcedPreset = presetIndex)
                }
            }
        }
    }

    fun setEqualizerBandLevel(bandIndex: Int, levelMb: Int) {
        runCatching {
            equalizer?.let { eq ->
                if (bandIndex in 0 until eq.numberOfBands) {
                    eq.enabled = true
                    val min = eq.bandLevelRange[0].toInt()
                    val max = eq.bandLevelRange[1].toInt()
                    eq.setBandLevel(bandIndex.toShort(), levelMb.coerceIn(min, max).toShort())
                    publishEqualizerState(eq, forcedPreset = -1)
                }
            }
        }
    }

    private fun publishEqualizerState(eq: Equalizer, forcedPreset: Int? = null) {
        runCatching {
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            val bandCount = eq.numberOfBands.toInt().coerceAtMost(5)
            val bands = (0 until bandCount).map { idx ->
                EqualizerBandUi(
                    index = idx,
                    centerFreqHz = eq.getCenterFreq(idx.toShort()) / 1000,
                    levelMb = eq.getBandLevel(idx.toShort()).toInt(),
                    minLevelMb = minMb,
                    maxLevelMb = maxMb
                )
            }
            val presets = (0 until eq.numberOfPresets.toInt()).map { idx ->
                eq.getPresetName(idx.toShort())
            }
            val activePreset = forcedPreset ?: eq.currentPreset.toInt()
            _equalizerState.value = EqualizerUiState(
                isEnabled = eq.enabled,
                presetNames = presets,
                selectedPresetIndex = activePreset,
                bands = bands
            )
        }
    }

    fun applyVideoEnhance(config: VideoEnhanceConfig) {
        currentEnhanceConfig = config
        applyVideoEffectsPipeline()
    }

    fun setMirrorFlip(mirrorHorizontal: Boolean, flipVertical: Boolean) {
        currentMirrorHorizontal = mirrorHorizontal
        currentFlipVertical = flipVertical
        applyVideoEffectsPipeline()
    }

    /**
     * Zero-loss video effects pipeline:
     * - When Enhance is Off and Mirror/Flip are Off, passes emptyList() for direct hardware SurfaceView output.
     * - When Mirror/Flip is active, uses ScaleAndRotateTransformation on SurfaceView.
     * - When Video Enhance is active, runs our native-resolution 3x3 Unsharp-Mask GL shader.
     */
    private fun applyVideoEffectsPipeline() {
        val player = exoPlayer ?: return
        runCatching {
            val effects = mutableListOf<Effect>()
            if (currentMirrorHorizontal || currentFlipVertical) {
                effects.add(
                    ScaleAndRotateTransformation.Builder()
                        .setScale(
                            if (currentMirrorHorizontal) -1f else 1f,
                            if (currentFlipVertical) -1f else 1f
                        )
                        .build()
                )
            }
            if (currentEnhanceConfig.isActive) {
                effects.add(AuraVideoEnhanceEffect(currentEnhanceConfig))
            }
            player.setVideoEffects(effects)
        }.onFailure {
            Log.w(TAG, "Video effects could not be applied: ${it.message}")
        }
    }

    fun extractTracks(player: ExoPlayer, trackType: @C.TrackType Int): List<TrackOption> {
        val result = mutableListOf<TrackOption>()
        val isDisabled = player.trackSelectionParameters.disabledTrackTypes.contains(trackType)
        result.add(
            TrackOption(
                id = "off_$trackType",
                label = if (trackType == C.TRACK_TYPE_TEXT) "Subtitles Off" else "Audio Off",
                language = null,
                groupIndex = -1,
                trackIndex = -1,
                isSelected = isDisabled,
                isOffOption = true
            )
        )

        val groups = player.currentTracks.groups
        var counter = 1
        for (groupIdx in 0 until groups.size) {
            val group = groups[groupIdx]
            if (group.type != trackType) continue
            for (trackIdx in 0 until group.length) {
                val format = group.getTrackFormat(trackIdx)
                val lang = format.language?.uppercase()?.takeIf { it != "UND" }
                val baseLabel = format.label?.takeIf { it.isNotBlank() }
                    ?: lang
                    ?: if (trackType == C.TRACK_TYPE_AUDIO) "Audio Track $counter" else "Subtitle $counter"
                val extra = buildString {
                    if (trackType == C.TRACK_TYPE_AUDIO) {
                        if (format.channelCount > 0) append("${format.channelCount}ch")
                        format.sampleMimeType?.substringAfter('/')?.uppercase()?.let { codec ->
                            if (isNotEmpty()) append(" • ")
                            append(codec)
                        }
                    } else {
                        format.sampleMimeType?.substringAfter('/')?.uppercase()?.let { codec ->
                            append(codec)
                        }
                    }
                }
                val displayLabel = if (extra.isNotBlank()) "$baseLabel ($extra)" else baseLabel
                result.add(
                    TrackOption(
                        id = "${groupIdx}_$trackIdx",
                        label = displayLabel,
                        language = lang,
                        groupIndex = groupIdx,
                        trackIndex = trackIdx,
                        isSelected = !isDisabled && group.isTrackSelected(trackIdx)
                    )
                )
                counter++
            }
        }
        return result
    }

    fun selectTrack(player: ExoPlayer, trackType: @C.TrackType Int, option: TrackOption) {
        val builder = player.trackSelectionParameters.buildUpon()
        if (option.isOffOption) {
            builder.setTrackTypeDisabled(trackType, true)
            builder.clearOverridesOfType(trackType)
        } else {
            val groups = player.currentTracks.groups
            if (option.groupIndex in 0 until groups.size) {
                val group = groups[option.groupIndex]
                builder.setTrackTypeDisabled(trackType, false)
                builder.setOverrideForType(
                    TrackSelectionOverride(group.mediaTrackGroup, listOf(option.trackIndex))
                )
            }
        }
        player.trackSelectionParameters = builder.build()
    }

    fun stopAndClearForRecents() {
        runCatching {
            exoPlayer?.let { p ->
                p.pause()
                p.stop()
                p.clearMediaItems()
            }
        }
        releaseCompletely()
    }

    fun releaseAudioEffects() {
        runCatching { loudnessEnhancer?.release() }
        runCatching { equalizer?.release() }
        loudnessEnhancer = null
        equalizer = null
        attachedAudioSessionId = C.AUDIO_SESSION_ID_UNSET
    }

    @Synchronized
    fun releaseCompletely() {
        releaseAudioEffects()
        runCatching { exoPlayer?.release() }
        exoPlayer = null
        trackSelector = null
        _playerFlow.value = null
    }
}
