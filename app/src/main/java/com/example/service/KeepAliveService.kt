package com.example.service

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
import android.os.PowerManager
import com.example.MainActivity
import com.example.R
import com.example.car.CarCommand
import com.example.car.CarKeys

class KeepAliveService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                CarKeys.setKeepAliveActive(false)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PREV -> {
                CarKeys.dispatchExternalCommand(CarCommand.PREVIOUS)
                return START_STICKY
            }
            ACTION_NEXT -> {
                CarKeys.dispatchExternalCommand(CarCommand.NEXT)
                return START_STICKY
            }
            ACTION_PLAY_PAUSE -> {
                CarKeys.dispatchExternalCommand(CarCommand.SELECT)
                return START_STICKY
            }
        }

        val channelTitle = intent?.getStringExtra(EXTRA_TITLE) ?: "Lecture en cours"
        ensureNotificationChannel()
        CarKeys.setKeepAliveActive(isBgAudioActive)

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevPending = serviceActionPendingIntent(1, ACTION_PREV)
        val playPausePending = serviceActionPendingIntent(2, ACTION_PLAY_PAUSE)
        val nextPending = serviceActionPendingIntent(3, ACTION_NEXT)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        val notification: Notification? = runCatching {
            val style = Notification.MediaStyle()
                .setShowActionsInCompactView(0, 1, 2)
            CarKeys.sessionToken?.let { style.setMediaSession(it) }
            builder
                .setContentTitle(getString(R.string.iptv_app_name))
                .setContentText(channelTitle)
                .setSmallIcon(R.drawable.ic_stat_cartv)
                .setOngoing(true)
                .setContentIntent(pendingIntent)
                .addAction(
                    Notification.Action.Builder(
                        android.R.drawable.ic_media_previous,
                        getString(R.string.prev_channel),
                        prevPending
                    ).build()
                )
                .addAction(
                    Notification.Action.Builder(
                        android.R.drawable.ic_media_play,
                        "Lecture / Pause",
                        playPausePending
                    ).build()
                )
                .addAction(
                    Notification.Action.Builder(
                        android.R.drawable.ic_media_next,
                        getString(R.string.next_channel),
                        nextPending
                    ).build()
                )
                .setStyle(style)
                .build()
        }.getOrNull()

        if (notification == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        val started = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.isSuccess

        if (!started) {
            stopSelf()
            return START_NOT_STICKY
        }

        acquireWakeLock()
        return START_NOT_STICKY
    }

    private fun serviceActionPendingIntent(requestCode: Int, action: String): PendingIntent {
        val actionIntent = Intent(this, KeepAliveService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            actionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    override fun onDestroy() {
        CarKeys.setKeepAliveActive(false)
        releaseWakeLock()
        super.onDestroy()
    }

    private fun acquireWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) return
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "CarTV::MediaWakeLock")
                .apply {
                    setReferenceCounted(false)
                    acquire(4 * 60 * 60 * 1000L)
                }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "Lecture et enregistrement",
                        NotificationManager.IMPORTANCE_LOW
                    )
                )
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = "live_iptv_keepalive"
        private const val NOTIFICATION_ID = 2001
        private const val ACTION_STOP = "com.example.service.STOP"
        private const val ACTION_PREV = "com.example.service.PREV"
        private const val ACTION_NEXT = "com.example.service.NEXT"
        private const val ACTION_PLAY_PAUSE = "com.example.service.PLAY_PAUSE"
        private const val EXTRA_TITLE = "extra_title"

        @Volatile
        var isRecordingActive: Boolean = false
            private set

        @Volatile
        var isBgAudioActive: Boolean = false
            private set

        fun update(context: Context, isRecording: Boolean, isBgAudio: Boolean) {
            isRecordingActive = isRecording
            isBgAudioActive = isBgAudio
            CarKeys.setKeepAliveActive(isBgAudio)
            val app = context.applicationContext
            if (isRecording || isBgAudio) {
                val title = if (isRecording) {
                    "Enregistrement en cours"
                } else {
                    "Lecture audio en arrière-plan"
                }
                start(app, title)
            } else {
                stop(app)
            }
        }

        fun start(context: Context, title: String) {
            val intent = Intent(context, KeepAliveService::class.java).apply {
                putExtra(EXTRA_TITLE, title)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching { context.startForegroundService(intent) }
            } else {
                runCatching { context.startService(intent) }
            }
        }

        fun stop(context: Context) {
            isRecordingActive = false
            isBgAudioActive = false
            runCatching {
                context.stopService(Intent(context, KeepAliveService::class.java))
            }
        }
    }
}
