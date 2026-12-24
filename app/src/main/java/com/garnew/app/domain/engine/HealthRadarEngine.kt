package com.garnew.app.domain.engine

import com.garnew.app.domain.model.BaselineMetric
import com.garnew.app.domain.model.BaselineSnapshot
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.HealthRadarResult
import com.garnew.app.domain.model.RadarParameterCheck
import com.garnew.app.domain.text.DefaultEnglishTextProvider
import com.garnew.app.domain.text.GarnewTextProvider
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Health Radar & Recovery Mode Engine.
 * Evaluates 5 overnight metrics (HRV, RHR, respiration rate, overnight stress, SpO2)
 * against the user's rolling 30-day baseline.
 */
@Singleton
class HealthRadarEngine @Inject constructor(
    private val text: GarnewTextProvider = DefaultEnglishTextProvider()
) {

    fun evaluate(
        baseline: BaselineSnapshot,
        isRecoveryModeActive: Boolean
    ): HealthRadarResult {
        val checks = listOf(
            checkLowerIsWorse(baseline.hrv, warnThresholdZ = -1.0, severeThresholdZ = -1.5),
            checkHigherIsWorse(baseline.rhr, warnThresholdZ = 1.0, severeThresholdZ = 1.5),
            checkHigherIsWorse(baseline.respirationRate, warnThresholdZ = 1.1, severeThresholdZ = 1.6),
            checkHigherIsWorse(baseline.nightStress, warnThresholdZ = 1.1, severeThresholdZ = 1.7),
            checkLowerIsWorse(baseline.spo2, warnThresholdZ = -1.3, severeThresholdZ = -2.0)
        )

        val flaggedCount = checks.count { it.isFlagged }
        val severeCount = checks.count { it.isSevere }

        val level = when {
            severeCount >= 2 || (flaggedCount >= 3 && severeCount >= 1) -> HealthRadarLevel.ALERT
            flaggedCount >= 1 -> HealthRadarLevel.CAUTION
            else -> HealthRadarLevel.NORMAL
        }

        val flaggedNames = checks
            .filter { it.isFlagged }
            .joinToString(", ") { text.metricShortName(it.metric.key) }

        return HealthRadarResult(
            level = level,
            levelTitle = text.radarLevelTitle(level),
            headline = text.radarHeadline(level, isRecoveryModeActive),
            summary = text.radarSummary(level, isRecoveryModeActive, flaggedNames),
            checks = checks,
            flaggedCount = flaggedCount,
            severeCount = severeCount,
            isRecoveryModeActive = isRecoveryModeActive,
            recoveryTips = text.recoveryTips(),
            medicalDisclaimer = text.medicalDisclaimer()
        )
    }

    private fun checkLowerIsWorse(
        metric: BaselineMetric,
        warnThresholdZ: Double,
        severeThresholdZ: Double
    ): RadarParameterCheck {
        val isSevere = metric.zScore <= severeThresholdZ
        val isFlagged = metric.zScore <= warnThresholdZ
        return RadarParameterCheck(
            metric = metric,
            isFlagged = isFlagged,
            isSevere = isSevere,
            humanNote = text.radarParamNote(metric.key, isFlagged, isSevere)
        )
    }

    private fun checkHigherIsWorse(
        metric: BaselineMetric,
        warnThresholdZ: Double,
        severeThresholdZ: Double
    ): RadarParameterCheck {
        val isSevere = metric.zScore >= severeThresholdZ
        val isFlagged = metric.zScore >= warnThresholdZ
        return RadarParameterCheck(
            metric = metric,
            isFlagged = isFlagged,
            isSevere = isSevere,
            humanNote = text.radarParamNote(metric.key, isFlagged, isSevere)
        )
    }
}
