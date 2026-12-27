package com.rahmanyazgan.pyvakitci.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.rahmanyazgan.pyvakitci.data.local.PreferencesManager

class EzanPlaybackService : Service() {

    private var audioPlayer: AudioPlayerManager? = null
    private var wakeLock: PowerManager.WakeLock? = null

    companion object {
        const val ACTION_PLAY_EZAN = "com.rahmanyazgan.pyvakitci.ACTION_PLAY_EZAN"
        const val ACTION_PLAY_WARNING = "com.rahmanyazgan.pyvakitci.ACTION_PLAY_WARNING"
        const val ACTION_STOP = "com.rahmanyazgan.pyvakitci.ACTION_STOP_PLAYBACK"

        private const val EXTRA_PRAYER_NAME = "PRAYER_NAME"
        private const val EXTRA_PRAYER_TIME = "PRAYER_TIME"
        private const val EXTRA_LOCATION_TEXT = "LOCATION_TEXT"
        private const val EXTRA_MINUTES_LEFT = "MINUTES_LEFT"

        fun startEzan(context: Context, prayerName: String, prayerTime: String, locationText: String) {
            val intent = Intent(context, EzanPlaybackService::class.java).apply {
                action = ACTION_PLAY_EZAN
                putExtra(EXTRA_PRAYER_NAME, prayerName)
                putExtra(EXTRA_PRAYER_TIME, prayerTime)
                putExtra(EXTRA_LOCATION_TEXT, locationText)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {}
        }

        fun startWarning(context: Context, prayerName: String, minutesLeft: Int) {
            val intent = Intent(context, EzanPlaybackService::class.java).apply {
                action = ACTION_PLAY_WARNING
                putExtra(EXTRA_PRAYER_NAME, prayerName)
                putExtra(EXTRA_MINUTES_LEFT, minutesLeft)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {}
        }

        fun stop(context: Context) {
            AudioPlayerManager.stopActiveSound()
            PrayerNotificationHelper(context).cancelAll()
            try {
                context.stopService(Intent(context, EzanPlaybackService::class.java))
            } catch (_: Exception) {}
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_STOP || action == null) {
            stopPlaybackAndSelf()
            return START_NOT_STICKY
        }

        val notifHelper = PrayerNotificationHelper(this)
        val prefs = PreferencesManager(this)
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }

        when (action) {
            ACTION_PLAY_EZAN -> {
                val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Vakit"
                val prayerTime = intent.getStringExtra(EXTRA_PRAYER_TIME) ?: ""
                val locationText = intent.getStringExtra(EXTRA_LOCATION_TEXT) ?: ""

                val notification = notifHelper.buildPrayerNotification(prayerName, prayerTime, locationText)
                ServiceCompat.startForeground(this, PrayerNotificationHelper.NOTIFICATION_ID_PRAYER, notification, fgsType)

                val prayerKey = prefs.normalizePrayerKey(prayerName)
                val prayerTag = "ezan_$prayerKey"
                if (AudioPlayerManager.isAnyAudioPlaying() &&
                    (AudioPlayerManager.currentPlayingTag == prayerTag || AudioPlayerManager.currentPlayingTag == "ezan_duasi")
                ) {
                    return START_NOT_STICKY
                }

                acquireWakeLock(10 * 60 * 1000L)
                val player = AudioPlayerManager(applicationContext).also { audioPlayer = it }
                player.onCompletionListener = {
                    if (prefs.isPrayerSoundEnabled("dua")) {
                        player.onCompletionListener = { stopPlaybackAndSelf() }
                        player.playAudio(prefs.getPrayerSound("dua"), tag = "ezan_duasi")
                    } else {
                        stopPlaybackAndSelf()
                    }
                }
                player.playAudio(prefs.getPrayerSound(prayerKey), tag = prayerTag)
            }

            ACTION_PLAY_WARNING -> {
                val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Vakit"
                val minutesLeft = intent.getIntExtra(EXTRA_MINUTES_LEFT, prefs.warningMinutes)
                val warnTag = "uyari_$prayerName"

                if (AudioPlayerManager.isEzanPlaying) {
                    return START_NOT_STICKY
                }

                val notification = notifHelper.buildWarningNotification(prayerName, minutesLeft)
                ServiceCompat.startForeground(this, PrayerNotificationHelper.NOTIFICATION_ID_WARNING, notification, fgsType)

                if (AudioPlayerManager.isAnyAudioPlaying() && AudioPlayerManager.currentPlayingTag == warnTag) {
                    return START_NOT_STICKY
                }

                acquireWakeLock(2 * 60 * 1000L)

                val player = AudioPlayerManager(applicationContext).also { audioPlayer = it }
                player.onCompletionListener = { stopPlaybackAndSelf() }
                player.playAudio(prefs.getPrayerSound("uyari"), tag = warnTag)
            }
        }

        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep ezan playback running even if the user swipes the app away from Recents;
        // ezan can only be silenced from the notification or when it finishes naturally.
    }

    override fun onDestroy() {
        releaseWakeLock()
        audioPlayer?.stopSound()
        audioPlayer = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun acquireWakeLock(timeoutMs: Long) {
        try {
            releaseWakeLock()
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PyVakitci::EzanPlaybackWakeLock").apply {
                setReferenceCounted(false)
                acquire(timeoutMs)
            }
        } catch (_: Exception) {}
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {}
        wakeLock = null
    }

    private fun stopPlaybackAndSelf() {
        AudioPlayerManager.stopActiveSound()
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        PrayerNotificationHelper(this).cancelAll()
        stopSelf()
    }
}
