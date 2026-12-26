package com.garnew.app.domain.engine

import com.garnew.app.domain.model.AlgorithmConfig
import com.garnew.app.domain.model.BaselineMetric
import com.garnew.app.domain.model.BaselineSnapshot
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.MetricStatus
import com.garnew.app.domain.text.GarnewTextProvider
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Rolling 30-day Personal Baseline Engine.
 * Computes rolling mean, sample SD, and Z-score for each core metric while
 * excluding sick days (`isSickDay = true`) and today so illness does not distort the baseline.
 */
@Singleton
class BaselineEngine @Inject constructor(
    private val text: GarnewTextProvider
) {

    fun compute(
        metrics: List<DailyMetric>,
        sickDates: Set<LocalDate>,
        targetDate: LocalDate? = null,
        config: AlgorithmConfig = AlgorithmConfig()
    ): BaselineSnapshot? {
        if (metrics.isEmpty()) return null
        val sorted = metrics.sortedBy { it.date }
        val todayMetric = if (targetDate != null) {
            sorted.firstOrNull { it.date == targetDate } ?: sorted.last()
        } else {
            sorted.last()
        }

        val windowDays = config.baselineWindowDays.coerceIn(14, 60).toLong()
        val windowStart = todayMetric.date.minusDays(windowDays)
        val cleanHistory = sorted.filter { m ->
            m.date.isBefore(todayMetric.date) &&
                !m.date.isBefore(windowStart) &&
                m.date !in sickDates
        }.ifEmpty {
            sorted.filter { it.date !in sickDates }.ifEmpty { sorted }
        }

        return BaselineSnapshot(
            hrv = buildMetric(
                key = "hrv",
                current = todayMetric.hrv,
                values = cleanHistory.map { it.hrv },
                minFloorSd = 3.5,
                higherIsBetter = true,
                formatAsPercent = true
            ),
            rhr = buildMetric(
                key = "rhr",
                current = todayMetric.rhr.toDouble(),
                values = cleanHistory.map { it.rhr.toDouble() },
                minFloorSd = 1.8,
                higherIsBetter = false,
                formatAsPercent = false
            ),
            respirationRate = buildMetric(
                key = "respiration",
                current = todayMetric.respirationRate,
                values = cleanHistory.map { it.respirationRate },
                minFloorSd = 0.45,
                higherIsBetter = false,
                formatAsPercent = false
            ),
            sleepDuration = buildMetric(
                key = "sleep",
                current = todayMetric.sleepDurationMin.toDouble(),
                values = cleanHistory.map { it.sleepDurationMin.toDouble() },
                minFloorSd = 25.0,
                higherIsBetter = true,
                formatAsPercent = false
            ),
            nightStress = buildMetric(
                key = "nightStress",
                current = todayMetric.nightStress.toDouble(),
                values = cleanHistory.map { it.nightStress.toDouble() },
                minFloorSd = 3.0,
                higherIsBetter = false,
                formatAsPercent = false
            ),
            spo2 = buildMetric(
                key = "spo2",
                current = todayMetric.spo2,
                values = cleanHistory.map { it.spo2 },
                minFloorSd = 0.55,
                higherIsBetter = true,
                formatAsPercent = false
            ),
            steps = buildMetric(
                key = "steps",
                current = todayMetric.steps.toDouble(),
                values = cleanHistory.map { it.steps.toDouble() },
                minFloorSd = 1200.0,
                higherIsBetter = true,
                formatAsPercent = true
            )
        )
    }

    private fun buildMetric(
        key: String,
        current: Double,
        values: List<Double>,
        minFloorSd: Double,
        higherIsBetter: Boolean,
        formatAsPercent: Boolean
    ): BaselineMetric {
        val unit = text.metricUnit(key)
        val isPhysiological = key != "steps"
        val validValues = if (isPhysiological) values.filter { it > 0.0 } else values.filter { it >= 0.0 }
        val hasCurrent = if (isPhysiological) current > 0.0 else current >= 0.0

        if (!hasCurrent) {
            val mean = if (validValues.isNotEmpty()) validValues.average() else 0.0
            return BaselineMetric(
                key = key,
                label = text.metricLabel(key),
                unit = unit,
                currentValue = 0.0,
                mean30d = mean,
                sd30d = minFloorSd,
                zScore = 0.0,
                status = MetricStatus.NORMAL,
                formattedDelta = "—",
                normalLow = (mean - minFloorSd).coerceAtLeast(0.0),
                normalHigh = mean + minFloorSd,
                higherIsBetter = higherIsBetter,
                sampleSize = 0
            )
        }

        val mean = if (validValues.isNotEmpty()) validValues.average() else current
        val variance = if (validValues.size > 1) {
            validValues.sumOf { (it - mean) * (it - mean) } / (validValues.size - 1)
        } else {
            0.0
        }
        val rawSd = sqrt(variance)
        val effectiveSd = max(rawSd, minFloorSd)

        // Plews et al. (2013) / Buchheit (2014): RMSSD HRV is strongly right-skewed (log-normal),
        // so compute Z-score and normal band on ln(RMSSD) while keeping display values in ms.
        val zScore: Double
        val normalLow: Double
        val normalHigh: Double
        if (key == "hrv" && validValues.isNotEmpty() && current > 0.0) {
            val logVals = validValues.map { ln(it) }
            val logMean = logVals.average()
            val logVar = if (logVals.size > 1) {
                logVals.sumOf { (it - logMean) * (it - logMean) } / (logVals.size - 1)
            } else 0.0
            val logSd = max(sqrt(logVar), 0.075) // ~7.5% CV physiological floor
            zScore = (ln(current) - logMean) / logSd
            normalLow = exp(logMean - logSd)
            normalHigh = exp(logMean + logSd)
        } else {
            zScore = if (validValues.isNotEmpty()) (current - mean) / effectiveSd else 0.0
            normalLow = mean - effectiveSd
            normalHigh = mean + effectiveSd
        }

        val status = when {
            zScore < -1.0 -> MetricStatus.BELOW_NORMAL
            zScore > 1.0 -> MetricStatus.ABOVE_NORMAL
            else -> MetricStatus.NORMAL
        }

        val diff = current - mean
        val formattedDelta = if (validValues.isNotEmpty()) {
            formatDelta(key, diff, mean, unit, formatAsPercent)
        } else {
            "—"
        }

        return BaselineMetric(
            key = key,
            label = text.metricLabel(key),
            unit = unit,
            currentValue = current,
            mean30d = mean,
            sd30d = effectiveSd,
            zScore = zScore,
            status = status,
            formattedDelta = formattedDelta,
            normalLow = normalLow,
            normalHigh = normalHigh,
            higherIsBetter = higherIsBetter,
            sampleSize = validValues.size
        )
    }

    private fun formatDelta(
        key: String,
        diff: Double,
        mean: Double,
        unit: String,
        formatAsPercent: Boolean
    ): String {
        val sign = if (diff >= 0) "+" else ""
        if (formatAsPercent && abs(mean) > 0.001) {
            val pct = ((diff / mean) * 100.0).roundToInt()
            return if (pct == 0) text.statusInNorm() else "$sign$pct%"
        }
        return when (key) {
            "rhr", "nightStress", "steps" -> {
                val rounded = diff.roundToInt()
                if (rounded == 0) text.statusInNorm() else "$sign$rounded $unit"
            }
            "sleep" -> {
                val rounded = diff.roundToInt()
                if (abs(rounded) < 5) text.statusInNorm() else "$sign$rounded $unit"
            }
            else -> {
                val formatted = String.format(text.currentLocale(), "%.1f", diff)
                if (abs(diff) < 0.05) text.statusInNorm() else "$sign$formatted $unit"
            }
        }
    }
}
