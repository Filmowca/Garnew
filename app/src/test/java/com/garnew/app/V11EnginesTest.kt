package com.garnew.app

import com.garnew.app.data.backup.GarnewBackupPayload
import com.garnew.app.data.source.DemoGarminDataSource
import com.garnew.app.domain.engine.BaselineEngine
import com.garnew.app.domain.engine.CircadianEngine
import com.garnew.app.domain.engine.CycleEngine
import com.garnew.app.domain.engine.HabitCorrelationEngine
import com.garnew.app.domain.engine.HealthRadarEngine
import com.garnew.app.domain.engine.HydrationAndCaffeineEngine
import com.garnew.app.domain.engine.TrainingLoadEngine
import com.garnew.app.domain.engine.WeightTrendEngine
import com.garnew.app.domain.engine.WrappedSummaryEngine
import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.BodyMetric
import com.garnew.app.domain.model.BodyRegion
import com.garnew.app.domain.model.CaffeineLog
import com.garnew.app.domain.model.Chronotype
import com.garnew.app.domain.model.CycleLog
import com.garnew.app.domain.model.CyclePhase
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.GearCategory
import com.garnew.app.domain.model.GearItem
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.HydrationLog
import com.garnew.app.domain.model.PainLog
import com.garnew.app.domain.model.WrappedPeriod
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.domain.text.DefaultEnglishTextProvider
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class V11EnginesTest {

    private val text = DefaultEnglishTextProvider()
    private val weightEngine = WeightTrendEngine()
    private val hydroCafEngine = HydrationAndCaffeineEngine()
    private val circadianEngine = CircadianEngine()
    private val cycleEngine = CycleEngine()
    private val baselineEngine = BaselineEngine(text)
    private val radarEngine = HealthRadarEngine(text)
    private val habitEngine = HabitCorrelationEngine(text)
    private val trainingLoadEngine = TrainingLoadEngine(text)
    private val wrappedEngine = WrappedSummaryEngine()
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun weightTrendEngine_smoothsDailySpikeAndComputesWeeklyRate() {
        val start = LocalDate.of(2026, 4, 1)
        val raw = listOf(80.0, 79.8, 79.7, 79.5, 79.4, 79.2, 79.0, 78.8, 80.1) // final day +1.3kg water spike
        val metrics = raw.mapIndexed { idx, w -> BodyMetric(start.plusDays(idx.toLong()), w) }

        val res = weightEngine.compute(metrics)
        assertNotNull(res)
        // EMA must ignore most of the single-day +1.3 kg spike
        assertTrue("Smoothed trend ${res!!.latestTrendKg} should stay well below raw spike 80.1", res.latestTrendKg < 79.6)
        assertTrue("Weekly rate should still reflect downward trend (< 0)", res.weeklyRateKg < 0.0)
    }

    @Test
    fun hydrationAndCaffeineEngine_halfLifeDecayAndAdaptiveWaterGoal() {
        // Exact pharmacokinetic check: 100 mg after 1 half-life (5h) = 50 mg; after 2 half-lives (10h) = 25 mg
        assertEquals(50.0, hydroCafEngine.remainingCaffeineMg(100.0, 5.0, 5.0), 0.01)
        assertEquals(25.0, hydroCafEngine.remainingCaffeineMg(100.0, 10.0, 5.0), 0.01)

        val today = LocalDate.of(2026, 4, 20)
        val zone = ZoneId.of("UTC")
        val lateCoffeeTs = today.atTime(17, 45).atZone(zone).toInstant().toEpochMilli()
        val nowTs = today.atTime(18, 45).atZone(zone).toInstant().toEpochMilli()

        val result = hydroCafEngine.analyze(
            hydrationLogs = listOf(HydrationLog(date = today, timestampEpochMs = nowTs, amountMl = 1500)),
            caffeineLogs = listOf(CaffeineLog(date = today, timestampEpochMs = lateCoffeeTs, amountMg = 120, label = "Coffee")),
            todayActivities = listOf(
                ActivityRecord("a1", today, "Run", CanonicalTags.ACT_TYPE_RUNNING, 40, 7000.0, 152, 450, 85)
            ),
            baseWaterGoalMl = 2200,
            halfLifeHours = 5.0,
            suggestedBedtime = LocalTime.of(22, 45), // exactly 5.0h after 17:45 -> 60 mg remaining!
            nowEpochMs = nowTs,
            today = today,
            zone = zone
        )

        assertEquals(1500, result.waterTodayMl)
        assertEquals(480, result.waterWorkoutBonusMl) // 40 min * 12 ml/min
        assertEquals(2680, result.waterTargetMl)
        assertEquals(60, result.caffeineAtBedtimeMg)
        assertTrue("60 mg at bedtime (> 50 mg) must flag warning", result.bedtimeCaffeineWarning)
        assertTrue(today in result.highBedtimeCaffeineDates)
    }

    @Test
    fun circadianEngine_detectsChronotypeAndSocialJetlag() {
        val start = LocalDate.of(2026, 4, 6) // Monday
        val metrics = (0 until 14).map { idx ->
            val d = start.plusDays(idx.toLong())
            val isWeekend = d.dayOfWeek.value >= 6
            // Weekday bedtime 22:30 (-90), weekend bedtime 00:00 (0) -> 90 min social jetlag!
            DailyMetric(
                date = d, steps = 8000, rhr = 55, hrv = 62.0,
                sleepDurationMin = 450, deepSleepMin = 90, remSleepMin = 95, lightSleepMin = 265, awakeMin = 15,
                bedtimeOffsetMin = if (isWeekend) 0 else -90,
                wakeTimeMin = if (isWeekend) 450 else 360,
                bodyBatteryMorning = 80, bodyBatteryMin = 30, bodyBatteryMax = 84,
                avgStress = 25, nightStress = 15, respirationRate = 13.8, spo2 = 97.0,
                intensityMinutesModerate = 25, intensityMinutesVigorous = 5
            )
        }

        val res = circadianEngine.analyze(metrics)
        assertNotNull(res)
        assertEquals(90, res!!.socialJetlagMin)
        assertEquals(HealthRadarLevel.ALERT, res.socialJetlagLevel)
        assertEquals(Chronotype.BALANCED, res.chronotype)
        assertEquals(4, res.phases.size)
    }

    @Test
    fun cycleEngine_lutealPhasePreventsFalseHealthRadarAlert() {
        val today = LocalDate.of(2026, 4, 24)
        // Last period started 21 days ago -> Day 22 of 28-day cycle = Luteal phase!
        val cycleStatus = cycleEngine.evaluate(
            logs = listOf(CycleLog(date = today.minusDays(21), isPeriodDay = true)),
            defaultCycleLengthDays = 28,
            today = today
        )
        assertNotNull(cycleStatus)
        assertEquals(22, cycleStatus!!.dayOfCycle)
        assertEquals(CyclePhase.LUTEAL, cycleStatus.phase)
        assertTrue(cycleStatus.isLutealToleranceActive)

        // Build 20-day baseline (RHR SD ~2.0 bpm, HRV SD ~6.0 ms) + realistic mild luteal shift (+1.4 SD RHR, -1.2 SD HRV)
        val rhrOffsets = listOf(-3, -2, -1, 0, 1, 2, 3)
        val hrvOffsets = listOf(-8.0, -5.0, -2.0, 0.0, 2.0, 5.0, 8.0)
        val metrics = (0..20).map { i ->
            val isLast = i == 20
            DailyMetric(
                date = today.minusDays((20 - i).toLong()),
                steps = 8000,
                rhr = if (isLast) 58 else 55 + rhrOffsets[i % rhrOffsets.size],
                hrv = if (isLast) 55.0 else 62.0 + hrvOffsets[i % hrvOffsets.size],
                sleepDurationMin = 450, deepSleepMin = 90, remSleepMin = 95, lightSleepMin = 265, awakeMin = 15,
                bedtimeOffsetMin = -45, wakeTimeMin = 405,
                bodyBatteryMorning = 78, bodyBatteryMin = 30, bodyBatteryMax = 82,
                avgStress = 26, nightStress = 16, respirationRate = 13.8, spo2 = 97.0,
                intensityMinutesModerate = 20, intensityMinutesVigorous = 5
            )
        }
        val baseline = baselineEngine.compute(metrics, emptySet())!!
        val normalRadar = radarEngine.evaluate(baseline, isRecoveryModeActive = false, isLutealPhase = false)
        val lutealRadar = radarEngine.evaluate(baseline, isRecoveryModeActive = false, isLutealPhase = true)

        assertTrue("Without luteal tolerance radar flags RHR/HRV", normalRadar.flaggedCount >= 2)
        assertEquals("Luteal tolerance should prevent false alerts for mild physiological shift", 0, lutealRadar.flaggedCount)
    }

    @Test
    fun recurringPainPatternsAndSupplementCorrelationsWork() {
        val today = LocalDate.of(2026, 4, 20)
        val gear = listOf(GearItem("g1", "Daily Shoes", GearCategory.SHOES, CanonicalTags.ACT_TYPE_RUNNING, 600.0))
        val painLogs = listOf(
            PainLog(1, today.minusDays(15), BodyRegion.KNEES, 1, gearId = "g1"),
            PainLog(2, today.minusDays(9), BodyRegion.KNEES, 2, gearId = "g1"),
            PainLog(3, today.minusDays(2), BodyRegion.KNEES, 2, gearId = "g1")
        )
        val warnings = trainingLoadEngine.detectRecurringPainPatterns(painLogs, emptyList(), gear, today)
        assertEquals(1, warnings.size)
        assertEquals(BodyRegion.KNEES, warnings.first().region)
        assertEquals("Daily Shoes", warnings.first().associatedGearName)

        // Synthetic caffeine correlation check + Wrapped summary check
        val metrics = (0 until 14).map { i ->
            val d = today.minusDays((13 - i).toLong())
            val prevWasHighCaf = (i - 1) in setOf(1, 3, 5, 7, 9)
            DailyMetric(
                date = d, steps = 8500,
                rhr = if (prevWasHighCaf) 60 else 54,
                hrv = if (prevWasHighCaf) 48.0 else 66.0,
                sleepDurationMin = if (prevWasHighCaf) 390 else 460,
                deepSleepMin = if (prevWasHighCaf) 62 else 95,
                remSleepMin = 90, lightSleepMin = 240, awakeMin = 20,
                bedtimeOffsetMin = -45, wakeTimeMin = 415,
                bodyBatteryMorning = if (prevWasHighCaf) 58 else 84,
                bodyBatteryMin = 25, bodyBatteryMax = 85,
                avgStress = 26, nightStress = 16, respirationRate = 13.8, spo2 = 97.0,
                intensityMinutesModerate = 25, intensityMinutesVigorous = 5
            )
        }
        val highCafDates = setOf(1, 3, 5, 7, 9).map { today.minusDays((13 - it).toLong()) }
            .associateWith { setOf(CanonicalTags.HABIT_LATE_CAFFEINE) }

        val analysis = habitEngine.analyze(
            metrics = metrics,
            journalEntries = emptyList(),
            availableTags = emptyList(),
            syntheticDailyHabits = highCafDates
        )
        val cafCorr = analysis.correlations.firstOrNull { it.tagKey == CanonicalTags.HABIT_LATE_CAFFEINE }
        assertNotNull("Late caffeine should surface in correlations", cafCorr)
        assertFalse("High bedtime caffeine should show negative impact", cafCorr!!.isPositive)

        val wrapped = wrappedEngine.build(
            period = WrappedPeriod.WEEKLY_7D,
            dailyMetrics = metrics,
            activities = emptyList(),
            readiness = null,
            fitnessAge = null,
            trainingLoad = null,
            streakSummary = null,
            habitAnalysis = analysis
        )
        assertNotNull(wrapped)
        assertEquals(7, wrapped!!.activeDaysCount)
    }

    @Test
    fun backupSchemaV1RemainsBackwardCompatibleWithV2() {
        val v1Json = """
            {
              "schemaVersion": 1,
              "exportedAtIso": "2026-04-01T10:00:00Z",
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
        val parsed = json.decodeFromString<GarnewBackupPayload>(v1Json)
        assertEquals(1, parsed.schemaVersion)
        assertEquals(2200, parsed.waterBaseGoalMl)
        assertEquals(5.0, parsed.caffeineHalfLifeHours, 0.01)
        assertFalse(parsed.cycleTrackingEnabled)
        assertTrue(parsed.bodyMetrics.isEmpty())
    }

    @Test
    fun demoHydrationTimestampsNeverThrowDateTimeException() {
        val today = LocalDate.of(2026, 12, 25)
        for (totalGlasses in 1..20) {
            for (idx in 0 until totalGlasses) {
                val (hour, minute) = DemoGarminDataSource.hydrationTimeForGlass(idx, totalGlasses)
                assertTrue("Hour $hour out of 0..23 for $idx/$totalGlasses", hour in 0..23)
                assertTrue("Minute $minute out of 0..59 for $idx/$totalGlasses", minute in 0..59)
                // Verify LocalDate.atTime succeeds without throwing DateTimeException
                val ldt = today.atTime(hour, minute)
                assertEquals(hour, ldt.hour)
                assertEquals(minute, ldt.minute)
            }
        }
    }
}
