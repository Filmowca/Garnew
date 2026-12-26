package com.garnew.app.domain.engine

import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.AlgorithmConfig
import com.garnew.app.domain.model.AnsBalanceState
import com.garnew.app.domain.model.BaselineSnapshot
import com.garnew.app.domain.model.BodyBatteryFactor
import com.garnew.app.domain.model.BodyBatterySummary
import com.garnew.app.domain.model.DailyHeartRateCurveSummary
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.DailyNutritionSummary
import com.garnew.app.domain.model.DailyPulseResult
import com.garnew.app.domain.model.DailyStrainSummary
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.HeartAndAnsSummary
import com.garnew.app.domain.model.HrvStatusCategory
import com.garnew.app.domain.model.HrvStatusResult
import com.garnew.app.domain.model.MetricOrigin
import com.garnew.app.domain.model.NapLog
import com.garnew.app.domain.model.ReadinessResult
import com.garnew.app.domain.model.SleepCoachResult
import com.garnew.app.domain.model.SleepQualityGrade
import com.garnew.app.domain.model.SleepQualityResult
import com.garnew.app.domain.model.Spo2AcclimationSummary
import com.garnew.app.domain.model.UserProfile
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Pure-Kotlin deterministic engine computing high-signal daily wellness telemetry:
 * 1. Sleep Quality Score (0–100) + 7d sparkline.
 * 2. Body Battery & Stress Balance + Factors Breakdown (Sleep, Nap, Workout, Stress, Caffeine).
 * 3. Heart Rate (RHR + HRV), ANS Balance (-100..+100), and Garmin-style 7d rolling HRV Status.
 * 4. Daily Strain (0.0–21.0) vs Adaptive Target + WHO 150 min/week Intensity Minutes.
 * 5. Sleep Coach: dynamic tonight sleep need based on goal, strain, sleep debt, and naps.
 */
@Singleton
class DailyPulseEngine @Inject constructor() {

    private val shortFmt = DateTimeFormatter.ofPattern("dd.MM")

    fun compute(
        dailyMetrics: List<DailyMetric>,
        activities: List<ActivityRecord>,
        baseline: BaselineSnapshot?,
        readiness: ReadinessResult?,
        profile: UserProfile,
        isRecoveryModeActive: Boolean,
        napLogs: List<NapLog> = emptyList(),
        bedtimeCaffeineMg: Int = 0,
        today: LocalDate = LocalDate.now(),
        nowTime: LocalTime = LocalTime.now(),
        config: AlgorithmConfig = AlgorithmConfig()
    ): DailyPulseResult? {
        if (dailyMetrics.isEmpty()) return null
        val safeCfg = config.clamped()
        val sorted = dailyMetrics.sortedBy { it.date }
        val latest = sorted.last()
        val recent7 = sorted.takeLast(7)
        val goalMin = (profile.sleepGoalHours * 60.0).roundToInt().coerceAtLeast(300)

        val todayNaps = napLogs.filter { it.date == today || it.date == latest.date }
        val todayNapMin = todayNaps.sumOf { it.durationMin }.coerceIn(0, 180)
        val napBbBoost = ((todayNapMin * 0.45).roundToInt()).coerceIn(0, 22)

        val sleepQuality = computeSleepQuality(latest, recent7, goalMin, safeCfg)

        val prevDay = if (sorted.size >= 2) sorted[sorted.size - 2] else null
        val todayActs = activities.filter { it.date == latest.date || it.date == today }
        val bodyBattery = computeBodyBattery(latest, prevDay, recent7, todayActs, napBbBoost, nowTime)

        val heartAns = computeHeartAndAns(latest, recent7, baseline)

        val strain = computeDailyStrain(
            latest = latest,
            recent7 = recent7,
            todayActivities = todayActs,
            readinessScore = readiness?.score ?: 70,
            isRecoveryModeActive = isRecoveryModeActive,
            strainScaleFactor = safeCfg.strainScaleFactor
        )

        val hrvStatus = computeHrvStatus(sorted, baseline)
        val bbFactors = computeBodyBatteryFactors(
            latest = latest,
            bb = bodyBattery,
            todayNapMin = todayNapMin,
            napBbBoost = napBbBoost,
            todayActs = todayActs,
            bedtimeCaffeineMg = bedtimeCaffeineMg
        )
        val sleepCoach = computeSleepCoach(
            baseGoalMin = goalMin,
            strainScore = strain.score,
            sleepDebt7dMin = readiness?.sleepDebt?.debtMinutes7d ?: 0,
            todayNapMin = todayNapMin,
            recent7 = recent7
        )

        val intradayHr = if (latest.intradayHrSamples.size >= 4 || (latest.dailyMinHr != null && latest.dailyMaxHr != null)) {
            DailyHeartRateCurveSummary(
                minHr = latest.dailyMinHr ?: latest.intradayHrSamples.minOfOrNull { it.bpm } ?: latest.rhr,
                maxHr = latest.dailyMaxHr ?: latest.intradayHrSamples.maxOfOrNull { it.bpm } ?: latest.rhr,
                restingHr = latest.rhr,
                samples = latest.intradayHrSamples,
                origin = MetricOrigin.GARMIN_API
            )
        } else null

        val spo2Acc = if (latest.spo2 > 0.0 || latest.spo2Lowest != null || latest.altitudeAcclimationPct != null) {
            Spo2AcclimationSummary(
                avgSpo2 = latest.spo2,
                lowestSpo2 = latest.spo2Lowest,
                altitudeAcclimationPct = latest.altitudeAcclimationPct,
                origin = MetricOrigin.GARMIN_API
            )
        } else null

        val nutrition = if ((latest.nutritionCalories ?: 0) > 0) {
            DailyNutritionSummary(
                calories = latest.nutritionCalories ?: 0,
                proteinGrams = latest.nutritionProteinG ?: 0.0,
                carbsGrams = latest.nutritionCarbsG ?: 0.0,
                fatGrams = latest.nutritionFatG ?: 0.0,
                origin = MetricOrigin.GARMIN_API
            )
        } else null

        return DailyPulseResult(
            sleepQuality = sleepQuality,
            bodyBattery = bodyBattery,
            heartAns = heartAns,
            strain = strain,
            hrvStatus = hrvStatus,
            bodyBatteryFactors = bbFactors,
            sleepCoach = sleepCoach,
            intradayHeartRate = intradayHr,
            intradayBodyBattery = latest.intradayBodyBattery,
            spo2Acclimation = spo2Acc,
            nutrition = nutrition
        )
    }

    internal fun scoreSingleNightSleep(
        metric: DailyMetric,
        goalMinutes: Int,
        config: AlgorithmConfig = AlgorithmConfig()
    ): SleepQualityResult {
        if (metric.sleepDurationMin <= 0) {
            val apiScore = metric.garminSleepScore?.takeIf { it in 1..100 } ?: 0
            return SleepQualityResult(
                score = apiScore,
                grade = when {
                    apiScore >= 85 -> SleepQualityGrade.EXCELLENT
                    apiScore >= 70 -> SleepQualityGrade.GOOD
                    apiScore >= 55 -> SleepQualityGrade.FAIR
                    else -> SleepQualityGrade.POOR
                },
                durationScore = 0,
                architectureScore = 0,
                efficiencyScore = 0,
                nightRecoveryScore = 0,
                efficiencyPct = 0,
                deepPct = 0,
                remPct = 0,
                sparkline7d = emptyList(),
                origin = if (apiScore > 0) MetricOrigin.GARMIN_API else MetricOrigin.CALCULATED
            )
        }

        val weights = config.normalizedSleepWeights()
        val durMin = metric.sleepDurationMin.coerceAtLeast(1)
        val durationRatio = (durMin.toDouble() / goalMinutes.coerceAtLeast(300)).coerceIn(0.25, 1.05)
        // Below 80% of sleep goal (<6h for 7.5h goal), cognitive & autonomic impairment accelerates non-linearly
        val durationScore = if (durationRatio >= 0.80) {
            (durationRatio * 100.0).roundToInt().coerceIn(0, 100)
        } else {
            ((durationRatio * durationRatio / 0.80) * 100.0).roundToInt().coerceIn(10, 80)
        }

        val deepPct = ((metric.deepSleepMin.toDouble() / durMin) * 100.0).roundToInt().coerceIn(0, 100)
        val remPct = ((metric.remSleepMin.toDouble() / durMin) * 100.0).roundToInt().coerceIn(0, 100)
        // AASM / National Sleep Foundation adult targets: Deep 13–23%, REM 20–25% (taper excessive REM rebound > 32%)
        val deepSub = when {
            deepPct < 13 -> (deepPct / 16.5).coerceIn(0.0, 0.80)
            deepPct <= 25 -> (0.82 + ((deepPct - 13) / 12.0) * 0.20).coerceIn(0.82, 1.02)
            else -> (1.0 - ((deepPct - 25) * 0.015)).coerceIn(0.72, 1.0)
        }
        val remSub = when {
            remPct < 20 -> (remPct / 24.0).coerceIn(0.0, 0.83)
            remPct <= 27 -> (0.85 + ((remPct - 20) / 7.0) * 0.15).coerceIn(0.85, 1.0)
            else -> (1.0 - ((remPct - 27) * 0.02)).coerceIn(0.68, 1.0)
        }
        val architectureScore = (((deepSub * 0.5 + remSub * 0.5) * 100.0).roundToInt()).coerceIn(0, 100)

        val totalInBed = (durMin + metric.awakeMin.coerceAtLeast(0)).coerceAtLeast(1)
        val efficiencyPct = ((durMin.toDouble() / totalInBed) * 100.0).roundToInt().coerceIn(50, 100)
        // Clinical adult normal sleep efficiency is >= 85% (penalize fragmented < 85% nights clearly)
        val efficiencyScore = when {
            efficiencyPct >= 93 -> 100
            efficiencyPct >= 85 -> (72.0 + ((efficiencyPct - 85) / 8.0) * 28.0).roundToInt()
            else -> (((efficiencyPct - 72.0) / 13.0) * 68.0).roundToInt().coerceIn(10, 68)
        }

        val nightRecoveryScore = if (metric.nightStress > 0) {
            (100.0 - ((metric.nightStress - 14).coerceAtLeast(0) * 2.9)).roundToInt().coerceIn(15, 100)
        } else {
            0
        }

        val computedComposite = if (nightRecoveryScore > 0) {
            (
                durationScore * weights.duration +
                    architectureScore * weights.architecture +
                    efficiencyScore * weights.efficiency +
                    nightRecoveryScore * weights.nightRecovery
                ).roundToInt().coerceIn(10, 100)
        } else {
            val wSum = (weights.duration + weights.architecture + weights.efficiency).coerceAtLeast(0.01)
            (
                (durationScore * weights.duration +
                    architectureScore * weights.architecture +
                    efficiencyScore * weights.efficiency) / wSum
                ).roundToInt().coerceIn(10, 100)
        }

        // API-First Priority: use Garmin's official Sleep Score when provided by API (unless user customized sleep weights)
        val useApiSleepScore = metric.garminSleepScore != null && metric.garminSleepScore in 1..100 && config.isDefault
        val composite = if (useApiSleepScore) metric.garminSleepScore!! else computedComposite

        val grade = when {
            composite >= 85 -> SleepQualityGrade.EXCELLENT
            composite >= 70 -> SleepQualityGrade.GOOD
            composite >= 55 -> SleepQualityGrade.FAIR
            else -> SleepQualityGrade.POOR
        }

        return SleepQualityResult(
            score = composite,
            grade = grade,
            durationScore = durationScore,
            architectureScore = architectureScore,
            efficiencyScore = efficiencyScore,
            nightRecoveryScore = nightRecoveryScore,
            efficiencyPct = efficiencyPct,
            deepPct = deepPct,
            remPct = remPct,
            sparkline7d = emptyList(),
            origin = if (useApiSleepScore) MetricOrigin.GARMIN_API else MetricOrigin.CALCULATED
        )
    }

    /**
     * Garmin-style HRV Status: compares the 7-day rolling HRV average against
     * the user's 21–30 day personal balanced band (`mean ± 0.75 * SD`).
     */
    internal fun computeHrvStatus(
        sortedMetrics: List<DailyMetric>,
        baseline: BaselineSnapshot?
    ): HrvStatusResult? {
        val validMetrics = sortedMetrics.filter { it.hrv > 0.0 }
        if (validMetrics.size < 3) return null
        val hrvWindow = validMetrics.takeLast(30).map { it.hrv }
        val mean = baseline?.hrv?.takeIf { it.sampleSize > 0 && it.mean30d > 0.0 }?.mean30d ?: hrvWindow.average()
        val sd = baseline?.hrv?.takeIf { it.sampleSize > 0 }?.sd30d?.coerceAtLeast(3.5) ?: run {
            val variance = hrvWindow.map { (it - mean) * (it - mean) }.average()
            sqrt(variance).coerceAtLeast(3.5)
        }
        val latestMetric = validMetrics.last()
        val apiLow = latestMetric.garminHrvBalancedLow?.takeIf { it > 0.0 }
        val apiHigh = latestMetric.garminHrvBalancedHigh?.takeIf { it > 0.0 && (apiLow == null || it > apiLow) }
        val apiStatusEnum = when (latestMetric.garminHrvStatus?.uppercase()) {
            "BALANCED" -> HrvStatusCategory.BALANCED
            "UNBALANCED" -> HrvStatusCategory.UNBALANCED
            "LOW" -> HrvStatusCategory.LOW
            "POOR" -> HrvStatusCategory.POOR
            else -> null
        }

        val useApiHrvStatus = apiStatusEnum != null && apiLow != null && apiHigh != null
        val bandLow = if (useApiHrvStatus) apiLow!! else ((mean - 0.75 * sd) * 10.0).roundToInt() / 10.0
        val bandHigh = if (useApiHrvStatus) apiHigh!! else ((mean + 0.75 * sd) * 10.0).roundToInt() / 10.0

        val recent14 = validMetrics.takeLast(14)
        val rollingSeries = recent14.mapIndexed { idx, _ ->
            val endPos = validMetrics.size - recent14.size + idx
            val startPos = (endPos - 6).coerceAtLeast(0)
            val avg = validMetrics.subList(startPos, endPos + 1).map { it.hrv }.average()
            (avg * 10.0).roundToInt() / 10.0
        }
        val latestRolling = rollingSeries.last()

        val status = if (useApiHrvStatus) {
            apiStatusEnum!!
        } else {
            when {
                latestRolling in bandLow..bandHigh -> HrvStatusCategory.BALANCED
                latestRolling > bandHigh -> HrvStatusCategory.UNBALANCED
                latestRolling >= bandLow - 0.7 * sd -> HrvStatusCategory.UNBALANCED
                latestRolling >= bandLow - 1.4 * sd -> HrvStatusCategory.LOW
                else -> HrvStatusCategory.POOR
            }
        }

        return HrvStatusResult(
            rolling7dAvgMs = latestRolling,
            baselineLowMs = bandLow,
            baselineHighMs = bandHigh,
            status = status,
            rollingSeries14d = rollingSeries,
            dateLabels14d = recent14.map { it.date.format(shortFmt) },
            origin = if (useApiHrvStatus) MetricOrigin.GARMIN_API else MetricOrigin.CALCULATED
        )
    }

    private fun computeBodyBatteryFactors(
        latest: DailyMetric,
        bb: BodyBatterySummary,
        todayNapMin: Int,
        napBbBoost: Int,
        todayActs: List<ActivityRecord>,
        bedtimeCaffeineMg: Int
    ): List<BodyBatteryFactor> {
        // API-First Priority: use official Garmin Body Battery events from `/wellness/bodyBattery/reports/daily`
        if (latest.bodyBatteryApiEvents.isNotEmpty()) {
            return latest.bodyBatteryApiEvents.map { ev ->
                val normalizedKey = when {
                    ev.eventType.contains("SLEEP") -> "SLEEP"
                    ev.eventType.contains("NAP") -> "NAP"
                    ev.eventType.contains("ACTIVITY") || ev.eventType.contains("WORKOUT") -> "WORKOUT"
                    else -> "STRESS"
                }
                BodyBatteryFactor(
                    key = normalizedKey,
                    delta = ev.impactDelta,
                    detailText = if (ev.durationMin > 0) "${ev.durationMin}m" else ""
                )
            }
        }
        if (bb.currentLevel <= 0 && bb.overnightCharge <= 0 && bb.todayDrain <= 0) return emptyList()
        val list = mutableListOf<BodyBatteryFactor>()
        if (bb.overnightCharge > 0) list += BodyBatteryFactor(key = "SLEEP", delta = bb.overnightCharge)
        if (todayNapMin > 0 && napBbBoost > 0) {
            list += BodyBatteryFactor(key = "NAP", delta = napBbBoost, detailText = "${todayNapMin}m")
        }
        val workoutLoad = todayActs.sumOf { it.trainingLoad }
        if (workoutLoad > 0) {
            val workoutDrain = -((workoutLoad * 0.24).roundToInt().coerceIn(4, 38))
            list += BodyBatteryFactor(key = "WORKOUT", delta = workoutDrain)
        }
        if (bb.todayDrain > 0) {
            val stressDrain = -((bb.todayDrain - (if (workoutLoad > 0) (workoutLoad * 0.24).roundToInt() else 0)).coerceAtLeast(1))
            list += BodyBatteryFactor(key = "STRESS", delta = stressDrain)
        }
        if (bedtimeCaffeineMg > 50) {
            list += BodyBatteryFactor(key = "CAFFEINE", delta = -4, detailText = "${bedtimeCaffeineMg}mg")
        }
        return list
    }

    /**
     * Garmin Sleep Coach + Bevel Sleep Bank:
     * Dynamic tonight need = baseGoal + strainBonus (0..45m) + debtPayback (0..45m) - napCredit (0..50m).
     */
    internal fun computeSleepCoach(
        baseGoalMin: Int,
        strainScore: Double,
        sleepDebt7dMin: Int,
        todayNapMin: Int,
        recent7: List<DailyMetric>
    ): SleepCoachResult {
        val strainBonus = when {
            strainScore >= 15.0 -> 40
            strainScore >= 11.0 -> 25
            strainScore >= 7.5 -> 15
            else -> 0
        }
        val debtPayback = (sleepDebt7dMin * 0.35).roundToInt().coerceIn(0, 45)
        val napCredit = (todayNapMin * 0.6).roundToInt().coerceIn(0, 50)
        val tonightNeed = (baseGoalMin + strainBonus + debtPayback - napCredit).coerceIn(360, 600)

        val validWake = recent7.filter { it.sleepDurationMin > 0 && it.wakeTimeMin > 0 }
        val avgWakeMin = if (validWake.isNotEmpty()) {
            validWake.map { it.wakeTimeMin }.average().roundToInt().coerceIn(300, 600)
        } else 415
        val rawBed = (avgWakeMin - (tonightNeed + 15) + 1440) % 1440
        val roundedBed = (((rawBed + 2) / 5) * 5) % 1440
        val bedTime = LocalTime.of(roundedBed / 60, roundedBed % 60)

        return SleepCoachResult(
            baseGoalMin = baseGoalMin,
            strainBonusMin = strainBonus,
            debtPaybackMin = debtPayback,
            napCreditMin = napCredit,
            tonightNeedMin = tonightNeed,
            todayNapTotalMin = todayNapMin,
            recommendedBedtime = bedTime
        )
    }

    private fun computeSleepQuality(
        latest: DailyMetric,
        recent7: List<DailyMetric>,
        goalMin: Int,
        config: AlgorithmConfig
    ): SleepQualityResult {
        val base = scoreSingleNightSleep(latest, goalMin, config)
        val spark = recent7
            .map { scoreSingleNightSleep(it, goalMin, config).score }
            .filter { it > 0 }
            .map { it.toFloat() }
        return base.copy(sparkline7d = spark)
    }

    private fun computeBodyBattery(
        latest: DailyMetric,
        prevDay: DailyMetric?,
        recent7: List<DailyMetric>,
        todayActs: List<ActivityRecord>,
        napBbBoost: Int,
        nowTime: LocalTime
    ): BodyBatterySummary {
        val stressLevel = when {
            latest.avgStress <= 0 -> HealthRadarLevel.NORMAL
            latest.avgStress >= 46 -> HealthRadarLevel.ALERT
            latest.avgStress >= 31 -> HealthRadarLevel.CAUTION
            else -> HealthRadarLevel.NORMAL
        }
        val spark = recent7.mapNotNull {
            val v = it.bodyBatteryCurrent ?: it.bodyBatteryMorning.takeIf { m -> m > 0 } ?: it.bodyBatteryMax.takeIf { m -> m > 0 }
            v?.toFloat()
        }

        // Case 1: Real Garmin API Body Battery (exact mostRecentValue / chargedValue / drainedValue — NEVER double-add manual nap!)
        val apiCurrent = latest.bodyBatteryCurrent?.takeIf { it > 0 }
        if (apiCurrent != null) {
            val peak = latest.bodyBatteryMax.takeIf { it > 0 }?.coerceAtLeast(apiCurrent) ?: apiCurrent
            val low = latest.bodyBatteryMin.takeIf { it > 0 }?.coerceAtMost(apiCurrent) ?: apiCurrent
            val current = apiCurrent.coerceIn(1, 100)
            val charge = latest.bodyBatteryCharged ?: (peak - (prevDay?.bodyBatteryMin?.takeIf { it > 0 } ?: low)).coerceAtLeast(0)
            val drain = latest.bodyBatteryDrained ?: (peak - apiCurrent).coerceAtLeast(0)
            return BodyBatterySummary(
                currentLevel = current,
                morningPeak = peak,
                minToday = low,
                overnightCharge = charge,
                todayDrain = drain,
                avgStress = latest.avgStress,
                stressLevel = stressLevel,
                sparkline7d = spark,
                origin = MetricOrigin.GARMIN_API
            )
        }

        // Case 2: No Body Battery data at all -> return 0 (UI shows "—" / No data)
        if (latest.bodyBatteryMax <= 0 && latest.bodyBatteryMorning <= 0) {
            return BodyBatterySummary(
                currentLevel = 0,
                morningPeak = 0,
                minToday = 0,
                overnightCharge = latest.bodyBatteryCharged ?: 0,
                todayDrain = latest.bodyBatteryDrained ?: 0,
                avgStress = latest.avgStress,
                stressLevel = stressLevel,
                sparkline7d = spark
            )
        }

        // Case 3: Historical peak+min estimate when Garmin API returned peak/min without live current value
        val peak = latest.bodyBatteryMax.coerceIn(latest.bodyBatteryMorning, 100)
        val low = latest.bodyBatteryMin.coerceIn(5, peak)
        val prevLow = prevDay?.bodyBatteryMin?.takeIf { it > 0 } ?: (latest.bodyBatteryMorning - 38).coerceAtLeast(12)
        val overnightCharge = latest.bodyBatteryCharged ?: (peak - prevLow).coerceIn(5, 95)

        val hourDecimal = nowTime.hour + nowTime.minute / 60.0
        val dayProgress = ((hourDecimal - 7.0) / 15.0).coerceIn(0.0, 1.0)
        val workoutLoadToday = todayActs.sumOf { it.trainingLoad }
        val stressFactor = if (latest.avgStress > 0) (latest.avgStress / 45.0).coerceIn(0.5, 1.35) else 0.75
        val loadFactor = (workoutLoadToday / 140.0).coerceIn(0.0, 0.35)
        val effectiveDrainFrac = (dayProgress * 0.78 * stressFactor + loadFactor).coerceIn(0.0, 1.0)

        val baseCurrent = (peak - ((peak - low) * effectiveDrainFrac).roundToInt()).coerceIn(low, peak)
        val current = (baseCurrent + napBbBoost).coerceIn(low, 100)
        val todayDrain = latest.bodyBatteryDrained ?: (peak - baseCurrent).coerceAtLeast(0)

        return BodyBatterySummary(
            currentLevel = current,
            morningPeak = peak,
            minToday = low,
            overnightCharge = overnightCharge,
            todayDrain = todayDrain,
            avgStress = latest.avgStress,
            stressLevel = stressLevel,
            sparkline7d = spark
        )
    }

    private fun computeHeartAndAns(
        latest: DailyMetric,
        recent7: List<DailyMetric>,
        baseline: BaselineSnapshot?
    ): HeartAndAnsSummary {
        val validRhr7 = recent7.map { it.rhr }.filter { it > 0 }
        val validHrv7 = recent7.map { it.hrv }.filter { it > 0.0 }

        val rhrBase = baseline?.rhr?.takeIf { it.sampleSize > 0 && it.mean30d > 0.0 }?.mean30d?.roundToInt()
            ?: if (validRhr7.isNotEmpty()) validRhr7.average().roundToInt() else 0
        val hrvBase = baseline?.hrv?.takeIf { it.sampleSize > 0 && it.mean30d > 0.0 }?.mean30d
            ?: if (validHrv7.isNotEmpty()) validHrv7.average() else 0.0

        val rhrDelta = if (latest.rhr > 0 && rhrBase > 0) latest.rhr - rhrBase else 0
        val hrvDeltaPct = if (latest.hrv > 0.0 && hrvBase > 1.0) {
            (((latest.hrv - hrvBase) / hrvBase) * 100.0).roundToInt()
        } else 0

        val hrvZ = if (latest.hrv > 0.0) {
            baseline?.hrv?.takeIf { it.sampleSize > 0 }?.zScore ?: if (hrvBase > 0.0) ((latest.hrv - hrvBase) / 8.0) else 0.0
        } else 0.0
        val rhrZ = if (latest.rhr > 0) {
            baseline?.rhr?.takeIf { it.sampleSize > 0 }?.zScore ?: if (rhrBase > 0) ((latest.rhr - rhrBase) / 3.0) else 0.0
        } else 0.0
        val stressZ = if (latest.nightStress > 0) {
            baseline?.nightStress?.takeIf { it.sampleSize > 0 }?.zScore ?: ((latest.nightStress - 16.0) / 5.0)
        } else 0.0
        val rawAns = ((hrvZ * 0.50) - (rhrZ * 0.35) - (stressZ * 0.15)) * 42.0
        val ansScore = if (latest.rhr > 0 || latest.hrv > 0.0) rawAns.roundToInt().coerceIn(-100, 100) else 0

        val ansState = when {
            ansScore >= 18 -> AnsBalanceState.RESTORATIVE
            ansScore <= -22 -> AnsBalanceState.STRAINED
            else -> AnsBalanceState.BALANCED
        }

        return HeartAndAnsSummary(
            rhrBpm = latest.rhr,
            rhrBaselineBpm = rhrBase,
            rhrDeltaBpm = rhrDelta,
            hrvMs = latest.hrv,
            hrvBaselineMs = (hrvBase * 10.0).roundToInt() / 10.0,
            hrvDeltaPct = hrvDeltaPct,
            ansBalanceScore = ansScore,
            ansState = ansState,
            rhrSparkline7d = validRhr7.map { it.toFloat() },
            hrvSparkline7d = validHrv7.map { it.toFloat() }
        )
    }

    private fun computeDailyStrain(
        latest: DailyMetric,
        recent7: List<DailyMetric>,
        todayActivities: List<ActivityRecord>,
        readinessScore: Int,
        isRecoveryModeActive: Boolean,
        strainScaleFactor: Double = 6.4
    ): DailyStrainSummary {
        // Avoid triple-counting the same workout across activity TRIMP, steps, and intensity minutes:
        // take max(workoutLoad, intensityLoad) + ONLY non-workout lifestyle steps!
        val workoutLoad = todayActivities.sumOf { it.trainingLoad }.toDouble()
        val intensityLoad = latest.totalIntensityMinutes * 1.15
        val estimatedWorkoutSteps = todayActivities
            .filter { it.type in setOf("RUNNING", "WALKING") || it.type.contains("RUN", ignoreCase = true) || it.type.contains("WALK", ignoreCase = true) }
            .sumOf { (it.distanceMeters / 0.78).roundToInt() }
        val nonWorkoutSteps = (latest.steps - estimatedWorkoutSteps).coerceAtLeast(0)
        val stepsLoad = (nonWorkoutSteps / 350.0)
        val rawLoad = maxOf(workoutLoad, intensityLoad) + stepsLoad
        val strain = if (rawLoad <= 1.0) {
            0.0
        } else {
            (ln(1.0 + rawLoad / 18.0) * strainScaleFactor).coerceIn(0.0, 21.0)
        }
        val roundedStrain = (strain * 10.0).roundToInt() / 10.0

        val (targetLow, targetHigh) = when {
            isRecoveryModeActive || readinessScore < 48 -> 0.0 to 6.5
            readinessScore < 68 -> 6.5 to 11.5
            readinessScore < 82 -> 10.0 to 15.0
            else -> 12.0 to 17.5
        }

        val weeklyIntensity = recent7.sumOf { it.totalIntensityMinutes }
        val whoGoal = 150

        return DailyStrainSummary(
            score = roundedStrain,
            targetLow = targetLow,
            targetHigh = targetHigh,
            inOptimalZone = roundedStrain in targetLow..targetHigh,
            aboveTarget = roundedStrain > targetHigh,
            weeklyIntensityMinutes = weeklyIntensity,
            weeklyIntensityGoal = whoGoal,
            weeklyIntensityFraction = (weeklyIntensity.toFloat() / whoGoal.toFloat()).coerceIn(0f, 1f)
        )
    }
}
