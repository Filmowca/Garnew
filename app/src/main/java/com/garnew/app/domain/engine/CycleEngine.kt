package com.garnew.app.domain.engine

import com.garnew.app.domain.model.CycleLog
import com.garnew.app.domain.model.CyclePhase
import com.garnew.app.domain.model.CycleStatusResult
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * 100% offline, opt-in menstrual cycle engine.
 * Detects cycle start dates from logged period clusters, estimates typical length,
 * determines current phase (Menstrual / Follicular / Ovulatory / Luteal),
 * and signals [HealthRadarEngine] when luteal baseline tolerance should be active.
 */
@Singleton
class CycleEngine @Inject constructor() {

    fun evaluate(
        logs: List<CycleLog>,
        defaultCycleLengthDays: Int = 28,
        today: LocalDate = LocalDate.now()
    ): CycleStatusResult? {
        val periodDates = logs
            .filter { it.isPeriodDay && !it.date.isAfter(today) }
            .map { it.date }
            .distinct()
            .sorted()

        if (periodDates.isEmpty()) return null

        // Group consecutive/nearby period days (gap <= 3 days) into distinct cycle start dates
        val cycleStarts = mutableListOf<LocalDate>()
        for (d in periodDates) {
            val prev = cycleStarts.lastOrNull()
            if (prev == null || ChronoUnit.DAYS.between(prev, d) > 10L) {
                cycleStarts += d
            }
        }

        val estimatedLength = if (cycleStarts.size >= 2) {
            val gaps = cycleStarts.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b).toInt() }
                .filter { it in 21..42 }
            if (gaps.isNotEmpty()) gaps.average().roundToInt() else defaultCycleLengthDays.coerceIn(21, 40)
        } else {
            defaultCycleLengthDays.coerceIn(21, 40)
        }

        val lastStart = cycleStarts.last()
        val rawDaysSince = ChronoUnit.DAYS.between(lastStart, today).toInt().coerceAtLeast(0)
        // Never wrap modulo into a fake new menstrual phase without a logged period start!
        val dayOfCycle = (rawDaysSince + 1).coerceAtMost(60)

        val ovulationDay = (estimatedLength - 14).coerceIn(10, estimatedLength - 8)
        val phase = when {
            dayOfCycle <= 5 -> CyclePhase.MENSTRUAL
            dayOfCycle < ovulationDay - 1 -> CyclePhase.FOLLICULAR
            dayOfCycle <= ovulationDay + 1 -> CyclePhase.OVULATORY
            else -> CyclePhase.LUTEAL
        }

        val daysUntilNext = (estimatedLength - dayOfCycle + 1).coerceAtLeast(0)
        val predictedNext = lastStart.plusDays(estimatedLength.toLong())

        return CycleStatusResult(
            dayOfCycle = dayOfCycle,
            cycleLengthDays = estimatedLength,
            phase = phase,
            daysUntilNextPeriod = daysUntilNext,
            predictedNextPeriodDate = predictedNext,
            isLutealToleranceActive = phase == CyclePhase.LUTEAL
        )
    }
}
