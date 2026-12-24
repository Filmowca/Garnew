package com.garnew.app.domain.engine

import com.garnew.app.domain.model.CustomTag
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.Gender
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.JournalEntry
import com.garnew.app.domain.model.MetricStatus
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.model.UserProfile
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.domain.text.DefaultEnglishTextProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class DomainEnginesTest {

    private val text = DefaultEnglishTextProvider()
    private val baselineEngine = BaselineEngine(text)
    private val readinessEngine = ReadinessEngine(text)
    private val fitnessAgeEngine = FitnessAgeEngine(text)
    private val healthRadarEngine = HealthRadarEngine(text)
    private val habitCorrelationEngine = HabitCorrelationEngine(text)
    private val insightsTranslatorEngine = InsightsTranslatorEngine(text)

    private fun buildHealthyDays(
        count: Int = 35,
        endDate: LocalDate = LocalDate.of(2026, 5, 1),
        rhr: Int = 55,
        hrv: Double = 64.0,
        sleepMin: Int = 450,
        steps: Int = 9200,
        respiration: Double = 13.8,
        nightStress: Int = 15,
        spo2: Double = 97.0,
        bodyBatteryMorning: Int = 82
    ): MutableList<DailyMetric> {
        val start = endDate.minusDays((count - 1).toLong())
        return (0 until count).map { i ->
            DailyMetric(
                date = start.plusDays(i.toLong()),
                steps = steps + (i % 3) * 200,
                rhr = rhr + (i % 2),
                hrv = hrv + ((i % 3) - 1) * 1.5,
                sleepDurationMin = sleepMin,
                deepSleepMin = (sleepMin * 0.20).toInt(),
                remSleepMin = (sleepMin * 0.22).toInt(),
                lightSleepMin = (sleepMin * 0.58).toInt(),
                awakeMin = 16,
                bedtimeOffsetMin = -45,
                wakeTimeMin = 405,
                bodyBatteryMorning = bodyBatteryMorning,
                bodyBatteryMin = 25,
                bodyBatteryMax = bodyBatteryMorning + 3,
                avgStress = 24,
                nightStress = nightStress,
                respirationRate = respiration,
                spo2 = spo2,
                intensityMinutesModerate = 24,
                intensityMinutesVigorous = 8
            )
        }.toMutableList()
    }

    @Test
    fun baselineEngine_excludesSickDaysFromRollingMean() {
        val days = buildHealthyDays(count = 32, hrv = 65.0, rhr = 54)
        val sickDates = setOf(days[15].date, days[16].date, days[17].date)
        for (idx in 15..17) {
            days[idx] = days[idx].copy(hrv = 25.0, rhr = 76)
        }

        val withExclusion = baselineEngine.compute(days, sickDates)!!
        val withoutExclusion = baselineEngine.compute(days, emptySet())!!

        assertTrue(withExclusion.hrv.mean30d > withoutExclusion.hrv.mean30d + 2.0)
        assertTrue(withExclusion.rhr.mean30d < withoutExclusion.rhr.mean30d - 1.0)
        assertEquals(MetricStatus.NORMAL, withExclusion.hrv.status)
    }

    @Test
    fun healthRadarEngine_detectsAlertWhenTwoKeyMetricsDropSignificantly() {
        val days = buildHealthyDays(count = 32, hrv = 66.0, rhr = 54, respiration = 13.6, nightStress = 14)
        val lastIdx = days.lastIndex
        days[lastIdx] = days[lastIdx].copy(
            hrv = 42.0,
            rhr = 64,
            respirationRate = 16.2,
            nightStress = 30
        )

        val baseline = baselineEngine.compute(days, emptySet())!!
        val radar = healthRadarEngine.evaluate(baseline, isRecoveryModeActive = false)

        assertEquals(HealthRadarLevel.ALERT, radar.level)
        assertTrue(radar.severeCount >= 2)
        assertTrue(radar.medicalDisclaimer.contains("not medical advice"))
    }

    @Test
    fun healthRadarEngine_returnsNormalWhenAllMetricsWithinBaseline() {
        val days = buildHealthyDays(count = 32)
        val baseline = baselineEngine.compute(days, emptySet())!!
        val radar = healthRadarEngine.evaluate(baseline, isRecoveryModeActive = false)

        assertEquals(HealthRadarLevel.NORMAL, radar.level)
        assertEquals(0, radar.flaggedCount)
    }

    @Test
    fun readinessEngine_adaptsMovementGoalAndComputesSleepDebt() {
        val days = buildHealthyDays(count = 32, sleepMin = 390, bodyBatteryMorning = 85)
        val baseline = baselineEngine.compute(days, emptySet())!!
        val profile = UserProfile(birthDate = LocalDate.of(1994, 5, 15), gender = Gender.MALE, sleepGoalHours = 7.5)

        val normalReadiness = readinessEngine.compute(
            metrics = days,
            baseline = baseline,
            profile = profile,
            radarLevel = HealthRadarLevel.NORMAL,
            isRecoveryModeActive = false
        )
        val recoveryReadiness = readinessEngine.compute(
            metrics = days,
            baseline = baseline,
            profile = profile,
            radarLevel = HealthRadarLevel.ALERT,
            isRecoveryModeActive = true
        )

        assertTrue(normalReadiness.sleepDebt.debtMinutes7d >= 400)
        assertFalse(normalReadiness.movementGoal.isSuspendedForRecovery)
        assertTrue(recoveryReadiness.movementGoal.isSuspendedForRecovery)
        assertEquals(0, recoveryReadiness.movementGoal.targetSteps)
        assertTrue(recoveryReadiness.score <= 50)
    }

    @Test
    fun fitnessAgeEngine_rewardsHealthyHabitsWithLowerFitnessAgeAndSlowerPace() {
        val days = buildHealthyDays(
            count = 30,
            rhr = 50,
            hrv = 76.0,
            sleepMin = 470,
            steps = 10800
        )
        val profile = UserProfile(birthDate = LocalDate.of(1990, 1, 1), gender = Gender.MALE, sleepGoalHours = 7.5)
        val today = LocalDate.of(2026, 5, 1)

        val result = fitnessAgeEngine.compute(days, emptySet(), profile, today)

        assertEquals(5, result.pillars.size)
        assertTrue(result.fitnessAge < result.chronologicalAge)
        assertTrue(result.agingPace < 1.0)
        assertTrue(result.topLevers.isNotEmpty())
    }

    @Test
    fun habitCorrelationEngine_enforcesMinSampleAndDetectsAlcoholWalkAndEarlySymptoms() {
        val days = buildHealthyDays(count = 35, hrv = 64.0, rhr = 55, sleepMin = 450, bodyBatteryMorning = 80)
        val journal = mutableListOf<JournalEntry>()

        val alcoholDays = listOf(2, 6, 10, 14, 18)
        val walkDays = listOf(4, 8, 12, 16, 20)
        val screenDays = listOf(22, 24)
        val symptomOnsets = listOf(27, 32)

        for (i in days.indices) {
            val date = days[i].date
            val habits = mutableListOf<String>()
            val symptoms = mutableListOf<String>()

            if (i in alcoholDays) habits += CanonicalTags.HABIT_ALCOHOL
            if (i in walkDays) habits += CanonicalTags.HABIT_WALK
            if (i in screenDays) habits += CanonicalTags.HABIT_SCREEN_BED
            if (i in symptomOnsets) symptoms += CanonicalTags.SYM_SORE_THROAT

            if (i - 1 in alcoholDays) {
                days[i] = days[i].copy(hrv = 48.0, rhr = 61, bodyBatteryMorning = 56, deepSleepMin = 55)
            }
            if (i - 1 in walkDays) {
                days[i] = days[i].copy(hrv = 74.0, rhr = 52, bodyBatteryMorning = 92, deepSleepMin = 112)
            }
            if (i + 1 in symptomOnsets) {
                days[i] = days[i].copy(hrv = 51.0, rhr = 60)
            }

            if (habits.isNotEmpty() || symptoms.isNotEmpty()) {
                journal += JournalEntry(
                    date = date,
                    habits = habits,
                    symptoms = symptoms,
                    note = "",
                    isSickDay = i in symptomOnsets,
                    updatedAtEpochMs = 1L
                )
            }
        }

        val tags = listOf(
            CustomTag(CanonicalTags.HABIT_ALCOHOL, "Alcohol", TagCategory.HABIT),
            CustomTag(CanonicalTags.HABIT_WALK, "Walk", TagCategory.HABIT),
            CustomTag(CanonicalTags.HABIT_SCREEN_BED, "Screen before bed", TagCategory.HABIT)
        )

        val analysis = habitCorrelationEngine.analyze(days, journal, tags)

        val alcoholCorr = analysis.correlations.firstOrNull { it.tagKey == CanonicalTags.HABIT_ALCOHOL }
        val walkCorr = analysis.correlations.firstOrNull { it.tagKey == CanonicalTags.HABIT_WALK }
        val pendingScreen = analysis.pendingHabits.firstOrNull { it.tagKey == CanonicalTags.HABIT_SCREEN_BED }

        assertNotNull(alcoholCorr)
        assertFalse(alcoholCorr!!.isPositive)
        assertTrue(alcoholCorr.hrvDeltaPct < -10.0)

        assertNotNull(walkCorr)
        assertTrue(walkCorr!!.isPositive)
        assertTrue(walkCorr.deepSleepDeltaMin > 10.0)

        assertNotNull(pendingScreen)
        assertEquals(2, pendingScreen!!.daysLogged)
        assertEquals(4, pendingScreen.requiredDays)

        val throatSignal = analysis.earlySymptomSignals.firstOrNull { it.symptomKey == CanonicalTags.SYM_SORE_THROAT }
        assertNotNull(throatSignal)
        assertTrue(throatSignal!!.hrvChangeDayBeforePct < -10.0)
    }

    @Test
    fun insightsTranslatorEngine_producesLocalizedSummaryAndWatchNotification() {
        val days = buildHealthyDays(count = 32)
        val baseline = baselineEngine.compute(days, emptySet())!!
        val profile = UserProfile()
        val radar = healthRadarEngine.evaluate(baseline, isRecoveryModeActive = false)
        val readiness = readinessEngine.compute(days, baseline, profile, radar.level, false)
        val fitnessAge = fitnessAgeEngine.compute(days, emptySet(), profile)

        val dailyInsights = insightsTranslatorEngine.buildDailyInsights(
            today = days.last(),
            baseline = baseline,
            readiness = readiness,
            radar = radar,
            fitnessAge = fitnessAge,
            nowTime = LocalTime.of(8, 30)
        )

        assertEquals("Good morning", dailyInsights.greeting)
        assertTrue(dailyInsights.shortCaption.isNotBlank())
        assertTrue(dailyInsights.shortCaption.split(" ").size <= 6)
        assertTrue(dailyInsights.bedtimeShort.contains(":"))
        assertEquals(2, dailyInsights.summarySentences.size)
        assertTrue(dailyInsights.bedtimeAdvice.contains("Suggested bedtime"))

        val (watchTitle, watchBody) = insightsTranslatorEngine.formatMorningWatchNotification(
            readiness,
            fitnessAge,
            radar
        )
        assertTrue(watchTitle.startsWith("Garnew • Readiness"))
        assertTrue(watchTitle.contains("Age:"))
        assertTrue(watchBody.isNotBlank())
    }
}
