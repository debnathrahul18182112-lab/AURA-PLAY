package com.rahul.auraplay.ui.settings

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.rahul.auraplay.data.AppUpdateChecker
import com.rahul.auraplay.data.AuraThemeMode
import com.rahul.auraplay.data.AuraUserPreferences
import com.rahul.auraplay.data.DecoderMode
import com.rahul.auraplay.data.UpdateCheckResult
import com.rahul.auraplay.ui.theme.LocalAuraTheme
import com.rahul.auraplay.ui.theme.auraTokensFor

@Composable
fun SettingsScreen(
    preferences: AuraUserPreferences,
    updateCheckResult: UpdateCheckResult,
    onSelectTheme: (AuraThemeMode) -> Unit,
    onSelectDecoder: (DecoderMode) -> Unit,
    onSelectSeekStep: (Int) -> Unit,
    onToggleBackgroundPlay: (Boolean) -> Unit,
    onCheckForUpdates: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalAuraTheme.current
    var historyClearedBanner by remember { mutableStateOf(false) }
    var repoText by remember { mutableStateOf(preferences.updateRepo) }

    LaunchedEffect(preferences.updateRepo) {
        if (repoText.isBlank() && preferences.updateRepo.isNotBlank()) {
            repoText = preferences.updateRepo
        }
    }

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
                text = "AuraPlay v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Media3 + NextLib",
                style = MaterialTheme.typography.labelMedium,
                color = tokens.accentPrimary
            )
        }

        // Section 1: App Updates (Direct GitHub Releases APK)
        SectionHeader(stringResource(R.string.settings_updates_section))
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
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Installed Version",
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) — updates install over existing app",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }
            }

            OutlinedTextField(
                value = repoText,
                onValueChange = { repoText = it },
                label = { Text(stringResource(R.string.settings_update_repo_hint)) },
                placeholder = { Text("username/AuraPlay") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.accentPrimary,
                    unfocusedBorderColor = tokens.cardBorder,
                    focusedTextColor = tokens.textPrimary,
                    unfocusedTextColor = tokens.textPrimary,
                    focusedLabelColor = tokens.accentPrimary,
                    unfocusedLabelColor = tokens.textSecondary,
                    cursorColor = tokens.accentPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_update_repo_input")
            )

            Button(
                onClick = { onCheckForUpdates(repoText) },
                enabled = updateCheckResult !is UpdateCheckResult.Checking,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_check_updates_button")
            ) {
                if (updateCheckResult is UpdateCheckResult.Checking) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = tokens.playButtonContent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Checking GitHub Releases…")
                } else {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_check_updates))
                }
            }

            when (updateCheckResult) {
                is UpdateCheckResult.Success -> {
                    val info = updateCheckResult.info
                    if (info.isUpdateAvailable) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.accentPrimary.copy(alpha = 0.14f))
                                .border(1.dp, tokens.accentPrimary, RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "New update available: ${info.tagName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.accentPrimary
                            )
                            Text(
                                text = "APK: ${info.apkFileName} (direct install without uninstalling)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textPrimary
                            )
                            Button(
                                onClick = {
                                    if (AppUpdateChecker.isTrustedGithubHttpsUrl(info.apkDownloadUrl)) {
                                        val intent = Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse(info.apkDownloadUrl)
                                        )
                                        runCatching { context.startActivity(intent) }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_download_apk_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.settings_download_apk))
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = tokens.accentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "You're up to date! Latest release is ${info.tagName}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textPrimary
                            )
                        }
                    }
                }
                is UpdateCheckResult.Error -> {
                    Text(
                        text = updateCheckResult.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                else -> Unit
            }
        }

        // Section 2: 4 Switchable Visual Themes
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

        // Section 3: Default Decoder Mode (HW / HW+ / SW)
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

        // Section 4: Default Double-Tap Seek Step (5s / 10s / 15s)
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

        // Section 5: Playback Behavior & Watch History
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
