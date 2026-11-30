package com.rahul.auraplay.player

import android.app.PictureInPictureParams
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.util.Rational
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.OptIn
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.rahul.auraplay.data.UriMetadataHelper
import com.rahul.auraplay.service.AuraPlaybackService
import com.rahul.auraplay.service.PopupPlayerService
import com.rahul.auraplay.ui.theme.AuraPlayTheme
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(UnstableApi::class)
class PlayerActivity : ComponentActivity() {

    private val viewModel: PlayerViewModel by viewModels()
    private var currentPlayerView: PlayerView? = null
    private lateinit var audioManager: AudioManager
    private var isSwitchingToPopup: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        configureSystemBars(hide = true)

        // Close any active floating popup cleanly when returning to full PlayerActivity
        if (PopupPlayerService.isRunning) {
            stopService(Intent(this, PopupPlayerService::class.java))
        }

        handleLaunchIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val player by viewModel.playerFlow.collectAsStateWithLifecycle()

            val subtitlePickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    UriMetadataHelper.takeReadPermissionSafely(this, uri)
                    val fileName = UriMetadataHelper.resolveDisplayName(this, uri)
                    viewModel.attachExternalSubtitle(uri, fileName)
                }
            }

            AuraPlayTheme(
                themeMode = uiState.themeMode,
                adaptedGlowPrimaryArgb = uiState.adaptedGlowPrimaryArgb,
                adaptedGlowSecondaryArgb = uiState.adaptedGlowSecondaryArgb
            ) {
                PlayerScreen(
                    uiState = uiState,
                    player = player,
                    onPlayerViewReady = { playerView ->
                        currentPlayerView = playerView
                    },
                    onBack = { finish() },
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSeekTo = viewModel::seekTo,
                    onSeekByDelta = viewModel::seekByDelta,
                    onNext = viewModel::skipNext,
                    onPrevious = viewModel::skipPrevious,
                    onSwitchTheme = viewModel::switchTheme,
                    onSwitchDecoder = viewModel::switchDecoderMode,
                    onCycleAspectRatio = viewModel::cycleAspectRatio,
                    onCycleLoop = viewModel::cycleLoopMode,
                    onToggleShuffle = viewModel::toggleShuffle,
                    onToggleMute = viewModel::toggleMute,
                    onCycleABRepeat = viewModel::cycleABRepeat,
                    onToggleMirror = viewModel::toggleMirrorHorizontal,
                    onToggleFlip = viewModel::toggleFlipVertical,
                    onToggleLock = viewModel::toggleLock,
                    onToggleBackgroundPlay = {
                        viewModel.toggleBackgroundPlay()
                        syncBackgroundService()
                    },
                    onToggleRotation = ::toggleScreenOrientation,
                    onEnterPip = ::enterPipSafely,
                    onOpenPopup = ::openFloatingPopupView,
                    onCaptureScreenshot = ::captureVideoScreenshot,
                    onOpenSheet = viewModel::setActiveSheet,
                    onSelectEnhancePreset = viewModel::selectVideoEnhancePreset,
                    onUpdateEnhanceSliders = viewModel::updateVideoEnhanceSliders,
                    onSelectAudioTrack = viewModel::selectAudioTrack,
                    onSelectSubtitleTrack = viewModel::selectSubtitleTrack,
                    onPickExternalSubtitle = {
                        subtitlePickerLauncher.launch(arrayOf("*/*"))
                    },
                    onSetSpeed = viewModel::setPlaybackSpeed,
                    onStartHold2x = viewModel::startHold2xSpeed,
                    onStopHold2x = viewModel::stopHold2xSpeed,
                    onSetAudioBoost = viewModel::setAudioBoostPercent,
                    onSetEqEnabled = viewModel::setEqualizerEnabled,
                    onSelectEqPreset = viewModel::selectEqualizerPreset,
                    onSetEqBand = viewModel::setEqualizerBandLevel,
                    onSetSleepTimer = viewModel::setSleepTimerMinutes,
                    onAdjustBrightness = ::adjustWindowBrightness,
                    onGetCurrentBrightness = ::getCurrentWindowBrightness,
                    onAdjustVolume = ::adjustVolumeUpTo200,
                    onGetCurrentVolumePercent = ::getCurrentVolumePercent
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (PopupPlayerService.isRunning) {
            stopService(Intent(this, PopupPlayerService::class.java))
        }
        handleLaunchIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        isSwitchingToPopup = false
        viewModel.reattachExistingPlayerIfAny()
    }

    override fun onPause() {
        super.onPause()
        viewModel.saveCurrentResumePosition()
    }

    override fun onStop() {
        super.onStop()
        viewModel.pauseIfBackgroundDisabled(isSwitchingToPopup = isSwitchingToPopup)
        syncBackgroundService()
    }

    override fun onDestroy() {
        val state = viewModel.uiState.value
        if (!state.isBackgroundPlayEnabled && !isInPictureInPictureMode && !isSwitchingToPopup) {
            viewModel.pauseIfBackgroundDisabled(isSwitchingToPopup = false)
            if (isFinishing) {
                stopService(Intent(this, AuraPlaybackService::class.java))
            }
        }
        super.onDestroy()
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        viewModel.setPipMode(isInPictureInPictureMode)
        if (!isInPictureInPictureMode) {
            configureSystemBars(hide = true)
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val state = viewModel.uiState.value
        if (state.isPlaying && !state.isBackgroundPlayEnabled && !isInPictureInPictureMode && !isSwitchingToPopup) {
            enterPipSafely()
        }
    }

    private fun openFloatingPopupView() {
        if (!Settings.canDrawOverlays(this)) {
            viewModel.showStatusBanner("Grant 'Display over other apps' permission for Popup View")
            val permIntent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            runCatching { startActivity(permIntent) }
            return
        }

        isSwitchingToPopup = true
        val popupIntent = Intent(this, PopupPlayerService::class.java)
        runCatching {
            startForegroundService(popupIntent)
            finish()
        }.onFailure {
            isSwitchingToPopup = false
            viewModel.showStatusBanner("Could not start Popup View")
        }
    }

    private fun handleLaunchIntent(launchIntent: Intent?) {
        if (launchIntent == null) return

        val uriStrings = launchIntent.getStringArrayListExtra(EXTRA_PLAYLIST_URIS)
        val titles = launchIntent.getStringArrayListExtra(EXTRA_PLAYLIST_TITLES)
        if (!uriStrings.isNullOrEmpty()) {
            val uris = uriStrings.mapNotNull { runCatching { Uri.parse(it) }.getOrNull() }
            if (uris.isNotEmpty()) {
                val safeTitles = titles ?: uris.map { UriMetadataHelper.resolveDisplayName(this, it) }
                val startIdx = launchIntent.getIntExtra(EXTRA_START_INDEX, 0)
                uris.forEach { UriMetadataHelper.takeReadPermissionSafely(this, it, launchIntent.flags) }
                viewModel.loadPlaylist(uris, safeTitles, startIdx)
                return
            }
        }

        val externalUri = launchIntent.data
            ?: launchIntent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri

        if (externalUri != null) {
            UriMetadataHelper.takeReadPermissionSafely(this, externalUri, launchIntent.flags)
            val resolvedName = UriMetadataHelper.resolveDisplayName(this, externalUri)
            viewModel.loadPlaylist(
                uris = listOf(externalUri),
                titles = listOf(resolvedName),
                startIndex = 0
            )
        } else {
            viewModel.reattachExistingPlayerIfAny()
        }
    }

    private fun syncBackgroundService() {
        val serviceIntent = Intent(this, AuraPlaybackService::class.java)
        if (viewModel.uiState.value.isBackgroundPlayEnabled && viewModel.uiState.value.isPlaying) {
            runCatching { startForegroundService(serviceIntent) }
        }
    }

    private fun configureSystemBars(hide: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hide) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun toggleScreenOrientation() {
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        requestedOrientation = if (isLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        viewModel.showStatusBanner(if (isLandscape) "Portrait Mode" else "Landscape Mode")
    }

    private fun enterPipSafely() {
        runCatching {
            val state = viewModel.uiState.value
            val w = state.videoWidth.coerceAtLeast(1)
            val h = state.videoHeight.coerceAtLeast(1)
            val ratio = (w.toFloat() / h.toFloat()).coerceIn(0.45f, 2.35f)
            val rational = Rational((ratio * 100).toInt(), 100)
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(rational)
                .build()
            enterPictureInPictureMode(params)
        }.onFailure {
            viewModel.showStatusBanner("Picture-in-Picture unavailable on this device")
        }
    }

    private fun getCurrentWindowBrightness(): Float {
        val current = window.attributes.screenBrightness
        return if (current in 0f..1f) current else 0.55f
    }

    private fun adjustWindowBrightness(normalized: Float) {
        val clamped = normalized.coerceIn(0.02f, 1.0f)
        val params = window.attributes
        params.screenBrightness = clamped
        window.attributes = params
    }

    private fun getCurrentVolumePercent(): Int {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val basePercent = ((curVol.toFloat() / maxVol.toFloat()) * 100f).toInt().coerceIn(0, 100)
        val boost = viewModel.uiState.value.audioBoostPercent
        return if (basePercent >= 98 && boost > 100) boost else basePercent
    }

    private fun adjustVolumeUpTo200(percent: Int) {
        val clamped = percent.coerceIn(0, 200)
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        if (clamped <= 100) {
            val targetStreamVol = ((clamped / 100f) * maxVol).toInt().coerceIn(0, maxVol)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetStreamVol, 0)
            viewModel.setAudioBoostPercent(if (clamped == 0) 0 else 100)
        } else {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxVol, 0)
            viewModel.setAudioBoostPercent(clamped)
        }
    }

    private fun captureVideoScreenshot() {
        val playerView = currentPlayerView
        val videoSurface = playerView?.videoSurfaceView
        val width = (videoSurface?.width ?: window.decorView.width).coerceAtLeast(1)
        val height = (videoSurface?.height ?: window.decorView.height).coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        when (videoSurface) {
            is SurfaceView -> {
                runCatching {
                    PixelCopy.request(
                        videoSurface,
                        bitmap,
                        { result ->
                            if (result == PixelCopy.SUCCESS) {
                                saveBitmapToPictures(bitmap)
                            } else {
                                copyFromWindow(bitmap)
                            }
                        },
                        Handler(Looper.getMainLooper())
                    )
                }.onFailure { copyFromWindow(bitmap) }
            }
            is TextureView -> {
                val frame = videoSurface.bitmap
                if (frame != null) {
                    saveBitmapToPictures(frame)
                } else {
                    copyFromWindow(bitmap)
                }
            }
            else -> copyFromWindow(bitmap)
        }
    }

    private fun copyFromWindow(bitmap: Bitmap) {
        runCatching {
            PixelCopy.request(
                window,
                bitmap,
                { result ->
                    if (result == PixelCopy.SUCCESS) {
                        saveBitmapToPictures(bitmap)
                    } else {
                        viewModel.showStatusBanner("Screenshot failed")
                    }
                },
                Handler(Looper.getMainLooper())
            )
        }.onFailure {
            viewModel.showStatusBanner("Screenshot failed")
        }
    }

    private fun saveBitmapToPictures(bitmap: Bitmap) {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "AuraPlay_$timestamp.png"

        val saved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/AuraPlay")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore image entry")
                contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                contentResolver.update(uri, values, null, null)
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "AuraPlay"
                )
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }
            true
        }.getOrDefault(false)

        viewModel.showStatusBanner(
            if (saved) "Screenshot saved to Pictures/AuraPlay" else "Could not save screenshot"
        )
    }

    companion object {
        const val EXTRA_PLAYLIST_URIS = "extra_playlist_uris"
        const val EXTRA_PLAYLIST_TITLES = "extra_playlist_titles"
        const val EXTRA_START_INDEX = "extra_start_index"

        fun createPlaylistIntent(
            context: Context,
            uris: List<Uri>,
            titles: List<String>,
            startIndex: Int
        ): Intent {
            return Intent(context, PlayerActivity::class.java).apply {
                putStringArrayListExtra(EXTRA_PLAYLIST_URIS, ArrayList(uris.map { it.toString() }))
                putStringArrayListExtra(EXTRA_PLAYLIST_TITLES, ArrayList(titles))
                putExtra(EXTRA_START_INDEX, startIndex)
            }
        }
    }
}
