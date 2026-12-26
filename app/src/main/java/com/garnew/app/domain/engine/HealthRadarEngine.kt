package com.garnew.app.domain.engine

import com.garnew.app.domain.model.AlgorithmConfig
import com.garnew.app.domain.model.BaselineMetric
import com.garnew.app.domain.model.BaselineSnapshot
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.HealthRadarResult
import com.garnew.app.domain.model.RadarParameterCheck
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
    private val text: GarnewTextProvider
) {

    fun evaluate(
        baseline: BaselineSnapshot,
        isRecoveryModeActive: Boolean,
        isLutealPhase: Boolean = false,
        config: AlgorithmConfig = AlgorithmConfig()
    ): HealthRadarResult {
        val safeCfg = config.clamped()
        val baseWarn = safeCfg.radarWarnZThreshold
        val baseAlert = safeCfg.radarAlertZThreshold
        // In the luteal phase, resting HR naturally rises ~2-3 bpm and HRV dips slightly;
        // widening z-score thresholds prevents false illness alerts.
        val rhrWarn = baseWarn + if (isLutealPhase) 0.85 else 0.0
        val rhrSevere = baseAlert + if (isLutealPhase) 0.85 else 0.0
        val hrvWarn = -(baseWarn + if (isLutealPhase) 0.5 else 0.0)
        val hrvSevere = -(baseAlert + if (isLutealPhase) 0.5 else 0.0)

        val checks = listOf(
            checkLowerIsWorse(baseline.hrv, warnThresholdZ = hrvWarn, severeThresholdZ = hrvSevere),
            checkHigherIsWorse(baseline.rhr, warnThresholdZ = rhrWarn, severeThresholdZ = rhrSevere),
            checkHigherIsWorse(baseline.respirationRate, warnThresholdZ = baseWarn + 0.1, severeThresholdZ = baseAlert + 0.1),
            checkHigherIsWorse(baseline.nightStress, warnThresholdZ = baseWarn + 0.1, severeThresholdZ = baseAlert + 0.2),
            checkLowerIsWorse(baseline.spo2, warnThresholdZ = -(baseWarn + 0.3), severeThresholdZ = -(baseAlert + 0.5))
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
        if (metric.currentValue <= 0.0 || metric.sampleSize == 0) {
            return RadarParameterCheck(
                metric = metric,
                isFlagged = false,
                isSevere = false,
                humanNote = "—"
            )
        }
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
        if (metric.currentValue <= 0.0 || metric.sampleSize == 0) {
            return RadarParameterCheck(
                metric = metric,
                isFlagged = false,
                isSevere = false,
                humanNote = "—"
            )
        }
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
