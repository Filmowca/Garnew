package com.garnew.app.domain.engine

import com.garnew.app.domain.model.BaselineMetric
import com.garnew.app.domain.model.BaselineSnapshot
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.MetricStatus
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Silnik Osobistej Normy (BaselineEngine).
 *
 * Dla każdej kluczowej metryki wylicza kroczącą 30-dniową średnią, odchylenie standardowe (SD)
 * oraz aktualny Z-score:
 *
 *   Z = (wartość_dzisiejsza - średnia_30d) / max(SD_30d, minFloorSd)
 *
 * Kluczowa zasada bezpieczeństwa bazy:
 * Dni oznaczone jako Choroba (isSickDay = true) oraz dzień dzisiejszy są WYKLUCZANE z obliczenia
 * kroczącej normy, aby infekcja nie zaniżała zdrowej bazy użytkownika.
 */
@Singleton
class BaselineEngine @Inject constructor() {

    fun compute(
        metrics: List<DailyMetric>,
        sickDates: Set<LocalDate>,
        targetDate: LocalDate? = null
    ): BaselineSnapshot? {
        if (metrics.isEmpty()) return null
        val sorted = metrics.sortedBy { it.date }
        val todayMetric = if (targetDate != null) {
            sorted.firstOrNull { it.date == targetDate } ?: sorted.last()
        } else {
            sorted.last()
        }

        // Okno referencyjne: do 30 poprzednich dni kalendarzowych z wykluczeniem dni choroby
        val windowStart = todayMetric.date.minusDays(30)
        val cleanHistory = sorted.filter { m ->
            m.date.isBefore(todayMetric.date) &&
                !m.date.isBefore(windowStart) &&
                m.date !in sickDates
        }.ifEmpty {
            // Fallback jeśli użytkownik dopiero zaczął korzystać z aplikacji
            sorted.filter { it.date !in sickDates }.ifEmpty { sorted }
        }

        return BaselineSnapshot(
            hrv = buildMetric(
                key = "hrv",
                labelPl = "Zmienność rytmu serca (HRV)",
                unit = "ms",
                current = todayMetric.hrv,
                values = cleanHistory.map { it.hrv },
                minFloorSd = 3.5,
                higherIsBetter = true,
                formatAsPercent = true
            ),
            rhr = buildMetric(
                key = "rhr",
                labelPl = "Tętno spoczynkowe (RHR)",
                unit = "bpm",
                current = todayMetric.rhr.toDouble(),
                values = cleanHistory.map { it.rhr.toDouble() },
                minFloorSd = 1.8,
                higherIsBetter = false,
                formatAsPercent = false
            ),
            respirationRate = buildMetric(
                key = "respiration",
                labelPl = "Częstość oddechów",
                unit = "odd./min",
                current = todayMetric.respirationRate,
                values = cleanHistory.map { it.respirationRate },
                minFloorSd = 0.45,
                higherIsBetter = false,
                formatAsPercent = false
            ),
            sleepDuration = buildMetric(
                key = "sleep",
                labelPl = "Długość snu",
                unit = "min",
                current = todayMetric.sleepDurationMin.toDouble(),
                values = cleanHistory.map { it.sleepDurationMin.toDouble() },
                minFloorSd = 25.0,
                higherIsBetter = true,
                formatAsPercent = false
            ),
            nightStress = buildMetric(
                key = "nightStress",
                labelPl = "Stres w nocy",
                unit = "pkt",
                current = todayMetric.nightStress.toDouble(),
                values = cleanHistory.map { it.nightStress.toDouble() },
                minFloorSd = 3.0,
                higherIsBetter = false,
                formatAsPercent = false
            ),
            spo2 = buildMetric(
                key = "spo2",
                labelPl = "Saturacja (SpO2)",
                unit = "%",
                current = todayMetric.spo2,
                values = cleanHistory.map { it.spo2 },
                minFloorSd = 0.55,
                higherIsBetter = true,
                formatAsPercent = false
            ),
            steps = buildMetric(
                key = "steps",
                labelPl = "Kroki dzienne",
                unit = "kroków",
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
        labelPl: String,
        unit: String,
        current: Double,
        values: List<Double>,
        minFloorSd: Double,
        higherIsBetter: Boolean,
        formatAsPercent: Boolean
    ): BaselineMetric {
        val mean = if (values.isNotEmpty()) values.average() else current
        val variance = if (values.size > 1) {
            values.sumOf { (it - mean) * (it - mean) } / (values.size - 1)
        } else {
            0.0
        }
        val rawSd = sqrt(variance)
        val effectiveSd = max(rawSd, minFloorSd)
        val zScore = (current - mean) / effectiveSd

        val status = when {
            zScore < -1.0 -> MetricStatus.BELOW_NORMAL
            zScore > 1.0 -> MetricStatus.ABOVE_NORMAL
            else -> MetricStatus.NORMAL
        }

        val diff = current - mean
        val formattedDelta = formatDelta(diff, mean, unit, formatAsPercent)

        return BaselineMetric(
            key = key,
            labelPl = labelPl,
            unit = unit,
            currentValue = current,
            mean30d = mean,
            sd30d = effectiveSd,
            zScore = zScore,
            status = status,
            formattedDelta = formattedDelta,
            normalLow = mean - effectiveSd,
            normalHigh = mean + effectiveSd,
            higherIsBetter = higherIsBetter,
            sampleSize = values.size
        )
    }

    private fun formatDelta(
        diff: Double,
        mean: Double,
        unit: String,
        formatAsPercent: Boolean
    ): String {
        val sign = if (diff >= 0) "+" else ""
        if (formatAsPercent && abs(mean) > 0.001) {
            val pct = ((diff / mean) * 100.0).roundToInt()
            return if (pct == 0) "w normie" else "$sign$pct%"
        }
        return when (unit) {
            "bpm", "pkt", "kroków" -> {
                val rounded = diff.roundToInt()
                if (rounded == 0) "w normie" else "$sign$rounded $unit"
            }
            "min" -> {
                val rounded = diff.roundToInt()
                if (abs(rounded) < 5) "w normie" else "$sign$rounded min"
            }
            else -> {
                val formatted = String.format(Locale("pl", "PL"), "%.1f", diff)
                if (abs(diff) < 0.05) "w normie" else "$sign$formatted $unit"
            }
        }
    }
}
