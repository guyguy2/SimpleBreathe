package com.happypuppy.simplebreathe.core.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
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

class BreathingPlaybackService : Service() {

    private val serviceBridge: BreathingServiceBridge by inject()

    private var isInForeground: Boolean = false
    private var currentTitle: String = "Simple Breathe"
    private var currentPaused: Boolean = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_OR_UPDATE -> {
                currentTitle = intent.getStringExtra(EXTRA_TITLE) ?: getString(R.string.app_name)
                currentPaused = intent.getBooleanExtra(EXTRA_PAUSED, false)
                promoteForeground(buildNotification(currentTitle, currentPaused))
            }

            ACTION_TOGGLE_PAUSE -> {
                if (!isInForeground) {
                    promoteForeground(buildNotification(currentTitle, currentPaused))
                }
                serviceBridge.onTogglePause?.invoke()
            }

            ACTION_STOP, null -> {
                if (!isInForeground) {
                    promoteForeground(buildNotification(currentTitle, currentPaused))
                }
                val fromNotification = intent?.action == ACTION_STOP &&
                    intent.getBooleanExtra(EXTRA_FROM_NOTIFICATION, true)
                isServiceActiveOrStarting = false
                if (fromNotification) {
                    serviceBridge.onStopSession?.invoke()
                }
                stopForegroundCompat()
                isInForeground = false
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        isServiceActiveOrStarting = false
        serviceBridge.onStopSession?.invoke()
        stopForegroundCompat()
        isInForeground = false
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        isInForeground = false
        isServiceActiveOrStarting = false
        stopForegroundCompat()
        super.onDestroy()
    }

    private fun promoteForeground(notification: Notification): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            isInForeground = true
            true
        } catch (_: IllegalStateException) {
            // Includes ForegroundServiceStartNotAllowedException on API 31+.
            isInForeground = false
            isServiceActiveOrStarting = false
            stopSelf()
            false
        } catch (_: SecurityException) {
            isInForeground = false
            isServiceActiveOrStarting = false
            stopSelf()
            false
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
            Intent(this, BreathingPlaybackService::class.java)
                .setAction(ACTION_STOP)
                .putExtra(EXTRA_FROM_NOTIFICATION, true),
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
        private const val EXTRA_FROM_NOTIFICATION = "extra_from_notification"

        @Volatile
        private var isServiceActiveOrStarting: Boolean = false

        fun startOrUpdate(context: Context, title: String, isPaused: Boolean) {
            val intent = Intent(context, BreathingPlaybackService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_PAUSED, isPaused)
            }
            isServiceActiveOrStarting = true
            try {
                ContextCompat.startForegroundService(context.applicationContext, intent)
            } catch (_: IllegalStateException) {
                isServiceActiveOrStarting = false
            } catch (_: SecurityException) {
                isServiceActiveOrStarting = false
            }
        }

        fun stop(context: Context) {
            if (!isServiceActiveOrStarting) return
            isServiceActiveOrStarting = false
            val appContext = context.applicationContext
            val stopIntent = Intent(appContext, BreathingPlaybackService::class.java).apply {
                action = ACTION_STOP
                putExtra(EXTRA_FROM_NOTIFICATION, false)
            }
            try {
                appContext.startService(stopIntent)
            } catch (_: IllegalStateException) {
                appContext.stopService(stopIntent)
            }
        }
    }
}
