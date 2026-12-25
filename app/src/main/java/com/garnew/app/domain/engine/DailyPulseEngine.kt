package com.garnew.app.domain.engine

import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.AnsBalanceState
import com.garnew.app.domain.model.BaselineSnapshot
import com.garnew.app.domain.model.BodyBatterySummary
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.DailyPulseResult
import com.garnew.app.domain.model.DailyStrainSummary
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.HeartAndAnsSummary
import com.garnew.app.domain.model.ReadinessResult
import com.garnew.app.domain.model.SleepQualityGrade
import com.garnew.app.domain.model.SleepQualityResult
import com.garnew.app.domain.model.UserProfile
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Pure-Kotlin deterministic engine computing high-signal daily wellness telemetry for the
 * compact Today dashboard from existing local Garmin/Health Connect data:
 * 1. Sleep Quality Score (0–100): weighted Duration (35%), Deep+REM Architecture (30%),
 *    Sleep Efficiency/Continuity (20%), and Overnight Stress Calmness (15%).
 * 2. Body Battery & Stress Balance: live energy reserve estimate, overnight charge, daytime drain,
 *    and 7-day sparkline.
 * 3. Heart & Autonomic Nervous System (ANS) Balance: RHR & HRV vs 30-day personal baseline
 *    synthesized into Restorative / Balanced / Strained autonomic state + 7-day sparklines.
 * 4. Daily Strain Score (0.0–21.0 logarithmic scale) vs adaptive Readiness-based target range
 *    + WHO 150 min/week Intensity Minutes tracker.
 */
@Singleton
class DailyPulseEngine @Inject constructor() {

    fun compute(
        dailyMetrics: List<DailyMetric>,
        activities: List<ActivityRecord>,
        baseline: BaselineSnapshot?,
        readiness: ReadinessResult?,
        profile: UserProfile,
        isRecoveryModeActive: Boolean,
        today: LocalDate = LocalDate.now(),
        nowTime: LocalTime = LocalTime.now()
    ): DailyPulseResult? {
        if (dailyMetrics.isEmpty()) return null
        val sorted = dailyMetrics.sortedBy { it.date }
        val latest = sorted.last()
        val recent7 = sorted.takeLast(7)
        val goalMin = (profile.sleepGoalHours * 60.0).roundToInt().coerceAtLeast(300)

        // 1. Sleep Quality Score (0–100) + 7d sparkline
        val sleepQuality = computeSleepQuality(latest, recent7, goalMin)

        // 2. Body Battery current reserve, overnight charge & daytime stress
        val prevDay = if (sorted.size >= 2) sorted[sorted.size - 2] else null
        val todayActs = activities.filter { it.date == latest.date || it.date == today }
        val bodyBattery = computeBodyBattery(latest, prevDay, recent7, todayActs, nowTime)

        // 3. Heart Rate (RHR + HRV) & ANS Balance (-100..+100)
        val heartAns = computeHeartAndAns(latest, recent7, baseline)

        // 4. Daily Strain (0.0..21.0) vs Adaptive Target + WHO Weekly Intensity Minutes
        val strain = computeDailyStrain(
            latest = latest,
            recent7 = recent7,
            todayActivities = todayActs,
            readinessScore = readiness?.score ?: 70,
            isRecoveryModeActive = isRecoveryModeActive
        )

        return DailyPulseResult(
            sleepQuality = sleepQuality,
            bodyBattery = bodyBattery,
            heartAns = heartAns,
            strain = strain
        )
    }

    internal fun scoreSingleNightSleep(metric: DailyMetric, goalMinutes: Int): SleepQualityResult {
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
        // 96%+ efficiency = 100 pts, 80% = 40 pts
        val efficiencyScore = (((efficiencyPct - 70.0) / 26.0) * 100.0).roundToInt().coerceIn(15, 100)

        // Night stress <= 14 -> 100 pts; >= 40 -> 25 pts
        val nightRecoveryScore = (100.0 - ((metric.nightStress - 14).coerceAtLeast(0) * 2.9))
            .roundToInt()
            .coerceIn(15, 100)

        val composite = (
            durationScore * 0.35 +
                architectureScore * 0.30 +
                efficiencyScore * 0.20 +
                nightRecoveryScore * 0.15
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

    private fun computeSleepQuality(
        latest: DailyMetric,
        recent7: List<DailyMetric>,
        goalMin: Int
    ): SleepQualityResult {
        val base = scoreSingleNightSleep(latest, goalMin)
        val spark = recent7.map { scoreSingleNightSleep(it, goalMin).score.toFloat() }
        return base.copy(sparkline7d = spark)
    }

    private fun computeBodyBattery(
        latest: DailyMetric,
        prevDay: DailyMetric?,
        recent7: List<DailyMetric>,
        todayActs: List<ActivityRecord>,
        nowTime: LocalTime
    ): BodyBatterySummary {
        val peak = latest.bodyBatteryMax.coerceIn(latest.bodyBatteryMorning, 100)
        val low = latest.bodyBatteryMin.coerceIn(5, peak)
        val prevLow = prevDay?.bodyBatteryMin ?: (latest.bodyBatteryMorning - 38).coerceAtLeast(12)
        val overnightCharge = (peak - prevLow).coerceIn(5, 95)

        // Progressive daytime drain fraction based on hour of day (7:00 -> 22:00) + stress/workout intensity
        val hourDecimal = nowTime.hour + nowTime.minute / 60.0
        val dayProgress = ((hourDecimal - 7.0) / 15.0).coerceIn(0.0, 1.0)
        val workoutLoadToday = todayActs.sumOf { it.trainingLoad }
        val stressFactor = (latest.avgStress / 45.0).coerceIn(0.5, 1.35)
        val loadFactor = (workoutLoadToday / 140.0).coerceIn(0.0, 0.35)
        val effectiveDrainFrac = (dayProgress * 0.78 * stressFactor + loadFactor).coerceIn(0.0, 1.0)

        val current = (peak - ((peak - low) * effectiveDrainFrac).roundToInt()).coerceIn(low, peak)
        val todayDrain = (peak - current).coerceAtLeast(0)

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

        // ANS Balance (-100..+100): positive = parasympathetic recovery, negative = sympathetic load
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
        isRecoveryModeActive: Boolean
    ): DailyStrainSummary {
        // Cardiovascular load proxy -> logarithmic Whoop/Bevel-like 0.0..21.0 strain curve
        val workoutLoad = todayActivities.sumOf { it.trainingLoad }.toDouble()
        val stepsLoad = (latest.steps / 320.0)
        val intensityLoad = latest.totalIntensityMinutes * 1.15
        val rawLoad = workoutLoad + stepsLoad + intensityLoad
        val strain = if (rawLoad <= 1.0) {
            0.0
        } else {
            (ln(1.0 + rawLoad / 18.0) * 6.4).coerceIn(0.0, 21.0)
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
