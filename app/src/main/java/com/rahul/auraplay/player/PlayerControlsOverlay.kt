package com.rahul.auraplay.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.rahul.auraplay.data.LoopMode
import com.rahul.auraplay.data.formatDuration
import com.rahul.auraplay.ui.theme.LocalAuraTheme
import com.rahul.auraplay.ui.theme.akariGlassCapsule
import kotlin.math.roundToInt

@Composable
fun PlayerControlsOverlay(
    uiState: PlayerUiState,
    onInteraction: () -> Unit,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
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
    onOpenPopup: () -> Unit,
    onCaptureScreenshot: () -> Unit,
    onOpenSheet: (PlayerSheetType) -> Unit
) {
    val tokens = LocalAuraTheme.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.overlayBackdrop)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // AKARI Translucent Glass Top Capsule + Quick-Action Capsules
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .akariGlassCapsule(shape = RoundedCornerShape(50), fillColor = tokens.panelBackground)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("player_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = tokens.iconPrimary
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (uiState.playlistPositionLabel.isNotEmpty() || uiState.sleepTimerRemainingSec > 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (uiState.playlistPositionLabel.isNotEmpty()) {
                                Text(
                                    text = uiState.playlistPositionLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }
                            if (uiState.sleepTimerRemainingSec > 0) {
                                Text(
                                    text = "Sleep ${formatDuration(uiState.sleepTimerRemainingSec * 1000L)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.glowColor
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = { onOpenSheet(PlayerSheetType.VIDEO_ENHANCE) },
                    modifier = Modifier.testTag("player_enhance_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = stringResource(R.string.cd_enhance),
                        tint = if (uiState.videoEnhance.isActive) tokens.glowColor else tokens.iconPrimary
                    )
                }

                IconButton(
                    onClick = { onOpenSheet(PlayerSheetType.AUDIO_TRACKS) },
                    modifier = Modifier.testTag("player_audio_tracks_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Audiotrack,
                        contentDescription = stringResource(R.string.cd_audio_track),
                        tint = tokens.iconPrimary
                    )
                }

                IconButton(
                    onClick = { onOpenSheet(PlayerSheetType.SUBTITLES) },
                    modifier = Modifier.testTag("player_subtitles_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ClosedCaption,
                        contentDescription = stringResource(R.string.cd_subtitles),
                        tint = tokens.iconPrimary
                    )
                }

                // Capsule Decoder Pill (HW / HW+ / SW)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(tokens.glowColor.copy(alpha = 0.20f))
                        .border(1.dp, tokens.glowColor, RoundedCornerShape(50))
                        .clickable { onOpenSheet(PlayerSheetType.DECODER) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("player_decoder_badge")
                ) {
                    Text(
                        text = uiState.decoderMode.badge,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.glowColor
                    )
                }

                IconButton(
                    onClick = { onOpenSheet(PlayerSheetType.THEME) },
                    modifier = Modifier.testTag("player_theme_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = stringResource(R.string.cd_theme_switch),
                        tint = tokens.glowColor
                    )
                }
            }

            // MX-Style AKARI Translucent Quick-Action Capsules (including Popup View)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 2.dp)
            ) {
                QuickActionCapsule(
                    icon = Icons.Filled.OpenInNew,
                    label = "Popup",
                    active = false,
                    tag = "quick_popup",
                    onClick = onOpenPopup
                )
                QuickActionCapsule(
                    icon = if (uiState.loopMode == LoopMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                    label = when (uiState.loopMode) {
                        LoopMode.OFF -> "Loop"
                        LoopMode.ONE -> "One"
                        LoopMode.ALL -> "All"
                    },
                    active = uiState.loopMode != LoopMode.OFF,
                    tag = "quick_loop",
                    onClick = onCycleLoop
                )
                QuickActionCapsule(
                    icon = Icons.Filled.Shuffle,
                    label = "Shuffle",
                    active = uiState.isShuffleEnabled,
                    tag = "quick_shuffle",
                    onClick = onToggleShuffle
                )
                QuickActionCapsule(
                    icon = if (uiState.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    label = if (uiState.isMuted) "Muted" else "Mute",
                    active = uiState.isMuted,
                    tag = "quick_mute",
                    onClick = onToggleMute
                )
                QuickActionCapsule(
                    icon = Icons.Filled.Bedtime,
                    label = if (uiState.sleepTimerRemainingSec > 0) "${(uiState.sleepTimerRemainingSec + 59) / 60}m" else "Sleep",
                    active = uiState.sleepTimerRemainingSec > 0,
                    tag = "quick_sleep",
                    onClick = { onOpenSheet(PlayerSheetType.SLEEP_TIMER) }
                )
                QuickActionCapsule(
                    icon = Icons.Filled.Repeat,
                    label = when {
                        uiState.abRepeatAMs != null && uiState.abRepeatBMs != null -> "A↔B"
                        uiState.abRepeatAMs != null -> "Set B"
                        else -> "A-B"
                    },
                    active = uiState.abRepeatAMs != null,
                    tag = "quick_ab_repeat",
                    onClick = onCycleABRepeat
                )
                QuickActionCapsule(
                    icon = Icons.Filled.Flip,
                    label = "Mirror",
                    active = uiState.isMirrorHorizontal,
                    tag = "quick_mirror",
                    onClick = onToggleMirror
                )
                QuickActionCapsule(
                    icon = Icons.Filled.SwapVert,
                    label = "Flip V",
                    active = uiState.isFlipVertical,
                    tag = "quick_flip_v",
                    onClick = onToggleFlip
                )
                QuickActionCapsule(
                    icon = Icons.Filled.GraphicEq,
                    label = "${uiState.audioBoostPercent}%",
                    active = uiState.audioBoostPercent > 100,
                    tag = "quick_boost",
                    onClick = { onOpenSheet(PlayerSheetType.AUDIO_BOOST_EQ) }
                )
                QuickActionCapsule(
                    icon = Icons.Filled.Equalizer,
                    label = "EQ",
                    active = uiState.equalizerState.isEnabled,
                    tag = "quick_eq",
                    onClick = { onOpenSheet(PlayerSheetType.AUDIO_BOOST_EQ) }
                )
                QuickActionCapsule(
                    icon = Icons.Filled.Speed,
                    label = String.format("%.2gx", uiState.playbackSpeed),
                    active = uiState.playbackSpeed != 1.0f,
                    tag = "quick_speed",
                    onClick = { onOpenSheet(PlayerSheetType.SPEED) }
                )
                QuickActionCapsule(
                    icon = Icons.Filled.CameraAlt,
                    label = "Snap",
                    active = false,
                    tag = "quick_screenshot",
                    onClick = onCaptureScreenshot
                )
                QuickActionCapsule(
                    icon = Icons.Filled.Headphones,
                    label = "BG Play",
                    active = uiState.isBackgroundPlayEnabled,
                    tag = "quick_bg_play",
                    onClick = onToggleBackgroundPlay
                )
                QuickActionCapsule(
                    icon = Icons.Filled.ScreenRotation,
                    label = "Rotate",
                    active = false,
                    tag = "quick_rotate",
                    onClick = onToggleRotation
                )
            }
        }

        // Bottom AKARI Floating Translucent Glass Control Capsule
        val panelShape = RoundedCornerShape(tokens.panelCornerRadius)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(tokens.panelOuterMargin)
                .akariGlassCapsule(shape = panelShape, fillColor = tokens.panelBackground, elevation = 16.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            tokens.glowColor.copy(alpha = 0.14f),
                            tokens.glowSecondary.copy(alpha = 0.06f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            AuraSeekBar(
                currentPositionMs = uiState.currentPositionMs,
                bufferedPositionMs = uiState.bufferedPositionMs,
                durationMs = uiState.durationMs,
                pointAMs = uiState.abRepeatAMs,
                pointBMs = uiState.abRepeatBMs,
                onSeekTo = onSeekTo,
                onScrubbing = onInteraction
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Left: Lock + Timecodes
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onToggleLock,
                        modifier = Modifier.testTag("player_lock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LockOpen,
                            contentDescription = stringResource(R.string.cd_lock_screen),
                            tint = tokens.iconMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = "${formatDuration(uiState.currentPositionMs)} / ${formatDuration(uiState.durationMs)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textSecondary
                    )
                }

                // Center: Prev / Play-Pause / Next
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onPrevious,
                        modifier = Modifier.testTag("player_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = stringResource(R.string.cd_previous),
                            tint = if (uiState.hasPrevious || uiState.currentPositionMs > 4000L) tokens.iconPrimary else tokens.iconMuted,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(tokens.playButtonContainer)
                            .clickable(onClick = onTogglePlayPause)
                            .testTag("player_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = tokens.playButtonContent,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    IconButton(
                        onClick = onNext,
                        enabled = uiState.hasNext,
                        modifier = Modifier.testTag("player_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = stringResource(R.string.cd_next),
                            tint = if (uiState.hasNext) tokens.iconPrimary else tokens.iconMuted.copy(alpha = 0.4f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Right: Aspect Ratio Pill + Popup View + PiP
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(tokens.glassTint)
                            .border(1.dp, tokens.glassSpecularBorder, RoundedCornerShape(50))
                            .clickable(onClick = onCycleAspectRatio)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("player_aspect_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AspectRatio,
                            contentDescription = stringResource(R.string.cd_aspect_ratio),
                            tint = tokens.iconPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = uiState.aspectRatioMode.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textPrimary
                        )
                    }

                    IconButton(
                        onClick = onOpenPopup,
                        modifier = Modifier.testTag("player_popup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInNew,
                            contentDescription = stringResource(R.string.cd_popup),
                            tint = tokens.glowColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onEnterPip,
                        modifier = Modifier.testTag("player_pip_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureInPictureAlt,
                            contentDescription = stringResource(R.string.cd_pip),
                            tint = tokens.iconPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionCapsule(
    icon: ImageVector,
    label: String,
    active: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val tokens = LocalAuraTheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (active) tokens.glowColor.copy(alpha = 0.24f)
                else tokens.panelBackground
            )
            .border(
                width = 1.dp,
                color = if (active) tokens.glowColor else tokens.glassSpecularBorder,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) tokens.glowColor else tokens.iconPrimary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (active) tokens.glowColor else tokens.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun AuraSeekBar(
    currentPositionMs: Long,
    bufferedPositionMs: Long,
    durationMs: Long,
    pointAMs: Long?,
    pointBMs: Long?,
    onSeekTo: (Long) -> Unit,
    onScrubbing: () -> Unit
) {
    val tokens = LocalAuraTheme.current
    val density = LocalDensity.current
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val progressFraction = if (isScrubbing) {
        scrubFraction
    } else {
        (currentPositionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    }
    val bufferedFraction = (bufferedPositionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
    ) {
        val trackWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }

        if (isScrubbing) {
            val previewMs = (scrubFraction * safeDuration).toLong()
            val pillHalfWidthPx = with(density) { 38.dp.toPx() }
            val clampedX = (scrubFraction * trackWidthPx - pillHalfWidthPx)
                .coerceIn(0f, (trackWidthPx - pillHalfWidthPx * 2f).coerceAtLeast(0f))

            Box(
                modifier = Modifier
                    .offset { IntOffset(clampedX.roundToInt(), with(density) { (-36).dp.roundToPx() }) }
                    .akariGlassCapsule(fillColor = tokens.hudContainer)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = formatDuration(previewMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textPrimary
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(safeDuration) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeekTo((frac * safeDuration).toLong())
                    }
                }
                .pointerInput(safeDuration) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isScrubbing = true
                            scrubFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onScrubbing()
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            scrubFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onScrubbing()
                        },
                        onDragEnd = {
                            onSeekTo((scrubFraction * safeDuration).toLong())
                            isScrubbing = false
                        },
                        onDragCancel = {
                            isScrubbing = false
                        }
                    )
                }
        ) {
            val trackHeight = if (isScrubbing) 6.dp.toPx() else 4.dp.toPx()
            val centerY = size.height / 2f
            val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

            drawRoundRect(
                color = Color(0x38FFFFFF),
                topLeft = Offset(0f, centerY - trackHeight / 2f),
                size = Size(size.width, trackHeight),
                cornerRadius = corner
            )

            if (bufferedFraction > 0f) {
                drawRoundRect(
                    color = Color(0x4DFFFFFF),
                    topLeft = Offset(0f, centerY - trackHeight / 2f),
                    size = Size(size.width * bufferedFraction, trackHeight),
                    cornerRadius = corner
                )
            }

            val activeWidth = size.width * progressFraction
            if (tokens.seekBarGlow != Color.Transparent && activeWidth > 1f) {
                drawRoundRect(
                    color = tokens.seekBarGlow.copy(alpha = 0.40f),
                    topLeft = Offset(0f, centerY - trackHeight * 1.5f),
                    size = Size(activeWidth, trackHeight * 3.0f),
                    cornerRadius = CornerRadius(trackHeight * 1.5f, trackHeight * 1.5f)
                )
            }

            if (activeWidth > 0f) {
                drawRoundRect(
                    brush = tokens.seekBarBrush,
                    topLeft = Offset(0f, centerY - trackHeight / 2f),
                    size = Size(activeWidth, trackHeight),
                    cornerRadius = corner
                )
            }

            pointAMs?.let { a ->
                val x = (a.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f) * size.width
                drawCircle(Color(0xFFFFD166), radius = 4.dp.toPx(), center = Offset(x, centerY))
            }
            pointBMs?.let { b ->
                val x = (b.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f) * size.width
                drawCircle(Color(0xFFFF595E), radius = 4.dp.toPx(), center = Offset(x, centerY))
            }

            val thumbRadius = if (isScrubbing) 8.dp.toPx() else 5.5.dp.toPx()
            drawCircle(
                color = Color.White,
                radius = thumbRadius,
                center = Offset(activeWidth.coerceIn(thumbRadius, (size.width - thumbRadius).coerceAtLeast(thumbRadius)), centerY)
            )
        }
    }
}
