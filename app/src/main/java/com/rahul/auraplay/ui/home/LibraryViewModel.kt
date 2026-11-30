package com.rahul.auraplay.ui.home

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.rahul.auraplay.AuraPlayApp
import com.rahul.auraplay.data.AppUpdateChecker
import com.rahul.auraplay.data.AuraPreferencesRepository
import com.rahul.auraplay.data.AuraThemeMode
import com.rahul.auraplay.data.AuraUserPreferences
import com.rahul.auraplay.data.DecoderMode
import com.rahul.auraplay.data.MediaStoreVideoScanner
import com.rahul.auraplay.data.ReleaseUpdateInfo
import com.rahul.auraplay.data.SortOption
import com.rahul.auraplay.data.UpdateCheckResult
import com.rahul.auraplay.data.VideoFolder
import com.rahul.auraplay.data.VideoItem
import com.rahul.auraplay.ui.theme.BackdropPaletteExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class LibraryUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val hasPermission: Boolean = false,
    val searchQuery: String = "",
    val sortOption: SortOption = SortOption.DATE_ADDED,
    val selectedFolderId: String? = null,
    val videos: List<VideoItem> = emptyList(),
    val folders: List<VideoFolder> = emptyList(),
    val resumePositions: Map<String, Long> = emptyMap(),
    val preferences: AuraUserPreferences = AuraUserPreferences()
) {
    val selectedFolder: VideoFolder?
        get() = selectedFolderId?.let { id -> folders.firstOrNull { it.id == id } }

    fun resumeFractionFor(video: VideoItem): Float {
        if (video.durationMs <= 0L) return 0f
        val hashKey = AuraPreferencesRepository.uriHashKey(video.uri.toString())
        val savedMs = resumePositions[hashKey] ?: return 0f
        return (savedMs.toFloat() / video.durationMs.toFloat()).coerceIn(0f, 1f)
    }

    fun resumePositionMsFor(video: VideoItem): Long {
        val hashKey = AuraPreferencesRepository.uriHashKey(video.uri.toString())
        return resumePositions[hashKey] ?: 0L
    }
}

class LibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = (application as AuraPlayApp).preferencesRepository

    private val rawVideos = MutableStateFlow<List<VideoItem>>(emptyList())
    private val isLoading = MutableStateFlow(false)
    private val isRefreshing = MutableStateFlow(false)
    private val hasPermission = MutableStateFlow(false)
    private val searchQuery = MutableStateFlow("")
    private val sortOption = MutableStateFlow(SortOption.DATE_ADDED)
    private val selectedFolderId = MutableStateFlow<String?>(null)

    private val _updateCheckResult = MutableStateFlow<UpdateCheckResult>(UpdateCheckResult.Idle)
    val updateCheckResult: StateFlow<UpdateCheckResult> = _updateCheckResult.asStateFlow()

    private val libraryDataFlow = combine(
        rawVideos,
        searchQuery,
        sortOption,
        selectedFolderId
    ) { videos, query, sort, folderId ->
        val filtered = if (query.isBlank()) {
            videos
        } else {
            val q = query.trim().lowercase()
            videos.filter {
                it.title.lowercase().contains(q) ||
                    it.displayName.lowercase().contains(q) ||
                    it.folderName.lowercase().contains(q)
            }
        }
        val sorted = sortVideos(filtered, sort)
        val folders = MediaStoreVideoScanner.groupByFolders(sorted)
        Triple(sorted, folders, folderId)
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        libraryDataFlow,
        combine(isLoading, isRefreshing, hasPermission) { l, r, p -> Triple(l, r, p) },
        prefsRepo.resumePositions,
        prefsRepo.userPreferences,
        combine(searchQuery, sortOption) { q, s -> q to s }
    ) { (sortedVideos, folders, folderId), (loading, refreshing, permission), resumeMap, prefs, (query, sort) ->
        LibraryUiState(
            isLoading = loading,
            isRefreshing = refreshing,
            hasPermission = permission,
            searchQuery = query,
            sortOption = sort,
            selectedFolderId = folderId,
            videos = sortedVideos,
            folders = folders,
            resumePositions = resumeMap,
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LibraryUiState()
    )

    fun onPermissionStatusChanged(granted: Boolean) {
        hasPermission.value = granted
        if (granted) {
            scanLibrary(isPullRefresh = false)
        }
    }

    fun scanLibrary(isPullRefresh: Boolean = false) {
        if (!hasPermission.value) return
        viewModelScope.launch {
            if (isPullRefresh) isRefreshing.value = true else isLoading.value = true
            val scanned = MediaStoreVideoScanner.scanVideos(appContext)
            rawVideos.value = scanned
            isLoading.value = false
            isRefreshing.value = false
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun updateSortOption(option: SortOption) {
        sortOption.value = option
    }

    fun openFolder(folderId: String?) {
        selectedFolderId.value = folderId
    }

    fun setThemeMode(mode: AuraThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setDefaultDecoder(mode: DecoderMode) {
        viewModelScope.launch { prefsRepo.setDefaultDecoder(mode) }
    }

    fun setSeekStepSeconds(seconds: Int) {
        viewModelScope.launch { prefsRepo.setSeekStepSeconds(seconds) }
    }

    fun setBackgroundPlayDefault(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBackgroundPlayDefault(enabled) }
    }

    fun setUpdateRepo(repo: String) {
        viewModelScope.launch { prefsRepo.setUpdateRepo(repo) }
    }

    fun importCustomBackdrop(sourceUri: Uri) {
        viewModelScope.launch {
            val extracted = BackdropPaletteExtractor.importAndExtractColors(appContext, sourceUri)
            if (extracted != null) {
                val (filePath, primaryArgb, secondaryArgb) = extracted
                prefsRepo.setCustomBackdrop(filePath, primaryArgb, secondaryArgb)
            }
        }
    }

    fun clearCustomBackdrop() {
        viewModelScope.launch {
            val currentPath = uiState.value.preferences.customBackdropPath
            prefsRepo.clearCustomBackdrop()
            if (currentPath.isNotBlank()) {
                withContext(Dispatchers.IO) {
                    runCatching { File(currentPath).delete() }
                }
            }
        }
    }

    fun setAdaptGlowToPhoto(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAdaptGlowToPhoto(enabled) }
    }

    fun checkForUpdates(repoInput: String) {
        viewModelScope.launch {
            val targetRepo = repoInput.trim()
            if (targetRepo.isNotBlank()) {
                prefsRepo.setUpdateRepo(targetRepo)
            }
            _updateCheckResult.value = UpdateCheckResult.Checking
            _updateCheckResult.value = AppUpdateChecker.checkLatestRelease(
                githubRepo = targetRepo,
                currentVersionName = BuildConfig.VERSION_NAME
            )
        }
    }

    fun downloadUpdateApk(info: ReleaseUpdateInfo) {
        if (_updateCheckResult.value is UpdateCheckResult.Downloading) return
        viewModelScope.launch {
            _updateCheckResult.value = UpdateCheckResult.Downloading(info, 0)
            val result = AppUpdateChecker.downloadUpdateApk(
                context = appContext,
                downloadUrl = info.apkDownloadUrl,
                onProgress = { pct ->
                    _updateCheckResult.value = UpdateCheckResult.Downloading(info, pct)
                }
            )
            result.onSuccess { apkFile ->
                _updateCheckResult.value = UpdateCheckResult.ReadyToInstall(info, apkFile)
            }.onFailure { err ->
                _updateCheckResult.value = UpdateCheckResult.Error(
                    err.localizedMessage ?: "Failed to download update APK."
                )
            }
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch { prefsRepo.clearAllResumePositions() }
    }

    private fun sortVideos(videos: List<VideoItem>, sort: SortOption): List<VideoItem> = when (sort) {
        SortOption.NAME -> videos.sortedBy { it.title.lowercase() }
        SortOption.DATE_ADDED -> videos.sortedByDescending { it.dateAddedSec }
        SortOption.SIZE -> videos.sortedByDescending { it.sizeBytes }
        SortOption.DURATION -> videos.sortedByDescending { it.durationMs }
    }
}
