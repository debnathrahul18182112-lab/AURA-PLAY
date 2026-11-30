package com.rahul.auraplay.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.rahul.auraplay.data.AuraThemeMode
import com.rahul.auraplay.data.AuraUserPreferences
import com.rahul.auraplay.data.DecoderMode
import com.rahul.auraplay.ui.theme.LocalAuraTheme
import com.rahul.auraplay.ui.theme.auraTokensFor

@Composable
fun SettingsScreen(
    preferences: AuraUserPreferences,
    onSelectTheme: (AuraThemeMode) -> Unit,
    onSelectDecoder: (DecoderMode) -> Unit,
    onSelectSeekStep: (Int) -> Unit,
    onToggleBackgroundPlay: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAuraTheme.current
    var historyClearedBanner by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = modifier
            .fillMaxSize()
            .background(tokens.appBackgroundBrush)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .padding(bottom = 32.dp)
    ) {
        Column {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = tokens.textPrimary
            )
            Text(
                text = "AuraPlay v1.0.0 • Media3 + NextLib FFmpeg",
                style = MaterialTheme.typography.labelMedium,
                color = tokens.accentPrimary
            )
        }

        // Section 1: 4 Switchable Visual Themes
        SectionHeader(stringResource(R.string.settings_theme_section))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AuraThemeMode.entries.forEach { mode ->
                val preview = auraTokensFor(mode)
                val selected = preferences.themeMode == mode
                val shape = RoundedCornerShape(
                    if (mode == AuraThemeMode.OLED_MINIMAL) 0.dp
                    else if (mode == AuraThemeMode.NEON_CYBER) 6.dp
                    else 16.dp
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(preview.appSurfaceElevated)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) preview.accentPrimary else preview.cardBorder,
                            shape = shape
                        )
                        .clickable { onSelectTheme(mode) }
                        .padding(14.dp)
                        .testTag("settings_theme_${mode.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = preview.displayFont),
                                color = preview.textPrimary
                            )
                            Text(
                                text = mode.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = preview.textSecondary
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Selected",
                                tint = preview.accentPrimary
                            )
                        }
                    }

                    // Live Miniature Seekbar Preview Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(preview.cardBorder)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.68f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(preview.seekBarStart, preview.seekBarEnd)
                                    )
                                )
                        )
                    }
                }
            }
        }

        // Section 2: Default Decoder Mode (HW / HW+ / SW)
        SectionHeader(stringResource(R.string.settings_decoder_section))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DecoderMode.entries.forEach { decoder ->
                val selected = preferences.defaultDecoder == decoder
                val shape = RoundedCornerShape(14.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(
                            if (selected) tokens.accentPrimary.copy(alpha = 0.16f)
                            else tokens.cardBackground
                        )
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) tokens.accentPrimary else tokens.cardBorder,
                            shape = shape
                        )
                        .clickable { onSelectDecoder(decoder) }
                        .padding(14.dp)
                        .testTag("settings_decoder_${decoder.id}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.accentPrimary.copy(alpha = 0.2f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = decoder.badge,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = tokens.accentPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = decoder.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = decoder.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Selected",
                            tint = tokens.accentPrimary
                        )
                    }
                }
            }
        }

        // Section 3: Default Double-Tap Seek Step (5s / 10s / 15s)
        SectionHeader(stringResource(R.string.settings_seek_section))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf(5, 10, 15).forEach { seconds ->
                val selected = preferences.seekStepSeconds == seconds
                val shape = RoundedCornerShape(12.dp)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(shape)
                        .background(
                            if (selected) tokens.accentPrimary.copy(alpha = 0.2f)
                            else tokens.cardBackground
                        )
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) tokens.accentPrimary else tokens.cardBorder,
                            shape = shape
                        )
                        .clickable { onSelectSeekStep(seconds) }
                        .testTag("settings_seek_${seconds}s")
                ) {
                    Text(
                        text = "${seconds}s",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.monoFont),
                        color = if (selected) tokens.accentPrimary else tokens.textPrimary
                    )
                }
            }
        }

        // Section 4: Playback Behavior & Watch History
        SectionHeader(stringResource(R.string.settings_playback_section))
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.cardBackground)
                .border(1.dp, tokens.cardBorder, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_background_play),
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.settings_background_play_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }
                Switch(
                    checked = preferences.backgroundPlayDefault,
                    onCheckedChange = onToggleBackgroundPlay,
                    modifier = Modifier.testTag("settings_bg_play_switch")
                )
            }

            OutlinedButton(
                onClick = {
                    onClearHistory()
                    historyClearedBanner = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_clear_history_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteSweep,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = if (historyClearedBanner) "Resume History Cleared"
                    else stringResource(R.string.settings_clear_history)
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    val tokens = LocalAuraTheme.current
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont),
        color = tokens.accentPrimary
    )
}
