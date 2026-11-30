package com.rahul.auraplay.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.rahul.auraplay.AuraPlayApp
import com.rahul.auraplay.data.AuraThemeMode
import com.rahul.auraplay.player.AuraPlayerEngine
import com.rahul.auraplay.player.PlayerActivity
import com.rahul.auraplay.ui.theme.auraTokensFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(UnstableApi::class)
class PopupPlayerService : Service() {

    private lateinit var windowManager: WindowManager
    private var rootView: FrameLayout? = null
    private var playerView: PlayerView? = null
    private var controlsOverlay: FrameLayout? = null
    private var playPauseBtn: ImageButton? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val hideControlsRunnable = Runnable {
        controlsOverlay?.animate()?.alpha(0f)?.setDuration(180)?.withEndAction {
            controlsOverlay?.visibility = View.GONE
        }?.start()
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updatePlayPauseIcon(isPlaying)
            if (isPlaying && controlsOverlay?.visibility == View.VISIBLE) {
                scheduleControlsHide()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        startForegroundNotification()
        serviceScope.launch {
            val prefs = (application as AuraPlayApp).preferencesRepository.userPreferences.first()
            val primaryOverride = if (prefs.adaptGlowToPhoto) prefs.adaptedGlowPrimaryArgb else 0
            val secondaryOverride = if (prefs.adaptGlowToPhoto) prefs.adaptedGlowSecondaryArgb else 0
            buildAndAttachOverlay(prefs.themeMode, primaryOverride, secondaryOverride)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CLOSE) {
            closePopupAndPauseIfNeeded()
            return START_NOT_STICKY
        }
        val player = AuraPlayerEngine.getOrCreatePlayer(this)
        playerView?.player = player
        updatePlayPauseIcon(player.isPlaying)
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!AuraPlayerEngine.isBackgroundPlayActive()) {
            closePopupAndPauseIfNeeded()
        }
    }

    override fun onDestroy() {
        isRunning = false
        mainHandler.removeCallbacks(hideControlsRunnable)
        serviceScope.cancel()
        AuraPlayerEngine.playerFlow.value?.removeListener(playerListener)
        playerView?.player = null
        rootView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        rootView = null
        playerView = null
        controlsOverlay = null
        super.onDestroy()
    }

    private fun startForegroundNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "AuraPlay Floating Popup",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Floating popup video overlay"
        }
        manager.createNotificationChannel(channel)

        val expandIntent = Intent(this, PlayerActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val expandPending = PendingIntent.getActivity(
            this,
            2001,
            expandIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val closeIntent = Intent(this, PopupPlayerService::class.java).apply {
            action = ACTION_CLOSE
        }
        val closePending = PendingIntent.getService(
            this,
            2002,
            closeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("AuraPlay Popup View")
            .setContentText("Tap to expand back to full player")
            .setContentIntent(expandPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Close", closePending)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildAndAttachOverlay(
        themeMode: AuraThemeMode,
        adaptedPrimary: Int,
        adaptedSecondary: Int
    ) {
        if (rootView != null) return
        val tokens = auraTokensFor(themeMode, adaptedPrimary, adaptedSecondary)
        val density = resources.displayMetrics.density
        val screenWidth = resources.displayMetrics.widthPixels
        val screenHeight = resources.displayMetrics.heightPixels

        val initialWidth = (280 * density).toInt().coerceAtMost((screenWidth * 0.85f).toInt())
        val initialHeight = (initialWidth * 9f / 16f).toInt()
        val cornerPx = 18f * density
        val borderPx = (1.5f * density).toInt().coerceAtLeast(2)

        val params = WindowManager.LayoutParams(
            initialWidth,
            initialHeight,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (screenWidth - initialWidth) / 2
            y = (110 * density).toInt()
        }
        layoutParams = params

        val containerBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = cornerPx
            setColor(Color.BLACK)
            setStroke(borderPx, tokens.glowColor.toArgb())
        }

        val container = FrameLayout(this).apply {
            background = containerBg
            clipToOutline = true
            elevation = 16f * density
            setPadding(borderPx, borderPx, borderPx, borderPx)
        }

        val pView = (LayoutInflater.from(this).inflate(R.layout.aura_player_view, container, false) as PlayerView).apply {
            useController = false
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            subtitleView?.visibility = View.GONE
        }
        val player = AuraPlayerEngine.getOrCreatePlayer(this)
        pView.player = player
        player.addListener(playerListener)
        playerView = pView
        container.addView(
            pView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        // Compact translucent overlay controls
        val overlay = FrameLayout(this).apply {
            setBackgroundColor(Color.argb(128, 6, 8, 16))
            visibility = View.VISIBLE
        }
        controlsOverlay = overlay

        val iconTint = tokens.iconPrimary.toArgb()
        val accentTint = tokens.glowColor.toArgb()

        // Top Row: Expand (left) & Close X (right)
        val topBar = FrameLayout(this).apply {
            val pad = (6 * density).toInt()
            setPadding(pad, pad, pad, pad)
        }
        val expandBtn = createCircleButton(android.R.drawable.ic_menu_crop, "Expand", iconTint, density) {
            expandToFullPlayer()
        }
        val closeBtn = createCircleButton(android.R.drawable.ic_menu_close_clear_cancel, "Close", iconTint, density) {
            closePopupAndPauseIfNeeded()
        }
        topBar.addView(
            expandBtn,
            FrameLayout.LayoutParams((36 * density).toInt(), (36 * density).toInt(), Gravity.START or Gravity.TOP)
        )
        topBar.addView(
            closeBtn,
            FrameLayout.LayoutParams((36 * density).toInt(), (36 * density).toInt(), Gravity.END or Gravity.TOP)
        )
        overlay.addView(
            topBar,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP
            )
        )

        // Center Row: -10s | Play/Pause | +10s
        val centerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val rewindBtn = createCircleButton(android.R.drawable.ic_media_rew, "-10s", iconTint, density) {
            val p = AuraPlayerEngine.playerFlow.value ?: return@createCircleButton
            p.seekTo((p.currentPosition - 10_000L).coerceAtLeast(0L))
            scheduleControlsHide()
        }
        val playBtn = createCircleButton(
            if (player.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
            "Play or Pause",
            accentTint,
            density
        ) {
            val p = AuraPlayerEngine.playerFlow.value ?: return@createCircleButton
            if (p.isPlaying) p.pause() else p.play()
            scheduleControlsHide()
        }
        playPauseBtn = playBtn
        val forwardBtn = createCircleButton(android.R.drawable.ic_media_ff, "+10s", iconTint, density) {
            val p = AuraPlayerEngine.playerFlow.value ?: return@createCircleButton
            val dur = p.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
            p.seekTo((p.currentPosition + 10_000L).coerceAtMost(dur))
            scheduleControlsHide()
        }

        val btnSize = (40 * density).toInt()
        val playSize = (46 * density).toInt()
        val gap = (10 * density).toInt()
        centerRow.addView(rewindBtn, LinearLayout.LayoutParams(btnSize, btnSize))
        centerRow.addView(playBtn, LinearLayout.LayoutParams(playSize, playSize).apply {
            marginStart = gap
            marginEnd = gap
        })
        centerRow.addView(forwardBtn, LinearLayout.LayoutParams(btnSize, btnSize))

        overlay.addView(
            centerRow,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )

        // Bottom-Right Corner Resize Drag Handle
        val resizeHandle = View(this).apply {
            contentDescription = "Resize popup"
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(accentTint)
            }
        }
        val handleSize = (18 * density).toInt()
        val handleMargin = (8 * density).toInt()
        overlay.addView(
            resizeHandle,
            FrameLayout.LayoutParams(handleSize, handleSize, Gravity.BOTTOM or Gravity.END).apply {
                setMargins(0, 0, handleMargin, handleMargin)
            }
        )

        // Resize Drag Touch Listener
        var resizeStartX = 0f
        var startWidth = initialWidth
        resizeHandle.setOnTouchListener { _, event ->
            val lp = layoutParams ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    resizeStartX = event.rawX
                    startWidth = lp.width
                    mainHandler.removeCallbacks(hideControlsRunnable)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - resizeStartX).toInt()
                    val minW = (190 * density).toInt()
                    val maxW = (screenWidth * 0.96f).toInt()
                    val newW = (startWidth + dx).coerceIn(minW, maxW)
                    val newH = (newW * 9f / 16f).toInt().coerceIn((108 * density).toInt(), (screenHeight * 0.7f).toInt())
                    lp.width = newW
                    lp.height = newH
                    runCatching { windowManager.updateViewLayout(container, lp) }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    scheduleControlsHide()
                    true
                }
                else -> false
            }
        }

        container.addView(
            overlay,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        // Move Popup by dragging anywhere + tap to toggle compact controls
        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var moved = false

        container.setOnTouchListener { _, event ->
            val lp = layoutParams ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = lp.x
                    startY = lp.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downRawX).toInt()
                    val dy = (event.rawY - downRawY).toInt()
                    if (abs(dx) > 8 || abs(dy) > 8) moved = true
                    if (moved) {
                        lp.x = (startX + dx).coerceIn(0, (screenWidth - lp.width).coerceAtLeast(0))
                        lp.y = (startY + dy).coerceIn(0, (screenHeight - lp.height).coerceAtLeast(0))
                        runCatching { windowManager.updateViewLayout(container, lp) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        toggleControlsOverlay()
                    }
                    true
                }
                else -> false
            }
        }

        rootView = container
        runCatching { windowManager.addView(container, params) }
        scheduleControlsHide()
    }

    private fun createCircleButton(
        iconRes: Int,
        desc: String,
        tintColor: Int,
        density: Float,
        onClick: () -> Unit
    ): ImageButton {
        return ImageButton(this).apply {
            setImageResource(iconRes)
            contentDescription = desc
            setColorFilter(tintColor)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(150, 14, 18, 30))
                setStroke((1 * density).toInt().coerceAtLeast(1), Color.argb(90, 255, 255, 255))
            }
            setOnClickListener { onClick() }
        }
    }

    private fun toggleControlsOverlay() {
        val overlay = controlsOverlay ?: return
        if (overlay.visibility == View.VISIBLE) {
            mainHandler.removeCallbacks(hideControlsRunnable)
            overlay.animate().alpha(0f).setDuration(150).withEndAction {
                overlay.visibility = View.GONE
            }.start()
        } else {
            overlay.alpha = 0f
            overlay.visibility = View.VISIBLE
            overlay.animate().alpha(1f).setDuration(150).start()
            scheduleControlsHide()
        }
    }

    private fun scheduleControlsHide() {
        mainHandler.removeCallbacks(hideControlsRunnable)
        if (AuraPlayerEngine.playerFlow.value?.isPlaying == true) {
            mainHandler.postDelayed(hideControlsRunnable, 3_000L)
        }
    }

    private fun updatePlayPauseIcon(isPlaying: Boolean) {
        playPauseBtn?.setImageResource(
            if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        )
    }

    private fun expandToFullPlayer() {
        val intent = Intent(this, PlayerActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun closePopupAndPauseIfNeeded() {
        if (!AuraPlayerEngine.isBackgroundPlayActive()) {
            AuraPlayerEngine.playerFlow.value?.pause()
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        private const val CHANNEL_ID = "auraplay_popup_channel"
        private const val NOTIFICATION_ID = 2042
        const val ACTION_CLOSE = "com.rahul.auraplay.action.CLOSE_POPUP"

        @Volatile
        var isRunning: Boolean = false
            private set
    }
}
