package com.rahul.auraplay.player

import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.rahul.auraplay.data.AspectRatioMode
import com.rahul.auraplay.data.AuraThemeMode
import com.rahul.auraplay.data.DecoderMode
import com.rahul.auraplay.data.TrackOption
import com.rahul.auraplay.data.VideoEnhancePreset
import com.rahul.auraplay.data.formatDuration
import com.rahul.auraplay.ui.theme.LocalAuraTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class ActiveDragGesture {
    NONE,
    BRIGHTNESS,
    VOLUME,
    SEEK
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    uiState: PlayerUiState,
    player: ExoPlayer?,
    onPlayerViewReady: (PlayerView) -> Unit,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekByDelta: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSwitchTheme: (AuraThemeMode) -> Unit,
    onSwitchDecoder: (DecoderMode) -> Unit,
    onCycleAspectRatio: () -> Unit,
    onCycleLoop: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleMute: () -> Unit,
    onCycleABRepeat: () -> Unit,
    onToggleMirror: () -> Unit,
    onToggleFlip: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleBackgroundPlay: () -> Unit,
    onToggleRotation: () -> Unit,
    onEnterPip: () -> Unit,
    onCaptureScreenshot: () -> Unit,
    onOpenSheet: (PlayerSheetType) -> Unit,
    onSelectEnhancePreset: (VideoEnhancePreset) -> Unit,
    onUpdateEnhanceSliders: (Float, Float, Float) -> Unit,
    onSelectAudioTrack: (TrackOption) -> Unit,
    onSelectSubtitleTrack: (TrackOption) -> Unit,
    onPickExternalSubtitle: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onStartHold2x: () -> Unit,
    onStopHold2x: () -> Unit,
    onSetAudioBoost: (Int) -> Unit,
    onSetEqEnabled: (Boolean) -> Unit,
    onSelectEqPreset: (Int) -> Unit,
    onSetEqBand: (Int, Int) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onAdjustBrightness: (Float) -> Unit,
    onGetCurrentBrightness: () -> Float,
    onAdjustVolume: (Int) -> Unit,
    onGetCurrentVolumePercent: () -> Int
) {
    val tokens = LocalAuraTheme.current
    val scope = rememberCoroutineScope()

    var controlsVisible by remember { mutableStateOf(true) }
    var interactionNonce by remember { mutableIntStateOf(0) }
    var unlockHintVisible by remember { mutableStateOf(false) }

    // Double-tap seek ripple state
    var leftSeekAccumSec by remember { mutableIntStateOf(0) }
    var rightSeekAccumSec by remember { mutableIntStateOf(0) }
    var leftRippleJob by remember { mutableStateOf<Job?>(null) }
    var rightRippleJob by remember { mutableStateOf<Job?>(null) }

    // Gesture HUD state
    var activeGesture by remember { mutableStateOf(ActiveDragGesture.NONE) }
    var brightnessHudValue by remember { mutableFloatStateOf(0.5f) }
    var showBrightnessHud by remember { mutableStateOf(false) }
    var volumeHudPercent by remember { mutableIntStateOf(70) }
    var showVolumeHud by remember { mutableStateOf(false) }
    var dragSeekTargetMs by remember { mutableLongStateOf(0L) }
    var dragSeekDeltaSec by remember { mutableIntStateOf(0) }
    var showSeekHud by remember { mutableStateOf(false) }

    // Auto-hide controls after 3.5 seconds while playing
    LaunchedEffect(controlsVisible, uiState.isPlaying, uiState.activeSheet, uiState.isLocked, interactionNonce) {
        if (controlsVisible && uiState.isPlaying && uiState.activeSheet == PlayerSheetType.NONE && !uiState.isLocked) {
            delay(3_500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(unlockHintVisible, uiState.isLocked) {
        if (unlockHintVisible && uiState.isLocked) {
            delay(2_800L)
            unlockHintVisible = false
        }
    }

    fun registerInteraction() {
        interactionNonce++
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val totalHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // Video Render Surface with Aspect Ratio + Mirror/Flip
        val videoContainerModifier = when (uiState.aspectRatioMode) {
            AspectRatioMode.RATIO_16_9 -> Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
            AspectRatioMode.RATIO_4_3 -> Modifier
                .align(Alignment.Center)
                .fillMaxHeight()
                .aspectRatio(4f / 3f)
            else -> Modifier.fillMaxSize()
        }

        Box(
            modifier = videoContainerModifier.graphicsLayer {
                scaleX = if (uiState.isMirrorHorizontal) -1f else 1f
                scaleY = if (uiState.isFlipVertical) -1f else 1f
            }
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val view = LayoutInflater.from(ctx)
                        .inflate(R.layout.aura_player_view, null, false) as PlayerView
                    view.useController = false
                    view.subtitleView?.visibility = android.view.View.GONE
                    view.player = player
                    onPlayerViewReady(view)
                    view
                },
                update = { view ->
                    if (view.player !== player) {
                        view.player = player
                    }
                    view.resizeMode = when (uiState.aspectRatioMode) {
                        AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                        AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        AspectRatioMode.RATIO_16_9,
                        AspectRatioMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    }
                }
            )
        }

        // Theme Decorative Layer: Ambient Cinema Edge Aura Glow
        if (tokens.showAmbientAura && !uiState.isInPipMode) {
            AmbientCinemaEdgeAura(modifier = Modifier.fillMaxSize())
        }

        // Theme Decorative Layer: Neon Cyber Corner HUD Brackets
        if (tokens.showCyberBrackets && !uiState.isInPipMode) {
            NeonCyberCornerBrackets(
                accent = tokens.accentPrimary,
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(10.dp)
            )
        }

        // Unified Gesture Surface (Tap, Double-Tap, Long-Press 2x, Drag Brightness/Volume/Seek)
        if (!uiState.isInPipMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(uiState.isLocked, uiState.seekStepSeconds, uiState.durationMs) {
                        detectTapGestures(
                            onTap = {
                                if (uiState.isLocked) {
                                    unlockHintVisible = !unlockHintVisible
                                } else {
                                    controlsVisible = !controlsVisible
                                    registerInteraction()
                                }
                            },
                            onDoubleTap = { offset ->
                                if (uiState.isLocked) return@detectTapGestures
                                val stepSec = uiState.seekStepSeconds
                                if (offset.x < totalWidthPx * 0.5f) {
                                    leftSeekAccumSec += stepSec
                                    onSeekByDelta(-stepSec * 1000L)
                                    leftRippleJob?.cancel()
                                    leftRippleJob = scope.launch {
                                        delay(800L)
                                        leftSeekAccumSec = 0
                                    }
                                } else {
                                    rightSeekAccumSec += stepSec
                                    onSeekByDelta(stepSec * 1000L)
                                    rightRippleJob?.cancel()
                                    rightRippleJob = scope.launch {
                                        delay(800L)
                                        rightSeekAccumSec = 0
                                    }
                                }
                            },
                            onLongPress = {
                                if (!uiState.isLocked) {
                                    onStartHold2x()
                                }
                            },
                            onPress = {
                                try {
                                    awaitRelease()
                                } finally {
                                    onStopHold2x()
                                }
                            }
                        )
                    }
                    .pointerInput(uiState.isLocked, uiState.durationMs, uiState.currentPositionMs) {
                        if (uiState.isLocked) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var gesture = ActiveDragGesture.NONE
                            var totalDx = 0f
                            var totalDy = 0f
                            val startBrightness = onGetCurrentBrightness()
                            val startVolume = onGetCurrentVolumePercent()
                            val startPos = uiState.currentPositionMs
                            var latestTargetMs = startPos

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    if (gesture == ActiveDragGesture.SEEK) {
                                        onSeekTo(latestTargetMs)
                                    }
                                    activeGesture = ActiveDragGesture.NONE
                                    showSeekHud = false
                                    scope.launch {
                                        delay(900L)
                                        if (activeGesture == ActiveDragGesture.NONE) {
                                            showBrightnessHud = false
                                            showVolumeHud = false
                                        }
                                    }
                                    break
                                }

                                val delta = change.positionChange()
                                totalDx += delta.x
                                totalDy += delta.y

                                if (gesture == ActiveDragGesture.NONE) {
                                    val touchSlop = 28f
                                    if (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop) {
                                        gesture = if (abs(totalDx) > abs(totalDy) * 1.15f) {
                                            ActiveDragGesture.SEEK
                                        } else if (down.position.x < totalWidthPx * 0.5f) {
                                            ActiveDragGesture.BRIGHTNESS
                                        } else {
                                            ActiveDragGesture.VOLUME
                                        }
                                        activeGesture = gesture
                                    }
                                }

                                when (gesture) {
                                    ActiveDragGesture.BRIGHTNESS -> {
                                        change.consume()
                                        val deltaFraction = -totalDy / (totalHeightPx * 0.65f)
                                        val nextBrightness = (startBrightness + deltaFraction).coerceIn(0.02f, 1f)
                                        brightnessHudValue = nextBrightness
                                        showBrightnessHud = true
                                        onAdjustBrightness(nextBrightness)
                                    }
                                    ActiveDragGesture.VOLUME -> {
                                        change.consume()
                                        val deltaPercent = (-totalDy / (totalHeightPx * 0.65f)) * 200f
                                        val nextVol = (startVolume + deltaPercent).toInt().coerceIn(0, 200)
                                        volumeHudPercent = nextVol
                                        showVolumeHud = true
                                        onAdjustVolume(nextVol)
                                    }
                                    ActiveDragGesture.SEEK -> {
                                        change.consume()
                                        val spanMs = uiState.durationMs.coerceAtMost(180_000L).coerceAtLeast(45_000L)
                                        val deltaMs = ((totalDx / totalWidthPx) * spanMs).toLong()
                                        val maxDur = uiState.durationMs.coerceAtLeast(1L)
                                        latestTargetMs = (startPos + deltaMs).coerceIn(0L, maxDur)
                                        dragSeekTargetMs = latestTargetMs
                                        dragSeekDeltaSec = ((latestTargetMs - startPos) / 1000L).toInt()
                                        showSeekHud = true
                                    }
                                    ActiveDragGesture.NONE -> Unit
                                }
                            }
                        }
                    }
            )
        }

        // Double-Tap Accumulating Seek Ripples (Left & Right)
        DoubleTapRippleBadge(
            visible = leftSeekAccumSec > 0 && !uiState.isInPipMode,
            isForward = false,
            accumulatedSec = leftSeekAccumSec,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 42.dp)
        )
        DoubleTapRippleBadge(
            visible = rightSeekAccumSec > 0 && !uiState.isInPipMode,
            isForward = true,
            accumulatedSec = rightSeekAccumSec,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 42.dp)
        )

        // Vertical Brightness Gesture HUD (Left)
        VerticalGestureHud(
            visible = showBrightnessHud && !uiState.isInPipMode,
            icon = Icons.Filled.BrightnessHigh,
            iconTint = Color(0xFFFFB703),
            fillFraction = brightnessHudValue,
            label = "${(brightnessHudValue * 100).toInt()}%",
            accentColor = tokens.accentPrimary,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 24.dp)
        )

        // Vertical Volume (up to 200%) Gesture HUD (Right)
        VerticalGestureHud(
            visible = showVolumeHud && !uiState.isInPipMode,
            icon = Icons.AutoMirrored.Filled.VolumeUp,
            iconTint = if (volumeHudPercent > 100) Color(0xFFFF5500) else tokens.accentPrimary,
            fillFraction = (volumeHudPercent / 200f).coerceIn(0f, 1f),
            label = "$volumeHudPercent%",
            accentColor = if (volumeHudPercent > 100) Color(0xFFFF5500) else tokens.accentSecondary,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 24.dp)
        )

        // Horizontal Swipe Seek Preview Pill
        AnimatedVisibility(
            visible = showSeekHud && !uiState.isInPipMode,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.hudContainer)
                    .border(1.dp, tokens.hudBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = formatDuration(dragSeekTargetMs),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.monoFont),
                    color = tokens.textPrimary
                )
                val sign = if (dragSeekDeltaSec >= 0) "+" else ""
                Text(
                    text = "${sign}${dragSeekDeltaSec}s",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont),
                    color = tokens.accentPrimary
                )
            }
        }

        // Hold 2.0x Speed Floating Indicator
        AnimatedVisibility(
            visible = uiState.isHold2xActive && !uiState.isInPipMode,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(tokens.hudContainer)
                    .border(1.dp, tokens.accentPrimary, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Speed,
                    contentDescription = null,
                    tint = tokens.accentPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "2.0x SPEED",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont),
                    color = tokens.textPrimary
                )
            }
        }

        // Transient Status Banner Pill (decoder switch, screenshot saved, resume position, etc.)
        AnimatedVisibility(
            visible = uiState.statusBanner != null && !uiState.isHold2xActive && !uiState.isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = if (controlsVisible && !uiState.isLocked) 128.dp else 22.dp)
        ) {
            uiState.statusBanner?.let { banner ->
                Text(
                    text = banner,
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(tokens.hudContainer)
                        .border(1.dp, tokens.hudBorder, RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Smart Subtitle Shift Box (animates lower smoothly when overlay controls auto-hide)
        val subtitleBottomPadding by animateDpAsState(
            targetValue = if (controlsVisible && !uiState.isLocked && !uiState.isInPipMode) 152.dp else 24.dp,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            label = "subtitle_shift"
        )
        if (uiState.subtitleLines.isNotEmpty() && !uiState.isInPipMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp, vertical = subtitleBottomPadding)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xB8000000))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = uiState.subtitleLines.joinToString("\n"),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Buffering Indicator
        if (uiState.isBuffering && !uiState.isInPipMode) {
            CircularProgressIndicator(
                color = tokens.accentPrimary,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(48.dp)
            )
        }

        // Playback Error Banner with Quick SW Decoder Fallback
        if (uiState.errorMessage != null && !uiState.isInPipMode) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.hudContainer)
                    .border(1.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(18.dp))
                    .padding(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = uiState.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textPrimary,
                    textAlign = TextAlign.Center
                )
                Button(onClick = { onSwitchDecoder(DecoderMode.SW) }) {
                    Text("Switch to FFmpeg SW Decoder")
                }
            }
        }

        // Full MX-Player Controls Overlay (hidden in PiP or when locked)
        AnimatedVisibility(
            visible = controlsVisible && !uiState.isLocked && !uiState.isInPipMode,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(240)),
            modifier = Modifier.fillMaxSize()
        ) {
            PlayerControlsOverlay(
                uiState = uiState,
                onInteraction = ::registerInteraction,
                onBack = onBack,
                onTogglePlayPause = {
                    registerInteraction()
                    onTogglePlayPause()
                },
                onSeekTo = {
                    registerInteraction()
                    onSeekTo(it)
                },
                onNext = {
                    registerInteraction()
                    onNext()
                },
                onPrevious = {
                    registerInteraction()
                    onPrevious()
                },
                onCycleAspectRatio = {
                    registerInteraction()
                    onCycleAspectRatio()
                },
                onCycleLoop = {
                    registerInteraction()
                    onCycleLoop()
                },
                onToggleShuffle = {
                    registerInteraction()
                    onToggleShuffle()
                },
                onToggleMute = {
                    registerInteraction()
                    onToggleMute()
                },
                onCycleABRepeat = {
                    registerInteraction()
                    onCycleABRepeat()
                },
                onToggleMirror = {
                    registerInteraction()
                    onToggleMirror()
                },
                onToggleFlip = {
                    registerInteraction()
                    onToggleFlip()
                },
                onToggleLock = onToggleLock,
                onToggleBackgroundPlay = {
                    registerInteraction()
                    onToggleBackgroundPlay()
                },
                onToggleRotation = {
                    registerInteraction()
                    onToggleRotation()
                },
                onEnterPip = onEnterPip,
                onCaptureScreenshot = {
                    registerInteraction()
                    onCaptureScreenshot()
                },
                onOpenSheet = {
                    registerInteraction()
                    onOpenSheet(it)
                }
            )
        }

        // Screen Lock Overlay (shows Unlock button when tapped)
        AnimatedVisibility(
            visible = uiState.isLocked && unlockHintVisible && !uiState.isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 20.dp)
        ) {
            Button(
                onClick = {
                    onToggleLock()
                    controlsVisible = true
                    registerInteraction()
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("unlock_controls_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.LockOpen,
                    contentDescription = "Unlock screen",
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "  Unlock",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Player Modal Bottom Sheets
        if (uiState.activeSheet != PlayerSheetType.NONE && !uiState.isInPipMode) {
            PlayerSheetsHost(
                uiState = uiState,
                onDismiss = { onOpenSheet(PlayerSheetType.NONE) },
                onSelectEnhancePreset = onSelectEnhancePreset,
                onUpdateEnhanceSliders = onUpdateEnhanceSliders,
                onSelectAudioTrack = onSelectAudioTrack,
                onSelectSubtitleTrack = onSelectSubtitleTrack,
                onPickExternalSubtitle = onPickExternalSubtitle,
                onSetSpeed = onSetSpeed,
                onSetAudioBoost = onSetAudioBoost,
                onSetEqEnabled = onSetEqEnabled,
                onSelectEqPreset = onSelectEqPreset,
                onSetEqBand = onSetEqBand,
                onSetSleepTimer = onSetSleepTimer,
                onSwitchTheme = onSwitchTheme,
                onSwitchDecoder = onSwitchDecoder
            )
        }
    }
}

@Composable
private fun DoubleTapRippleBadge(
    visible: Boolean,
    isForward: Boolean,
    accumulatedSec: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAuraTheme.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.7f),
        exit = fadeOut(tween(240)) + scaleOut(targetScale = 0.85f),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .size(108.dp)
                .clip(CircleShape)
                .background(Color(0x40FFFFFF))
                .border(1.dp, tokens.accentPrimary.copy(alpha = 0.6f), CircleShape)
        ) {
            Icon(
                imageVector = if (isForward) Icons.Filled.FastForward else Icons.Filled.FastRewind,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = if (isForward) "+${accumulatedSec}s" else "-${accumulatedSec}s",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont),
                color = Color.White
            )
        }
    }
}

@Composable
private fun VerticalGestureHud(
    visible: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    fillFraction: Float,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAuraTheme.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(260)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.hudContainer)
                .border(1.dp, tokens.hudBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(92.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x33FFFFFF))
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(fillFraction.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(50))
                        .background(accentColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                color = tokens.textPrimary
            )
        }
    }
}

@Composable
private fun NeonCyberCornerBrackets(
    accent: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val len = 24.dp.toPx()
        val stroke = 2.5.dp.toPx()
        val w = size.width
        val h = size.height

        // Top-left
        drawLine(accent, Offset(0f, 0f), Offset(len, 0f), strokeWidth = stroke, cap = StrokeCap.Square)
        drawLine(accent, Offset(0f, 0f), Offset(0f, len), strokeWidth = stroke, cap = StrokeCap.Square)

        // Top-right
        drawLine(accent, Offset(w, 0f), Offset(w - len, 0f), strokeWidth = stroke, cap = StrokeCap.Square)
        drawLine(accent, Offset(w, 0f), Offset(w, len), strokeWidth = stroke, cap = StrokeCap.Square)

        // Bottom-left
        drawLine(accent, Offset(0f, h), Offset(len, h), strokeWidth = stroke, cap = StrokeCap.Square)
        drawLine(accent, Offset(0f, h), Offset(0f, h - len), strokeWidth = stroke, cap = StrokeCap.Square)

        // Bottom-right
        drawLine(accent, Offset(w, h), Offset(w - len, h), strokeWidth = stroke, cap = StrokeCap.Square)
        drawLine(accent, Offset(w, h), Offset(w, h - len), strokeWidth = stroke, cap = StrokeCap.Square)
    }
}

@Composable
private fun AmbientCinemaEdgeAura(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "ambient_aura")
    val pulse by transition.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_pulse"
    )
    Canvas(modifier = modifier) {
        val maxDim = maxOf(size.width, size.height)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Transparent,
                    Color(0xFFFF5500).copy(alpha = pulse)
                ),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = maxDim * 0.65f
            )
        )
    }
}
