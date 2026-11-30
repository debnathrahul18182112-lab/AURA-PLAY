package com.rahul.auraplay.ui.home

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.rahul.auraplay.data.AuraThemeMode
import com.rahul.auraplay.data.SortOption
import com.rahul.auraplay.data.UriMetadataHelper
import com.rahul.auraplay.data.VideoFolder
import com.rahul.auraplay.data.VideoItem
import com.rahul.auraplay.data.formatDuration
import com.rahul.auraplay.data.formatFileSize
import com.rahul.auraplay.ui.theme.LocalAuraTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: LibraryUiState,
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

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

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

    // Re-check permission & refresh progress when returning from PlayerActivity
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

    val cardCorner = if (tokens.mode == AuraThemeMode.OLED_MINIMAL) 0.dp
    else if (tokens.mode == AuraThemeMode.NEON_CYBER) 8.dp
    else 16.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.appBackgroundBrush)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (uiState.selectedFolder != null) {
                    IconButton(
                        onClick = { onSelectFolder(null) },
                        modifier = Modifier.testTag("folder_back_button")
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
                        Text(
                            text = "${uiState.preferences.themeMode.displayName} • ${uiState.preferences.defaultDecoder.badge}",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.accentPrimary
                        )
                    }
                }

                IconButton(
                    onClick = {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded) onSearchQueryChange("")
                    },
                    modifier = Modifier.testTag("library_search_toggle")
                ) {
                    Icon(
                        imageVector = if (searchExpanded) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = tokens.iconPrimary
                    )
                }

                Box {
                    IconButton(
                        onClick = { sortMenuExpanded = true },
                        modifier = Modifier.testTag("library_sort_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = stringResource(R.string.cd_sort),
                            tint = tokens.iconPrimary
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        SortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (uiState.sortOption == option) "✓ ${option.label}" else option.label,
                                        color = if (uiState.sortOption == option) tokens.accentPrimary else tokens.textPrimary
                                    )
                                },
                                onClick = {
                                    onSortOptionChange(option)
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Expandable Search Input
            if (searchExpanded) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_videos_hint),
                            color = tokens.textSecondary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(cardCorner),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tokens.accentPrimary,
                        unfocusedBorderColor = tokens.cardBorder,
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

            // Tabs (Folders / All Videos) when at root level
            if (uiState.selectedFolder == null) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = tokens.accentPrimary,
                    indicator = { tabPositions ->
                        if (selectedTab < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = tokens.accentPrimary
                            )
                        }
                    },
                    divider = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(tokens.cardBorder)
                        )
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.testTag("tab_folders"),
                        text = {
                            Text(
                                text = "${stringResource(R.string.tab_folders)} (${uiState.folders.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedTab == 0) tokens.accentPrimary else tokens.textSecondary
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.testTag("tab_all_videos"),
                        text = {
                            Text(
                                text = "${stringResource(R.string.tab_all_videos)} (${uiState.videos.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedTab == 1) tokens.accentPrimary else tokens.textSecondary
                            )
                        }
                    )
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
                                cardCorner = cardCorner,
                                onPlayIndex = { index -> onPlayPlaylist(activeFolder.videos, index) }
                            )
                        }
                        uiState.videos.isEmpty() -> {
                            EmptyLibraryState()
                        }
                        selectedTab == 0 -> {
                            FolderListContent(
                                folders = uiState.folders,
                                cardCorner = cardCorner,
                                onSelectFolder = { folder -> onSelectFolder(folder.id) }
                            )
                        }
                        else -> {
                            VideoListContent(
                                videos = uiState.videos,
                                uiState = uiState,
                                cardCorner = cardCorner,
                                onPlayIndex = { index -> onPlayPlaylist(uiState.videos, index) }
                            )
                        }
                    }
                }
            }
        }

        // Floating "Open File" SAF Picker Button
        ExtendedFloatingActionButton(
            onClick = {
                openFileLauncher.launch(arrayOf("video/*", "application/octet-stream", "*/*"))
            },
            containerColor = tokens.playButtonContainer,
            contentColor = tokens.playButtonContent,
            shape = RoundedCornerShape(if (tokens.mode == AuraThemeMode.OLED_MINIMAL) 0.dp else 18.dp),
            icon = {
                Icon(
                    imageVector = Icons.Filled.FolderOpen,
                    contentDescription = stringResource(R.string.cd_open_file)
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.open_file),
                    style = MaterialTheme.typography.labelLarge
                )
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("open_file_fab")
        )
    }
}

@Composable
private fun FolderListContent(
    folders: List<VideoFolder>,
    cardCorner: androidx.compose.ui.unit.Dp,
    onSelectFolder: (VideoFolder) -> Unit
) {
    val tokens = LocalAuraTheme.current
    val context = LocalContext.current

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(folders, key = { it.id }) { folder ->
            val shape = RoundedCornerShape(cardCorner)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(tokens.cardBackground)
                    .border(1.dp, tokens.cardBorder, shape)
                    .clickable { onSelectFolder(folder) }
                    .padding(10.dp)
                    .testTag("folder_card_${folder.id}")
            ) {
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape((cardCorner - 4.dp).coerceAtLeast(0.dp)))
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
    cardCorner: androidx.compose.ui.unit.Dp,
    onPlayIndex: (Int) -> Unit
) {
    val tokens = LocalAuraTheme.current
    val context = LocalContext.current

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        itemsIndexed(videos, key = { _, item -> item.id }) { index, video ->
            val resumeFraction = uiState.resumeFractionFor(video)
            val resumeMs = uiState.resumePositionMsFor(video)
            val shape = RoundedCornerShape(cardCorner)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(tokens.cardBackground)
                    .border(1.dp, tokens.cardBorder, shape)
                    .clickable { onPlayIndex(index) }
                    .padding(10.dp)
                    .testTag("video_card_${video.id}")
            ) {
                // Video Thumbnail with Duration Badge + Resume Progress Bar
                Box(
                    modifier = Modifier
                        .width(126.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape((cardCorner - 4.dp).coerceAtLeast(0.dp)))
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

                    // Subtle Play Emblem
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(0x88000000))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Duration Pill Badge
                    if (video.durationMs > 0L) {
                        Text(
                            text = formatDuration(video.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(bottom = if (resumeFraction > 0f) 6.dp else 4.dp, end = 4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xCC000000))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }

                    // Partially Watched Resume Progress Bar
                    if (resumeFraction > 0.01f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .height(3.5.dp)
                                .background(Color(0x66FFFFFF))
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
            .padding(24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.cardBackground)
                .border(1.dp, tokens.cardBorder, RoundedCornerShape(20.dp))
                .padding(24.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(tokens.seekBarStart, tokens.seekBarEnd)))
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
            .padding(32.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
