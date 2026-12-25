package com.garnew.app.domain.engine

import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.AlgorithmConfig
import com.garnew.app.domain.model.AnsBalanceState
import com.garnew.app.domain.model.BaselineSnapshot
import com.garnew.app.domain.model.BodyBatteryFactor
import com.garnew.app.domain.model.BodyBatterySummary
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.DailyPulseResult
import com.garnew.app.domain.model.DailyStrainSummary
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.HeartAndAnsSummary
import com.garnew.app.domain.model.HrvStatusCategory
import com.garnew.app.domain.model.HrvStatusResult
import com.garnew.app.domain.model.NapLog
import com.garnew.app.domain.model.ReadinessResult
import com.garnew.app.domain.model.SleepCoachResult
import com.garnew.app.domain.model.SleepQualityGrade
import com.garnew.app.domain.model.SleepQualityResult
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

        return DailyPulseResult(
            sleepQuality = sleepQuality,
            bodyBattery = bodyBattery,
            heartAns = heartAns,
            strain = strain,
            hrvStatus = hrvStatus,
            bodyBatteryFactors = bbFactors,
            sleepCoach = sleepCoach
        )
    }

    internal fun scoreSingleNightSleep(
        metric: DailyMetric,
        goalMinutes: Int,
        config: AlgorithmConfig = AlgorithmConfig()
    ): SleepQualityResult {
        val weights = config.normalizedSleepWeights()
        val durMin = metric.sleepDurationMin.coerceAtLeast(1)
        val durationRatio = (durMin.toDouble() / goalMinutes.coerceAtLeast(300)).coerceIn(0.3, 1.05)
        val durationScore = (durationRatio * 100.0).roundToInt().coerceIn(0, 100)

        val deepPct = ((metric.deepSleepMin.toDouble() / durMin) * 100.0).roundToInt().coerceIn(0, 100)
        val remPct = ((metric.remSleepMin.toDouble() / durMin) * 100.0).roundToInt().coerceIn(0, 100)
        val deepSub = (deepPct / 20.0).coerceIn(0.0, 1.05)
        val remSub = (remPct / 23.0).coerceIn(0.0, 1.05)
        val architectureScore = (((deepSub * 0.5 + remSub * 0.5) * 100.0).roundToInt()).coerceIn(0, 100)

        val totalInBed = (durMin + metric.awakeMin.coerceAtLeast(0)).coerceAtLeast(1)
        val efficiencyPct = ((durMin.toDouble() / totalInBed) * 100.0).roundToInt().coerceIn(50, 100)
        val efficiencyScore = (((efficiencyPct - 70.0) / 26.0) * 100.0).roundToInt().coerceIn(15, 100)

        val nightRecoveryScore = (100.0 - ((metric.nightStress - 14).coerceAtLeast(0) * 2.9))
            .roundToInt()
            .coerceIn(15, 100)

        val composite = (
            durationScore * weights.duration +
                architectureScore * weights.architecture +
                efficiencyScore * weights.efficiency +
                nightRecoveryScore * weights.nightRecovery
            ).roundToInt().coerceIn(10, 100)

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
            sparkline7d = emptyList()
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
        if (sortedMetrics.size < 3) return null
        val hrvWindow = sortedMetrics.takeLast(30).map { it.hrv }
        val mean = baseline?.hrv?.mean30d ?: hrvWindow.average()
        val sd = baseline?.hrv?.sd30d?.coerceAtLeast(3.5) ?: run {
            val variance = hrvWindow.map { (it - mean) * (it - mean) }.average()
            sqrt(variance).coerceAtLeast(3.5)
        }
        val bandLow = ((mean - 0.75 * sd) * 10.0).roundToInt() / 10.0
        val bandHigh = ((mean + 0.75 * sd) * 10.0).roundToInt() / 10.0

        val recent14 = sortedMetrics.takeLast(14)
        val rollingSeries = recent14.mapIndexed { idx, _ ->
            val endPos = sortedMetrics.size - recent14.size + idx
            val startPos = (endPos - 6).coerceAtLeast(0)
            val avg = sortedMetrics.subList(startPos, endPos + 1).map { it.hrv }.average()
            (avg * 10.0).roundToInt() / 10.0
        }
        val latestRolling = rollingSeries.last()

        val status = when {
            latestRolling in bandLow..bandHigh -> HrvStatusCategory.BALANCED
            latestRolling > bandHigh -> HrvStatusCategory.UNBALANCED
            latestRolling >= bandLow - 0.7 * sd -> HrvStatusCategory.UNBALANCED
            latestRolling >= bandLow - 1.4 * sd -> HrvStatusCategory.LOW
            else -> HrvStatusCategory.POOR
        }

        return HrvStatusResult(
            rolling7dAvgMs = latestRolling,
            baselineLowMs = bandLow,
            baselineHighMs = bandHigh,
            status = status,
            rollingSeries14d = rollingSeries,
            dateLabels14d = recent14.map { it.date.format(shortFmt) }
        )
    }

    private fun computeBodyBatteryFactors(
        bb: BodyBatterySummary,
        todayNapMin: Int,
        napBbBoost: Int,
        todayActs: List<ActivityRecord>,
        bedtimeCaffeineMg: Int
    ): List<BodyBatteryFactor> {
        val list = mutableListOf<BodyBatteryFactor>()
        list += BodyBatteryFactor(key = "SLEEP", delta = bb.overnightCharge)
        if (todayNapMin > 0 && napBbBoost > 0) {
            list += BodyBatteryFactor(key = "NAP", delta = napBbBoost, detailText = "${todayNapMin}m")
        }
        val workoutLoad = todayActs.sumOf { it.trainingLoad }
        if (workoutLoad > 0) {
            val workoutDrain = -((workoutLoad * 0.24).roundToInt().coerceIn(4, 38))
            list += BodyBatteryFactor(key = "WORKOUT", delta = workoutDrain)
        }
        val stressDrain = -((bb.todayDrain - (if (workoutLoad > 0) (workoutLoad * 0.24).roundToInt() else 0)).coerceAtLeast(4))
        list += BodyBatteryFactor(key = "STRESS", delta = stressDrain)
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

        val avgWakeMin = if (recent7.isNotEmpty()) {
            recent7.map { it.wakeTimeMin }.average().roundToInt().coerceIn(300, 600)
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
        val spark = recent7.map { scoreSingleNightSleep(it, goalMin, config).score.toFloat() }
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
        val peak = latest.bodyBatteryMax.coerceIn(latest.bodyBatteryMorning, 100)
        val low = latest.bodyBatteryMin.coerceIn(5, peak)
        val prevLow = prevDay?.bodyBatteryMin ?: (latest.bodyBatteryMorning - 38).coerceAtLeast(12)
        val overnightCharge = (peak - prevLow).coerceIn(5, 95)

        val hourDecimal = nowTime.hour + nowTime.minute / 60.0
        val dayProgress = ((hourDecimal - 7.0) / 15.0).coerceIn(0.0, 1.0)
        val workoutLoadToday = todayActs.sumOf { it.trainingLoad }
        val stressFactor = (latest.avgStress / 45.0).coerceIn(0.5, 1.35)
        val loadFactor = (workoutLoadToday / 140.0).coerceIn(0.0, 0.35)
        val effectiveDrainFrac = (dayProgress * 0.78 * stressFactor + loadFactor).coerceIn(0.0, 1.0)

        val baseCurrent = (peak - ((peak - low) * effectiveDrainFrac).roundToInt()).coerceIn(low, peak)
        val current = (baseCurrent + napBbBoost).coerceIn(low, 100)
        val todayDrain = (peak - baseCurrent).coerceAtLeast(0)

        val stressLevel = when {
            latest.avgStress >= 46 -> HealthRadarLevel.ALERT
            latest.avgStress >= 31 -> HealthRadarLevel.CAUTION
            else -> HealthRadarLevel.NORMAL
        }

        return BodyBatterySummary(
            currentLevel = current,
            morningPeak = peak,
            minToday = low,
            overnightCharge = overnightCharge,
            todayDrain = todayDrain,
            avgStress = latest.avgStress,
            stressLevel = stressLevel,
            sparkline7d = recent7.map { it.bodyBatteryMorning.toFloat() }
        )
    }

    private fun computeHeartAndAns(
        latest: DailyMetric,
        recent7: List<DailyMetric>,
        baseline: BaselineSnapshot?
    ): HeartAndAnsSummary {
        val rhrBase = baseline?.rhr?.mean30d?.roundToInt()
            ?: recent7.map { it.rhr }.average().roundToInt().coerceAtLeast(40)
        val hrvBase = baseline?.hrv?.mean30d
            ?: recent7.map { it.hrv }.average().coerceAtLeast(15.0)

        val rhrDelta = latest.rhr - rhrBase
        val hrvDeltaPct = if (hrvBase > 1.0) {
            (((latest.hrv - hrvBase) / hrvBase) * 100.0).roundToInt()
        } else 0

        val hrvZ = baseline?.hrv?.zScore ?: ((latest.hrv - hrvBase) / 8.0)
        val rhrZ = baseline?.rhr?.zScore ?: ((latest.rhr - rhrBase) / 3.0)
        val stressZ = baseline?.nightStress?.zScore ?: ((latest.nightStress - 16.0) / 5.0)
        val rawAns = ((hrvZ * 0.50) - (rhrZ * 0.35) - (stressZ * 0.15)) * 42.0
        val ansScore = rawAns.roundToInt().coerceIn(-100, 100)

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
            rhrSparkline7d = recent7.map { it.rhr.toFloat() },
            hrvSparkline7d = recent7.map { it.hrv.toFloat() }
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
        val workoutLoad = todayActivities.sumOf { it.trainingLoad }.toDouble()
        val stepsLoad = (latest.steps / 320.0)
        val intensityLoad = latest.totalIntensityMinutes * 1.15
        val rawLoad = workoutLoad + stepsLoad + intensityLoad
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
