package com.garnew.app

import com.garnew.app.data.backup.GarnewBackupPayload
import com.garnew.app.domain.engine.BaselineEngine
import com.garnew.app.domain.engine.DailyPulseEngine
import com.garnew.app.domain.engine.HealthRadarEngine
import com.garnew.app.domain.engine.HydrationAndCaffeineEngine
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.domain.engine.StrengthAndMuscleEngine
import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.AlgorithmConfig
import com.garnew.app.domain.model.AlgorithmPreset
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.MuscleGroup
import com.garnew.app.domain.model.StrengthSetLog
import com.garnew.app.domain.model.UserProfile
import com.garnew.app.domain.text.DefaultEnglishTextProvider
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AlgorithmLabTest {

    private val text = DefaultEnglishTextProvider()
    private val baselineEngine = BaselineEngine(text)
    private val readinessEngine = ReadinessEngine(text)
    private val radarEngine = HealthRadarEngine(text)
    private val pulseEngine = DailyPulseEngine()
    private val strengthEngine = StrengthAndMuscleEngine()
    private val hydroEngine = HydrationAndCaffeineEngine()

    private fun sampleDay(
        date: LocalDate,
        hrv: Double = 62.0,
        rhr: Int = 55,
        sleepMin: Int = 450,
        bbMorning: Int = 80
    ) = DailyMetric(
        date = date,
        steps = 8500,
        rhr = rhr,
        hrv = hrv,
        sleepDurationMin = sleepMin,
        deepSleepMin = (sleepMin * 0.20).toInt(),
        remSleepMin = (sleepMin * 0.22).toInt(),
        lightSleepMin = (sleepMin * 0.58).toInt(),
        awakeMin = 15,
        bedtimeOffsetMin = -45,
        wakeTimeMin = 420,
        bodyBatteryMorning = bbMorning,
        bodyBatteryMin = 22,
        bodyBatteryMax = bbMorning,
        avgStress = 26,
        nightStress = 15,
        respirationRate = 13.8,
        spo2 = 97.0,
        intensityMinutesModerate = 25,
        intensityMinutesVigorous = 10
    )

    @Test
    fun algorithmConfigNormalizesAndClampsSafely() {
        val raw = AlgorithmConfig(
            baselineWindowDays = 5,
            readinessWeightHrv = 80,
            readinessWeightRhr = 20,
            readinessWeightSleep = 0,
            readinessWeightBodyBattery = 0,
            radarWarnZThreshold = 1.5,
            radarAlertZThreshold = 1.2 // invalid: lower than warn -> auto raised >= warn + 0.25
        ).clamped()

        assertEquals(14, raw.baselineWindowDays)
        assertTrue(raw.radarAlertZThreshold >= raw.radarWarnZThreshold + 0.24)
        val rw = raw.normalizedReadinessWeights()
        assertEquals(0.80, rw.hrv, 0.001)
        assertEquals(0.20, rw.rhr, 0.001)
        assertEquals(1.0, rw.hrv + rw.rhr + rw.sleep + rw.bodyBattery, 0.0001)

        assertTrue(AlgorithmConfig.fromPreset(AlgorithmPreset.BALANCED).isDefault)
        assertTrue(!AlgorithmConfig.fromPreset(AlgorithmPreset.ATHLETE).isDefault)
    }

    @Test
    fun customReadinessWeightsAndRadarThresholdsChangeLiveOutput() {
        val today = LocalDate.of(2026, 12, 26)
        val history = (25 downTo 1).map { sampleDay(today.minusDays(it.toLong()), hrv = 62.0, rhr = 55) } +
            sampleDay(today, hrv = 55.0, rhr = 58, sleepMin = 500, bbMorning = 92) // mild HRV/RHR dip, great sleep/BB

        val baseline = baselineEngine.compute(history, emptySet(), today)!!
        val defaultRadar = radarEngine.evaluate(baseline, isRecoveryModeActive = false)
        val strictRadar = radarEngine.evaluate(
            baseline,
            isRecoveryModeActive = false,
            config = AlgorithmConfig(radarWarnZThreshold = 0.65, radarAlertZThreshold = 1.05)
        )
        assertTrue(strictRadar.flaggedCount >= defaultRadar.flaggedCount)

        val hrvHeavy = readinessEngine.compute(
            metrics = history,
            baseline = baseline,
            profile = UserProfile(sleepGoalHours = 7.5),
            radarLevel = HealthRadarLevel.NORMAL,
            isRecoveryModeActive = false,
            config = AlgorithmConfig(
                readinessWeightHrv = 80,
                readinessWeightRhr = 10,
                readinessWeightSleep = 5,
                readinessWeightBodyBattery = 5
            )
        )
        val sleepBbHeavy = readinessEngine.compute(
            metrics = history,
            baseline = baseline,
            profile = UserProfile(sleepGoalHours = 7.5),
            radarLevel = HealthRadarLevel.NORMAL,
            isRecoveryModeActive = false,
            config = AlgorithmConfig(
                readinessWeightHrv = 5,
                readinessWeightRhr = 5,
                readinessWeightSleep = 45,
                readinessWeightBodyBattery = 45
            )
        )
        assertTrue(
            "Expected sleep/BB-heavy config (${sleepBbHeavy.score}) > HRV-heavy config (${hrvHeavy.score})",
            sleepBbHeavy.score > hrvHeavy.score
        )
    }

    @Test
    fun customStrainScaleMuscleTauAndSweatRateApplyDeterministically() {
        val today = LocalDate.of(2026, 12, 26)
        val metrics = listOf(sampleDay(today))
        val pulseLowScale = pulseEngine.compute(
            dailyMetrics = metrics,
            activities = emptyList(),
            baseline = null,
            readiness = null,
            profile = UserProfile(),
            isRecoveryModeActive = false,
            today = today,
            config = AlgorithmConfig(strainScaleFactor = 4.5)
        )!!
        val pulseHighScale = pulseEngine.compute(
            dailyMetrics = metrics,
            activities = emptyList(),
            baseline = null,
            readiness = null,
            profile = UserProfile(),
            isRecoveryModeActive = false,
            today = today,
            config = AlgorithmConfig(strainScaleFactor = 8.5)
        )!!
        assertTrue(pulseHighScale.strain.score > pulseLowScale.strain.score)

        val nowMs = 1_766_700_000_000L
        val log = StrengthSetLog(
            id = 1,
            date = today.minusDays(1),
            timestampEpochMs = nowMs - 24L * 3_600_000L,
            exerciseKey = "squat",
            exerciseName = "Squat",
            muscleGroup = MuscleGroup.QUADS,
            setsCount = 5,
            reps = 5,
            weightKg = 100.0,
            rpe = 9
        )
        val fastRecovery = strengthEngine.analyze(listOf(log), today, nowMs, AlgorithmConfig(muscleRecoveryBaseHours = 24))
        val slowRecovery = strengthEngine.analyze(listOf(log), today, nowMs, AlgorithmConfig(muscleRecoveryBaseHours = 72))
        val fastQuads = fastRecovery.muscleRecoveries.first { it.muscleGroup == MuscleGroup.QUADS }.freshnessPct
        val slowQuads = slowRecovery.muscleRecoveries.first { it.muscleGroup == MuscleGroup.QUADS }.freshnessPct
        assertTrue("Expected faster tau ($fastQuads%) > slower tau ($slowQuads%)", fastQuads > slowQuads)

        val run = ActivityRecord(
            id = "a1",
            date = today,
            name = "Run",
            type = "RUNNING",
            durationMin = 60,
            distanceMeters = 10000.0,
            avgHr = 152,
            calories = 600,
            trainingLoad = 80
        )
        val hydroLow = hydroEngine.analyze(
            hydrationLogs = emptyList(),
            caffeineLogs = emptyList(),
            todayActivities = listOf(run),
            today = today,
            config = AlgorithmConfig(workoutSweatMlPerHour = 350)
        )
        val hydroHigh = hydroEngine.analyze(
            hydrationLogs = emptyList(),
            caffeineLogs = emptyList(),
            todayActivities = listOf(run),
            today = today,
            config = AlgorithmConfig(workoutSweatMlPerHour = 900)
        )
        assertTrue(hydroHigh.waterWorkoutBonusMl > hydroLow.waterWorkoutBonusMl)
    }

    @Test
    fun backupPayloadSerializesAlgorithmConfigRoundTrip() {
        val custom = AlgorithmConfig.fromPreset(AlgorithmPreset.ATHLETE)
        val payload = GarnewBackupPayload(
            schemaVersion = 3,
            exportedAtIso = "2026-12-26T00:00:00Z",
            profileBirthDateIso = "1994-05-15",
            profileGender = "MALE",
            profileSleepGoalHours = 7.5,
            dailyMetrics = emptyList(),
            activities = emptyList(),
            journalEntries = emptyList(),
            customTags = emptyList(),
            illnessEpisodes = emptyList(),
            algorithmConfig = custom
        )
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val encoded = json.encodeToString(payload)
        val decoded = json.decodeFromString<GarnewBackupPayload>(encoded)
        assertEquals(custom, decoded.algorithmConfig)
        assertNotEquals(AlgorithmConfig.DEFAULT, decoded.algorithmConfig)
    }
}
