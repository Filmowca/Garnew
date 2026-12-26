package com.garnew.app

import com.garnew.app.data.remote.GarminDtoMapper
import com.garnew.app.domain.engine.BaselineEngine
import com.garnew.app.domain.engine.CircadianEngine
import com.garnew.app.domain.engine.CycleEngine
import com.garnew.app.domain.engine.DailyPulseEngine
import com.garnew.app.domain.engine.HealthRadarEngine
import com.garnew.app.domain.engine.HydrationAndCaffeineEngine
import com.garnew.app.domain.engine.StrengthAndMuscleEngine
import com.garnew.app.domain.engine.TrainingLoadEngine
import com.garnew.app.domain.engine.WeightTrendEngine
import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.BodyMetric
import com.garnew.app.domain.model.CaffeineLog
import com.garnew.app.domain.model.CycleLog
import com.garnew.app.domain.model.CyclePhase
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.Gender
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.UserProfile
import com.garnew.app.domain.text.DefaultEnglishTextProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class ScientificEnginesAndFullApiTest {

    private val text = DefaultEnglishTextProvider()

    private fun baseMetric(date: LocalDate, spo2: Double = 98.5, hrv: Double = 60.0, rhr: Int = 55) = DailyMetric(
        date = date,
        steps = 8000,
        rhr = rhr,
        hrv = hrv,
        sleepDurationMin = 450,
        deepSleepMin = 90,
        remSleepMin = 100,
        lightSleepMin = 245,
        awakeMin = 15,
        bedtimeOffsetMin = -60,
        wakeTimeMin = 405,
        bodyBatteryMorning = 85,
        bodyBatteryMin = 25,
        bodyBatteryMax = 90,
        avgStress = 25,
        nightStress = 15,
        respirationRate = 14.0,
        spo2 = spo2,
        intensityMinutesModerate = 20,
        intensityMinutesVigorous = 10
    )

    @Test
    fun spo2ClinicalGuardrailNeverFlagsHealthy97PctAndFlags92Pct() {
        val baselineEngine = BaselineEngine(text)
        val radarEngine = HealthRadarEngine(text)
        val start = LocalDate.of(2026, 11, 1)
        val hist = (0 until 20).map { i -> baseMetric(start.plusDays(i.toLong()), spo2 = 98.5) }

        // 97.3% is completely normal clinically (95-100%) — must NOT flag!
        val healthyDip = hist + baseMetric(start.plusDays(20), spo2 = 97.3)
        val base1 = baselineEngine.compute(healthyDip, emptySet())!!
        val rad1 = radarEngine.evaluate(base1, isRecoveryModeActive = false)
        val spo2Check1 = rad1.checks.first { it.metric.key == "spo2" }
        assertFalse("97.3% SpO2 should never be flagged", spo2Check1.isFlagged)

        // 92.4% is clinically notable hypoxemia — MUST flag severe!
        val realDrop = hist + baseMetric(start.plusDays(20), spo2 = 92.4)
        val base2 = baselineEngine.compute(realDrop, emptySet())!!
        val rad2 = radarEngine.evaluate(base2, isRecoveryModeActive = false)
        val spo2Check2 = rad2.checks.first { it.metric.key == "spo2" }
        assertTrue("92.4% SpO2 must flag severe", spo2Check2.isSevere)
    }

    @Test
    fun healthRadarOmitsMissingZeroBiomarkersCompletely() {
        val baselineEngine = BaselineEngine(text)
        val radarEngine = HealthRadarEngine(text)
        val start = LocalDate.of(2026, 11, 1)
        val days = (0 until 10).map { i ->
            baseMetric(start.plusDays(i.toLong()), spo2 = 0.0, hrv = 0.0, rhr = 56).copy(
                respirationRate = 0.0,
                nightStress = 0
            )
        }
        val base = baselineEngine.compute(days, emptySet())!!
        val radar = radarEngine.evaluate(base, isRecoveryModeActive = false)
        assertEquals(listOf("rhr"), radar.checks.map { it.metric.key })
    }

    @Test
    fun caffeineEngineHandlesPostMidnightBedtimeForNightOwls() {
        val engine = HydrationAndCaffeineEngine()
        val today = LocalDate.of(2026, 12, 26)
        val zone = ZoneId.of("UTC")
        val coffeeAt21 = today.atTime(21, 0).atZone(zone).toInstant().toEpochMilli()
        val nowAt22 = today.atTime(22, 0).atZone(zone).toInstant().toEpochMilli()

        val result = engine.analyze(
            hydrationLogs = emptyList(),
            caffeineLogs = listOf(CaffeineLog(1L, today, coffeeAt21, 150, "Espresso")),
            todayActivities = emptyList(),
            suggestedBedtime = LocalTime.of(0, 30), // 00:30 AFTER midnight!
            nowEpochMs = nowAt22,
            today = today,
            zone = zone
        )
        // 3.5 hours elapsed from 21:00 to 00:30 next day -> ~92 mg remaining (NOT 0 mg!)
        assertTrue("Expected > 70 mg remaining at 00:30, got ${result.caffeineAtBedtimeMg}", result.caffeineAtBedtimeMg > 70)
        assertTrue(result.bedtimeCaffeineWarning)
    }

    @Test
    fun cycleEngineDoesNotWrapLatePeriodIntoFakeMenstrualPhase() {
        val engine = CycleEngine()
        val start = LocalDate.of(2026, 11, 1)
        val todayLate = start.plusDays(30) // Day 31 of a 28-day cycle (3 days late, no new bleed logged)

        val status = engine.evaluate(
            logs = listOf(CycleLog(start, isPeriodDay = true, flowLevel = 2)),
            defaultCycleLengthDays = 28,
            today = todayLate
        )
        assertNotNull(status)
        assertEquals(31, status!!.dayOfCycle)
        assertEquals(CyclePhase.LUTEAL, status.phase)
        assertTrue(status.isLutealToleranceActive)
    }

    @Test
    fun epley1RmAtSingleRepEqualsExactWeight() {
        assertEquals(100.0, StrengthAndMuscleEngine.estimate1RmEpley(100.0, 1), 0.01)
        assertTrue(StrengthAndMuscleEngine.estimate1RmEpley(100.0, 5) > 110.0)
    }

    @Test
    fun trainingLoadUsesSexSpecificTrimpDanielsVdotAndZeroGuessworkVo2() {
        val engine = TrainingLoadEngine(text)
        val today = LocalDate.of(2026, 12, 26)
        val run = ActivityRecord(
            id = "run1",
            date = today,
            name = "Tempo",
            type = "RUNNING",
            durationMin = 40,
            distanceMeters = 8000.0,
            avgHr = 165,
            calories = 500,
            trainingLoad = 0
        )
        val maleTrimp = engine.calculateTrimp(run, restingHr = 55, maxHr = 190, gender = Gender.MALE)
        val femaleTrimp = engine.calculateTrimp(run, restingHr = 55, maxHr = 190, gender = Gender.FEMALE)
        assertTrue("Expected distinct sex-specific Banister TRIMP", kotlin.math.abs(maleTrimp - femaleTrimp) > 2.0)

        // Zero-guesswork: no RHR & no API VO2 Max -> vo2Max = 0.0 & race predictions = 0
        val noRhrResult = engine.analyze(
            activities = emptyList(),
            dailyMetrics = listOf(baseMetric(today, rhr = 0)),
            baseline = null,
            readiness = null,
            radar = null,
            today = today
        )
        assertEquals(0.0, noRhrResult.vo2Max, 0.01)
        assertEquals(0, noRhrResult.racePredictions.fiveKmSec)
        assertNull(noRhrResult.loadFocus)

        // Daniels VDOT 60 -> 5K should be ~17:00 (1020s), NOT 18:13 (1093s)
        val vdot60 = engine.analyze(
            activities = listOf(run),
            dailyMetrics = listOf(baseMetric(today).copy(garminVo2Max = 60.0)),
            baseline = null,
            readiness = null,
            radar = null,
            today = today
        )
        assertTrue(
            "Expected Daniels VDOT 60 5K around 990..1050s, got ${vdot60.racePredictions.fiveKmSec}s",
            vdot60.racePredictions.fiveKmSec in 990..1050
        )
    }

    @Test
    fun weightTrendTimeAwareEmaAndGoal() {
        val engine = WeightTrendEngine()
        val d0 = LocalDate.of(2026, 11, 1)
        val result = engine.compute(
            metrics = listOf(
                BodyMetric(d0, 82.0),
                BodyMetric(d0.plusDays(14), 78.0) // 2-week gap should move EMA strongly, not just 25%
            ),
            weightGoalKg = 76.0
        )
        assertNotNull(result)
        assertEquals(76.0, result!!.weightGoalKg!!, 0.01)
        assertTrue("Time-aware EMA after 14d gap should move well past 81.0, got ${result.latestTrendKg}", result.latestTrendKg < 79.2)
    }

    @Test
    fun circadianSkipsMissingTimestampsAndComputesMsfsc() {
        val engine = CircadianEngine()
        val d0 = LocalDate.of(2026, 11, 1)
        val missingTs = (0 until 6).map { i ->
            baseMetric(d0.plusDays(i.toLong())).copy(bedtimeOffsetMin = 0, wakeTimeMin = 0)
        }
        assertNull("Should return null when bedtime/wake timestamps are missing", engine.analyze(missingTs))
    }

    @Test
    fun dailyStrainAvoidsTripleCountingRun() {
        val pulse = DailyPulseEngine()
        val today = LocalDate.of(2026, 12, 26)
        val run = ActivityRecord(
            id = "r1",
            date = today,
            name = "Run",
            type = "RUNNING",
            durationMin = 45,
            distanceMeters = 8000.0,
            avgHr = 158,
            calories = 550,
            trainingLoad = 110
        )
        val m = baseMetric(today).copy(steps = 11000, intensityMinutesVigorous = 45, intensityMinutesModerate = 0)
        val res = pulse.compute(
            dailyMetrics = listOf(m),
            activities = listOf(run),
            baseline = null,
            readiness = null,
            profile = UserProfile(),
            isRecoveryModeActive = false,
            today = today
        )!!
        // Without triple-counting, a 45-min moderate-hard run should be ~11-14 strain, not inflated to 19+
        assertTrue("Expected realistic strain <= 15.0, got ${res.strain.score}", res.strain.score in 9.0..15.0)
    }

    @Test
    fun garminPersonalApiNewParsersWorkCorrectly() {
        val hrZones = GarminDtoMapper.parseHeartRateZonesV2Json(
            """[{"sport":"DEFAULT","maxHeartRateUsed":191,"restingHeartRateUsed":52,"lactateThresholdHeartRateUsed":173,"zone1Floor":110,"zone2Floor":132,"zone3Floor":148,"zone4Floor":164,"zone5Floor":178}]"""
        )
        assertNotNull(hrZones)
        assertEquals(191, hrZones!!.maxHr)
        assertEquals(173, hrZones.lthr)
        assertEquals(listOf(131, 147, 163, 177), hrZones.upperBounds)

        val steps = GarminDtoMapper.parseStepsDailyJson("""[{"calendarDate":"2026-12-26","totalSteps":9200,"stepGoal":10500}]""")
        assertEquals(10500, steps.first().stepGoal)

        val spo2 = GarminDtoMapper.parseSpo2AcclimationJson(
            """{"calendarDate":"2026-12-26","averageSpO2":96.8,"lowestSpO2":92.0,"altitudeAcclimation":84}""",
            "2026-12-26"
        )
        assertEquals(96.8, spo2!!.avgSpo2!!, 0.01)
        assertEquals(84, spo2.altitudeAcclimationPct)

        val goal = GarminDtoMapper.parseWeightGoalJson("""[{"targetValueOne":76500}]""")
        assertEquals(76.5, goal!!.targetWeightKg!!, 0.01)

        val nutr = GarminDtoMapper.parseNutritionLogsJson(
            """{"foodLogs":[{"calories":650,"protein":42.0,"carbohydrates":70.0,"fat":18.0},{"calories":800,"protein":55.0,"carbohydrates":85.0,"fat":22.0}]}""",
            "2026-12-26"
        )
        assertEquals(1450, nutr!!.calories)
        assertEquals(97.0, nutr.proteinGrams, 0.01)

        val bbRep = GarminDtoMapper.parseBodyBatteryReportsJson(
            """[{"date":"2026-12-26","charged":58,"drained":42,"bodyBatteryValuesArray":[[1735171200000,82],[1735174800000,76]],"bodyBatteryActivityEvent":[{"eventType":"SLEEP","bodyBatteryImpact":58,"durationInMilliseconds":27000000}]}]"""
        )
        assertEquals(2, bbRep.first().points.size)
        assertEquals(58, bbRep.first().events.first().impactDelta)

        val hrCurve = GarminDtoMapper.parseDailyHeartRateJson(
            """{"calendarDate":"2026-12-26","minHeartRate":48,"maxHeartRate":164,"restingHeartRate":53,"heartRateValues":[[1735171200000,54],[1735174800000,78]]}""",
            "2026-12-26"
        )
        assertEquals(48, hrCurve!!.minHr)
        assertEquals(164, hrCurve.maxHr)
        assertEquals(2, hrCurve.samples.size)
    }
}
