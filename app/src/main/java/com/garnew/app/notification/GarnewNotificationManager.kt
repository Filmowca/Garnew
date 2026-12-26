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
        const val CHANNEL_SPORT = "garnew_sport_gear"
        const val CHANNEL_SUPPLEMENTS = "garnew_supplements"
        const val CHANNEL_AI_REVIEWS = "garnew_ai_reviews"

        const val NOTIF_ID_MORNING = 1001
        const val NOTIF_ID_RADAR = 1002
        const val NOTIF_ID_FOLLOW_UP = 1003
        const val NOTIF_ID_POST_WORKOUT_RPE = 1004
        const val NOTIF_ID_GEAR_ALERT = 1005
        const val NOTIF_ID_SUPPLEMENT = 1006
        const val NOTIF_ID_AI_REVIEW = 1007

        const val ACTION_RADAR_FEEL_OK = "com.garnew.app.action.RADAR_FEEL_OK"
        const val ACTION_RADAR_STRESS_FATIGUE = "com.garnew.app.action.RADAR_STRESS_FATIGUE"
        const val ACTION_RADAR_INFECTION = "com.garnew.app.action.RADAR_INFECTION_SYMPTOMS"
        const val ACTION_WORKOUT_RPE_EASY = "com.garnew.app.action.WORKOUT_RPE_EASY"
        const val ACTION_WORKOUT_RPE_MODERATE = "com.garnew.app.action.WORKOUT_RPE_MODERATE"
        const val ACTION_WORKOUT_RPE_HARD = "com.garnew.app.action.WORKOUT_RPE_HARD"
        const val ACTION_SUPP_TAKEN = "com.garnew.app.action.SUPP_TAKEN"
        const val EXTRA_ACTIVITY_ID = "extra_activity_id"
        const val EXTRA_SUPPLEMENT_ID = "extra_supplement_id"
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

        val sportChannel = NotificationChannel(
            CHANNEL_SPORT,
            text.string(R.string.notif_channel_sport_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = text.string(R.string.notif_channel_sport_desc)
        }

        val suppChannel = NotificationChannel(
            CHANNEL_SUPPLEMENTS,
            text.string(R.string.notif_channel_supp_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = text.string(R.string.notif_channel_supp_desc)
        }

        val aiChannel = NotificationChannel(
            CHANNEL_AI_REVIEWS,
            text.string(R.string.notif_channel_ai_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = text.string(R.string.notif_channel_ai_desc)
        }

        manager.createNotificationChannel(morningChannel)
        manager.createNotificationChannel(radarChannel)
        manager.createNotificationChannel(sportChannel)
        manager.createNotificationChannel(suppChannel)
        manager.createNotificationChannel(aiChannel)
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

    fun showPostWorkoutRpeNotification(activityId: String, activityName: String) {
        if (!canPostNotifications()) return
        val title = text.string(R.string.notif_rpe_title, activityName)
        val body = text.string(R.string.notif_rpe_body)

        fun rpeAction(action: String, labelRes: Int, reqCode: Int): NotificationCompat.Action {
            val intent = Intent(context, HealthRadarActionReceiver::class.java).apply {
                this.action = action
                putExtra(EXTRA_ACTIVITY_ID, activityId)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return NotificationCompat.Action.Builder(0, text.string(labelRes), pi).build()
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_SPORT)
            .setSmallIcon(R.drawable.ic_notification_garnew)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openAppPendingIntent(14))
            .setAutoCancel(true)
            .addAction(rpeAction(ACTION_WORKOUT_RPE_EASY, R.string.notif_rpe_easy, 301))
            .addAction(rpeAction(ACTION_WORKOUT_RPE_MODERATE, R.string.notif_rpe_moderate, 302))
            .addAction(rpeAction(ACTION_WORKOUT_RPE_HARD, R.string.notif_rpe_hard, 303))
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_POST_WORKOUT_RPE, notification)
    }

    fun showGearWearAlertNotification(gearName: String, totalKm: Int, maxKm: Int) {
        if (!canPostNotifications()) return
        val title = text.string(R.string.notif_gear_title, gearName)
        val body = text.string(R.string.notif_gear_body, totalKm, maxKm)
        val notification = NotificationCompat.Builder(context, CHANNEL_SPORT)
            .setSmallIcon(R.drawable.ic_notification_garnew)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openAppPendingIntent(15))
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_GEAR_ALERT, notification)
    }

    fun showSupplementReminderNotification(supplementId: String, name: String, dosage: String) {
        if (!canPostNotifications()) return
        val intent = Intent(context, HealthRadarActionReceiver::class.java).apply {
            action = ACTION_SUPP_TAKEN
            putExtra(EXTRA_SUPPLEMENT_ID, supplementId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            350 + (supplementId.hashCode() and 0xFF),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = if (dosage.isNotBlank()) "$name ($dosage)" else name
        val notification = NotificationCompat.Builder(context, CHANNEL_SUPPLEMENTS)
            .setSmallIcon(R.drawable.ic_notification_garnew)
            .setContentTitle("Garnew • ${text.string(R.string.supplements_title)}")
            .setContentText(body)
            .setContentIntent(openAppPendingIntent(16))
            .setAutoCancel(true)
            .addAction(NotificationCompat.Action.Builder(0, text.string(R.string.notif_supp_action_taken), pi).build())
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_SUPPLEMENT, notification)
    }

    fun showAiReviewNotification(title: String, body: String): Boolean {
        if (!canPostNotifications()) return false
        val notification = NotificationCompat.Builder(context, CHANNEL_AI_REVIEWS)
            .setSmallIcon(R.drawable.ic_notification_garnew)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openAppPendingIntent(17))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_AI_REVIEW, notification)
        return true
    }

    fun cancelSupplementNotification() {
        NotificationManagerCompat.from(context).cancel(NOTIF_ID_SUPPLEMENT)
    }

    fun cancelRpeNotification() {
        NotificationManagerCompat.from(context).cancel(NOTIF_ID_POST_WORKOUT_RPE)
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
