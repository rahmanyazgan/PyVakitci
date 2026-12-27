package com.rahmanyazgan.pyvakitci.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.rahmanyazgan.pyvakitci.data.local.PreferencesManager
import com.rahmanyazgan.pyvakitci.util.TimeUtil
import com.rahmanyazgan.pyvakitci.widget.PrayerWidgetProvider

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_STOP_AUDIO = "com.rahmanyazgan.pyvakitci.ACTION_STOP_AUDIO"

        fun triggerVibration(context: Context, isWarning: Boolean) {
            try {
                val pattern = if (isWarning) {
                    longArrayOf(0, 150, 100, 150)
                } else {
                    longArrayOf(0, 400, 200, 400, 200, 600)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    vm?.defaultVibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        v?.vibrate(VibrationEffect.createWaveform(pattern, -1))
                    } else {
                        @Suppress("DEPRECATION")
                        v?.vibrate(pattern, -1)
                    }
                }
            } catch (_: Exception) {}
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_STOP_AUDIO) {
            EzanPlaybackService.stop(context)
            return
        }

        val prayerName = intent.getStringExtra("PRAYER_NAME") ?: "Vakit"
        val prayerTime = intent.getStringExtra("PRAYER_TIME") ?: ""
        val isWarning = intent.getBooleanExtra("IS_WARNING", false)
        val prefs = PreferencesManager(context)

        PrayerWidgetProvider.updateAllWidgets(context)

        if (prefs.isVibrationEnabled) {
            triggerVibration(context, isWarning)
        }

        if (isWarning) {
            val triggerKey = "${TimeUtil.getTodayString()}_${prayerTime}_warn_$prayerName"
            if (prefs.isWarningSoundEnabled &&
                AudioPlayerManager.lastTriggeredKey != triggerKey &&
                !AudioPlayerManager.isEzanPlaying
            ) {
                AudioPlayerManager.lastTriggeredKey = triggerKey
                EzanPlaybackService.startWarning(context, prayerName, prefs.warningMinutes)
            }
        } else {
            val prayerKey = prefs.normalizePrayerKey(prayerName)
            val triggerKey = "${TimeUtil.getTodayString()}_${prayerTime}_$prayerName"
            if (prefs.isPrayerSoundEnabled(prayerKey) && AudioPlayerManager.lastTriggeredKey != triggerKey) {
                AudioPlayerManager.lastTriggeredKey = triggerKey
                val loc = prefs.location
                EzanPlaybackService.startEzan(context, prayerName, prayerTime, "${loc.cityName} / ${loc.districtName}")
            }
        }

        try {
            BootReceiver.schedulePrayerAlarms(context)
        } catch (_: Exception) {}
    }
}
