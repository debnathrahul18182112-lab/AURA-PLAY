package com.rahul.auraplay.service

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.rahul.auraplay.player.AuraPlayerEngine
import com.rahul.auraplay.player.PlayerActivity

@OptIn(UnstableApi::class)
class AuraPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val player = AuraPlayerEngine.getOrCreatePlayer(this)

        val sessionActivityIntent = Intent(this, PlayerActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            1001,
            sessionActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(pendingIntent)
            .build()
            .also { AuraPlayerEngine.attachMediaSession(it) }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || !AuraPlayerEngine.isBackgroundPlayActive()) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        AuraPlayerEngine.attachMediaSession(null)
        mediaSession?.release()
        mediaSession = null
        if (!AuraPlayerEngine.isBackgroundPlayActive()) {
            AuraPlayerEngine.releaseCompletely()
        }
        super.onDestroy()
    }
}
