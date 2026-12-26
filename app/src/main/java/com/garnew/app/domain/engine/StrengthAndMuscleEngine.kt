package com.garnew.app.domain.engine

import com.garnew.app.domain.model.AlgorithmConfig
import com.garnew.app.domain.model.ExerciseProgressSummary
import com.garnew.app.domain.model.MuscleGroup
import com.garnew.app.domain.model.MuscleRecoveryStatus
import com.garnew.app.domain.model.StrengthSetLog
import com.garnew.app.domain.model.StrengthSummaryResult
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Pure-Kotlin Bevel Strength Builder Lite Engine:
 * - Calculates weekly tonnage (volume = sets × reps × kg) and week-over-week delta.
 * - Tracks estimated 1RM (Epley formula: weight × (1 + reps / 30)) & PRs per exercise.
 * - Models exponential recovery freshness (0–100%) for all 8 major muscle groups
 *   based on recent strength sets, RPE intensity, and elapsed hours (48–72h recovery constant).
 */
@Singleton
class StrengthAndMuscleEngine @Inject constructor() {

    fun analyze(
        logs: List<StrengthSetLog>,
        today: LocalDate = LocalDate.now(),
        nowEpochMs: Long = System.currentTimeMillis(),
        config: AlgorithmConfig = AlgorithmConfig()
    ): StrengthSummaryResult {
        val baseTau = config.clamped().muscleRecoveryBaseHours.toDouble()
        val last7Start = today.minusDays(6)
        val prev7Start = today.minusDays(13)
        val prev7End = today.minusDays(7)

        val last7Logs = logs.filter { !it.date.isBefore(last7Start) && !it.date.isAfter(today) }
        val prev7Logs = logs.filter { !it.date.isBefore(prev7Start) && !it.date.isAfter(prev7End) }

        val vol7 = last7Logs.sumOf { it.volumeKg }
        val volPrev7 = prev7Logs.sumOf { it.volumeKg }
        val deltaPct = if (volPrev7 > 10.0) {
            (((vol7 - volPrev7) / volPrev7) * 100.0).roundToInt()
        } else 0

        val sessions7 = last7Logs.map { it.date }.distinct().size

        // Muscle recovery freshness (0..100%) using exponential fatigue decay (tau = 36h..52h)
        val muscleRecoveries = MuscleGroup.entries.map { group ->
            val groupLogs = logs.filter { it.muscleGroup == group }
            val recentGroup7 = last7Logs.filter { it.muscleGroup == group }
            val volGroup7 = recentGroup7.sumOf { it.volumeKg }

            var cumulativeFatigue = 0.0
            var minHoursAgo: Int? = null
            for (log in groupLogs) {
                val hoursAgo = ((nowEpochMs - log.timestampEpochMs) / 3_600_000.0).coerceAtLeast(0.0)
                if (hoursAgo > 120.0) continue
                val hrsInt = hoursAgo.roundToInt()
                if (minHoursAgo == null || hrsInt < minHoursAgo) minHoursAgo = hrsInt

                val intensityFactor = (0.35 + (log.rpe.coerceIn(1, 10) - 1) * 0.11).coerceIn(0.35, 1.35)
                val setFatigue = (log.setsCount * 8.5 * intensityFactor).coerceAtMost(65.0)
                // Larger muscle groups (Legs/Back) recover slightly slower (~44h tau vs ~34h arms/core)
                val tauHours = when (group) {
                    MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS_GLUTES, MuscleGroup.BACK -> baseTau
                    MuscleGroup.CHEST, MuscleGroup.SHOULDERS -> (baseTau - 6.0).coerceAtLeast(18.0)
                    else -> (baseTau - 12.0).coerceAtLeast(14.0)
                }
                cumulativeFatigue += setFatigue * exp(-hoursAgo / tauHours)
            }

            val freshness = (100.0 - cumulativeFatigue).roundToInt().coerceIn(10, 100)
            MuscleRecoveryStatus(
                muscleGroup = group,
                freshnessPct = freshness,
                volume7dKg = volGroup7,
                hoursSinceLastTrained = minHoursAgo
            )
        }

        // Per-exercise estimated 1RM progress
        val topExercises = logs
            .groupBy { it.exerciseKey.ifBlank { it.exerciseName.lowercase() } }
            .map { (key, list) ->
                val latest = list.maxByOrNull { it.timestampEpochMs } ?: list.first()
                val best1Rm = list.maxOf { it.estimated1RmKg }
                val sets7d = list.filter { !it.date.isBefore(last7Start) }.sumOf { it.setsCount }
                ExerciseProgressSummary(
                    exerciseKey = key,
                    exerciseName = latest.exerciseName,
                    muscleGroup = latest.muscleGroup,
                    bestEstimated1RmKg = (best1Rm * 10.0).roundToInt() / 10.0,
                    latestWeightKg = latest.weightKg,
                    latestReps = latest.reps,
                    totalSets7d = sets7d
                )
            }
            .sortedByDescending { it.bestEstimated1RmKg }

        return StrengthSummaryResult(
            totalVolume7dKg = (vol7 * 10.0).roundToInt() / 10.0,
            totalVolumePrev7dKg = (volPrev7 * 10.0).roundToInt() / 10.0,
            volumeDeltaPct = deltaPct,
            sessions7d = sessions7,
            muscleRecoveries = muscleRecoveries,
            topExercises = topExercises,
            recentLogs = logs.sortedByDescending { it.timestampEpochMs }.take(25)
        )
    }

    companion object {
        fun estimate1RmEpley(weightKg: Double, reps: Int): Double {
            if (weightKg <= 0.0 || reps <= 0) return 0.0
            if (reps == 1) return (weightKg * 10.0).roundToInt() / 10.0
            val raw = if (reps <= 10) {
                weightKg * (1.0 + reps / 30.0)
            } else {
                weightKg * Math.pow(reps.toDouble(), 0.10) * 1.04
            }
            return (raw * 10.0).roundToInt() / 10.0
        }
    }
}
