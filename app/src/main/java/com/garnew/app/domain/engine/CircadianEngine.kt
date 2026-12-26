package com.garnew.app.domain.engine

import com.garnew.app.domain.model.Chronotype
import com.garnew.app.domain.model.CircadianResult
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.EnergyWindowPhase
import com.garnew.app.domain.model.HealthRadarLevel
import java.time.DayOfWeek
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Oura / Rise-inspired Circadian Rhythm engine:
 * - Computes weekday & weekend Mid-Sleep Point from 30 days of sleep sessions,
 * - Determines visual Chronotype (Early Lark / Balanced / Night Owl),
 * - Calculates Social Jetlag (minutes shift between weekday and weekend mid-sleep),
 * - Builds today's 24-hour Energy Window (Focus Peak, Afternoon Dip, Wind-down).
 */
@Singleton
class CircadianEngine @Inject constructor() {

    fun analyze(metrics: List<DailyMetric>): CircadianResult? {
        // Zero-guesswork: require valid sleep duration AND actual bedtime/wake timestamps (skip 0/0 missing timestamps)
        val window = metrics.takeLast(30).filter {
            it.sleepDurationMin >= 180 && (it.bedtimeOffsetMin != 0 || it.wakeTimeMin != 0)
        }
        if (window.size < 3) return null

        fun midSleepMinutesPastMidnight(m: DailyMetric): Int {
            // bedtimeOffsetMin is minutes relative to midnight (e.g. -60 = 23:00, +30 = 00:30)
            return m.bedtimeOffsetMin + (m.sleepDurationMin / 2)
        }

        val weekend = window.filter {
            it.date.dayOfWeek == DayOfWeek.SATURDAY || it.date.dayOfWeek == DayOfWeek.SUNDAY
        }
        val weekday = window.filter {
            it.date.dayOfWeek != DayOfWeek.SATURDAY && it.date.dayOfWeek != DayOfWeek.SUNDAY
        }

        val weekdayMid = if (weekday.isNotEmpty()) {
            weekday.map(::midSleepMinutesPastMidnight).average().roundToInt()
        } else {
            window.map(::midSleepMinutesPastMidnight).average().roundToInt()
        }

        val weekendMid = if (weekend.isNotEmpty()) {
            weekend.map(::midSleepMinutesPastMidnight).average().roundToInt()
        } else {
            weekdayMid
        }

        // Roenneberg MCTQ: MSFsc (Mid-Sleep on Free days sleep-debt-corrected)
        val avgSleepWeek = window.map { it.sleepDurationMin.toDouble() }.average()
        val avgSleepFree = if (weekend.isNotEmpty()) weekend.map { it.sleepDurationMin.toDouble() }.average() else avgSleepWeek
        val msfSc = if (avgSleepFree > avgSleepWeek) {
            (weekendMid - 0.5 * (avgSleepFree - avgSleepWeek)).roundToInt()
        } else {
            weekendMid
        }
        val socialJetlag = abs(weekendMid - weekdayMid)

        val jetlagLevel = when {
            socialJetlag < 30 -> HealthRadarLevel.NORMAL
            socialJetlag <= 60 -> HealthRadarLevel.CAUTION
            else -> HealthRadarLevel.ALERT
        }

        // Standard MCTQ chronotype thresholds based on MSFsc past midnight:
        // < 02:30 (150 min) = Early Lark; 02:30..04:00 (240 min) = Balanced; > 04:00 = Night Owl
        val chronotype = when {
            msfSc < 150 -> Chronotype.EARLY_LARK
            msfSc > 240 -> Chronotype.NIGHT_OWL
            else -> Chronotype.BALANCED
        }

        val avgWakeHour = (window.map { it.wakeTimeMin }.average() / 60.0).coerceIn(4.5, 11.0)
        val peakStart = (avgWakeHour + 2.0).coerceIn(7.0, 14.0)
        val peakEnd = (peakStart + 3.5).coerceAtMost(17.5)
        val dipStart = (peakEnd + 0.5).coerceAtMost(18.0)
        val dipEnd = (dipStart + 2.0).coerceAtMost(20.0)
        val windDown = (avgWakeHour + 15.0).coerceIn(20.0, 23.5)

        val phases = listOf(
            EnergyWindowPhase(0.0, avgWakeHour, "SLEEP"),
            EnergyWindowPhase(peakStart, peakEnd, "PEAK"),
            EnergyWindowPhase(dipStart, dipEnd, "DIP"),
            EnergyWindowPhase(windDown, 24.0, "WIND_DOWN")
        )

        return CircadianResult(
            chronotype = chronotype,
            weekdayMidSleepMin = weekdayMid,
            weekendMidSleepMin = weekendMid,
            socialJetlagMin = socialJetlag,
            socialJetlagLevel = jetlagLevel,
            peakStartHour = peakStart,
            peakEndHour = peakEnd,
            dipStartHour = dipStart,
            dipEndHour = dipEnd,
            windDownStartHour = windDown,
            phases = phases
        )
    }

    companion object {
        fun formatMinutesPastMidnight(mins: Int): String {
            val normalized = ((mins % 1440) + 1440) % 1440
            return String.format(Locale.US, "%02d:%02d", normalized / 60, normalized % 60)
        }
    }
}
