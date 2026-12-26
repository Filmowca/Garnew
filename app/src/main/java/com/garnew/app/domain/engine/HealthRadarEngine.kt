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

        val checks = listOfNotNull(
            checkLowerIsWorse(baseline.hrv, warnThresholdZ = hrvWarn, severeThresholdZ = hrvSevere),
            checkHigherIsWorse(baseline.rhr, warnThresholdZ = rhrWarn, severeThresholdZ = rhrSevere),
            checkRespiration(baseline.respirationRate, warnThresholdZ = baseWarn + 0.1, severeThresholdZ = baseAlert + 0.1),
            checkHigherIsWorse(baseline.nightStress, warnThresholdZ = baseWarn + 0.1, severeThresholdZ = baseAlert + 0.2),
            checkSpo2(baseline.spo2, warnThresholdZ = -(baseWarn + 0.3), severeThresholdZ = -(baseAlert + 0.5))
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
    ): RadarParameterCheck? {
        // Zero-guesswork rule: omit metrics with no real Garmin measurement
        if (metric.currentValue <= 0.0 || metric.sampleSize == 0) return null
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
    ): RadarParameterCheck? {
        if (metric.currentValue <= 0.0 || metric.sampleSize == 0) return null
        val isSevere = metric.zScore >= severeThresholdZ
        val isFlagged = metric.zScore >= warnThresholdZ
        return RadarParameterCheck(
            metric = metric,
            isFlagged = isFlagged,
            isSevere = isSevere,
            humanNote = text.radarParamNote(metric.key, isFlagged, isSevere)
        )
    }

    /**
     * Clinical SpO2 guardrail: healthy sea-level SpO2 is 95–100%.
     * Never alarm on normal 96–98% optical variance; flag only when below baseline AND < 95% (or absolute < 93%).
     */
    private fun checkSpo2(
        metric: BaselineMetric,
        warnThresholdZ: Double,
        severeThresholdZ: Double
    ): RadarParameterCheck? {
        if (metric.currentValue <= 0.0 || metric.sampleSize == 0) return null
        val v = metric.currentValue
        val isSevere = v < 93.0 || (v < 94.5 && metric.zScore <= severeThresholdZ)
        val isFlagged = isSevere || (v < 95.0 && metric.zScore <= warnThresholdZ)
        return RadarParameterCheck(
            metric = metric,
            isFlagged = isFlagged,
            isSevere = isSevere,
            humanNote = text.radarParamNote(metric.key, isFlagged, isSevere)
        )
    }

    /**
     * Clinical sleep respiration guardrail: adult nocturnal RR is typically 12–20 br/min.
     * Require meaningful delta (>= +1.0 br/min) or elevation above 19 br/min so sub-breath noise doesn't false-alarm.
     */
    private fun checkRespiration(
        metric: BaselineMetric,
        warnThresholdZ: Double,
        severeThresholdZ: Double
    ): RadarParameterCheck? {
        if (metric.currentValue <= 0.0 || metric.sampleSize == 0) return null
        val delta = metric.currentValue - metric.mean30d
        val isSevere = (metric.zScore >= severeThresholdZ && delta >= 1.5) || metric.currentValue >= 21.0
        val isFlagged = isSevere || (metric.zScore >= warnThresholdZ && delta >= 1.0) || metric.currentValue >= 19.5
        return RadarParameterCheck(
            metric = metric,
            isFlagged = isFlagged,
            isSevere = isSevere,
            humanNote = text.radarParamNote(metric.key, isFlagged, isSevere)
        )
    }
}
