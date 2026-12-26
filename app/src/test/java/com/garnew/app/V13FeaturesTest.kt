package com.garnew.app

import com.garnew.app.data.backup.GarnewBackupPayload
import com.garnew.app.domain.engine.BaselineEngine
import com.garnew.app.domain.engine.DailyPulseEngine
import com.garnew.app.domain.engine.StrengthAndMuscleEngine
import com.garnew.app.domain.engine.TrainingLoadEngine
import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.HrvStatusCategory
import com.garnew.app.domain.model.MuscleGroup
import com.garnew.app.domain.model.NapLog
import com.garnew.app.domain.model.StrengthSetLog
import com.garnew.app.domain.model.UserProfile
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.domain.text.DefaultEnglishTextProvider
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class V13FeaturesTest {

    private val text = DefaultEnglishTextProvider()
    private val baselineEngine = BaselineEngine(text)
    private val pulseEngine = DailyPulseEngine()
    private val loadEngine = TrainingLoadEngine(text)
    private val strengthEngine = StrengthAndMuscleEngine()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun metricFor(date: LocalDate, hrv: Double = 62.0, rhr: Int = 55) = DailyMetric(
        date = date,
        steps = 8000,
        rhr = rhr,
        hrv = hrv,
        sleepDurationMin = 450,
        deepSleepMin = 88,
        remSleepMin = 102,
        lightSleepMin = 260,
        awakeMin = 14,
        bedtimeOffsetMin = -45,
        wakeTimeMin = 415,
        bodyBatteryMorning = 82,
        bodyBatteryMin = 32,
        bodyBatteryMax = 86,
        avgStress = 25,
        nightStress = 14,
        respirationRate = 13.8,
        spo2 = 97.0,
        intensityMinutesModerate = 20,
        intensityMinutesVigorous = 5
    )

    @Test
    fun hrvStatusClassifiesBalancedAndLowCorrectly() {
        val today = LocalDate.of(2026, 12, 25)
        val balancedDays = (29 downTo 0).map { offset ->
            metricFor(today.minusDays(offset.toLong()), hrv = 62.0 + (offset % 3) - 1.0)
        }
        val balancedBase = baselineEngine.compute(balancedDays, emptySet())
        val balancedStatus = pulseEngine.computeHrvStatus(balancedDays, balancedBase)
        assertNotNull(balancedStatus)
        assertEquals(HrvStatusCategory.BALANCED, balancedStatus!!.status)
        assertEquals(14, balancedStatus.rollingSeries14d.size)

        val lowDays = (29 downTo 7).map { offset ->
            metricFor(today.minusDays(offset.toLong()), hrv = 64.0 + (offset % 2))
        } + (6 downTo 0).map { offset ->
            metricFor(today.minusDays(offset.toLong()), hrv = 42.0)
        }
        val lowBase = baselineEngine.compute(lowDays, emptySet())
        val lowStatus = pulseEngine.computeHrvStatus(lowDays, lowBase)
        assertNotNull(lowStatus)
        assertTrue(
            "7d drop should classify as LOW or POOR (was ${lowStatus!!.status})",
            lowStatus.status == HrvStatusCategory.LOW || lowStatus.status == HrvStatusCategory.POOR
        )
    }

    @Test
    fun sleepCoachAndBodyBatteryFactorsReflectLoggedNap() {
        val today = LocalDate.of(2026, 12, 25)
        val days = (14 downTo 0).map { offset -> metricFor(today.minusDays(offset.toLong())) }
        val base = baselineEngine.compute(days, emptySet())
        val nap = NapLog(
            id = 1L,
            date = today,
            timestampEpochMs = today.atTime(14, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            durationMin = 30
        )

        val withoutNap = pulseEngine.compute(
            dailyMetrics = days,
            activities = emptyList(),
            baseline = base,
            readiness = null,
            profile = UserProfile(sleepGoalHours = 7.5),
            isRecoveryModeActive = false,
            napLogs = emptyList(),
            today = today,
            nowTime = LocalTime.of(16, 0)
        )!!
        val withNap = pulseEngine.compute(
            dailyMetrics = days,
            activities = emptyList(),
            baseline = base,
            readiness = null,
            profile = UserProfile(sleepGoalHours = 7.5),
            isRecoveryModeActive = false,
            napLogs = listOf(nap),
            today = today,
            nowTime = LocalTime.of(16, 0)
        )!!

        assertTrue("30m nap should boost current Body Battery", withNap.bodyBattery.currentLevel > withoutNap.bodyBattery.currentLevel)
        assertTrue("Body Battery factors should include NAP", withNap.bodyBatteryFactors.any { it.key == "NAP" && it.delta > 0 })
        assertTrue("30m nap should reduce tonight's Sleep Coach need", withNap.sleepCoach!!.tonightNeedMin < withoutNap.sleepCoach!!.tonightNeedMin)
        assertEquals(30, withNap.sleepCoach!!.todayNapTotalMin)
    }

    @Test
    fun loadFocusSplitsLowHighAerobicAndAnaerobicLoad() {
        val today = LocalDate.of(2026, 12, 25)
        val acts = listOf(
            ActivityRecord("a1", today.minusDays(2), "Easy Z2", CanonicalTags.ACT_TYPE_RUNNING, 50, 8000.0, 134, 480, 65, aerobicEffect = 2.6, anaerobicEffect = 0.2),
            ActivityRecord("a2", today.minusDays(5), "Tempo", CanonicalTags.ACT_TYPE_RUNNING, 40, 8000.0, 166, 520, 105, aerobicEffect = 3.8, anaerobicEffect = 1.4),
            ActivityRecord("a3", today.minusDays(8), "Intervals", CanonicalTags.ACT_TYPE_RUNNING, 35, 6500.0, 174, 460, 110, aerobicEffect = 3.2, anaerobicEffect = 3.0)
        )
        val lf = loadEngine.computeLoadFocus(acts, restingHr = 54, maxHr = 190, today = today)!!
        assertTrue("Low aerobic load > 0", lf.lowAerobicLoad28d > 0)
        assertTrue("High aerobic load > 0", lf.highAerobicLoad28d > 0)
        assertTrue("Anaerobic load > 0", lf.anaerobicLoad28d > 0)
        assertTrue("Optimal ranges are valid", lf.lowAerobicOptimalMax > lf.lowAerobicOptimalMin)
    }

    @Test
    fun strengthEngineComputes1RmTonnageAndMuscleRecoveryFreshness() {
        val today = LocalDate.of(2026, 12, 25)
        val nowMs = today.atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val recentBench = StrengthSetLog(
            id = 1L,
            date = today,
            timestampEpochMs = nowMs - 2L * 3_600_000L, // 2h ago -> chest should be fatigued!
            exerciseKey = "bench_press",
            exerciseName = "Bench Press",
            muscleGroup = MuscleGroup.CHEST,
            setsCount = 4,
            reps = 8,
            weightKg = 80.0,
            rpe = 9
        )
        val olderSquat = StrengthSetLog(
            id = 2L,
            date = today.minusDays(4),
            timestampEpochMs = nowMs - 96L * 3_600_000L, // 4d ago -> quads mostly recovered!
            exerciseKey = "squat",
            exerciseName = "Back Squat",
            muscleGroup = MuscleGroup.QUADS,
            setsCount = 4,
            reps = 6,
            weightKg = 100.0,
            rpe = 8
        )

        val summary = strengthEngine.analyze(listOf(recentBench, olderSquat), today = today, nowEpochMs = nowMs)
        assertEquals(4 * 8 * 80.0 + 4 * 6 * 100.0, summary.totalVolume7dKg, 0.1)
        assertEquals(2, summary.sessions7d)
        assertEquals(8, summary.muscleRecoveries.size)

        val chest = summary.muscleRecoveries.first { it.muscleGroup == MuscleGroup.CHEST }
        val quads = summary.muscleRecoveries.first { it.muscleGroup == MuscleGroup.QUADS }
        val calves = summary.muscleRecoveries.first { it.muscleGroup == MuscleGroup.CALVES }

        assertTrue("Chest trained 2h ago should be fatigued (< 65%, was ${chest.freshnessPct}%)", chest.freshnessPct < 65)
        assertTrue("Quads trained 4d ago should be much fresher than Chest", quads.freshnessPct > chest.freshnessPct + 20)
        assertEquals("Untrained Calves should be 100% fresh", 100, calves.freshnessPct)

        // Epley 1RM: 100 * (1 + 6/30) = 120.0 kg
        assertEquals(120.0, StrengthAndMuscleEngine.estimate1RmEpley(100.0, 6), 0.1)
    }

    @Test
    fun backupSchemaV3RemainsBackwardCompatibleWithV2() {
        val v2Json = """
            {
              "schemaVersion": 2,
              "exportedAtIso": "2026-12-25T10:00:00Z",
              "profileBirthDateIso": "1994-05-15",
              "profileGender": "MALE",
              "profileSleepGoalHours": 7.5,
              "dailyMetrics": [],
              "activities": [],
              "journalEntries": [],
              "customTags": [],
              "illnessEpisodes": []
            }
        """.trimIndent()
        val parsed = json.decodeFromString<GarnewBackupPayload>(v2Json)
        assertEquals(2, parsed.schemaVersion)
        assertTrue(parsed.napLogs.isEmpty())
        assertTrue(parsed.strengthSets.isEmpty())
    }
}
