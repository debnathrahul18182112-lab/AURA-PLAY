package com.rahul.auraplay

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.rahul.auraplay.player.PlayerActivity
import com.rahul.auraplay.ui.home.HomeScreen
import com.rahul.auraplay.ui.home.LibraryViewModel
import com.rahul.auraplay.ui.settings.SettingsScreen
import com.rahul.auraplay.ui.theme.AuraPlayTheme
import com.rahul.auraplay.ui.theme.LocalAuraTheme

private const val ROUTE_LIBRARY = "library"
private const val ROUTE_SETTINGS = "settings"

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

            AuraPlayTheme(themeMode = uiState.preferences.themeMode) {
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
    onLaunchPlaylist: (List<android.net.Uri>, List<String>, Int) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val updateCheckResult by viewModel.updateCheckResult.collectAsStateWithLifecycle()
    val tokens = LocalAuraTheme.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_LIBRARY

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = tokens.appBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar(
                containerColor = tokens.appSurface,
                contentColor = tokens.textPrimary,
                windowInsets = WindowInsets.navigationBars
            ) {
                NavigationBarItem(
                    selected = currentRoute == ROUTE_LIBRARY,
                    onClick = {
                        navController.navigate(ROUTE_LIBRARY) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = if (currentRoute == ROUTE_LIBRARY) Icons.Filled.VideoLibrary else Icons.Outlined.VideoLibrary,
                            contentDescription = stringResource(R.string.nav_library)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_library)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = tokens.playButtonContent,
                        selectedTextColor = tokens.accentPrimary,
                        indicatorColor = tokens.accentPrimary,
                        unselectedIconColor = tokens.iconMuted,
                        unselectedTextColor = tokens.textSecondary
                    ),
                    modifier = Modifier.testTag("nav_library_item")
                )
                NavigationBarItem(
                    selected = currentRoute == ROUTE_SETTINGS,
                    onClick = {
                        navController.navigate(ROUTE_SETTINGS) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = if (currentRoute == ROUTE_SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.nav_settings)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_settings)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = tokens.playButtonContent,
                        selectedTextColor = tokens.accentPrimary,
                        indicatorColor = tokens.accentPrimary,
                        unselectedIconColor = tokens.iconMuted,
                        unselectedTextColor = tokens.textSecondary
                    ),
                    modifier = Modifier.testTag("nav_settings_item")
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_LIBRARY,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(ROUTE_LIBRARY) {
                HomeScreen(
                    uiState = uiState,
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
            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    preferences = uiState.preferences,
                    updateCheckResult = updateCheckResult,
                    onSelectTheme = viewModel::setThemeMode,
                    onSelectDecoder = viewModel::setDefaultDecoder,
                    onSelectSeekStep = viewModel::setSeekStepSeconds,
                    onToggleBackgroundPlay = viewModel::setBackgroundPlayDefault,
                    onCheckForUpdates = viewModel::checkForUpdates,
                    onClearHistory = viewModel::clearWatchHistory
                )
            }
        }
    }
}
