package com.garnew.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.garnew.app.R
import com.garnew.app.data.repository.GarnewRepository
import com.garnew.app.data.text.AndroidGarnewTextProvider
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.widget.GarnewGlanceWidget
import com.garnew.app.worker.WorkScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class HealthRadarActionReceiver : BroadcastReceiver() {

    @Inject lateinit var repository: GarnewRepository
    @Inject lateinit var notificationManager: GarnewNotificationManager
    @Inject lateinit var workScheduler: WorkScheduler
    @Inject lateinit var text: AndroidGarnewTextProvider

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    GarnewNotificationManager.ACTION_RADAR_FEEL_OK -> {
                        repository.logQuickRadarAction(
                            symptomOrHabitLabel = null,
                            activateRecoveryMode = false,
                            note = text.string(R.string.radar_note_feel_ok)
                        )
                        if (repository.getSnapshotPreferences().isRecoveryModeActive) {
                            repository.setRecoveryMode(active = false)
                            workScheduler.cancelRecoveryFollowUp()
                        }
                    }

                    GarnewNotificationManager.ACTION_RADAR_STRESS_FATIGUE -> {
                        repository.logQuickRadarAction(
                            symptomOrHabitLabel = CanonicalTags.SYM_STRESS_FATIGUE,
                            activateRecoveryMode = false,
                            note = text.string(R.string.radar_note_from_notif)
                        )
                    }

                    GarnewNotificationManager.ACTION_RADAR_INFECTION -> {
                        repository.logQuickRadarAction(
                            symptomOrHabitLabel = CanonicalTags.SYM_COLD,
                            activateRecoveryMode = true,
                            note = text.string(R.string.radar_note_recovery_notif)
                        )
                        workScheduler.scheduleRecoveryFollowUp48h()
                    }

                    GarnewNotificationManager.ACTION_WORKOUT_RPE_EASY,
                    GarnewNotificationManager.ACTION_WORKOUT_RPE_MODERATE,
                    GarnewNotificationManager.ACTION_WORKOUT_RPE_HARD -> {
                        val activityId = intent.getStringExtra(GarnewNotificationManager.EXTRA_ACTIVITY_ID)
                        if (!activityId.isNullOrBlank()) {
                            val (rpe, feeling) = when (action) {
                                GarnewNotificationManager.ACTION_WORKOUT_RPE_EASY -> 3 to 5
                                GarnewNotificationManager.ACTION_WORKOUT_RPE_MODERATE -> 6 to 4
                                else -> 9 to 2
                            }
                            repository.updateActivityRpe(activityId, rpe, feeling)
                        }
                        notificationManager.cancelRpeNotification()
                    }

                    GarnewNotificationManager.ACTION_SUPP_TAKEN -> {
                        val suppId = intent.getStringExtra(GarnewNotificationManager.EXTRA_SUPPLEMENT_ID)
                        if (!suppId.isNullOrBlank()) {
                            repository.toggleSupplementTaken(suppId, taken = true)
                        }
                        notificationManager.cancelSupplementNotification()
                    }
                }
                notificationManager.cancelRadarNotifications()
                GarnewGlanceWidget.refreshAll(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
