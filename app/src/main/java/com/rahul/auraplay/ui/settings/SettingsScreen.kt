package com.rahul.auraplay.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.rahul.auraplay.data.AppUpdateChecker
import com.rahul.auraplay.data.AuraThemeMode
import com.rahul.auraplay.data.AuraUserPreferences
import com.rahul.auraplay.data.DecoderMode
import com.rahul.auraplay.data.ReleaseUpdateInfo
import com.rahul.auraplay.data.UpdateCheckResult
import com.rahul.auraplay.ui.theme.LocalAuraTheme
import com.rahul.auraplay.ui.theme.akariGlassCapsule
import com.rahul.auraplay.ui.theme.auraTokensFor
import java.io.File

@Composable
fun SettingsScreen(
    preferences: AuraUserPreferences,
    updateCheckResult: UpdateCheckResult,
    onSelectTheme: (AuraThemeMode) -> Unit,
    onPickCustomBackdrop: (Uri) -> Unit,
    onClearCustomBackdrop: () -> Unit,
    onToggleAdaptGlow: (Boolean) -> Unit,
    onSelectDecoder: (DecoderMode) -> Unit,
    onSelectSeekStep: (Int) -> Unit,
    onToggleBackgroundPlay: (Boolean) -> Unit,
    onCheckForUpdates: (String) -> Unit,
    onDownloadUpdate: (ReleaseUpdateInfo) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalAuraTheme.current
    var historyClearedBanner by remember { mutableStateOf(false) }
    var installPermissionHint by remember { mutableStateOf(false) }
    var repoText by remember { mutableStateOf(preferences.updateRepo) }

    val backdropPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickCustomBackdrop(uri)
        }
    }

    LaunchedEffect(preferences.updateRepo) {
        if (repoText.isBlank() && preferences.updateRepo.isNotBlank()) {
            repoText = preferences.updateRepo
        }
    }

    // Automatically launch system package installer as soon as APK download completes
    LaunchedEffect(updateCheckResult) {
        if (updateCheckResult is UpdateCheckResult.ReadyToInstall) {
            val opened = AppUpdateChecker.launchApkInstaller(context, updateCheckResult.apkFile)
            installPermissionHint = !opened
        } else {
            installPermissionHint = false
        }
    }

    val cardShape = RoundedCornerShape(24.dp)

    Column(
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 128.dp)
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

        // Section 1: In-App GitHub Updater
        SectionHeader(stringResource(R.string.settings_updates_section))
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .akariGlassCapsule(
                    shape = cardShape,
                    fillColor = tokens.panelBackground.copy(alpha = 0.78f),
                    elevation = 8.dp
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Installed Version",
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.textPrimary
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Direct in-place APK updates",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
            }

            OutlinedTextField(
                value = repoText,
                onValueChange = { repoText = it },
                label = { Text(stringResource(R.string.settings_update_repo_hint)) },
                placeholder = { Text("debnathrahul18182112-lab/AURA-PLAY-RELEASE") },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.glowColor,
                    unfocusedBorderColor = tokens.glassSpecularBorder,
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
                enabled = updateCheckResult !is UpdateCheckResult.Checking &&
                    updateCheckResult !is UpdateCheckResult.Downloading,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.playButtonContainer,
                    contentColor = tokens.playButtonContent
                ),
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
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(tokens.glowColor.copy(alpha = 0.14f))
                                .border(1.dp, tokens.glowColor, RoundedCornerShape(18.dp))
                                .padding(14.dp)
                        ) {
                            Text(
                                text = "New update available: ${info.tagName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.accentPrimary
                            )
                            Text(
                                text = "APK: ${info.apkFileName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.textPrimary
                            )
                            if (info.releaseNotes.isNotBlank()) {
                                Text(
                                    text = info.releaseNotes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary,
                                    maxLines = 8,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { onDownloadUpdate(info) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.playButtonContainer,
                                    contentColor = tokens.playButtonContent
                                ),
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
                is UpdateCheckResult.Downloading -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.glowColor.copy(alpha = 0.12f))
                            .border(1.dp, tokens.glowColor.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Downloading ${updateCheckResult.info.apkFileName}…",
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${updateCheckResult.progressPercent}%",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont),
                                color = tokens.accentPrimary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (updateCheckResult.progressPercent / 100f).coerceIn(0f, 1f) },
                            color = tokens.glowColor,
                            trackColor = tokens.glassSpecularBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
                is UpdateCheckResult.ReadyToInstall -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.glowColor.copy(alpha = 0.14f))
                            .border(1.dp, tokens.glowColor, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = if (installPermissionHint) {
                                "Allow 'Install unknown apps' for AuraPlay, then tap Install below."
                            } else {
                                "Downloaded ${updateCheckResult.info.apkFileName} — ready to install."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textPrimary
                        )
                        Button(
                            onClick = {
                                val opened = AppUpdateChecker.launchApkInstaller(
                                    context,
                                    updateCheckResult.apkFile
                                )
                                installPermissionHint = !opened
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.playButtonContainer,
                                contentColor = tokens.playButtonContent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_install_apk_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.InstallMobile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_install_apk))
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

        // Section 2: 9 AKARI Glowy Themes (theme_pill selector capsules)
        SectionHeader("${stringResource(R.string.settings_theme_section)} (9 Presets)")
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AuraThemeMode.entries.chunked(2).forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowItems.forEach { mode ->
                        val preview = auraTokensFor(mode)
                        val selected = preferences.themeMode == mode
                        val pillShape = RoundedCornerShape(22.dp)

                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(pillShape)
                                .background(preview.panelBackground.copy(alpha = 0.88f))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    brush = if (selected) {
                                        Brush.linearGradient(listOf(preview.glowColor, preview.glowSecondary))
                                    } else {
                                        Brush.linearGradient(listOf(preview.glassSpecularBorder, preview.cardBorder))
                                    },
                                    shape = pillShape
                                )
                                .clickable { onSelectTheme(mode) }
                                .padding(12.dp)
                                .testTag("theme_pill_${mode.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(preview.glowColor, preview.glowSecondary)
                                                )
                                            )
                                    )
                                    Text(
                                        text = mode.displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = preview.displayFont
                                        ),
                                        color = preview.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = preview.accentPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Text(
                                text = mode.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = preview.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(preview.cardBorder)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.72f)
                                        .height(5.dp)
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
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Section 3: Custom Gallery Backdrop + Auto-Adapt Glow
        SectionHeader(stringResource(R.string.settings_backdrop_section))
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .akariGlassCapsule(
                    shape = cardShape,
                    fillColor = tokens.panelBackground.copy(alpha = 0.78f),
                    elevation = 8.dp
                )
                .padding(16.dp)
        ) {
            val backdropFile = remember(preferences.customBackdropPath) {
                preferences.customBackdropPath.takeIf { it.isNotBlank() }?.let { File(it) }
            }
            val hasCustomBackdrop = backdropFile?.exists() == true

            if (hasCustomBackdrop) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, tokens.capsuleBorderBrush, RoundedCornerShape(16.dp))
                ) {
                    AsyncImage(
                        model = backdropFile,
                        contentDescription = stringResource(R.string.settings_backdrop_section),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        backdropPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.playButtonContainer,
                        contentColor = tokens.playButtonContent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_pick_backdrop_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_pick_backdrop))
                }

                if (hasCustomBackdrop) {
                    OutlinedButton(
                        onClick = onClearCustomBackdrop,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("settings_clear_backdrop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.settings_clear_backdrop),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_clear_backdrop))
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_adapt_glow),
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.settings_adapt_glow_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }
                Switch(
                    checked = preferences.adaptGlowToPhoto,
                    onCheckedChange = onToggleAdaptGlow,
                    modifier = Modifier.testTag("settings_adapt_glow_switch")
                )
            }
        }

        // Section 4: Default Decoder Mode (HW / HW+ / SW)
        SectionHeader(stringResource(R.string.settings_decoder_section))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DecoderMode.entries.forEach { decoder ->
                val selected = preferences.defaultDecoder == decoder
                val shape = RoundedCornerShape(20.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .akariGlassCapsule(
                            shape = shape,
                            fillColor = if (selected) {
                                tokens.glowColor.copy(alpha = 0.18f)
                            } else {
                                tokens.panelBackground.copy(alpha = 0.72f)
                            },
                            elevation = if (selected) 10.dp else 4.dp
                        )
                        .clickable { onSelectDecoder(decoder) }
                        .padding(14.dp)
                        .testTag("settings_decoder_${decoder.id}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(tokens.glowColor.copy(alpha = 0.22f))
                            .border(1.dp, tokens.glowColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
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

        // Section 5: Default Double-Tap Seek Step (segment_pill)
        SectionHeader(stringResource(R.string.settings_seek_section))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf(5, 10, 15).forEach { seconds ->
                val selected = preferences.seekStepSeconds == seconds
                val shape = RoundedCornerShape(50)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .akariGlassCapsule(
                            shape = shape,
                            fillColor = if (selected) {
                                tokens.glowColor.copy(alpha = 0.24f)
                            } else {
                                tokens.panelBackground.copy(alpha = 0.72f)
                            },
                            elevation = if (selected) 8.dp else 4.dp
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

        // Section 6: Playback Behavior & Watch History
        SectionHeader(stringResource(R.string.settings_playback_section))
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .akariGlassCapsule(
                    shape = cardShape,
                    fillColor = tokens.panelBackground.copy(alpha = 0.78f),
                    elevation = 8.dp
                )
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
                shape = RoundedCornerShape(50),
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
