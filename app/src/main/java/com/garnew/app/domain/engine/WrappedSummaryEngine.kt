package com.garnew.app.domain.engine

import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.FitnessAgeResult
import com.garnew.app.domain.model.HabitAnalysisResult
import com.garnew.app.domain.model.ReadinessResult
import com.garnew.app.domain.model.StreakSummary
import com.garnew.app.domain.model.TrainingLoadResult
import com.garnew.app.domain.model.TrainingStatus
import com.garnew.app.domain.model.WrappedPeriod
import com.garnew.app.domain.model.WrappedSummaryResult
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Compiles Weekly (7D) or Monthly (30D) "Garnew Wrapped" visual story recaps locally.
 */
@Singleton
class WrappedSummaryEngine @Inject constructor() {

    fun build(
        period: WrappedPeriod,
        dailyMetrics: List<DailyMetric>,
        activities: List<ActivityRecord>,
        readiness: ReadinessResult?,
        fitnessAge: FitnessAgeResult?,
        trainingLoad: TrainingLoadResult?,
        streakSummary: StreakSummary?,
        habitAnalysis: HabitAnalysisResult,
        locale: Locale = Locale.getDefault()
    ): WrappedSummaryResult? {
        val days = if (period == WrappedPeriod.WEEKLY_7D) 7 else 30
        val slice = dailyMetrics.takeLast(days)
        if (slice.isEmpty()) return null

        val cutoff = slice.first().date
        val periodActivities = activities.filter { !it.date.isBefore(cutoff) }

        // Approximate per-day readiness score from HRV/BB/Sleep for period average
        val dayScores = slice.map { m ->
            val sleepRatio = (m.sleepDurationMin / 450.0).coerceIn(0.4, 1.15)
            val bbRatio = m.bodyBatteryMorning / 100.0
            val score = ((bbRatio * 0.55 + sleepRatio * 0.45) * 95.0).roundToInt().coerceIn(25, 98)
            m to score
        }
        val avgReadiness = if (slice.size == 1 && readiness != null) {
            readiness.score
        } else {
            dayScores.map { it.second }.average().roundToInt()
        }

        val bestDay = dayScores.maxByOrNull { it.second }?.first?.date?.dayOfWeek
            ?.getDisplayName(TextStyle.FULL, locale)
            ?.replaceFirstChar { it.uppercase() }
            ?: "—"

        val activeDays = slice.count { it.steps >= 5000 || it.totalIntensityMinutes >= 20 }
        val bestSleepMin = slice.maxOf { it.sleepDurationMin }
        val totalDistKm = ((periodActivities.sumOf { it.distanceKm }) * 10.0).roundToInt() / 10.0
        val totalMin = periodActivities.sumOf { it.durationMin }
        val strongest = periodActivities.maxByOrNull { it.trainingLoad }

        val bestPillar = fitnessAge?.pillars?.minByOrNull { it.ageImpactYears }?.name ?: "—"
        val topDiscovery = habitAnalysis.correlations.firstOrNull()

        return WrappedSummaryResult(
            period = period,
            avgReadiness = avgReadiness,
            bestDayOfWeek = bestDay,
            activeDaysCount = activeDays,
            streakDays = streakSummary?.movementStreakDays ?: activeDays,
            shieldedDays = streakSummary?.shieldedDaysCount ?: 0,
            fitnessAge = fitnessAge?.fitnessAge ?: 30.0,
            fitnessAgeDeltaFormatted = fitnessAge?.formattedDelta ?: "0.0",
            agingPaceFormatted = String.format(locale, "%.2fx", fitnessAge?.agingPace ?: 1.0),
            bestPillarName = bestPillar,
            totalDistanceKm = totalDistKm,
            totalWorkoutMinutes = totalMin,
            workoutCount = periodActivities.size,
            strongestWorkout = strongest,
            acwr = trainingLoad?.acwr ?: 1.0,
            trainingStatus = trainingLoad?.status ?: TrainingStatus.MAINTAINING,
            bestSleepMinutes = bestSleepMin,
            topHabitDiscovery = topDiscovery
        )
    }
}
