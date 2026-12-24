package com.garnew.app.domain.engine

import com.garnew.app.domain.model.CustomTag
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.Gender
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.JournalEntry
import com.garnew.app.domain.model.MetricStatus
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class DomainEnginesTest {

    private val baselineEngine = BaselineEngine()
    private val readinessEngine = ReadinessEngine()
    private val fitnessAgeEngine = FitnessAgeEngine()
    private val healthRadarEngine = HealthRadarEngine()
    private val habitCorrelationEngine = HabitCorrelationEngine()
    private val insightsTranslatorEngine = InsightsTranslatorEngine()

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
        // Dodajemy 3 dni choroby z bardzo niskim HRV i wysokim RHR w oknie 30-dniowym
        val sickDates = setOf(days[15].date, days[16].date, days[17].date)
        for (idx in 15..17) {
            days[idx] = days[idx].copy(hrv = 25.0, rhr = 76)
        }

        val withExclusion = baselineEngine.compute(days, sickDates)!!
        val withoutExclusion = baselineEngine.compute(days, emptySet())!!

        assertTrue(
            "Średnie HRV po wykluczeniu dni choroby powinno być wyraźnie wyższe",
            withExclusion.hrv.mean30d > withoutExclusion.hrv.mean30d + 2.0
        )
        assertTrue(
            "Średnie RHR po wykluczeniu dni choroby powinno być niższe",
            withExclusion.rhr.mean30d < withoutExclusion.rhr.mean30d - 1.0
        )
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
        assertTrue("Powinny być wykryte co najmniej 2 silne odchylenia", radar.severeCount >= 2)
        assertTrue(radar.medicalDisclaimerPl.contains("nie zastępuje konsultacji lekarskiej"))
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
        val days = buildHealthyDays(count = 32, sleepMin = 390, bodyBatteryMorning = 85) // 6h30m przy celu 7h30m -> dług senny 7*60 = 420 min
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

        assertTrue("Dług senny z 7 dni powinien być dodatni", normalReadiness.sleepDebt.debtMinutes7d >= 400)
        assertFalse(normalReadiness.movementGoal.isSuspendedForRecovery)
        assertTrue(recoveryReadiness.movementGoal.isSuspendedForRecovery)
        assertEquals(0, recoveryReadiness.movementGoal.targetSteps)
        assertTrue("W Trybie Regeneracji gotowość nie przekracza 50%", recoveryReadiness.score <= 50)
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
        assertTrue("Wiek sprawnościowy powinien być niższy niż metrykalny", result.fitnessAge < result.chronologicalAge)
        assertTrue("Tempo starzenia powinno być poniżej 1.0x", result.agingPace < 1.0)
        assertTrue("Powinna istnieć co najmniej 1 dźwignia poprawy", result.topLevers.isNotEmpty())
    }

    @Test
    fun habitCorrelationEngine_enforcesMinSampleAndDetectsAlcoholAndWalkImpactAndEarlySymptoms() {
        val days = buildHealthyDays(count = 35, hrv = 64.0, rhr = 55, sleepMin = 450, bodyBatteryMorning = 80)
        val journal = mutableListOf<JournalEntry>()

        // 5 dni z "Alkohol" -> następnego ranka HRV spada o 15 ms, RHR rośnie o 5 bpm
        val alcoholDays = listOf(2, 6, 10, 14, 18)
        // 5 dni z "Spacer" -> następnego ranka HRV rośnie o 8 ms, sen głęboki +20 min
        val walkDays = listOf(4, 8, 12, 16, 20)
        // 2 dni z "Ekran przed snem" -> za mało próby (2/4), powinno trafić do pendingHabits
        val screenDays = listOf(22, 24)
        // 2 epizody "Ból gardła" (dni 27 i 32), dzień przed każdym spadek HRV i wzrost RHR
        val symptomOnsets = listOf(27, 32)

        for (i in days.indices) {
            val date = days[i].date
            val habits = mutableListOf<String>()
            val symptoms = mutableListOf<String>()

            if (i in alcoholDays) habits += "Alkohol"
            if (i in walkDays) habits += "Spacer"
            if (i in screenDays) habits += "Ekran przed snem"
            if (i in symptomOnsets) symptoms += "Ból gardła"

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
            CustomTag("1", "Alkohol", TagCategory.HABIT),
            CustomTag("2", "Spacer", TagCategory.HABIT),
            CustomTag("3", "Ekran przed snem", TagCategory.HABIT)
        )

        val analysis = habitCorrelationEngine.analyze(days, journal, tags)

        val alcoholCorr = analysis.correlations.firstOrNull { it.tagLabel == "Alkohol" }
        val walkCorr = analysis.correlations.firstOrNull { it.tagLabel == "Spacer" }
        val pendingScreen = analysis.pendingHabits.firstOrNull { it.tagLabel == "Ekran przed snem" }

        assertNotNull("Alkohol powinien mieć wyliczoną korelację", alcoholCorr)
        assertFalse("Alkohol powinien wykazywać negatywny wpływ", alcoholCorr!!.isPositive)
        assertTrue(alcoholCorr.hrvDeltaPct < -10.0)

        assertNotNull("Spacer powinien mieć wyliczoną korelację", walkCorr)
        assertTrue("Spacer powinien wykazywać pozytywny wpływ", walkCorr!!.isPositive)
        assertTrue(walkCorr.deepSleepDeltaMin > 10.0)

        assertNotNull("Ekran przed snem powinien być w trakcie zbierania danych", pendingScreen)
        assertEquals(2, pendingScreen!!.daysLogged)
        assertEquals(4, pendingScreen.requiredDays)

        val throatSignal = analysis.earlySymptomSignals.firstOrNull { it.symptomLabel == "Ból gardła" }
        assertNotNull("Powinien zostać wykryty wczesny sygnał przed Bólem gardła", throatSignal)
        assertTrue(throatSignal!!.hrvChangeDayBeforePct < -10.0)
    }

    @Test
    fun insightsTranslatorEngine_producesPolishSummaryAndWatchNotification() {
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

        assertEquals("Dzień dobry", dailyInsights.greetingPl)
        assertEquals(2, dailyInsights.summarySentencesPl.size)
        assertTrue(dailyInsights.bedtimeAdvicePl.contains("Sugerowana pora snu"))

        val (watchTitle, watchBody) = insightsTranslatorEngine.formatMorningWatchNotification(
            readiness,
            fitnessAge,
            radar
        )
        assertTrue(watchTitle.startsWith("Garnew • Gotowość"))
        assertTrue(watchTitle.contains("Wiek:"))
        assertTrue(watchBody.isNotBlank())
    }
}
