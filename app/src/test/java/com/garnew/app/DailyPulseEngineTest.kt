package com.garnew.app

import com.garnew.app.domain.engine.BaselineEngine
import com.garnew.app.domain.engine.DailyPulseEngine
import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.AnsBalanceState
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.SleepQualityGrade
import com.garnew.app.domain.model.UserProfile
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.domain.text.DefaultEnglishTextProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class DailyPulseEngineTest {

    private val pulseEngine = DailyPulseEngine()
    private val baselineEngine = BaselineEngine(DefaultEnglishTextProvider())

    private fun sampleDay(
        date: LocalDate,
        rhr: Int = 55,
        hrv: Double = 62.0,
        sleepMin: Int = 460,
        deepMin: Int = 92,
        remMin: Int = 105,
        awakeMin: Int = 14,
        bbMorning: Int = 82,
        bbMin: Int = 34,
        bbMax: Int = 86,
        avgStress: Int = 24,
        nightStress: Int = 13,
        steps: Int = 8200,
        modMin: Int = 20,
        vigMin: Int = 5
    ) = DailyMetric(
        date = date,
        steps = steps,
        rhr = rhr,
        hrv = hrv,
        sleepDurationMin = sleepMin,
        deepSleepMin = deepMin,
        remSleepMin = remMin,
        lightSleepMin = (sleepMin - deepMin - remMin).coerceAtLeast(60),
        awakeMin = awakeMin,
        bedtimeOffsetMin = -45,
        wakeTimeMin = 415,
        bodyBatteryMorning = bbMorning,
        bodyBatteryMin = bbMin,
        bodyBatteryMax = bbMax,
        avgStress = avgStress,
        nightStress = nightStress,
        respirationRate = 13.8,
        spo2 = 97.1,
        intensityMinutesModerate = modMin,
        intensityMinutesVigorous = vigMin
    )

    @Test
    fun sleepQualityScoreRewardsRestorativeSleepAndPenalizesFragmentedNight() {
        val goodNight = sampleDay(
            date = LocalDate.of(2026, 12, 25),
            sleepMin = 465,
            deepMin = 95,
            remMin = 110,
            awakeMin = 12,
            nightStress = 12
        )
        val poorNight = sampleDay(
            date = LocalDate.of(2026, 12, 25),
            sleepMin = 290,
            deepMin = 25,
            remMin = 35,
            awakeMin = 55,
            nightStress = 36
        )

        val goodScore = pulseEngine.scoreSingleNightSleep(goodNight, goalMinutes = 450)
        val poorScore = pulseEngine.scoreSingleNightSleep(poorNight, goalMinutes = 450)

        assertTrue("Good sleep should score >= 85 (was ${goodScore.score})", goodScore.score >= 85)
        assertEquals(SleepQualityGrade.EXCELLENT, goodScore.grade)
        assertTrue("Poor sleep should score < 55 (was ${poorScore.score})", poorScore.score < 55)
        assertEquals(SleepQualityGrade.POOR, poorScore.grade)
    }

    @Test
    fun bodyBatteryInterpolatesSafelyBetweenPeakAndMinAndTracksWhoMinutes() {
        val today = LocalDate.of(2026, 12, 25)
        val days = (14 downTo 0).map { offset ->
            sampleDay(
                date = today.minusDays(offset.toLong()),
                modMin = 15,
                vigMin = 5 // 25 intensity min/day -> 7d = 175 min (>= 150 WHO goal!)
            )
        }
        val workout = ActivityRecord(
            id = "run_today",
            date = today,
            name = "Morning Run",
            type = CanonicalTags.ACT_TYPE_RUNNING,
            durationMin = 42,
            distanceMeters = 7500.0,
            avgHr = 152,
            calories = 490,
            trainingLoad = 95
        )
        val baseline = baselineEngine.compute(days, emptySet())
        val result = pulseEngine.compute(
            dailyMetrics = days,
            activities = listOf(workout),
            baseline = baseline,
            readiness = null,
            profile = UserProfile(sleepGoalHours = 7.5),
            isRecoveryModeActive = false,
            today = today,
            nowTime = LocalTime.of(15, 0)
        )

        assertNotNull(result)
        val bb = result!!.bodyBattery
        assertTrue("Body battery ${bb.currentLevel} must lie within [${bb.minToday}, ${bb.morningPeak}]", bb.currentLevel in bb.minToday..bb.morningPeak)
        assertTrue("Overnight recharge should be positive", bb.overnightCharge > 0)
        assertEquals(7, bb.sparkline7d.size)

        val strain = result.strain
        assertTrue("Workout + steps should yield strain > 8.0 (was ${strain.score})", strain.score > 8.0)
        assertTrue("Strain must stay <= 21.0", strain.score <= 21.0)
        assertEquals(175, strain.weeklyIntensityMinutes)
        assertEquals(1.0f, strain.weeklyIntensityFraction, 0.001f)
    }

    @Test
    fun ansBalanceDetectsStrainedStateWhenHrvDropsAndRhrSpikes() {
        val today = LocalDate.of(2026, 12, 25)
        val history = (20 downTo 1).map { offset ->
            sampleDay(
                date = today.minusDays(offset.toLong()),
                rhr = 54 + (offset % 2),
                hrv = 64.0 + (offset % 3)
            )
        }
        val strainedToday = sampleDay(
            date = today,
            rhr = 65,
            hrv = 38.0,
            nightStress = 34
        )
        val allDays = history + strainedToday
        val baseline = baselineEngine.compute(allDays, emptySet())
        val result = pulseEngine.compute(
            dailyMetrics = allDays,
            activities = emptyList(),
            baseline = baseline,
            readiness = null,
            profile = UserProfile(),
            isRecoveryModeActive = true,
            today = today,
            nowTime = LocalTime.of(9, 0)
        )

        assertNotNull(result)
        assertEquals(AnsBalanceState.STRAINED, result!!.heartAns.ansState)
        assertTrue("Strained ANS score should be negative", result.heartAns.ansBalanceScore < -20)
        assertTrue("Recovery mode should keep strain target conservative", result.strain.targetHigh <= 7.0)
    }
}
