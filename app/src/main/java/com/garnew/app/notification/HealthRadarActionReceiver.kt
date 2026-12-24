package com.garnew.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.garnew.app.data.repository.GarnewRepository
import com.garnew.app.widget.GarnewGlanceWidget
import com.garnew.app.worker.WorkScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Obsługuje kliknięcia przycisków akcji na powiadomieniu Radaru Zdrowia
 * (zarówno na ekranie telefonu, jak i bezpośrednio z zegarka Garmin).
 */
@AndroidEntryPoint
class HealthRadarActionReceiver : BroadcastReceiver() {

    @Inject lateinit var repository: GarnewRepository
    @Inject lateinit var notificationManager: GarnewNotificationManager
    @Inject lateinit var workScheduler: WorkScheduler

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
                            note = "Odpowiedź z powiadomienia: Czuję się OK"
                        )
                        // Jeśli aktywny był Tryb Regeneracji i kliknięto po 48h "Czuję się OK", wyłączamy go
                        if (repository.getSnapshotPreferences().isRecoveryModeActive) {
                            repository.setRecoveryMode(active = false)
                            workScheduler.cancelRecoveryFollowUp()
                        }
                    }

                    GarnewNotificationManager.ACTION_RADAR_STRESS_FATIGUE -> {
                        repository.logQuickRadarAction(
                            symptomOrHabitLabel = "Stres / Przemęczenie",
                            activateRecoveryMode = false,
                            note = "Zapisano z powiadomienia Radaru Zdrowia"
                        )
                    }

                    GarnewNotificationManager.ACTION_RADAR_INFECTION -> {
                        repository.logQuickRadarAction(
                            symptomOrHabitLabel = "Katar / infekcja",
                            activateRecoveryMode = true,
                            note = "Tryb Regeneracji włączony z powiadomienia Radaru Zdrowia"
                        )
                        workScheduler.scheduleRecoveryFollowUp48h()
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
