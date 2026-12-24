package com.garnew.app.domain.engine

import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.HrZoneBound
import com.garnew.app.domain.model.HrZoneConfig
import com.garnew.app.domain.model.HrZoneDistribution
import com.garnew.app.domain.model.HrZoneMethod
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Computes personalized 5-zone heart rate thresholds (Z1–Z5) supporting:
 * 1. %HRmax (standard 50–60–70–80–90–100%),
 * 2. HRR / Karvonen Reserve using the user's real 30-day resting HR,
 * 3. %LTHR (Lactate Threshold HR — Friel 5-zone model),
 * plus optional user-defined manual upper bounds.
 */
@Singleton
class HeartRateZoneCalculator @Inject constructor() {

    fun calculateZones(
        config: HrZoneConfig,
        restingHrBpm: Int = 56
    ): List<HrZoneBound> {
        val maxHr = config.maxHr.coerceIn(130, 230)
        val rhr = restingHrBpm.coerceIn(35, 100)
        val lthr = config.lthr.coerceIn(110, maxHr - 5)

        if (config.customUpperBounds.size == 4) {
            val sorted = config.customUpperBounds.sorted()
            val z1Max = sorted[0].coerceIn(80, maxHr - 30)
            val z2Max = sorted[1].coerceIn(z1Max + 2, maxHr - 20)
            val z3Max = sorted[2].coerceIn(z2Max + 2, maxHr - 10)
            val z4Max = sorted[3].coerceIn(z3Max + 2, maxHr - 2)
            return listOf(
                HrZoneBound(1, (rhr + 20).coerceAtMost(z1Max - 5), z1Max),
                HrZoneBound(2, z1Max + 1, z2Max),
                HrZoneBound(3, z2Max + 1, z3Max),
                HrZoneBound(4, z3Max + 1, z4Max),
                HrZoneBound(5, z4Max + 1, maxHr)
            )
        }

        val upperBounds = when (config.method) {
            HrZoneMethod.PERCENT_HRMAX -> listOf(
                (maxHr * 0.60).roundToInt(),
                (maxHr * 0.70).roundToInt(),
                (maxHr * 0.80).roundToInt(),
                (maxHr * 0.90).roundToInt()
            )
            HrZoneMethod.HRR_KARVONEN -> {
                val reserve = (maxHr - rhr).coerceAtLeast(60)
                listOf(
                    (rhr + reserve * 0.60).roundToInt(),
                    (rhr + reserve * 0.70).roundToInt(),
                    (rhr + reserve * 0.80).roundToInt(),
                    (rhr + reserve * 0.90).roundToInt()
                )
            }
            HrZoneMethod.PERCENT_LTHR -> listOf(
                (lthr * 0.81).roundToInt(),
                (lthr * 0.89).roundToInt(),
                (lthr * 0.94).roundToInt(),
                (lthr * 1.00).roundToInt()
            )
        }

        val z1Min = when (config.method) {
            HrZoneMethod.PERCENT_HRMAX -> (maxHr * 0.50).roundToInt()
            HrZoneMethod.HRR_KARVONEN -> (rhr + (maxHr - rhr) * 0.50).roundToInt()
            HrZoneMethod.PERCENT_LTHR -> (lthr * 0.65).roundToInt()
        }.coerceAtMost(upperBounds[0] - 5)

        return listOf(
            HrZoneBound(1, z1Min, upperBounds[0]),
            HrZoneBound(2, upperBounds[0] + 1, upperBounds[1]),
            HrZoneBound(3, upperBounds[1] + 1, upperBounds[2]),
            HrZoneBound(4, upperBounds[2] + 1, upperBounds[3]),
            HrZoneBound(5, upperBounds[3] + 1, maxHr)
        )
    }

    fun zoneForHr(hr: Int, zones: List<HrZoneBound>): Int {
        for (z in zones) {
            if (hr <= z.maxBpm) return z.zoneNumber
        }
        return 5
    }

    fun computeDistribution(
        activity: ActivityRecord,
        config: HrZoneConfig,
        restingHrBpm: Int = 56
    ): List<HrZoneDistribution> {
        val zones = calculateZones(config, restingHrBpm)
        val totalMin = activity.durationMin.coerceAtLeast(1)

        val validSeriesHrs = activity.series.map { it.hr }.filter { it > 40 }
        val fractions = if (validSeriesHrs.size >= 4) {
            val counts = IntArray(5)
            validSeriesHrs.forEach { hr ->
                val idx = (zoneForHr(hr, zones) - 1).coerceIn(0, 4)
                counts[idx]++
            }
            val total = validSeriesHrs.size.toFloat()
            counts.map { it / total }
        } else {
            // Smooth Gaussian fallback around avgHr when telemetry series is unavailable
            val mean = activity.avgHr.coerceIn(75, config.maxHr).toDouble()
            val sigma = 11.5
            val rawWeights = zones.map { z ->
                val mid = (z.minBpm + z.maxBpm) / 2.0
                exp(-0.5 * ((mid - mean) / sigma).pow(2.0))
            }
            val sum = rawWeights.sum().coerceAtLeast(0.0001)
            rawWeights.map { (it / sum).toFloat() }
        }

        return zones.mapIndexed { idx, z ->
            val frac = fractions[idx].coerceIn(0f, 1f)
            HrZoneDistribution(
                zoneNumber = z.zoneNumber,
                minBpm = z.minBpm,
                maxBpm = z.maxBpm,
                minutes = (totalMin * frac).roundToInt(),
                fraction = frac
            )
        }
    }
}
