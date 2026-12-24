package com.garnew.app.domain.engine

import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.BaselineSnapshot
import com.garnew.app.domain.model.DailyInsights
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.FitnessAgeResult
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.HealthRadarResult
import com.garnew.app.domain.model.ReadinessResult
import com.garnew.app.domain.model.TrendInsights
import com.garnew.app.domain.text.GarnewTextProvider
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Deterministic Data Translator Engine.
 * Produces both:
 *  - `shortCaption` (3–6 words for glanceable Material 3 Expressive cards)
 *  - `detailExplanation` (1–2 human sentences shown on demand inside ModalBottomSheet).
 */
@Singleton
class InsightsTranslatorEngine @Inject constructor(
    private val text: GarnewTextProvider
) {

    fun buildDailyInsights(
        today: DailyMetric,
        baseline: BaselineSnapshot,
        readiness: ReadinessResult,
        radar: HealthRadarResult,
        fitnessAge: FitnessAgeResult,
        nowTime: LocalTime = LocalTime.now()
    ): DailyInsights {
        val sentences = when {
            radar.isRecoveryModeActive -> text.dailySentencesRecovery(today.hrv.roundToInt(), today.rhr)
            radar.level == HealthRadarLevel.ALERT -> text.dailySentencesAlert(
                baseline.hrv.formattedDelta,
                baseline.rhr.formattedDelta
            )
            radar.level == HealthRadarLevel.CAUTION -> text.dailySentencesCaution(
                readiness.score,
                readiness.movementGoal.headline
            )
            readiness.score >= 78 -> text.dailySentencesHigh(
                today.hrv.roundToInt(),
                readiness.movementGoal.headline
            )
            else -> text.dailySentencesSteady(
                readiness.score,
                readiness.movementGoal.headline
            )
        }

        val bedtimeStr = ReadinessEngine.formatTime(readiness.sleepDebt.suggestedBedtime)
        val debtText = if (readiness.sleepDebt.debtMinutes7d >= 30) {
            ReadinessEngine.formatDuration(readiness.sleepDebt.debtMinutes7d)
        } else {
            null
        }

        return DailyInsights(
            greeting = text.greetingForHour(nowTime.hour),
            shortCaption = text.dailyShortCaption(radar.level, radar.isRecoveryModeActive, readiness.score),
            headline = text.dailyHeadline(radar.level, radar.isRecoveryModeActive, readiness.score),
            summarySentences = sentences.take(2),
            bedtimeShort = text.bedtimeShort(bedtimeStr),
            bedtimeAdvice = text.bedtimeAdvice(bedtimeStr, debtText),
            widgetMotto = text.widgetMotto(radar.level, radar.isRecoveryModeActive, readiness.score)
        )
    }

    fun buildTrendInsights(
        periodMetrics: List<DailyMetric>,
        baseline: BaselineSnapshot,
        readiness: ReadinessResult,
        activities: List<ActivityRecord>,
        periodDays: Int
    ): TrendInsights {
        if (periodMetrics.isEmpty()) {
            val empty = text.trendNoData()
            return TrendInsights(
                sleepShortCaption = empty[0],
                sleepExplanation = empty[0],
                heartShortCaption = empty[1],
                heartExplanation = empty[1],
                stressShortCaption = empty[2],
                stressExplanation = empty[2],
                activityShortCaption = empty[3],
                activityExplanation = empty[3]
            )
        }

        val avgSleepMin = periodMetrics.map { it.sleepDurationMin }.average().roundToInt()
        val avgDeepPct = periodMetrics.map {
            if (it.sleepDurationMin > 0) (it.deepSleepMin * 100.0 / it.sleepDurationMin) else 0.0
        }.average().roundToInt()

        val avgSleepStr = ReadinessEngine.formatDuration(avgSleepMin)
        val hasHighDebt = readiness.sleepDebt.debtMinutes7d >= 90
        val sleepOnTarget = avgSleepMin >= readiness.sleepDebt.goalMinutes - 15
        val sleepShort = text.trendSleepShortCaption(hasHighDebt, sleepOnTarget)
        val sleepExplanation = when {
            hasHighDebt -> text.trendSleepDebt(
                avgSleepStr,
                avgDeepPct,
                ReadinessEngine.formatDuration(readiness.sleepDebt.debtMinutes7d)
            )
            sleepOnTarget -> text.trendSleepGood(periodDays, avgSleepStr, avgDeepPct)
            else -> text.trendSleepShort(
                avgSleepStr,
                (readiness.sleepDebt.goalMinutes - avgSleepMin).coerceAtLeast(10)
            )
        }

        val avgHrv = periodMetrics.map { it.hrv }.average().roundToInt()
        val avgRhr = periodMetrics.map { it.rhr }.average().roundToInt()
        val lastHrv = periodMetrics.last().hrv.roundToInt()
        val isHeartStrain = baseline.hrv.zScore <= -1.2 && baseline.rhr.zScore >= 1.2
        val isHeartStrong = baseline.hrv.zScore >= 0.8
        val heartShort = text.trendHeartShortCaption(isHeartStrain, isHeartStrong)
        val heartExplanation = when {
            isHeartStrain -> text.trendHeartStrain(lastHrv, periodMetrics.last().rhr, avgHrv)
            isHeartStrong -> text.trendHeartStrong(lastHrv, avgHrv, avgRhr)
            else -> text.trendHeartSteady(periodDays, avgHrv, avgRhr)
        }

        val avgStress = periodMetrics.map { it.avgStress }.average().roundToInt()
        val avgMorningBb = periodMetrics.map { it.bodyBatteryMorning }.average().roundToInt()
        val isStressHigh = avgStress >= 38 || avgMorningBb < 60
        val stressShort = text.trendStressShortCaption(isStressHigh)
        val stressExplanation = if (isStressHigh) {
            text.trendStressHigh(avgStress, avgMorningBb)
        } else {
            text.trendStressGood(avgMorningBb, avgStress)
        }

        val avgSteps = periodMetrics.map { it.steps }.average().roundToInt()
        val weeklyIntensity = (periodMetrics.map { it.totalIntensityMinutes }.average() * 7.0).roundToInt()
        val recentCount = activities.count { !it.date.isBefore(periodMetrics.first().date) }
        val stepsFormatted = String.format(text.currentLocale(), "%,d", avgSteps)
        val meetsActivityGoal = weeklyIntensity >= 150
        val activityShort = text.trendActivityShortCaption(meetsActivityGoal)
        val activityExplanation = text.trendActivitySummary(
            days = periodDays,
            avgSteps = stepsFormatted,
            weeklyIntensity = weeklyIntensity,
            count = recentCount,
            meetsGoal = meetsActivityGoal
        )

        return TrendInsights(
            sleepShortCaption = sleepShort,
            sleepExplanation = sleepExplanation,
            heartShortCaption = heartShort,
            heartExplanation = heartExplanation,
            stressShortCaption = stressShort,
            stressExplanation = stressExplanation,
            activityShortCaption = activityShort,
            activityExplanation = activityExplanation
        )
    }

    fun formatMorningWatchNotification(
        readiness: ReadinessResult,
        fitnessAge: FitnessAgeResult,
        radar: HealthRadarResult
    ): Pair<String, String> {
        val ageText = String.format(text.currentLocale(), "%.1f", fitnessAge.fitnessAge)
        val title = text.watchNotificationTitle(readiness.score, readiness.statusLevel.badgeEmoji, ageText)
        val body = text.watchNotificationBody(
            level = radar.level,
            isRecovery = radar.isRecoveryModeActive,
            moveHeadline = readiness.movementGoal.headline,
            bedtime = ReadinessEngine.formatTime(readiness.sleepDebt.suggestedBedtime)
        )
        return title to body
    }
}
