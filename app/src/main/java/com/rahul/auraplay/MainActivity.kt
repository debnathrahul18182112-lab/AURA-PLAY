package com.rahul.auraplay

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.rahul.auraplay.player.PlayerActivity
import com.rahul.auraplay.ui.home.HomeScreen
import com.rahul.auraplay.ui.home.LibraryViewModel
import com.rahul.auraplay.ui.settings.SettingsScreen
import com.rahul.auraplay.ui.theme.AkariAmbientBackdrop
import com.rahul.auraplay.ui.theme.AuraPlayTheme
import com.rahul.auraplay.ui.theme.LocalAuraTheme
import com.rahul.auraplay.ui.theme.akariGlassCapsule

private const val DOCK_TAB_FOLDERS = 0
private const val DOCK_TAB_VIDEOS = 1
private const val DOCK_TAB_SETTINGS = 2

class MainActivity : ComponentActivity() {

    private val libraryViewModel: LibraryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            val uiState by libraryViewModel.uiState.collectAsStateWithLifecycle()
            val prefs = uiState.preferences
            val usePhotoGlow = prefs.adaptGlowToPhoto && prefs.customBackdropPath.isNotBlank()

            AuraPlayTheme(
                themeMode = prefs.themeMode,
                adaptedGlowPrimaryArgb = if (usePhotoGlow) prefs.adaptedGlowPrimaryArgb else 0,
                adaptedGlowSecondaryArgb = if (usePhotoGlow) prefs.adaptedGlowSecondaryArgb else 0
            ) {
                AuraMainShell(
                    viewModel = libraryViewModel,
                    onLaunchPlaylist = { uris, titles, startIndex ->
                        startActivity(
                            PlayerActivity.createPlaylistIntent(
                                context = this,
                                uris = uris,
                                titles = titles,
                                startIndex = startIndex
                            )
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun AuraMainShell(
    viewModel: LibraryViewModel,
    onLaunchPlaylist: (List<Uri>, List<String>, Int) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val updateCheckResult by viewModel.updateCheckResult.collectAsStateWithLifecycle()
    var activeDockTab by rememberSaveable { mutableIntStateOf(DOCK_TAB_FOLDERS) }

    BackHandler(enabled = activeDockTab != DOCK_TAB_FOLDERS) {
        activeDockTab = DOCK_TAB_FOLDERS
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed AKARI atmospheric background + blurred custom gallery backdrop
        AkariAmbientBackdrop(
            customBackdropPath = uiState.preferences.customBackdropPath,
            modifier = Modifier.fillMaxSize()
        )

        // Active Screen Content (respecting top status bar inset)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            when (activeDockTab) {
                DOCK_TAB_SETTINGS -> {
                    SettingsScreen(
                        preferences = uiState.preferences,
                        updateCheckResult = updateCheckResult,
                        onSelectTheme = viewModel::setThemeMode,
                        onPickCustomBackdrop = viewModel::importCustomBackdrop,
                        onClearCustomBackdrop = viewModel::clearCustomBackdrop,
                        onToggleAdaptGlow = viewModel::setAdaptGlowToPhoto,
                        onSelectDecoder = viewModel::setDefaultDecoder,
                        onSelectSeekStep = viewModel::setSeekStepSeconds,
                        onToggleBackgroundPlay = viewModel::setBackgroundPlayDefault,
                        onCheckForUpdates = viewModel::checkForUpdates,
                        onDownloadUpdate = viewModel::downloadUpdateApk,
                        onClearHistory = viewModel::clearWatchHistory
                    )
                }
                else -> {
                    HomeScreen(
                        uiState = uiState,
                        activeTab = activeDockTab,
                        onPermissionChanged = viewModel::onPermissionStatusChanged,
                        onRefresh = { viewModel.scanLibrary(isPullRefresh = true) },
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onSortOptionChange = viewModel::updateSortOption,
                        onSelectFolder = viewModel::openFolder,
                        onPlayPlaylist = { videos, startIndex ->
                            onLaunchPlaylist(
                                videos.map { it.uri },
                                videos.map { it.displayName },
                                startIndex
                            )
                        },
                        onPlayExternalUri = { uri, title ->
                            onLaunchPlaylist(listOf(uri), listOf(title), 0)
                        }
                    )
                }
            }
        }

        // AKARI Floating Capsule Bottom Dock (dock_pill)
        AkariFloatingCapsuleDock(
            selectedTab = activeDockTab,
            onSelectTab = { newTab ->
                if (newTab != DOCK_TAB_FOLDERS) {
                    viewModel.openFolder(null)
                }
                activeDockTab = newTab
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        )
    }
}

@Composable
private fun AkariFloatingCapsuleDock(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAuraTheme.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .akariGlassCapsule(
                shape = RoundedCornerShape(50),
                fillColor = tokens.panelBackground.copy(alpha = 0.88f),
                elevation = 16.dp
            )
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("dock_pill")
    ) {
        DockCapsuleTab(
            label = stringResource(R.string.tab_folders),
            selectedIcon = Icons.Filled.Folder,
            unselectedIcon = Icons.Outlined.Folder,
            selected = selectedTab == DOCK_TAB_FOLDERS,
            onClick = { onSelectTab(DOCK_TAB_FOLDERS) },
            testTag = "dock_tab_folders"
        )
        DockCapsuleTab(
            label = stringResource(R.string.tab_all_videos),
            selectedIcon = Icons.Filled.VideoLibrary,
            unselectedIcon = Icons.Outlined.VideoLibrary,
            selected = selectedTab == DOCK_TAB_VIDEOS,
            onClick = { onSelectTab(DOCK_TAB_VIDEOS) },
            testTag = "dock_tab_videos"
        )
        DockCapsuleTab(
            label = stringResource(R.string.nav_settings),
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            selected = selectedTab == DOCK_TAB_SETTINGS,
            onClick = { onSelectTab(DOCK_TAB_SETTINGS) },
            testTag = "dock_tab_settings"
        )
    }
}

@Composable
private fun DockCapsuleTab(
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val tokens = LocalAuraTheme.current
    val pillScale by animateFloatAsState(
        targetValue = if (selected) 1.04f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pill_scale"
    )
    val pillShape = RoundedCornerShape(50)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .scale(pillScale)
            .height(48.dp)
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
                        .border(1.dp, tokens.glowColor.copy(alpha = 0.72f), pillShape)
                } else {
                    Modifier.background(Color.Transparent)
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = if (selected) tokens.accentPrimary else tokens.iconMuted,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) tokens.textPrimary else tokens.textSecondary
        )
    }
}
