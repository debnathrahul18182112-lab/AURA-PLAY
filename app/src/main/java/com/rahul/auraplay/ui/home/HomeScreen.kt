package com.rahul.auraplay.ui.home

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.example.R
import com.rahul.auraplay.data.SortOption
import com.rahul.auraplay.data.UriMetadataHelper
import com.rahul.auraplay.data.VideoFolder
import com.rahul.auraplay.data.VideoItem
import com.rahul.auraplay.data.formatDuration
import com.rahul.auraplay.data.formatFileSize
import com.rahul.auraplay.ui.theme.LocalAuraTheme
import com.rahul.auraplay.ui.theme.akariGlassCapsule

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: LibraryUiState,
    activeTab: Int, // 0 = Folders, 1 = All Videos (driven by Floating Capsule Dock)
    onPermissionChanged: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSortOptionChange: (SortOption) -> Unit,
    onSelectFolder: (String?) -> Unit,
    onPlayPlaylist: (List<VideoItem>, Int) -> Unit,
    onPlayExternalUri: (Uri, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tokens = LocalAuraTheme.current

    var searchExpanded by rememberSaveable { mutableStateOf(false) }

    val videoPermission = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    fun checkVideoPermission(): Boolean {
        return ContextCompat.checkSelfPermission(context, videoPermission) ==
            PackageManager.PERMISSION_GRANTED
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[videoPermission] == true || checkVideoPermission()
        onPermissionChanged(granted)
    }

    val openFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            UriMetadataHelper.takeReadPermissionSafely(context, uri)
            val title = UriMetadataHelper.resolveDisplayName(context, uri)
            onPlayExternalUri(uri, title)
        }
    }

    LaunchedEffect(Unit) {
        onPermissionChanged(checkVideoPermission())
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = checkVideoPermission()
                onPermissionChanged(granted)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = uiState.selectedFolder != null) {
        onSelectFolder(null)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // AKARI Translucent Top Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (uiState.selectedFolder != null) {
                    IconButton(
                        onClick = { onSelectFolder(null) },
                        modifier = Modifier
                            .size(48.dp)
                            .akariGlassCapsule(shape = CircleShape, elevation = 6.dp)
                            .testTag("folder_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = tokens.iconPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.selectedFolder?.name.orEmpty(),
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${uiState.selectedFolder?.videoCount ?: 0} videos",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.accentPrimary
                        )
                    }
                } else {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AuraPlay",
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.textPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(tokens.glowColor.copy(alpha = 0.22f))
                                    .border(1.dp, tokens.glowColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = uiState.preferences.defaultDecoder.badge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.accentPrimary
                                )
                            }
                            Text(
                                text = "${uiState.preferences.themeMode.displayName} • ${
                                    if (activeTab == 0) "${uiState.folders.size} folders"
                                    else "${uiState.videos.size} videos"
                                }",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Glass Capsule Search Toggle
                IconButton(
                    onClick = {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded) onSearchQueryChange("")
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .akariGlassCapsule(shape = CircleShape, elevation = 6.dp)
                        .testTag("library_search_toggle")
                ) {
                    Icon(
                        imageVector = if (searchExpanded) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = if (searchExpanded) tokens.accentPrimary else tokens.iconPrimary
                    )
                }
            }

            // Expandable AKARI Pill-Shaped Search Capsule
            AnimatedVisibility(
                visible = searchExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_videos_hint),
                            color = tokens.textSecondary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = tokens.accentPrimary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = tokens.panelBackground,
                        unfocusedContainerColor = tokens.panelBackground,
                        focusedBorderColor = tokens.glowColor,
                        unfocusedBorderColor = tokens.glassSpecularBorder,
                        focusedTextColor = tokens.textPrimary,
                        unfocusedTextColor = tokens.textPrimary,
                        cursorColor = tokens.accentPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("library_search_input")
                )
            }

            // AKARI segment_pill Sort Capsule Switcher
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                SortOption.entries.forEach { option ->
                    val selected = uiState.sortOption == option
                    val pillShape = RoundedCornerShape(50)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(38.dp)
                            .clip(pillShape)
                            .then(
                                if (selected) {
                                    Modifier
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    tokens.glowColor.copy(alpha = 0.28f),
                                                    tokens.glowSecondary.copy(alpha = 0.22f)
                                                )
                                            )
                                        )
                                        .border(1.dp, tokens.glowColor, pillShape)
                                } else {
                                    Modifier
                                        .background(tokens.panelBackground.copy(alpha = 0.65f))
                                        .border(1.dp, tokens.glassSpecularBorder.copy(alpha = 0.55f), pillShape)
                                }
                            )
                            .clickable { onSortOptionChange(option) }
                            .padding(horizontal = 16.dp)
                            .testTag("segment_pill_sort_${option.name.lowercase()}")
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) tokens.textPrimary else tokens.textSecondary
                        )
                    }
                }
            }

            // Main Content Area
            if (!uiState.hasPermission) {
                PermissionRequestCard(
                    onRequestPermission = {
                        val req = mutableListOf(videoPermission)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            req.add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        permissionLauncher.launch(req.toTypedArray())
                    }
                )
            } else if (uiState.isLoading && uiState.videos.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    CircularProgressIndicator(color = tokens.accentPrimary)
                }
            } else {
                PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    val activeFolder = uiState.selectedFolder
                    when {
                        activeFolder != null -> {
                            VideoListContent(
                                videos = activeFolder.videos,
                                uiState = uiState,
                                onPlayIndex = { index -> onPlayPlaylist(activeFolder.videos, index) }
                            )
                        }
                        uiState.videos.isEmpty() -> {
                            EmptyLibraryState()
                        }
                        activeTab == 0 -> {
                            FolderListContent(
                                folders = uiState.folders,
                                onSelectFolder = { folder -> onSelectFolder(folder.id) }
                            )
                        }
                        else -> {
                            VideoListContent(
                                videos = uiState.videos,
                                uiState = uiState,
                                onPlayIndex = { index -> onPlayPlaylist(uiState.videos, index) }
                            )
                        }
                    }
                }
            }
        }

        // AKARI Floating Pill "Open File" SAF Action Capsule positioned cleanly above the Floating Dock
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 104.dp)
                .height(48.dp)
                .akariGlassCapsule(
                    shape = RoundedCornerShape(50),
                    fillColor = tokens.playButtonContainer,
                    elevation = 14.dp
                )
                .clickable {
                    openFileLauncher.launch(arrayOf("video/*", "application/octet-stream", "*/*"))
                }
                .padding(horizontal = 18.dp)
                .testTag("open_file_fab")
        ) {
            Icon(
                imageVector = Icons.Filled.FolderOpen,
                contentDescription = stringResource(R.string.cd_open_file),
                tint = tokens.playButtonContent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.open_file),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = tokens.playButtonContent
            )
        }
    }
}

@Composable
private fun FolderListContent(
    folders: List<VideoFolder>,
    onSelectFolder: (VideoFolder) -> Unit
) {
    val tokens = LocalAuraTheme.current
    val context = LocalContext.current
    val cardShape = RoundedCornerShape(22.dp)

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 164.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(folders, key = { it.id }) { folder ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .akariGlassCapsule(
                        shape = cardShape,
                        fillColor = tokens.panelBackground.copy(alpha = 0.72f),
                        elevation = 6.dp
                    )
                    .clickable { onSelectFolder(folder) }
                    .padding(10.dp)
                    .testTag("folder_card_${folder.id}")
            ) {
                Box(
                    modifier = Modifier
                        .width(98.dp)
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.appSurfaceElevated)
                ) {
                    if (folder.latestThumbnailUri != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(folder.latestThumbnailUri)
                                .videoFrameMillis(1_500L)
                                .crossfade(true)
                                .build(),
                            contentDescription = folder.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x52000000))
                    )
                    Icon(
                        imageVector = Icons.Filled.Folder,
                        contentDescription = null,
                        tint = tokens.accentPrimary,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(28.dp)
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${folder.videoCount} ${if (folder.videoCount == 1) "video" else "videos"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.accentPrimary
                        )
                        Text(
                            text = formatFileSize(folder.totalSizeBytes),
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoListContent(
    videos: List<VideoItem>,
    uiState: LibraryUiState,
    onPlayIndex: (Int) -> Unit
) {
    val tokens = LocalAuraTheme.current
    val context = LocalContext.current
    val cardShape = RoundedCornerShape(22.dp)

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 164.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        itemsIndexed(videos, key = { _, item -> item.id }) { index, video ->
            val resumeFraction = uiState.resumeFractionFor(video)
            val resumeMs = uiState.resumePositionMsFor(video)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .akariGlassCapsule(
                        shape = cardShape,
                        fillColor = tokens.panelBackground.copy(alpha = 0.72f),
                        elevation = 6.dp
                    )
                    .clickable { onPlayIndex(index) }
                    .padding(10.dp)
                    .testTag("video_card_${video.id}")
            ) {
                // Video Thumbnail with Duration Capsule + Glowing Resume Progress Bar
                Box(
                    modifier = Modifier
                        .width(126.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.appSurfaceElevated)
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(video.uri)
                            .videoFrameMillis(if (resumeMs > 0L) resumeMs else 1_500L)
                            .crossfade(true)
                            .build(),
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0x8A000000))
                            .border(1.dp, tokens.glassSpecularBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (video.durationMs > 0L) {
                        Text(
                            text = formatDuration(video.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(bottom = if (resumeFraction > 0f) 6.dp else 4.dp, end = 4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xCC000000))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (resumeFraction > 0.01f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .height(3.5.dp)
                                .background(Color(0x55FFFFFF))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(resumeFraction)
                                    .background(tokens.seekBarBrush)
                            )
                        }
                    }
                }

                // Video Metadata
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = video.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatFileSize(video.sizeBytes),
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textSecondary
                        )
                        if (video.width > 0 && video.height > 0) {
                            Text(
                                text = "${video.width}×${video.height}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.accentPrimary
                            )
                        }
                    }
                    if (resumeMs > 2_000L) {
                        Text(
                            text = "Resume at ${formatDuration(resumeMs)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.accentSecondary
                        )
                    } else {
                        Text(
                            text = video.folderName,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionRequestCard(onRequestPermission: () -> Unit) {
    val tokens = LocalAuraTheme.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp, bottom = 104.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .akariGlassCapsule(
                    shape = RoundedCornerShape(26.dp),
                    fillColor = tokens.panelBackground.copy(alpha = 0.82f),
                    elevation = 12.dp
                )
                .padding(24.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(tokens.glowColor, tokens.glowSecondary)))
            ) {
                Icon(
                    imageVector = Icons.Filled.VideoLibrary,
                    contentDescription = null,
                    tint = tokens.playButtonContent,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = stringResource(R.string.permission_title),
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.permission_description),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRequestPermission,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.playButtonContainer,
                    contentColor = tokens.playButtonContent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("grant_media_permission_button")
            ) {
                Text(stringResource(R.string.grant_access))
            }
        }
    }
}

@Composable
private fun EmptyLibraryState() {
    val tokens = LocalAuraTheme.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 32.dp, end = 32.dp, bottom = 104.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .akariGlassCapsule(
                    shape = RoundedCornerShape(26.dp),
                    fillColor = tokens.panelBackground.copy(alpha = 0.72f),
                    elevation = 10.dp
                )
                .padding(28.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.VideoLibrary,
                contentDescription = null,
                tint = tokens.accentPrimary,
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = stringResource(R.string.empty_library_title),
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.empty_library_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
