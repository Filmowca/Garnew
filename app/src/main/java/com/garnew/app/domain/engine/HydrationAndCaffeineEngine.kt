package com.garnew.app.domain.engine

import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.AlgorithmConfig
import com.garnew.app.domain.model.CaffeineCurvePoint
import com.garnew.app.domain.model.CaffeineLog
import com.garnew.app.domain.model.HydrationCaffeineResult
import com.garnew.app.domain.model.HydrationLog
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Deterministic Hydration & Pharmacokinetic Caffeine Decay Engine:
 * - Adaptive water goal = base goal + workout sweat bonus (~9 ml/min moderate, ~12 ml/min vigorous).
 * - First-order caffeine elimination: C(t) = C0 * 0.5^(deltaHours / halfLifeHours),
 *   default half-life = 5.0 h (configurable 4.0–6.0 h).
 * - Computes active mg right now, projected mg at suggested bedtime, 24h decay curve,
 *   and flags dates with > 50 mg caffeine remaining at bedtime for [HabitCorrelationEngine].
 */
@Singleton
class HydrationAndCaffeineEngine @Inject constructor() {

    fun remainingCaffeineMg(
        doseMg: Double,
        elapsedHours: Double,
        halfLifeHours: Double = 5.0
    ): Double {
        if (elapsedHours < 0.0 || doseMg <= 0.0) return 0.0
        val hl = halfLifeHours.coerceIn(3.0, 8.0)
        return doseMg * 0.5.pow(elapsedHours / hl)
    }

    fun analyze(
        hydrationLogs: List<HydrationLog>,
        caffeineLogs: List<CaffeineLog>,
        todayActivities: List<ActivityRecord>,
        baseWaterGoalMl: Int = 2200,
        halfLifeHours: Double = 5.0,
        suggestedBedtime: LocalTime = LocalTime.of(22, 45),
        nowEpochMs: Long = System.currentTimeMillis(),
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault(),
        config: AlgorithmConfig = AlgorithmConfig()
    ): HydrationCaffeineResult {
        val waterToday = hydrationLogs
            .filter { it.date == today }
            .sumOf { it.amountMl }

        // Estimate sweat fluid replacement from today's workouts
        val moderateMlPerMin = config.clamped().workoutSweatMlPerHour / 60.0
        val vigorousMlPerMin = moderateMlPerMin * (12.0 / 8.5)
        val workoutBonusMl = todayActivities
            .filter { it.date == today }
            .sumOf { act ->
                val mlPerMin = if (act.avgHr >= 145 || act.trainingLoad >= 70) vigorousMlPerMin else moderateMlPerMin
                (act.durationMin * mlPerMin).roundToInt()
            }
            .coerceIn(0, 1800)

        val targetMl = (baseWaterGoalMl.coerceIn(1200, 5000) + workoutBonusMl)
        val waterFrac = (waterToday.toFloat() / targetMl.coerceAtLeast(1)).coerceIn(0f, 1.5f)

        val bedtimeHour = suggestedBedtime.hour + suggestedBedtime.minute / 60.0
        // Night Owls with bedtime after midnight (00:00..05:59) sleep TONIGHT (tomorrow date), not this morning!
        val bedtimeDate = if (suggestedBedtime.hour < 6) today.plusDays(1) else today
        val bedtimeEpochMs = bedtimeDate.atTime(suggestedBedtime).atZone(zone).toInstant().toEpochMilli()

        // Consider caffeine doses from yesterday and today (carry-over up to 36h)
        val recentDoses = caffeineLogs.filter {
            !it.date.isBefore(today.minusDays(1)) && !it.date.isAfter(today)
        }

        val todayTotalMg = caffeineLogs.filter { it.date == today }.sumOf { it.amountMg }

        val activeNow = recentDoses.sumOf { log ->
            val dtHours = (nowEpochMs - log.timestampEpochMs) / 3_600_000.0
            remainingCaffeineMg(log.amountMg.toDouble(), dtHours, halfLifeHours)
        }.roundToInt()

        val atBedtime = recentDoses.sumOf { log ->
            val dtHours = (bedtimeEpochMs - log.timestampEpochMs) / 3_600_000.0
            remainingCaffeineMg(log.amountMg.toDouble(), dtHours, halfLifeHours)
        }.roundToInt()

        // Build smooth 24h curve (6:00 -> 24:00 every 0.5h = 37 points)
        val curve = (12..48).map { halfHr ->
            val hour = halfHr / 2.0
            val wholeH = hour.toInt().coerceIn(0, 23)
            val mins = if (halfHr % 2 == 1) 30 else 0
            val pointEpoch = if (halfHr == 48) {
                today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            } else {
                today.atTime(wholeH, mins).atZone(zone).toInstant().toEpochMilli()
            }
            val mg = recentDoses.sumOf { log ->
                val dtHours = (pointEpoch - log.timestampEpochMs) / 3_600_000.0
                remainingCaffeineMg(log.amountMg.toDouble(), dtHours, halfLifeHours)
            }
            CaffeineCurvePoint(hourOfDay = hour, remainingMg = (mg * 10.0).roundToInt() / 10.0)
        }

        // Historical dates where bedtime caffeine exceeded 50 mg (feeds HabitCorrelationEngine)
        val highBedtimeDates = caffeineLogs
            .groupBy { it.date }
            .filter { (d, logs) ->
                val dBedEpoch = d.atTime(suggestedBedtime).atZone(zone).toInstant().toEpochMilli()
                val bedMg = logs.sumOf { log ->
                    val dtHours = (dBedEpoch - log.timestampEpochMs) / 3_600_000.0
                    remainingCaffeineMg(log.amountMg.toDouble(), dtHours, halfLifeHours)
                }
                bedMg > 50.0
            }
            .keys

        return HydrationCaffeineResult(
            waterTodayMl = waterToday,
            waterBaseGoalMl = baseWaterGoalMl,
            waterWorkoutBonusMl = workoutBonusMl,
            waterTargetMl = targetMl,
            waterProgressFraction = waterFrac,
            caffeineTodayTotalMg = todayTotalMg,
            caffeineActiveNowMg = activeNow,
            caffeineAtBedtimeMg = atBedtime,
            bedtimeHourDecimal = bedtimeHour,
            bedtimeCaffeineWarning = atBedtime > 50,
            halfLifeHours = halfLifeHours,
            curvePoints = curve,
            highBedtimeCaffeineDates = highBedtimeDates
        )
    }

    companion object {
        fun hourDecimalFromEpoch(epochMs: Long, zone: ZoneId = ZoneId.systemDefault()): Double {
            val lt = Instant.ofEpochMilli(epochMs).atZone(zone).toLocalTime()
            return lt.hour + lt.minute / 60.0
        }
    }
}
