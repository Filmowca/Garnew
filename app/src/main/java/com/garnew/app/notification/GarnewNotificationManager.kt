package com.garnew.app.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.garnew.app.MainActivity
import com.garnew.app.R
import com.garnew.app.data.text.AndroidGarnewTextProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages notifications optimized for small Garmin watch screens (including Instinct 3)
 * with interactive quick-action buttons backed by [HealthRadarActionReceiver].
 */
@Singleton
class GarnewNotificationManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val text: AndroidGarnewTextProvider
) {

    companion object {
        const val CHANNEL_MORNING = "garnew_morning_summary"
        const val CHANNEL_RADAR = "garnew_health_radar"

        const val NOTIF_ID_MORNING = 1001
        const val NOTIF_ID_RADAR = 1002
        const val NOTIF_ID_FOLLOW_UP = 1003

        const val ACTION_RADAR_FEEL_OK = "com.garnew.app.action.RADAR_FEEL_OK"
        const val ACTION_RADAR_STRESS_FATIGUE = "com.garnew.app.action.RADAR_STRESS_FATIGUE"
        const val ACTION_RADAR_INFECTION = "com.garnew.app.action.RADAR_INFECTION_SYMPTOMS"
    }

    fun createChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val morningChannel = NotificationChannel(
            CHANNEL_MORNING,
            text.string(R.string.notif_channel_morning_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = text.string(R.string.notif_channel_morning_desc)
        }

        val radarChannel = NotificationChannel(
            CHANNEL_RADAR,
            text.string(R.string.notif_channel_radar_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = text.string(R.string.notif_channel_radar_desc)
        }

        manager.createNotificationChannel(morningChannel)
        manager.createNotificationChannel(radarChannel)
    }

    fun showMorningSummaryNotification(title: String, body: String) {
        if (!canPostNotifications()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_MORNING)
            .setSmallIcon(R.drawable.ic_notification_garnew)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openAppPendingIntent(10))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_MORNING, notification)
    }

    fun showHealthRadarAlertNotification(headline: String, body: String) {
        if (!canPostNotifications()) return

        val okAction = NotificationCompat.Action.Builder(
            0,
            text.string(R.string.notif_action_ok),
            radarActionPendingIntent(ACTION_RADAR_FEEL_OK, 201)
        ).build()

        val stressAction = NotificationCompat.Action.Builder(
            0,
            text.string(R.string.notif_action_stress),
            radarActionPendingIntent(ACTION_RADAR_STRESS_FATIGUE, 202)
        ).build()

        val infectionAction = NotificationCompat.Action.Builder(
            0,
            text.string(R.string.notif_action_infection),
            radarActionPendingIntent(ACTION_RADAR_INFECTION, 203)
        ).build()

        val notification = NotificationCompat.Builder(context, CHANNEL_RADAR)
            .setSmallIcon(R.drawable.ic_notification_garnew)
            .setContentTitle(headline)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openAppPendingIntent(11))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(okAction)
            .addAction(stressAction)
            .addAction(infectionAction)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_RADAR, notification)
    }

    fun showRecoveryFollowUpNotification() {
        if (!canPostNotifications()) return
        val title = text.string(R.string.notif_followup_title)
        val body = text.string(R.string.notif_followup_body)
        val notification = NotificationCompat.Builder(context, CHANNEL_RADAR)
            .setSmallIcon(R.drawable.ic_notification_garnew)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openAppPendingIntent(12))
            .setAutoCancel(true)
            .addAction(
                NotificationCompat.Action.Builder(
                    0,
                    text.string(R.string.notif_action_ok),
                    radarActionPendingIntent(ACTION_RADAR_FEEL_OK, 204)
                ).build()
            )
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_FOLLOW_UP, notification)
    }

    fun showTestNotification(title: String, body: String) {
        showMorningSummaryNotification(title, body)
    }

    fun cancelRadarNotifications() {
        NotificationManagerCompat.from(context).cancel(NOTIF_ID_RADAR)
        NotificationManagerCompat.from(context).cancel(NOTIF_ID_FOLLOW_UP)
    }

    private fun openAppPendingIntent(requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun radarActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, HealthRadarActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun canPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
