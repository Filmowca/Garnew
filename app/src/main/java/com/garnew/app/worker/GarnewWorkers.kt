package com.garnew.app.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.garnew.app.R
import com.garnew.app.data.repository.GarnewRepository
import com.garnew.app.data.text.AndroidGarnewTextProvider
import com.garnew.app.domain.engine.BaselineEngine
import com.garnew.app.domain.engine.FitnessAgeEngine
import com.garnew.app.domain.engine.HealthRadarEngine
import com.garnew.app.domain.engine.InsightsTranslatorEngine
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.domain.engine.TrainingLoadEngine
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.notification.GarnewNotificationManager
import com.garnew.app.widget.GarnewGlanceWidget
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@HiltWorker
class GarminSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: GarnewRepository,
    private val baselineEngine: BaselineEngine,
    private val healthRadarEngine: HealthRadarEngine,
    private val notificationManager: GarnewNotificationManager,
    private val text: AndroidGarnewTextProvider
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        repository.ensureInitialized()
        val syncResult = repository.syncNow(days = 45)
        val prefs = repository.getSnapshotPreferences()

        if (prefs.healthRadarAlertsEnabled) {
            val metrics = repository.getSnapshotDailyMetrics()
            val sickDates = repository.getSnapshotJournalEntries()
                .filter { it.isSickDay }
                .map { it.date }
                .toSet()
            val baseline = baselineEngine.compute(metrics, sickDates)
            if (baseline != null) {
                val radar = healthRadarEngine.evaluate(baseline, prefs.isRecoveryModeActive)
                if (radar.level == HealthRadarLevel.ALERT && !prefs.isRecoveryModeActive) {
                    notificationManager.showHealthRadarAlertNotification(
                        headline = text.string(R.string.notif_radar_alert_headline),
                        body = radar.summary
                    )
                }
            }
        }

        GarnewGlanceWidget.refreshAll(applicationContext)
        return if (syncResult.success) Result.success() else Result.retry()
    }
}

@HiltWorker
class MorningSummaryWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: GarnewRepository,
    private val baselineEngine: BaselineEngine,
    private val readinessEngine: ReadinessEngine,
    private val fitnessAgeEngine: FitnessAgeEngine,
    private val healthRadarEngine: HealthRadarEngine,
    private val insightsTranslatorEngine: InsightsTranslatorEngine,
    private val trainingLoadEngine: TrainingLoadEngine,
    private val notificationManager: GarnewNotificationManager
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = repository.getSnapshotPreferences()
        if (!prefs.morningSummaryEnabled) return Result.success()

        repository.ensureInitialized()
        val metrics = repository.getSnapshotDailyMetrics()
        val sickDates = repository.getSnapshotJournalEntries()
            .filter { it.isSickDay }
            .map { it.date }
            .toSet()

        val baseline = baselineEngine.compute(metrics, sickDates) ?: return Result.success()
        val radar = healthRadarEngine.evaluate(baseline, prefs.isRecoveryModeActive)
        val readiness = readinessEngine.compute(
            metrics = metrics,
            baseline = baseline,
            profile = prefs.profile,
            radarLevel = radar.level,
            isRecoveryModeActive = prefs.isRecoveryModeActive
        )
        val fitnessAge = fitnessAgeEngine.compute(metrics, sickDates, prefs.profile)
        val activities = repository.getSnapshotActivities()
        val load = trainingLoadEngine.analyze(
            activities = activities,
            dailyMetrics = metrics,
            baseline = baseline,
            readiness = readiness,
            radar = radar,
            hrConfig = prefs.hrZoneConfig
        )
        val (title, body) = insightsTranslatorEngine.formatMorningWatchNotification(
            readiness,
            fitnessAge,
            radar
        )

        val enrichedBody = if (radar.isRecoveryModeActive) body else "${load.whatToday.shortTitle} • $body"
        notificationManager.showMorningSummaryNotification(title, enrichedBody)
        GarnewGlanceWidget.refreshAll(applicationContext)
        return Result.success()
    }
}

@HiltWorker
class RecoveryFollowUpWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: GarnewRepository,
    private val notificationManager: GarnewNotificationManager
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = repository.getSnapshotPreferences()
        if (prefs.isRecoveryModeActive) {
            notificationManager.showRecoveryFollowUpNotification()
        }
        return Result.success()
    }
}

@Singleton
class WorkScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private companion object {
        const val WORK_PERIODIC_SYNC = "garnew_periodic_sync"
        const val WORK_MORNING_SUMMARY = "garnew_morning_summary"
        const val WORK_RECOVERY_FOLLOW_UP = "garnew_recovery_followup_48h"
    }

    fun schedulePeriodicSync() {
        val request = PeriodicWorkRequestBuilder<GarminSyncWorker>(6, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_PERIODIC_SYNC,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun scheduleMorningSummary(enabled: Boolean, hour: Int, minute: Int) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_MORNING_SUMMARY)
            return
        }

        val now = LocalDateTime.now()
        var target = now.withHour(hour.coerceIn(0, 23)).withMinute(minute.coerceIn(0, 59)).withSecond(0)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        val initialDelayMin = Duration.between(now, target).toMinutes().coerceAtLeast(1)

        val request = PeriodicWorkRequestBuilder<MorningSummaryWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMin, TimeUnit.MINUTES)
            .build()

        wm.enqueueUniquePeriodicWork(
            WORK_MORNING_SUMMARY,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun scheduleRecoveryFollowUp48h() {
        val request = OneTimeWorkRequestBuilder<RecoveryFollowUpWorker>()
            .setInitialDelay(48, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_RECOVERY_FOLLOW_UP,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelRecoveryFollowUp() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_RECOVERY_FOLLOW_UP)
    }
}
