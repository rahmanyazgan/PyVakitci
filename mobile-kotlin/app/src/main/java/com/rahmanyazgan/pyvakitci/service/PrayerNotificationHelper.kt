package com.rahmanyazgan.pyvakitci.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.rahmanyazgan.pyvakitci.MainActivity
import com.rahmanyazgan.pyvakitci.R
import com.rahmanyazgan.pyvakitci.util.L10n

class PrayerNotificationHelper(private val context: Context) {
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        const val CHANNEL_ID_PRAYER = "channel_prayer_times"
        const val NOTIFICATION_ID_PRAYER = 1001
        const val NOTIFICATION_ID_WARNING = 1002
    }

    init {
        L10n.init(context)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID_PRAYER,
                L10n.t("n_channel"),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = L10n.t("n_channel_desc")
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun contentPendingIntent(requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun stopPendingIntent(requestCode: Int): PendingIntent {
        val stopIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_STOP_AUDIO
        }
        return PendingIntent.getBroadcast(
            context, requestCode, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildPrayerNotification(prayerName: String, time: String, locationText: String): Notification =
        NotificationCompat.Builder(context, CHANNEL_ID_PRAYER)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(L10n.f("n_prayer_title", L10n.prayerName(prayerName)))
            .setContentText(L10n.f("n_prayer_text", locationText, time))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(contentPendingIntent(0))
            .addAction(android.R.drawable.ic_media_pause, L10n.t("n_stop_ezan"), stopPendingIntent(999))
            .build()

    fun buildWarningNotification(prayerName: String, minutesLeft: Int): Notification =
        NotificationCompat.Builder(context, CHANNEL_ID_PRAYER)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(L10n.t("n_warn_title"))
            .setContentText(L10n.f("n_warn_text", L10n.prayerName(prayerName), minutesLeft))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(contentPendingIntent(1))
            .addAction(android.R.drawable.ic_media_pause, L10n.t("n_stop"), stopPendingIntent(998))
            .build()

    fun showPrayerNotification(prayerName: String, time: String, locationText: String) {
        notificationManager.notify(
            NOTIFICATION_ID_PRAYER,
            buildPrayerNotification(prayerName, time, locationText)
        )
    }

    fun showWarningNotification(prayerName: String, minutesLeft: Int) {
        notificationManager.notify(
            NOTIFICATION_ID_WARNING,
            buildWarningNotification(prayerName, minutesLeft)
        )
    }

    fun cancelAll() {
        notificationManager.cancel(NOTIFICATION_ID_PRAYER)
        notificationManager.cancel(NOTIFICATION_ID_WARNING)
    }
}
