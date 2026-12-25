package com.happypuppy.simplebreathe.core.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.happypuppy.simplebreathe.MainActivity
import com.happypuppy.simplebreathe.R
import org.koin.android.ext.android.inject

class AndroidPlaybackSessionController(
    private val appContext: Context,
) : PlaybackSessionController {
    override fun startOrUpdate(title: String, isPaused: Boolean) {
        BreathingPlaybackService.startOrUpdate(
            context = appContext,
            title = title,
            isPaused = isPaused,
        )
    }

    override fun stop() {
        BreathingPlaybackService.stop(appContext)
    }
}

class BreathingPlaybackService : MediaSessionService() {

    private val ambientSoundPlayer: AndroidAmbientSoundPlayer by inject()
    private val serviceBridge: BreathingServiceBridge by inject()

    private var mediaSession: MediaSession? = null
    private var currentTitle: String = "Simple Breathe"
    private var currentPaused: Boolean = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val player = ambientSoundPlayer.getOrCreatePlayer()
        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_START_OR_UPDATE -> {
                currentTitle = intent.getStringExtra(EXTRA_TITLE) ?: getString(R.string.app_name)
                currentPaused = intent.getBooleanExtra(EXTRA_PAUSED, false)
                promoteForeground(buildNotification(currentTitle, currentPaused))
            }

            ACTION_TOGGLE_PAUSE -> {
                serviceBridge.onTogglePause?.invoke()
            }

            ACTION_STOP -> {
                serviceBridge.onStopSession?.invoke()
                stopForegroundCompat()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        serviceBridge.onStopSession?.invoke()
        stopForegroundCompat()
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        stopForegroundCompat()
        super.onDestroy()
    }

    private fun promoteForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun buildNotification(title: String, isPaused: Boolean): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val toggleIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, BreathingPlaybackService::class.java).setAction(ACTION_TOGGLE_PAUSE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, BreathingPlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val toggleLabel = if (isPaused) "Resume" else "Pause"
        val statusText = if (isPaused) "Session paused" else "Breathing session active"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(statusText)
            .setContentIntent(openAppIntent)
            .setOngoing(!isPaused)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, toggleLabel, toggleIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Breathing Session Playback",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Controls for active guided breathing sessions"
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "breathing_session_channel"
        private const val NOTIFICATION_ID = 4101
        private const val ACTION_START_OR_UPDATE = "com.happypuppy.simplebreathe.action.START_OR_UPDATE"
        private const val ACTION_TOGGLE_PAUSE = "com.happypuppy.simplebreathe.action.TOGGLE_PAUSE"
        private const val ACTION_STOP = "com.happypuppy.simplebreathe.action.STOP"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_PAUSED = "extra_paused"

        fun startOrUpdate(context: Context, title: String, isPaused: Boolean) {
            val intent = Intent(context, BreathingPlaybackService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_PAUSED, isPaused)
            }
            try {
                ContextCompat.startForegroundService(context.applicationContext, intent)
            } catch (_: IllegalStateException) {
                // App may be background-restricted when starting FGS; ignore safely.
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, BreathingPlaybackService::class.java).apply {
                action = ACTION_STOP
            }
            context.applicationContext.stopService(intent)
        }
    }
}
