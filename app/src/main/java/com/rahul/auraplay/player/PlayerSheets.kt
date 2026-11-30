package com.rahul.auraplay.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rahul.auraplay.data.AuraThemeMode
import com.rahul.auraplay.data.DecoderMode
import com.rahul.auraplay.data.TrackOption
import com.rahul.auraplay.data.VideoEnhancePreset
import com.rahul.auraplay.ui.theme.LocalAuraTheme
import com.rahul.auraplay.ui.theme.auraTokensFor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSheetsHost(
    uiState: PlayerUiState,
    onDismiss: () -> Unit,
    onSelectEnhancePreset: (VideoEnhancePreset) -> Unit,
    onUpdateEnhanceSliders: (Float, Float, Float, Float) -> Unit,
    onSelectAudioTrack: (TrackOption) -> Unit,
    onSelectSubtitleTrack: (TrackOption) -> Unit,
    onPickExternalSubtitle: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetAudioBoost: (Int) -> Unit,
    onSetEqEnabled: (Boolean) -> Unit,
    onSelectEqPreset: (Int) -> Unit,
    onSetEqBand: (Int, Int) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onSwitchTheme: (AuraThemeMode) -> Unit,
    onSwitchDecoder: (DecoderMode) -> Unit
) {
    val tokens = LocalAuraTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.appSurface,
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (uiState.activeSheet) {
                PlayerSheetType.VIDEO_ENHANCE -> VideoEnhanceSheetContent(
                    uiState = uiState,
                    onSelectPreset = onSelectEnhancePreset,
                    onUpdateSliders = onUpdateEnhanceSliders
                )
                PlayerSheetType.AUDIO_TRACKS -> TrackPickerSheetContent(
                    title = "Audio Tracks",
                    tracks = uiState.audioTracks,
                    onSelect = {
                        onSelectAudioTrack(it)
                        onDismiss()
                    }
                )
                PlayerSheetType.SUBTITLES -> {
                    TrackPickerSheetContent(
                        title = "Subtitles (Embedded & External)",
                        tracks = uiState.subtitleTracks,
                        onSelect = {
                            onSelectSubtitleTrack(it)
                            onDismiss()
                        }
                    )
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onPickExternalSubtitle()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Load External Subtitle (.srt / .ass / .vtt)")
                    }
                }
                PlayerSheetType.SPEED -> SpeedSheetContent(
                    currentSpeed = uiState.playbackSpeed,
                    onSetSpeed = onSetSpeed
                )
                PlayerSheetType.AUDIO_BOOST_EQ -> AudioBoostEqSheetContent(
                    uiState = uiState,
                    onSetAudioBoost = onSetAudioBoost,
                    onSetEqEnabled = onSetEqEnabled,
                    onSelectEqPreset = onSelectEqPreset,
                    onSetEqBand = onSetEqBand
                )
                PlayerSheetType.SLEEP_TIMER -> SleepTimerSheetContent(
                    remainingSec = uiState.sleepTimerRemainingSec,
                    onSelectMinutes = {
                        onSetSleepTimer(it)
                        onDismiss()
                    }
                )
                PlayerSheetType.THEME -> ThemePickerSheetContent(
                    currentTheme = uiState.themeMode,
                    onSelectTheme = {
                        onSwitchTheme(it)
                        onDismiss()
                    }
                )
                PlayerSheetType.DECODER -> DecoderPickerSheetContent(
                    currentDecoder = uiState.decoderMode,
                    onSelectDecoder = {
                        onSwitchDecoder(it)
                        onDismiss()
                    }
                )
                PlayerSheetType.NONE -> Unit
            }
        }
    }
}

@Composable
private fun VideoEnhanceSheetContent(
    uiState: PlayerUiState,
    onSelectPreset: (VideoEnhancePreset) -> Unit,
    onUpdateSliders: (Float, Float, Float, Float) -> Unit
) {
    val tokens = LocalAuraTheme.current
    val cfg = uiState.videoEnhance

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Video Enhance (Native GL)", style = MaterialTheme.typography.titleLarge)
        OutlinedButton(onClick = { onSelectPreset(VideoEnhancePreset.OFF) }) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reset")
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        VideoEnhancePreset.entries.forEach { preset ->
            FilterChip(
                selected = cfg.preset == preset,
                onClick = { onSelectPreset(preset) },
                label = { Text(preset.label) }
            )
        }
    }

    SliderControlRow(
        label = "Unsharp-Mask Sharpness (3×3)",
        valueText = "${(cfg.sharpness * 100).roundToInt()}%",
        value = cfg.sharpness,
        valueRange = 0f..1.0f,
        onValueChange = { onUpdateSliders(cfg.brightness, cfg.contrast, cfg.saturation, it) }
    )
    SliderControlRow(
        label = "Brightness",
        valueText = "${(cfg.brightness * 100).roundToInt()}%",
        value = cfg.brightness,
        valueRange = -0.35f..0.35f,
        onValueChange = { onUpdateSliders(it, cfg.contrast, cfg.saturation, cfg.sharpness) }
    )
    SliderControlRow(
        label = "Contrast",
        valueText = "${(cfg.contrast * 100).roundToInt()}%",
        value = cfg.contrast,
        valueRange = -0.45f..0.45f,
        onValueChange = { onUpdateSliders(cfg.brightness, it, cfg.saturation, cfg.sharpness) }
    )
    SliderControlRow(
        label = "Saturation & Vibrance",
        valueText = "${(cfg.saturation * 100).roundToInt()}%",
        value = cfg.saturation,
        valueRange = -0.60f..0.60f,
        onValueChange = { onUpdateSliders(cfg.brightness, cfg.contrast, it, cfg.sharpness) }
    )
    Text(
        text = "Zero-loss passthrough when Off; runs at exact native 1080p/4K frame dimensions when active.",
        style = MaterialTheme.typography.bodyMedium,
        color = tokens.textSecondary
    )
}

@Composable
private fun TrackPickerSheetContent(
    title: String,
    tracks: List<TrackOption>,
    onSelect: (TrackOption) -> Unit
) {
    val tokens = LocalAuraTheme.current
    Text(title, style = MaterialTheme.typography.titleLarge)

    if (tracks.isEmpty()) {
        Text(
            text = "No tracks detected yet for this media stream.",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tracks.forEach { track ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (track.isSelected) tokens.glowColor.copy(alpha = 0.18f)
                        else tokens.cardBackground
                    )
                    .border(
                        1.dp,
                        if (track.isSelected) tokens.glowColor else tokens.cardBorder,
                        RoundedCornerShape(50)
                    )
                    .clickable { onSelect(track) }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = track.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (track.isSelected) tokens.glowColor else tokens.textPrimary
                )
                if (track.isSelected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = tokens.glowColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedSheetContent(
    currentSpeed: Float,
    onSetSpeed: (Float) -> Unit
) {
    val tokens = LocalAuraTheme.current
    val presets = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f, 4.0f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Playback Speed", style = MaterialTheme.typography.titleLarge)
        Text(
            text = String.format("%.2fx", currentSpeed),
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.monoFont),
            color = tokens.glowColor
        )
    }

    Slider(
        value = currentSpeed,
        onValueChange = { onSetSpeed((it * 20f).roundToInt() / 20f) },
        valueRange = 0.25f..4.0f
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        presets.forEach { spd ->
            FilterChip(
                selected = kotlin.math.abs(currentSpeed - spd) < 0.03f,
                onClick = { onSetSpeed(spd) },
                label = { Text("${spd}x") }
            )
        }
    }
}

@Composable
private fun AudioBoostEqSheetContent(
    uiState: PlayerUiState,
    onSetAudioBoost: (Int) -> Unit,
    onSetEqEnabled: (Boolean) -> Unit,
    onSelectEqPreset: (Int) -> Unit,
    onSetEqBand: (Int, Int) -> Unit
) {
    val tokens = LocalAuraTheme.current
    Text("Audio Boost & 5-Band Equalizer", style = MaterialTheme.typography.titleLarge)

    SliderControlRow(
        label = "Audio Boost (LoudnessEnhancer)",
        valueText = "${uiState.audioBoostPercent}%",
        value = uiState.audioBoostPercent.toFloat(),
        valueRange = 0f..200f,
        onValueChange = { onSetAudioBoost(it.roundToInt()) }
    )

    HorizontalDivider(color = tokens.cardBorder)

    val eq = uiState.equalizerState
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Text("5-Band Equalizer", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Hardware DSP audio tuning",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary
            )
        }
        Switch(
            checked = eq.isEnabled,
            onCheckedChange = onSetEqEnabled
        )
    }

    if (eq.presetNames.isNotEmpty()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            eq.presetNames.forEachIndexed { idx, name ->
                FilterChip(
                    selected = eq.isEnabled && eq.selectedPresetIndex == idx,
                    onClick = { onSelectEqPreset(idx) },
                    label = { Text(name) }
                )
            }
        }
    }

    if (eq.bands.isEmpty()) {
        Text(
            text = "Start playback to initialize the 5-band audio equalizer session.",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary
        )
    } else {
        eq.bands.forEach { band ->
            val freqLabel = if (band.centerFreqHz >= 1000) {
                "${band.centerFreqHz / 1000} kHz"
            } else {
                "${band.centerFreqHz} Hz"
            }
            val dbText = String.format("%+.1f dB", band.levelMb / 100f)
            SliderControlRow(
                label = freqLabel,
                valueText = dbText,
                value = band.levelMb.toFloat(),
                valueRange = band.minLevelMb.toFloat()..band.maxLevelMb.toFloat(),
                onValueChange = { onSetEqBand(band.index, it.roundToInt()) }
            )
        }
    }
}

@Composable
private fun SleepTimerSheetContent(
    remainingSec: Int,
    onSelectMinutes: (Int) -> Unit
) {
    val tokens = LocalAuraTheme.current
    Text("Sleep Timer", style = MaterialTheme.typography.titleLarge)
    Text(
        text = if (remainingSec > 0) "Active countdown: ${(remainingSec + 59) / 60} min remaining"
        else "Automatically pause playback after a set duration.",
        style = MaterialTheme.typography.bodyMedium,
        color = tokens.textSecondary
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        listOf(0 to "Off", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (mins, label) ->
            Button(
                onClick = { onSelectMinutes(mins) },
                modifier = Modifier.weight(1f)
            ) {
                Text(label)
            }
        }
    }
}

@Composable
private fun ThemePickerSheetContent(
    currentTheme: AuraThemeMode,
    onSelectTheme: (AuraThemeMode) -> Unit
) {
    Text("AKARI Glowy Themes", style = MaterialTheme.typography.titleLarge)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AuraThemeMode.entries.forEach { mode ->
            val preview = auraTokensFor(mode)
            val selected = mode == currentTheme
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(preview.appSurfaceElevated)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) preview.glowColor else preview.cardBorder,
                        shape = RoundedCornerShape(50)
                    )
                    .clickable { onSelectTheme(mode) }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(preview.glowColor, preview.glowSecondary)))
                        .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mode.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = preview.displayFont),
                        color = preview.textPrimary
                    )
                    Text(
                        text = mode.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = preview.textSecondary,
                        maxLines = 1
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = preview.glowColor
                    )
                }
            }
        }
    }
}

@Composable
private fun DecoderPickerSheetContent(
    currentDecoder: DecoderMode,
    onSelectDecoder: (DecoderMode) -> Unit
) {
    val tokens = LocalAuraTheme.current
    Text("Decoder Engine", style = MaterialTheme.typography.titleLarge)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DecoderMode.entries.forEach { mode ->
            val selected = mode == currentDecoder
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (selected) tokens.glowColor.copy(alpha = 0.16f) else tokens.cardBackground)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) tokens.glowColor else tokens.cardBorder,
                        shape = RoundedCornerShape(18.dp)
                    )
                    .clickable { onSelectDecoder(mode) }
                    .padding(14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(tokens.glowColor.copy(alpha = 0.2f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = mode.badge,
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont),
                        color = tokens.glowColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mode.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = mode.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = tokens.glowColor
                    )
                }
            }
        }
    }
}

@Composable
private fun SliderControlRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val tokens = LocalAuraTheme.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
            Text(
                valueText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.glowColor
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}
