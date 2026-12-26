package com.garnew.app.domain.engine

import com.garnew.app.domain.model.AlgorithmConfig
import com.garnew.app.domain.model.BaselineSnapshot
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.MovementGoal
import com.garnew.app.domain.model.ReadinessResult
import com.garnew.app.domain.model.SleepDebtInfo
import com.garnew.app.domain.model.UserProfile
import com.garnew.app.domain.text.GarnewTextProvider
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Readiness, Adaptive Movement Goal & 7-Day Sleep Debt Engine.
 * Readiness (0–100%) = 0.35 * S_HRV + 0.25 * S_RHR + 0.25 * S_Sleep + 0.15 * S_BodyBattery.
 */
@Singleton
class ReadinessEngine @Inject constructor(
    private val text: GarnewTextProvider
) {

    fun compute(
        metrics: List<DailyMetric>,
        baseline: BaselineSnapshot,
        profile: UserProfile,
        radarLevel: HealthRadarLevel,
        isRecoveryModeActive: Boolean,
        config: AlgorithmConfig = AlgorithmConfig()
    ): ReadinessResult {
        val sorted = metrics.sortedBy { it.date }
        val today = sorted.last()
        val safeCfg = config.clamped()
        val zSens = safeCfg.readinessZScoreSensitivity
        val weights = safeCfg.normalizedReadinessWeights()

        val hasHrv = today.hrv > 0.0
        val hasRhr = today.rhr > 0
        val hasSleep = today.sleepDurationMin > 0
        val bbVal = today.bodyBatteryCurrent?.takeIf { it > 0 }
            ?: today.bodyBatteryMorning.takeIf { it > 0 }
            ?: today.bodyBatteryMax.takeIf { it > 0 }
            ?: 0
        val hasBb = bbVal > 0

        val hrvScore = if (hasHrv) (75.0 + baseline.hrv.zScore * zSens).coerceIn(15.0, 100.0) else 0.0
        val rhrScore = if (hasRhr) (75.0 - baseline.rhr.zScore * zSens).coerceIn(15.0, 100.0) else 0.0

        val goalMinutes = (profile.sleepGoalHours * 60.0).roundToInt().coerceAtLeast(300)
        val sleepScore = if (hasSleep) {
            val sleepRatio = (today.sleepDurationMin.toDouble() / goalMinutes).coerceIn(0.4, 1.15)
            val restorativeRatio = (today.deepSleepMin + today.remSleepMin).toDouble() / today.sleepDurationMin
            val qualityFactor = (restorativeRatio / 0.42).coerceIn(0.55, 1.1)
            ((sleepRatio * 0.68 + qualityFactor * 0.32) * 92.0).coerceIn(15.0, 100.0)
        } else 0.0
        val bbScore = if (hasBb) bbVal.toDouble().coerceIn(10.0, 100.0) else 0.0

        // Re-normalize across ONLY metrics actually reported by Garmin (zero fabrication!)
        var weightedNum = 0.0
        var activeWeight = 0.0
        if (hasHrv) { weightedNum += hrvScore * weights.hrv; activeWeight += weights.hrv }
        if (hasRhr) { weightedNum += rhrScore * weights.rhr; activeWeight += weights.rhr }
        if (hasSleep) { weightedNum += sleepScore * weights.sleep; activeWeight += weights.sleep }
        if (hasBb) { weightedNum += bbScore * weights.bodyBattery; activeWeight += weights.bodyBattery }

        var weightedScore = if (activeWeight > 0.0) {
            (weightedNum / activeWeight).roundToInt().coerceIn(5, 100)
        } else {
            0
        }

        if (weightedScore > 0 && radarLevel == HealthRadarLevel.ALERT) {
            weightedScore = weightedScore.coerceAtMost(58)
        }
        if (weightedScore > 0 && isRecoveryModeActive) {
            weightedScore = weightedScore.coerceAtMost(50)
        }

        val statusLevel = when {
            weightedScore <= 0 -> HealthRadarLevel.NORMAL
            isRecoveryModeActive || weightedScore < 50 -> HealthRadarLevel.ALERT
            weightedScore < 72 -> HealthRadarLevel.CAUTION
            else -> HealthRadarLevel.NORMAL
        }

        val movementGoal = computeAdaptiveMovementGoal(
            today = today,
            baselineSteps = baseline.steps.mean30d,
            readinessScore = weightedScore,
            radarLevel = radarLevel,
            isRecoveryModeActive = isRecoveryModeActive
        )

        val sleepDebt = computeSleepDebt(
            recent7Days = sorted.takeLast(7),
            goalMinutes = goalMinutes
        )

        return ReadinessResult(
            score = weightedScore,
            statusLevel = statusLevel,
            label = text.readinessLabel(isRecoveryModeActive, weightedScore),
            hrvContribution = hrvScore.roundToInt(),
            rhrContribution = rhrScore.roundToInt(),
            sleepContribution = sleepScore.roundToInt(),
            bodyBatteryContribution = bbScore.roundToInt(),
            movementGoal = movementGoal,
            sleepDebt = sleepDebt,
            sleepProgressFraction = (today.sleepDurationMin.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f)
        )
    }

    private fun computeAdaptiveMovementGoal(
        today: DailyMetric,
        baselineSteps: Double,
        readinessScore: Int,
        radarLevel: HealthRadarLevel,
        isRecoveryModeActive: Boolean
    ): MovementGoal {
        if (isRecoveryModeActive) {
            val (headline, suggestion) = text.movementSuspended()
            return MovementGoal(
                targetSteps = 0,
                currentSteps = today.steps,
                progressFraction = 1f,
                headline = headline,
                suggestion = suggestion,
                isSuspendedForRecovery = true
            )
        }

        // API-First: prefer Garmin's official daily stepGoal when reported by `/stats/steps/daily`
        val apiStepGoal = today.garminStepGoal?.takeIf { it in 1000..50000 }?.toDouble()
        val baseSteps = apiStepGoal ?: baselineSteps.coerceIn(5500.0, 11500.0)
        val (multiplier, pair) = when {
            radarLevel == HealthRadarLevel.ALERT || (readinessScore in 1..49) -> 0.55 to text.movementLight()
            radarLevel == HealthRadarLevel.CAUTION || (readinessScore in 1..71) -> 0.80 to text.movementModerate()
            else -> (if (apiStepGoal != null) 1.0 else 1.08) to text.movementActive()
        }

        val target = ((baseSteps * multiplier) / 500.0).roundToInt() * 500
        val safeTarget = target.coerceAtLeast(3500)
        val fraction = (today.steps.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)

        return MovementGoal(
            targetSteps = safeTarget,
            currentSteps = today.steps,
            progressFraction = fraction,
            headline = pair.first,
            suggestion = pair.second,
            isSuspendedForRecovery = false
        )
    }

    private fun computeSleepDebt(
        recent7Days: List<DailyMetric>,
        goalMinutes: Int
    ): SleepDebtInfo {
        val validSleepDays = recent7Days.filter { it.sleepDurationMin > 0 }
        if (validSleepDays.isEmpty()) {
            return SleepDebtInfo(
                debtMinutes7d = 0,
                avgSleepMin7d = 0,
                goalMinutes = goalMinutes,
                suggestedBedtime = LocalTime.of(22, 45),
                explanation = text.sleepDebtDefault()
            )
        }

        val totalDeficit = validSleepDays.sumOf { goalMinutes - it.sleepDurationMin }
        val debtMin = totalDeficit.coerceAtLeast(0)
        val avgSleep = validSleepDays.map { it.sleepDurationMin }.average().roundToInt()

        val validWakeDays = validSleepDays.filter { it.wakeTimeMin > 0 }
        val avgWakeMin = if (validWakeDays.isNotEmpty()) {
            validWakeDays.map { it.wakeTimeMin }.average().roundToInt().coerceIn(300, 600)
        } else {
            420
        }
        val recoveryBonusMin = (debtMin * 0.45).roundToInt().coerceIn(0, 60)
        val desiredSleepTonight = goalMinutes + recoveryBonusMin + 15

        val rawBedtimeMin = (avgWakeMin - desiredSleepTonight + 24 * 60) % (24 * 60)
        val roundedBedtimeMin = ((rawBedtimeMin + 2) / 5) * 5 % (24 * 60)
        val suggestedBedtime = LocalTime.of(roundedBedtimeMin / 60, roundedBedtimeMin % 60)
        val bedtimeStr = formatTime(suggestedBedtime)

        val explanation = when {
            debtMin >= 90 -> text.sleepDebtHigh(formatDuration(debtMin), bedtimeStr)
            debtMin >= 30 -> text.sleepDebtMild(formatDuration(debtMin), bedtimeStr)
            else -> text.sleepDebtNone(bedtimeStr)
        }

        return SleepDebtInfo(
            debtMinutes7d = debtMin,
            avgSleepMin7d = avgSleep,
            goalMinutes = goalMinutes,
            suggestedBedtime = suggestedBedtime,
            explanation = explanation
        )
    }

    companion object {
        fun formatDuration(minutes: Int): String {
            val h = minutes / 60
            val m = minutes % 60
            return when {
                h > 0 && m > 0 -> "${h}h ${m}m"
                h > 0 -> "${h}h"
                else -> "${m} min"
            }
        }

        fun formatTime(time: LocalTime): String =
            String.format("%02d:%02d", time.hour, time.minute)
    }
}
