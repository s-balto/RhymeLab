package com.rhymelab

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder

class MetronomeService : Service() {
    private var metronome: Metronome? = null
    private var bpm = 90
    private var beats = 4
    private var division = 1

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "RhymeLab Metronome", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Playback controls for the RhymeLab metronome"
                    setShowBadge(false)
                }
            )
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                readSettings(intent)
                startForeground(NOTIFICATION_ID, notification(true))
                val engine = metronome ?: Metronome().also { metronome = it }
                engine.bpm = bpm
                engine.beats = beats
                engine.division = division
                if (!engine.active()) engine.start()
                isRunning = true
                updateNotification(true)
            }
            ACTION_UPDATE -> {
                readSettings(intent)
                metronome?.let {
                    it.bpm = bpm
                    it.beats = beats
                    it.division = division
                }
            }
            ACTION_STOP -> {
                metronome?.stop()
                isRunning = false
                updateNotification(false)
            }
            ACTION_RESUME -> {
                val engine = metronome ?: Metronome().also { metronome = it }
                engine.bpm = bpm
                engine.beats = beats
                engine.division = division
                if (!engine.active()) engine.start()
                isRunning = true
                updateNotification(true)
            }
            ACTION_SHUTDOWN -> {
                stopPlayback()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }
        return START_NOT_STICKY
    }

    private fun readSettings(intent: Intent) {
        bpm = intent.getIntExtra(EXTRA_BPM, bpm).coerceIn(40, 240)
        beats = intent.getIntExtra(EXTRA_BEATS, beats).coerceIn(1, 12)
        division = intent.getIntExtra(EXTRA_DIVISION, division).coerceIn(1, 4)
    }

    private fun stopPlayback() {
        metronome?.stop()
        metronome = null
        isRunning = false
    }

    private fun updateNotification(playing: Boolean) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, notification(playing))
    }

    private fun notification(playing: Boolean): Notification {
        val openApp = PendingIntent.getActivity(
            this, 10,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val toggleIntent = Intent(this, MetronomeService::class.java).apply {
            action = if (playing) ACTION_STOP else ACTION_RESUME
        }
        val toggle = PendingIntent.getService(
            this, 11, toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val shutdown = PendingIntent.getService(
            this, 12,
            Intent(this, MetronomeService::class.java).setAction(ACTION_SHUTDOWN),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, CHANNEL_ID)
        } else Notification.Builder(this)
        return builder
            .setSmallIcon(if (playing) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause)
            .setContentTitle("RhymeLab · $bpm BPM")
            .setContentText(if (playing) "Метроном работает" else "Метроном остановлен")
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (playing) "Остановить" else "Продолжить",
                toggle
            )
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Выключить", shutdown)
            .build()
    }

    override fun onDestroy() {
        stopPlayback()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.rhymelab.metronome.START"
        const val ACTION_UPDATE = "com.rhymelab.metronome.UPDATE"
        const val ACTION_STOP = "com.rhymelab.metronome.STOP"
        const val ACTION_RESUME = "com.rhymelab.metronome.RESUME"
        const val ACTION_SHUTDOWN = "com.rhymelab.metronome.SHUTDOWN"
        const val EXTRA_BPM = "bpm"
        const val EXTRA_BEATS = "beats"
        const val EXTRA_DIVISION = "division"
        const val CHANNEL_ID = "rhymelab_metronome"
        const val NOTIFICATION_ID = 4217
        @Volatile var isRunning = false
            private set
    }
}
