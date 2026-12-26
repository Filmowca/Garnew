package com.garnew.app.domain.engine

import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.FitnessAgeResult
import com.garnew.app.domain.model.FitnessPillar
import com.garnew.app.domain.model.Gender
import com.garnew.app.domain.model.MetricOrigin
import com.garnew.app.domain.model.UserProfile
import com.garnew.app.domain.text.GarnewTextProvider
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Fitness Age & Aging Pace Engine based on 5 transparent 30-day pillars (excluding sick days):
 * 1. Resting Heart Rate (RHR)
 * 2. Heart Rate Variability (HRV)
 * 3. Sleep Regularity & Duration
 * 4. Average Daily Steps
 * 5. Weekly Intensity Minutes (WHO 150 min/week benchmark)
 */
@Singleton
class FitnessAgeEngine @Inject constructor(
    private val text: GarnewTextProvider
) {

    fun compute(
        metrics: List<DailyMetric>,
        sickDates: Set<LocalDate>,
        profile: UserProfile,
        today: LocalDate = LocalDate.now()
    ): FitnessAgeResult {
        val chronologicalAge = profile.chronologicalAgeYears(today).coerceIn(16.0, 95.0)
        val sorted = metrics.sortedBy { it.date }
        val last30Clean = sorted.takeLast(30).filter { it.date !in sickDates }
            .ifEmpty { sorted.takeLast(30) }

        val locale = text.currentLocale()
        if (last30Clean.isEmpty()) {
            val formattedPace = String.format(locale, "%.2fx", 1.0)
            return FitnessAgeResult(
                chronologicalAge = round1(chronologicalAge),
                fitnessAge = round1(chronologicalAge),
                deltaYears = 0.0,
                formattedDelta = text.formatYearsDelta(0.0),
                agingPace = 1.0,
                agingPaceLabel = text.agingPaceLabel(1.0, formattedPace),
                pillars = emptyList(),
                topLevers = emptyList()
            )
        }

        val pillars = mutableListOf<FitnessPillar>()

        // 1. Resting Heart Rate (only days with real RHR > 0)
        val validRhr = last30Clean.map { it.rhr.toDouble() }.filter { it > 0.0 }
        if (validRhr.isNotEmpty()) {
            val avgRhr = validRhr.average()
            val refRhr = if (profile.gender == Gender.FEMALE) 63.0 else 60.0
            val rhrImpact = round1(((avgRhr - refRhr) / 4.2).coerceIn(-2.5, 2.5))
            val rhrNorm = ((72.0 - avgRhr) / 24.0).toFloat().coerceIn(0f, 1f)
            val (rhrName, rhrCurrent, rhrTarget) = text.pillarRhr(avgRhr.roundToInt(), (refRhr - 3).roundToInt())
            pillars += FitnessPillar(
                id = "rhr",
                name = rhrName,
                currentSummary = rhrCurrent,
                targetSummary = rhrTarget,
                ageImpactYears = rhrImpact,
                formattedImpact = text.formatYearsDelta(rhrImpact),
                scoreNormalized = rhrNorm,
                tip = text.pillarRhrTip()
            )
        }

        // 2. Heart Rate Variability (only days with real HRV > 0)
        // Non-linear exponential age curve (Nunan et al. 2010 / Sammito & Bockelmann 2016)
        val validHrv = last30Clean.map { it.hrv }.filter { it > 0.0 }
        if (validHrv.isNotEmpty()) {
            val avgHrv = validHrv.average()
            val expectedHrvForAge = (76.0 * exp(-0.017 * (chronologicalAge - 20.0).coerceAtLeast(0.0))).coerceIn(26.0, 76.0)
            val hrvImpact = round1(((expectedHrvForAge - avgHrv) / 11.0).coerceIn(-2.5, 2.5))
            val hrvNorm = ((avgHrv - (expectedHrvForAge - 22.0)) / 44.0).toFloat().coerceIn(0f, 1f)
            val (hrvName, hrvCurrent, hrvTarget) = text.pillarHrv(avgHrv.roundToInt(), expectedHrvForAge.roundToInt())
            pillars += FitnessPillar(
                id = "hrv",
                name = hrvName,
                currentSummary = hrvCurrent,
                targetSummary = hrvTarget,
                ageImpactYears = hrvImpact,
                formattedImpact = text.formatYearsDelta(hrvImpact),
                scoreNormalized = hrvNorm,
                tip = text.pillarHrvTip()
            )
        }

        // 3. Sleep Regularity & Duration (only days with real sleep > 0)
        val validSleep = last30Clean.filter { it.sleepDurationMin > 0 }
        if (validSleep.isNotEmpty()) {
            val avgSleepMin = validSleep.map { it.sleepDurationMin.toDouble() }.average()
            val goalSleepMin = profile.sleepGoalHours * 60.0
            val sleepDeficitHours = ((goalSleepMin - avgSleepMin) / 60.0).coerceAtLeast(-0.5)

            val bedtimeOffsets = validSleep.filter { it.bedtimeOffsetMin != 0 }.map { it.bedtimeOffsetMin.toDouble() }
            val bedtimeSdMin = if (bedtimeOffsets.size > 1) {
                val bedtimeMean = bedtimeOffsets.average()
                sqrt(bedtimeOffsets.sumOf { (it - bedtimeMean) * (it - bedtimeMean) } / (bedtimeOffsets.size - 1))
            } else {
                20.0
            }
            val regularityPenalty = ((bedtimeSdMin - 25.0) / 30.0).coerceIn(-0.6, 1.4)
            val durationPenalty = (sleepDeficitHours * 1.1).coerceIn(-0.8, 1.4)
            val sleepImpact = round1((regularityPenalty + durationPenalty).coerceIn(-1.6, 2.2))
            val sleepNorm = (1.0 - ((sleepImpact + 1.6) / 3.8)).toFloat().coerceIn(0f, 1f)
            val (sleepName, sleepCurrent, sleepTarget) = text.pillarSleep(
                ReadinessEngine.formatDuration(avgSleepMin.roundToInt()),
                bedtimeSdMin.roundToInt(),
                ReadinessEngine.formatDuration(goalSleepMin.roundToInt())
            )
            pillars += FitnessPillar(
                id = "sleep",
                name = sleepName,
                currentSummary = sleepCurrent,
                targetSummary = sleepTarget,
                ageImpactYears = sleepImpact,
                formattedImpact = text.formatYearsDelta(sleepImpact),
                scoreNormalized = sleepNorm,
                tip = text.pillarSleepTip()
            )
        }

        // 4. Average Daily Steps (exclude unworn 0-step days so missing watch days don't distort!)
        val wornSteps = last30Clean.map { it.steps.toDouble() }.filter { it > 0.0 }
        if (wornSteps.isNotEmpty()) {
            val avgSteps = wornSteps.average()
            val stepsImpact = round1(((7500.0 - avgSteps) / 2100.0).coerceIn(-1.8, 1.8))
            val stepsNorm = ((avgSteps - 3000.0) / 8000.0).toFloat().coerceIn(0f, 1f)
            val stepsFormatted = formatThousands(avgSteps.roundToInt())
            val (stepsName, stepsCurrent, stepsTarget) = text.pillarSteps(stepsFormatted)
            pillars += FitnessPillar(
                id = "steps",
                name = stepsName,
                currentSummary = stepsCurrent,
                targetSummary = stepsTarget,
                ageImpactYears = stepsImpact,
                formattedImpact = text.formatYearsDelta(stepsImpact),
                scoreNormalized = stepsNorm,
                tip = text.pillarStepsTip()
            )
        }

        // 5. Weekly Intensity Minutes (only include if user has any tracked intensity or worn days)
        if (wornSteps.isNotEmpty() || last30Clean.any { it.totalIntensityMinutes > 0 }) {
            val weeklyIntensity = (last30Clean.map { it.totalIntensityMinutes.toDouble() }.average()) * 7.0
            val intensityImpact = round1(((150.0 - weeklyIntensity) / 95.0).coerceIn(-1.8, 1.8))
            val intensityNorm = (weeklyIntensity / 240.0).toFloat().coerceIn(0f, 1f)
            val (intName, intCurrent, intTarget) = text.pillarIntensity(weeklyIntensity.roundToInt())
            pillars += FitnessPillar(
                id = "intensity",
                name = intName,
                currentSummary = intCurrent,
                targetSummary = intTarget,
                ageImpactYears = intensityImpact,
                formattedImpact = text.formatYearsDelta(intensityImpact),
                scoreNormalized = intensityNorm,
                tip = text.pillarIntensityTip()
            )
        }

        // API-First Priority: use official Garmin Fitness Age when present in synced metrics;
        // otherwise fall back to Garnew's 5-pillar local calculation.
        val apiFitnessDay = sorted.lastOrNull { (it.garminFitnessAge ?: 0.0) > 0.0 }
        val hasApiFitnessAge = apiFitnessDay?.garminFitnessAge != null

        val effectiveChrono = round1(
            (apiFitnessDay?.garminChronologicalAge ?: chronologicalAge).coerceIn(16.0, 99.0)
        )
        val calculatedDelta = round1(pillars.sumOf { it.ageImpactYears }.coerceIn(-9.0, 9.0))
        val fitnessAge = if (hasApiFitnessAge) {
            round1(apiFitnessDay!!.garminFitnessAge!!.coerceIn(16.0, 99.0))
        } else {
            round1((effectiveChrono + calculatedDelta).coerceIn(16.0, 99.0))
        }
        val totalDelta = round1(fitnessAge - effectiveChrono)
        val origin = if (hasApiFitnessAge) MetricOrigin.GARMIN_API else MetricOrigin.CALCULATED
        val achievable = apiFitnessDay?.garminAchievableFitnessAge?.let(::round1)

        val agingPace = (((1.0 + totalDelta * 0.06).coerceIn(0.65, 1.45)) * 100.0).roundToInt() / 100.0
        val paceFormatted = String.format(locale, "%.2fx", agingPace)

        val topLevers = pillars
            .sortedByDescending { it.ageImpactYears }
            .take(2)
            .filter { it.ageImpactYears > -0.3 || it.scoreNormalized < 0.75 }
            .ifEmpty { if (pillars.isNotEmpty()) listOf(pillars.minBy { it.scoreNormalized }) else emptyList() }

        return FitnessAgeResult(
            chronologicalAge = effectiveChrono,
            fitnessAge = fitnessAge,
            deltaYears = totalDelta,
            formattedDelta = text.formatYearsDelta(totalDelta),
            agingPace = agingPace,
            agingPaceLabel = text.agingPaceLabel(agingPace, paceFormatted),
            pillars = pillars,
            topLevers = topLevers,
            origin = origin,
            achievableFitnessAge = achievable
        )
    }

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0

    private fun formatThousands(value: Int): String =
        String.format(text.currentLocale(), "%,d", value)
}
