package com.termicast.app.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media.app.NotificationCompat.MediaStyle
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.termicast.app.AppGraph
import com.termicast.app.MainActivity
import com.termicast.app.R
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat

class PlaybackService : Service() {

    companion object {
        const val CHANNEL_ID = "termicast_playback"
        const val NOTIFICATION_ID = 4101
        const val ACTION_PLAY_PAUSE = "com.termicast.app.PLAY_PAUSE"
        const val ACTION_NEXT = "com.termicast.app.NEXT"
        const val ACTION_PREVIOUS = "com.termicast.app.PREVIOUS"
        const val ACTION_STOP = "com.termicast.app.STOP"

        fun start(context: Context) {
            runCatching {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, PlaybackService::class.java)
                )
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, PlaybackService::class.java))
            }
        }
    }

    private lateinit var player: ExoPlayer
    private lateinit var session: MediaSessionCompat

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) = updateNotification()

        override fun onPlaybackStateChanged(playbackState: Int) = updateNotification()

        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
            updateNotification()
        }
    }

    private val callback = object : MediaSessionCompat.Callback() {
        override fun onPlay() {
            if (::player.isInitialized) player.play()
        }

        override fun onPause() {
            if (::player.isInitialized) player.pause()
        }

        override fun onSkipToNext() {
            AppGraph.player.next()
        }

        override fun onSkipToPrevious() {
            AppGraph.player.previous()
        }

        override fun onSeekTo(pos: Long) {
            AppGraph.player.seekTo(pos)
        }

        override fun onStop() {
            if (::player.isInitialized) player.pause()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        player = AppGraph.player.player
        player.addListener(listener)
        session = MediaSessionCompat(this, "TermiCast").apply {
            setCallback(callback)
            isActive = true
        }
        updateNotification()
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> AppGraph.player.togglePlayPause()
            ACTION_NEXT -> AppGraph.player.next()
            ACTION_PREVIOUS -> AppGraph.player.previous()
            ACTION_STOP -> {
                AppGraph.player.pause()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }
        updateNotification()
        return START_STICKY
    }

    override fun onDestroy() {
        if (::player.isInitialized) player.removeListener(listener)
        if (::session.isInitialized) session.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_playback),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "TermiCast playback controls"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val state = AppGraph.player.state.value
        val title = state.current?.title ?: "TermiCast"
        val text = when {
            state.error != null -> "Playback error"
            state.isBuffering -> "Buffering..."
            state.isPlaying -> "Playing"
            else -> "Paused"
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val playPauseAction = if (state.isPlaying) {
            NotificationCompat.Action(
                android.R.drawable.ic_media_pause,
                "Pause",
                servicePendingIntent(ACTION_PLAY_PAUSE, 1)
            )
        } else {
            NotificationCompat.Action(
                android.R.drawable.ic_media_play,
                "Play",
                servicePendingIntent(ACTION_PLAY_PAUSE, 1)
            )
        }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_play)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(state.isPlaying)
            .setDeleteIntent(servicePendingIntent(ACTION_STOP, 4))
            .addAction(
                NotificationCompat.Action(
                    android.R.drawable.ic_media_previous,
                    "Previous",
                    servicePendingIntent(ACTION_PREVIOUS, 2)
                )
            )
            .addAction(playPauseAction)
            .addAction(
                NotificationCompat.Action(
                    android.R.drawable.ic_media_next,
                    "Next",
                    servicePendingIntent(ACTION_NEXT, 3)
                )
            )
            .addAction(
                NotificationCompat.Action(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Stop",
                    servicePendingIntent(ACTION_STOP, 4)
                )
            )
            .setStyle(
                MediaStyle()
                    .setMediaSession(session.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
        if (state.durationMs > 0L) {
            builder.setProgress(
                (state.durationMs / 1000L).toInt(),
                (state.positionMs / 1000L).toInt(),
                false
            )
        }
        return builder.build()
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        return PendingIntent.getService(
            this,
            requestCode,
            Intent(this, PlaybackService::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun updateNotification() {
        if (!::session.isInitialized) return
        val state = AppGraph.player.state.value
        session.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, state.current?.title ?: "TermiCast")
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, state.durationMs)
                .build()
        )
        session.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or
                        PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_PLAY_PAUSE or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                        PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackStateCompat.ACTION_SEEK_TO or
                        PlaybackStateCompat.ACTION_STOP
                )
                .setState(
                    if (state.isPlaying) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED,
                    state.positionMs,
                    state.speed
                )
                .build()
        )
        runCatching {
            androidx.core.app.NotificationManagerCompat.from(this)
                .notify(NOTIFICATION_ID, buildNotification())
        }
    }
}
