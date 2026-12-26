package com.garnew.app.domain.engine

import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.AlgorithmConfig
import com.garnew.app.domain.model.BaselineSnapshot
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.GearItem
import com.garnew.app.domain.model.Gender
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.HealthRadarResult
import com.garnew.app.domain.model.HeatmapDay
import com.garnew.app.domain.model.HrZoneConfig
import com.garnew.app.domain.model.LoadFocusHint
import com.garnew.app.domain.model.LoadFocusResult
import com.garnew.app.domain.model.MetricOrigin
import com.garnew.app.domain.model.PainLog
import com.garnew.app.domain.model.PersonalRecord
import com.garnew.app.domain.model.RacePredictions
import com.garnew.app.domain.model.ReadinessResult
import com.garnew.app.domain.model.RecurringPainWarning
import com.garnew.app.domain.model.TrainingLoadResult
import com.garnew.app.domain.model.TrainingStatus
import com.garnew.app.domain.model.UserProfile
import com.garnew.app.domain.model.WhatTodaySuggestion
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.domain.text.GarnewTextProvider
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Local deterministic sports physiology engine:
 * - Banister-inspired TRIMP per activity (HR reserve or RPE fallback),
 * - ACWR (7-day Acute vs 28-day Chronic Workload Ratio) & Garmin-style Training Status,
 * - Dynamic Recovery Time (hours) adjusted by overnight HRV & sleep debt,
 * - VO2 Max trend, Riegel race time predictions (5K / 10K / HM) & Personal Records (PR),
 * - "What today?" graphic recommendation,
 * - Hidden Fatigue detector (low-HR sessions repeatedly rated high RPE ≥ 7),
 * - 12-week (84-day) GitHub-style Activity Heatmap.
 */
@Singleton
class TrainingLoadEngine @Inject constructor(
    private val text: GarnewTextProvider
) {

    fun calculateTrimp(
        activity: ActivityRecord,
        restingHr: Int = 56,
        maxHr: Int = 188,
        gender: Gender = Gender.MALE
    ): Double {
        if (activity.trainingLoad > 0) return activity.trainingLoad.toDouble()
        val duration = activity.durationMin.coerceAtLeast(1).toDouble()
        if (activity.avgHr > restingHr + 15) {
            val hrr = ((activity.avgHr - restingHr).toDouble() / (maxHr - restingHr).coerceAtLeast(60)).coerceIn(0.15, 1.0)
            // Banister (1991) sex-specific exponential lactate weighting
            val (yCoeff, kExp) = if (gender == Gender.FEMALE) 0.86 to 1.67 else 0.64 to 1.92
            return (duration * hrr * yCoeff * exp(kExp * hrr)).coerceIn(5.0, 400.0)
        }
        val rpeFactor = (activity.rpe ?: 5).coerceIn(1, 10) / 5.0
        return (duration * 1.15 * rpeFactor).coerceIn(5.0, 300.0)
    }

    fun analyze(
        activities: List<ActivityRecord>,
        dailyMetrics: List<DailyMetric>,
        baseline: BaselineSnapshot?,
        readiness: ReadinessResult?,
        radar: HealthRadarResult?,
        hrConfig: HrZoneConfig = HrZoneConfig(),
        today: LocalDate = LocalDate.now(),
        config: AlgorithmConfig = AlgorithmConfig(),
        profile: UserProfile = UserProfile(),
        hrZonesSyncedFromApi: Boolean = false
    ): TrainingLoadResult {
        val realRhr = baseline?.rhr?.takeIf { it.sampleSize > 0 && it.mean30d > 0.0 }?.mean30d?.roundToInt()
            ?: dailyMetrics.lastOrNull { it.rhr > 0 }?.rhr
            ?: 0
        val rhrForTrimp = if (realRhr > 0) realRhr else 56
        // Tanaka et al. (2001, JACC): HRmax = 208 - 0.7 * age when user has not synced/customized HRmax
        val tanakaMaxHr = (208.0 - 0.7 * profile.chronologicalAgeYears(today)).roundToInt().coerceIn(140, 210)
        val maxHr = if (hrZonesSyncedFromApi || hrConfig.maxHr != 188) hrConfig.maxHr else tanakaMaxHr

        // Daily total load map across last 84 days
        val loadByDate = mutableMapOf<LocalDate, Double>()
        activities.forEach { act ->
            val trimp = calculateTrimp(act, rhrForTrimp, maxHr, profile.gender)
            loadByDate[act.date] = (loadByDate[act.date] ?: 0.0) + trimp
        }

        // Williams et al. (2017, BJSM): EWMA ACWR (lambda_a = 2/8 = 0.25, lambda_c = 2/29 ~= 0.069)
        val lambdaAcute = 2.0 / (7.0 + 1.0)
        val lambdaChronic = 2.0 / (28.0 + 1.0)
        var acuteEwma = loadByDate[today.minusDays(41)] ?: 0.0
        var chronicEwma = acuteEwma
        for (offset in 40 downTo 0) {
            val dayLoad = loadByDate[today.minusDays(offset.toLong())] ?: 0.0
            acuteEwma = dayLoad * lambdaAcute + (1.0 - lambdaAcute) * acuteEwma
            chronicEwma = dayLoad * lambdaChronic + (1.0 - lambdaChronic) * chronicEwma
        }

        val acuteAvg = acuteEwma
        val chronicAvg = chronicEwma
        val acwr = if (chronicAvg >= 4.0) {
            ((acuteAvg / chronicAvg) * 100.0).roundToInt() / 100.0
        } else if (acuteAvg > 0.5) {
            1.0
        } else {
            0.0
        }

        // API-First Priority for VO2 Max (Zero-Guesswork Rule):
        // 1. Official Garmin MaxMet daily VO2 Max (`garminVo2Max`)
        // 2. Official Garmin activity VO2 Max (`vo2MaxEstimate`)
        // 3. Uth-Sorensen fallback ONLY when real RHR > 0 exists (otherwise 0.0 -> UI hides VO2 & predictions!)
        val dailyApiVo2 = dailyMetrics
            .sortedBy { it.date }
            .mapNotNull { it.garminVo2Max?.takeIf { v -> v in 15.0..95.0 } }
        val activityApiVo2 = activities
            .sortedBy { it.date }
            .mapNotNull { it.vo2MaxEstimate?.takeIf { v -> v in 15.0..95.0 } }
        val apiVo2Samples = if (dailyApiVo2.isNotEmpty()) dailyApiVo2 else activityApiVo2
        val vo2MaxOrigin = if (apiVo2Samples.isNotEmpty()) MetricOrigin.GARMIN_API else MetricOrigin.CALCULATED
        val vo2Trend = when {
            apiVo2Samples.isNotEmpty() -> apiVo2Samples.takeLast(8)
            realRhr > 0 -> listOf(estimateVo2MaxFallback(realRhr, maxHr))
            else -> emptyList()
        }
        val currentVo2 = vo2Trend.lastOrNull()?.let { ((it * 10.0).roundToInt() / 10.0) } ?: 0.0
        val vo2Rising = vo2Trend.size >= 2 && (vo2Trend.last() - vo2Trend.first()) >= 0.3

        val status = when {
            radar?.isRecoveryModeActive == true || radar?.level == HealthRadarLevel.ALERT -> TrainingStatus.RECOVERY
            acwr > 1.38 -> TrainingStatus.OVERREACHING
            acwr in 0.85..1.35 && (vo2Rising || (readiness?.score ?: 70) >= 65) -> TrainingStatus.PRODUCTIVE
            acwr in 0.78..1.38 -> TrainingStatus.MAINTAINING
            acwr < 0.65 && chronicAvg > 8.0 -> TrainingStatus.DETRAINING
            else -> TrainingStatus.RECOVERY
        }

        // Dynamic Recovery Time (hours remaining), modulated by HRV z-score and sleep debt
        val latestWork = activities
            .filter { !it.date.isAfter(today) }
            .maxByOrNull { it.date }
        val baseRecoveryHrs = if (latestWork != null) {
            val daysAgo = ChronoUnit.DAYS.between(latestWork.date, today).coerceAtLeast(0L)
            val load = calculateTrimp(latestWork, rhrForTrimp, maxHr, profile.gender)
            val initialHrs = (load * 0.42).coerceIn(6.0, 56.0)
            (initialHrs - daysAgo * 22.0).coerceAtLeast(0.0)
        } else {
            0.0
        }
        val hrvZ = baseline?.hrv?.zScore ?: 0.0
        val hrvModifier = when {
            hrvZ <= -1.3 -> 1.35
            hrvZ <= -0.6 -> 1.15
            hrvZ >= 0.8 -> 0.82
            else -> 1.0
        }
        val sleepDebtMin = readiness?.sleepDebt?.debtMinutes7d ?: 0
        val sleepBonusHrs = if (sleepDebtMin > 90) 6.0 else if (sleepDebtMin > 45) 3.0 else 0.0
        val recoveryMult = config.clamped().recoveryTimeMultiplier
        val recoveryHours = if (radar?.isRecoveryModeActive == true) {
            48
        } else {
            ((baseRecoveryHrs * hrvModifier + sleepBonusHrs) * recoveryMult).roundToInt().coerceIn(0, 72)
        }

        // Hidden fatigue detection: ≥2 recent (14d) low-HR workouts (HR < 72% HRmax) rated RPE ≥ 7
        val recent14 = activities.filter { !it.date.isBefore(today.minusDays(14)) }
        val lowHrHighRpeCount = recent14.count { act ->
            val rpe = act.rpe ?: return@count false
            val lowHrThreshold = (maxHr * 0.72).roundToInt()
            act.avgHr in 70..lowHrThreshold && rpe >= 7
        }
        val hiddenFatigue = lowHrHighRpeCount >= 2

        // "What today?" suggestion
        val readinessScore = readiness?.score ?: 70
        val suggestionLevel = when {
            radar?.isRecoveryModeActive == true || radar?.level == HealthRadarLevel.ALERT || recoveryHours >= 34 -> "REST"
            hiddenFatigue || radar?.level == HealthRadarLevel.CAUTION || readinessScore < 55 || acwr > 1.38 || recoveryHours >= 18 -> "WALK"
            readinessScore >= 78 && acwr <= 1.22 && recoveryHours <= 8 -> "TEMPO"
            else -> "ZONE2"
        }
        val whatToday = WhatTodaySuggestion(
            level = suggestionLevel,
            shortTitle = text.whatTodayShort(suggestionLevel),
            detailExplanation = text.whatTodayDetail(suggestionLevel),
            targetMinutes = when (suggestionLevel) {
                "REST" -> 0
                "WALK" -> 20
                "ZONE2" -> 30
                else -> 40
            }
        )

        val predictions = calculateRacePredictions(currentVo2)
        val prs = computePersonalRecords(activities)

        // 12-week (84 days) Activity Heatmap
        val heatmap = (83 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val dayLoad = (loadByDate[d] ?: 0.0).roundToInt()
            val intensity = when {
                dayLoad <= 0 -> 0
                dayLoad < 35 -> 1
                dayLoad < 75 -> 2
                dayLoad < 120 -> 3
                else -> 4
            }
            HeatmapDay(date = d, load = dayLoad, intensityLevel = intensity)
        }

        val loadFocus = computeLoadFocus(activities, rhrForTrimp, maxHr, today, profile.gender)

        return TrainingLoadResult(
            acuteLoad7d = (acuteAvg * 10.0).roundToInt() / 10.0,
            chronicLoad28d = (chronicAvg * 10.0).roundToInt() / 10.0,
            acwr = acwr,
            status = status,
            recoveryHoursRemaining = recoveryHours,
            vo2Max = currentVo2,
            vo2MaxTrend = vo2Trend,
            vo2MaxOrigin = vo2MaxOrigin,
            racePredictions = predictions,
            personalRecords = prs,
            whatToday = whatToday,
            hiddenFatigueDetected = hiddenFatigue,
            heatmapDays = heatmap,
            loadFocus = loadFocus
        )
    }

    /**
     * Garmin-style 4-week Load Focus: splits 28-day workout load into
     * Low Aerobic (Z1–Z2), High Aerobic (Z3–Z4), and Anaerobic (Z5) with optimal target bands.
     */
    internal fun computeLoadFocus(
        activities: List<ActivityRecord>,
        restingHr: Int,
        maxHr: Int,
        today: LocalDate,
        gender: Gender = Gender.MALE
    ): LoadFocusResult? {
        val recent28 = activities.filter { !it.date.isBefore(today.minusDays(27)) && !it.date.isAfter(today) }
        if (recent28.isEmpty()) return null
        var lowAero = 0.0
        var highAero = 0.0
        var anaerobic = 0.0

        val hrSpan = (maxHr - restingHr).coerceAtLeast(60).toDouble()
        for (act in recent28) {
            val trimp = calculateTrimp(act, restingHr, maxHr, gender)
            val hrr = ((act.avgHr - restingHr) / hrSpan).coerceIn(0.1, 1.0)
            val anaWeight = when {
                act.anaerobicEffect >= 2.2 -> 0.30
                act.anaerobicEffect >= 1.2 -> 0.16
                hrr >= 0.86 -> 0.25
                else -> 0.05
            }
            val remaining = (1.0 - anaWeight).coerceAtLeast(0.5)
            val lowWeight = when {
                hrr <= 0.66 -> remaining * 0.85
                hrr <= 0.78 -> remaining * 0.42
                else -> remaining * 0.18
            }
            val highWeight = (remaining - lowWeight).coerceAtLeast(0.0)

            lowAero += trimp * lowWeight
            highAero += trimp * highWeight
            anaerobic += trimp * anaWeight
        }

        val total = (lowAero + highAero + anaerobic).coerceAtLeast(350.0)
        // Optimal 80/20 polarized-friendly target windows scaled to user's total load
        val lowMin = (total * 0.38).roundToInt()
        val lowMax = (total * 0.62).roundToInt()
        val highMin = (total * 0.25).roundToInt()
        val highMax = (total * 0.48).roundToInt()
        val anaMin = (total * 0.08).roundToInt()
        val anaMax = (total * 0.24).roundToInt()

        val lowInt = lowAero.roundToInt()
        val highInt = highAero.roundToInt()
        val anaInt = anaerobic.roundToInt()

        val hint = when {
            lowInt > lowMax && highInt > highMax -> LoadFocusHint.OVERLOADED
            lowInt < lowMin -> LoadFocusHint.NEED_LOW_AEROBIC
            anaInt < anaMin -> LoadFocusHint.NEED_ANAEROBIC
            highInt < highMin -> LoadFocusHint.NEED_HIGH_AEROBIC
            else -> LoadFocusHint.BALANCED
        }

        return LoadFocusResult(
            lowAerobicLoad28d = lowInt,
            lowAerobicOptimalMin = lowMin,
            lowAerobicOptimalMax = lowMax,
            highAerobicLoad28d = highInt,
            highAerobicOptimalMin = highMin,
            highAerobicOptimalMax = highMax,
            anaerobicLoad28d = anaInt,
            anaerobicOptimalMin = anaMin,
            anaerobicOptimalMax = anaMax,
            hint = hint
        )
    }

    private fun estimateVo2MaxFallback(rhr: Int, maxHr: Int): Double {
        // Uth–Sørensen–Overgaard–Pedersen ratio approximation
        return ((15.3 * (maxHr.toDouble() / rhr.coerceIn(40, 95))) * 10.0).roundToInt() / 10.0
    }

    /**
     * Exact Jack Daniels VDOT quadratic oxygen-cost inversion:
     * VO2(v) = -4.60 + 0.182258*v + 0.000104*v^2 (m/min),
     * evaluated at 5K fractional utilization (~0.945 of VO2max) + Riegel scaling for 10K & HM.
     */
    private fun calculateRacePredictions(vo2Max: Double): RacePredictions {
        if (vo2Max <= 0.0) return RacePredictions(0, 0, 0)
        val clamped = vo2Max.coerceIn(28.0, 80.0)
        val vo2At5k = clamped * 0.945
        val a = 0.000104
        val b = 0.182258
        val c = -(4.60 + vo2At5k)
        val disc = (b * b - 4.0 * a * c).coerceAtLeast(0.0)
        val velocityMPerMin = ((-b + sqrt(disc)) / (2.0 * a)).coerceAtLeast(100.0)
        val fiveKmSec = ((5000.0 / velocityMPerMin) * 60.0).roundToInt().coerceIn(780, 2900)
        val tenKmSec = (fiveKmSec * (10.0 / 5.0).pow(1.06)).roundToInt()
        val hmSec = (fiveKmSec * (21.0975 / 5.0).pow(1.065)).roundToInt()
        return RacePredictions(fiveKmSec, tenKmSec, hmSec)
    }

    private fun computePersonalRecords(activities: List<ActivityRecord>): List<PersonalRecord> {
        val prs = mutableListOf<PersonalRecord>()
        val runs = activities.filter { it.type == CanonicalTags.ACT_TYPE_RUNNING && it.distanceMeters >= 1000.0 }
        val rides = activities.filter { it.type == CanonicalTags.ACT_TYPE_CYCLING && it.distanceMeters >= 5000.0 }

        runs.filter { it.distanceMeters >= 5000.0 }
            .minByOrNull { it.paceMinPerKm }
            ?.let { best5k ->
                val sec5k = (best5k.paceMinPerKm * 5.0 * 60.0).roundToInt()
                prs += PersonalRecord("5K", formatDurationSec(sec5k), best5k.date)
            }

        runs.maxByOrNull { it.distanceMeters }?.let { longest ->
            prs += PersonalRecord(
                "Longest run",
                String.format(Locale.US, "%.1f km", longest.distanceKm),
                longest.date
            )
        }

        rides.maxByOrNull { it.distanceMeters }?.let { longestRide ->
            prs += PersonalRecord(
                "Longest ride",
                String.format(Locale.US, "%.1f km", longestRide.distanceKm),
                longestRide.date
            )
        }

        return prs
    }

    /**
     * Detects recurring body pain patterns: if the same [BodyRegion] appears >= 3 times
     * within the last 30 days, associates it with the most frequent linked Gear item or sport type.
     */
    fun detectRecurringPainPatterns(
        painLogs: List<PainLog>,
        activities: List<ActivityRecord>,
        gearItems: List<GearItem>,
        today: LocalDate = LocalDate.now()
    ): List<RecurringPainWarning> {
        val cutoff = today.minusDays(30)
        val recent = painLogs.filter { !it.date.isBefore(cutoff) }
        val gearById = gearItems.associateBy { it.id }
        val actById = activities.associateBy { it.id }

        return recent.groupBy { it.region }
            .filter { (_, logs) -> logs.size >= 3 }
            .map { (region, logs) ->
                val topGearId = logs.mapNotNull { it.gearId }
                    .groupingBy { it }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key
                val topSport = logs.mapNotNull { it.activityId?.let { id -> actById[id]?.type } }
                    .groupingBy { it }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key
                    ?: topGearId?.let { gearById[it]?.defaultActivityType }

                RecurringPainWarning(
                    region = region,
                    count30d = logs.size,
                    associatedGearName = topGearId?.let { gearById[it]?.name },
                    associatedSportType = topSport
                )
            }
            .sortedByDescending { it.count30d }
    }

    companion object {
        fun formatDurationSec(totalSec: Int): String {
            val h = totalSec / 3600
            val m = (totalSec % 3600) / 60
            val s = totalSec % 60
            return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
            else String.format(Locale.US, "%d:%02d", m, s)
        }
    }
}
