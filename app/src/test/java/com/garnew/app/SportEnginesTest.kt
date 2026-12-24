package com.garnew.app

import com.garnew.app.domain.engine.FormComparatorEngine
import com.garnew.app.domain.engine.HeartRateZoneCalculator
import com.garnew.app.domain.engine.StreakAndBadgeEngine
import com.garnew.app.domain.engine.TrainingLoadEngine
import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.ActivitySeriesPoint
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.HrZoneConfig
import com.garnew.app.domain.model.HrZoneMethod
import com.garnew.app.domain.model.JournalEntry
import com.garnew.app.domain.model.TrainingStatus
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.domain.text.DefaultEnglishTextProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SportEnginesTest {

    private val text = DefaultEnglishTextProvider()
    private val hrZoneCalculator = HeartRateZoneCalculator()
    private val trainingLoadEngine = TrainingLoadEngine(text)
    private val formComparatorEngine = FormComparatorEngine()
    private val streakEngine = StreakAndBadgeEngine()

    @Test
    fun heartRateZoneCalculator_supportsAllThreeMethodsAndCustomBounds() {
        val hrMaxZones = hrZoneCalculator.calculateZones(
            HrZoneConfig(method = HrZoneMethod.PERCENT_HRMAX, maxHr = 200),
            restingHrBpm = 50
        )
        assertEquals(5, hrMaxZones.size)
        assertEquals(120, hrMaxZones[0].maxBpm)
        assertEquals(140, hrMaxZones[1].maxBpm)
        assertEquals(180, hrMaxZones[3].maxBpm)

        val karvonenZones = hrZoneCalculator.calculateZones(
            HrZoneConfig(method = HrZoneMethod.HRR_KARVONEN, maxHr = 200),
            restingHrBpm = 50
        )
        // Reserve = 150 -> Z1 max = 50 + 0.6 * 150 = 140
        assertEquals(140, karvonenZones[0].maxBpm)
        assertEquals(185, karvonenZones[3].maxBpm)

        val lthrZones = hrZoneCalculator.calculateZones(
            HrZoneConfig(method = HrZoneMethod.PERCENT_LTHR, maxHr = 195, lthr = 170),
            restingHrBpm = 54
        )
        assertEquals(170, lthrZones[3].maxBpm)

        val customZones = hrZoneCalculator.calculateZones(
            HrZoneConfig(maxHr = 190, customUpperBounds = listOf(125, 145, 160, 175)),
            restingHrBpm = 55
        )
        assertEquals(125, customZones[0].maxBpm)
        assertEquals(175, customZones[3].maxBpm)
        assertEquals(190, customZones[4].maxBpm)
    }

    @Test
    fun heartRateZoneCalculator_computesDistributionFromSeries() {
        val series = listOf(
            ActivitySeriesPoint(1.0, 128, 350, 100.0, 170, 220),
            ActivitySeriesPoint(2.0, 142, 340, 102.0, 172, 230),
            ActivitySeriesPoint(3.0, 144, 338, 104.0, 172, 235),
            ActivitySeriesPoint(4.0, 165, 310, 105.0, 178, 280),
            ActivitySeriesPoint(5.0, 182, 295, 105.0, 184, 320)
        )
        val act = ActivityRecord(
            id = "a1",
            date = LocalDate.of(2026, 4, 10),
            name = "Tempo Run",
            type = CanonicalTags.ACT_TYPE_RUNNING,
            durationMin = 50,
            distanceMeters = 9000.0,
            avgHr = 152,
            calories = 520,
            trainingLoad = 95,
            series = series
        )
        val dist = hrZoneCalculator.computeDistribution(
            act,
            HrZoneConfig(method = HrZoneMethod.PERCENT_HRMAX, maxHr = 200)
        )
        assertEquals(5, dist.size)
        assertEquals(1.0f, dist.sumOf { it.fraction.toDouble() }.toFloat(), 0.01f)
        assertTrue(dist.any { it.minutes > 0 })
    }

    @Test
    fun trainingLoadEngine_detectsOverreachingAndHiddenFatigueAndWhatToday() {
        val today = LocalDate.of(2026, 4, 20)
        // Build 3 weeks of light base + sudden heavy spike in last 5 days
        val activities = mutableListOf<ActivityRecord>()
        for (d in 8..27) {
            if (d % 4 == 0) {
                activities += ActivityRecord(
                    id = "base_$d",
                    date = today.minusDays(d.toLong()),
                    name = "Easy Run",
                    type = CanonicalTags.ACT_TYPE_RUNNING,
                    durationMin = 30,
                    distanceMeters = 5000.0,
                    avgHr = 136,
                    calories = 310,
                    trainingLoad = 45,
                    vo2MaxEstimate = 47.0,
                    rpe = 4
                )
            }
        }
        // Recent heavy spike + 2 low-HR sessions rated high RPE (8 & 9) -> hidden fatigue
        for (d in 1..4) {
            activities += ActivityRecord(
                id = "spike_$d",
                date = today.minusDays(d.toLong()),
                name = "Heavy Session",
                type = CanonicalTags.ACT_TYPE_RUNNING,
                durationMin = 55,
                distanceMeters = 9500.0,
                avgHr = if (d <= 2) 124 else 162,
                calories = 600,
                trainingLoad = 120,
                vo2MaxEstimate = 48.4,
                rpe = if (d <= 2) 8 else 7
            )
        }

        val result = trainingLoadEngine.analyze(
            activities = activities,
            dailyMetrics = emptyList(),
            baseline = null,
            readiness = null,
            radar = null,
            hrConfig = HrZoneConfig(maxHr = 190),
            today = today
        )

        assertTrue("ACWR should indicate overreaching (>1.38), was ${result.acwr}", result.acwr > 1.38)
        assertEquals(TrainingStatus.OVERREACHING, result.status)
        assertTrue("Hidden fatigue should trigger for >=2 low-HR high-RPE workouts", result.hiddenFatigueDetected)
        assertEquals(84, result.heatmapDays.size)
        assertEquals("WALK", result.whatToday.level)
        assertTrue(result.racePredictions.fiveKmSec in 900..2400)
        assertTrue(result.personalRecords.isNotEmpty())
    }

    @Test
    fun formComparatorEngine_detectsImprovedAerobicEfficiency() {
        val earlier = ActivityRecord(
            id = "old",
            date = LocalDate.of(2026, 3, 1),
            name = "Park Run",
            type = CanonicalTags.ACT_TYPE_RUNNING,
            durationMin = 30,
            distanceMeters = 5000.0, // 6:00/km
            avgHr = 158,
            calories = 380,
            trainingLoad = 75
        )
        val recent = ActivityRecord(
            id = "new",
            date = LocalDate.of(2026, 4, 15),
            name = "Park Run",
            type = CanonicalTags.ACT_TYPE_RUNNING,
            durationMin = 28,
            distanceMeters = 5000.0, // 5:36/km
            avgHr = 148,
            calories = 360,
            trainingLoad = 68
        )

        val pair = formComparatorEngine.findDefaultPair(listOf(earlier, recent))
        assertNotNull(pair)
        val cmp = formComparatorEngine.compare(earlier, recent)
        assertTrue("Faster pace should be negative delta", cmp.paceDeltaSecPerKm < 0)
        assertEquals(-10, cmp.hrDeltaBpm)
        assertTrue("Efficiency should increase substantially", cmp.aerobicEfficiencyDeltaPct > 10.0)
        assertEquals("BETTER", cmp.verdictKey)
    }

    @Test
    fun streakEngine_illnessShieldFreezesStreaksDuringSickDays() {
        val today = LocalDate.of(2026, 4, 20)
        val metrics = mutableListOf<DailyMetric>()
        val journals = mutableListOf<JournalEntry>()

        // 5 active days, then 2 sick days with low steps, then 2 active days before today
        for (offset in 0..8) {
            val d = today.minusDays(offset.toLong())
            val isSick = offset == 2 || offset == 3
            metrics += DailyMetric(
                date = d,
                steps = if (isSick) 1500 else 8500,
                rhr = 55,
                hrv = 60.0,
                sleepDurationMin = if (isSick) 300 else 460,
                deepSleepMin = 85,
                remSleepMin = 95,
                lightSleepMin = 280,
                awakeMin = 15,
                bedtimeOffsetMin = -45,
                wakeTimeMin = 415,
                bodyBatteryMorning = 80,
                bodyBatteryMin = 30,
                bodyBatteryMax = 84,
                avgStress = 25,
                nightStress = 15,
                respirationRate = 13.8,
                spo2 = 97.0,
                intensityMinutesModerate = if (isSick) 0 else 30,
                intensityMinutesVigorous = 0
            )
            journals += JournalEntry(
                date = d,
                habits = if (isSick) emptyList() else listOf(CanonicalTags.HABIT_WALK),
                symptoms = if (isSick) listOf(CanonicalTags.SYM_COLD) else emptyList(),
                note = "",
                isSickDay = isSick,
                updatedAtEpochMs = 0L
            )
        }

        val summary = streakEngine.evaluate(
            dailyMetrics = metrics,
            journalEntries = journals,
            sleepGoalHours = 7.5,
            isRecoveryModeActive = false,
            today = today
        )

        // 9 days total minus 2 sick (shielded) days = 7 unbroken movement streak days!
        assertEquals(7, summary.movementStreakDays)
        assertEquals(7, summary.sleepStreakDays)
        assertEquals(2, summary.shieldedDaysCount)
        assertFalse(summary.isCurrentlyShielded)
        assertTrue("illness_shield" in summary.badgesEarned)
    }
}
