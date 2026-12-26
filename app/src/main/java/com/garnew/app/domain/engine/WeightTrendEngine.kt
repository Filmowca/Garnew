package com.garnew.app.domain.engine

import com.garnew.app.domain.model.BodyMetric
import com.garnew.app.domain.model.WeightTrendPoint
import com.garnew.app.domain.model.WeightTrendResult
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Happy Scale / Libra-style exponential moving average (7-day EMA) weight trend engine.
 * Smooths out daily water-retention fluctuations and calculates the weekly rate of change (kg/week).
 */
@Singleton
class WeightTrendEngine @Inject constructor() {

    fun compute(metrics: List<BodyMetric>, weightGoalKg: Double? = null): WeightTrendResult? {
        if (metrics.isEmpty()) return null
        val sorted = metrics.sortedBy { it.date }

        var ema = sorted.first().weightKg
        var prevDate = sorted.first().date
        val points = sorted.mapIndexed { idx, m ->
            if (idx > 0) {
                // Continuous-time exact 7-day EMA (alpha_1d = 0.25 -> alpha_dt = 1 - 0.75^dtDays)
                val dtDays = ChronoUnit.DAYS.between(prevDate, m.date).coerceAtLeast(1L).toDouble()
                val alphaDt = (1.0 - 0.75.pow(dtDays)).coerceIn(0.25, 0.96)
                ema = alphaDt * m.weightKg + (1.0 - alphaDt) * ema
                prevDate = m.date
            }
            WeightTrendPoint(
                date = m.date,
                rawKg = round1(m.weightKg),
                trendKg = round2(ema)
            )
        }

        val latest = points.last()
        val refPoint = points.lastOrNull {
            ChronoUnit.DAYS.between(it.date, latest.date) >= 7L
        } ?: points.first()

        val daysSpan = ChronoUnit.DAYS.between(refPoint.date, latest.date).coerceAtLeast(1L)
        val weeklyRate = if (points.size >= 2) {
            round2(((latest.trendKg - refPoint.trendKg) / daysSpan.toDouble()) * 7.0)
        } else {
            0.0
        }

        val lastMetric = sorted.last()
        return WeightTrendResult(
            latestRawKg = latest.rawKg,
            latestTrendKg = round1(latest.trendKg),
            weeklyRateKg = weeklyRate,
            latestBodyFatPct = lastMetric.bodyFatPct,
            latestMuscleMassKg = lastMetric.muscleMassKg,
            points = points,
            weightGoalKg = weightGoalKg?.takeIf { it in 25.0..280.0 }
        )
    }

    private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0
    private fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0
}
