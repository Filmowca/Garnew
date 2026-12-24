package com.garnew.app.domain.engine

import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.FormComparisonResult
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Compares two same-sport workouts ("Then vs Now") and computes Aerobic Efficiency
 * (meters covered per heartbeat = speed in m/min divided by average HR), pace delta,
 * HR delta, and distance delta.
 */
@Singleton
class FormComparatorEngine @Inject constructor() {

    fun findDefaultPair(activities: List<ActivityRecord>): Pair<ActivityRecord, ActivityRecord>? {
        val grouped = activities
            .filter { it.distanceMeters >= 500.0 && it.avgHr > 60 && it.durationMin >= 10 }
            .groupBy { it.type }
            .values
            .filter { it.size >= 2 }
            .maxByOrNull { it.size }
            ?: return null

        val sorted = grouped.sortedBy { it.date }
        return sorted.first() to sorted.last()
    }

    fun compare(earlier: ActivityRecord, recent: ActivityRecord): FormComparisonResult {
        val earlierPaceSec = if (earlier.distanceMeters > 100.0) {
            ((earlier.durationMin * 60.0) / (earlier.distanceMeters / 1000.0)).roundToInt()
        } else 0
        val recentPaceSec = if (recent.distanceMeters > 100.0) {
            ((recent.durationMin * 60.0) / (recent.distanceMeters / 1000.0)).roundToInt()
        } else 0

        val paceDelta = recentPaceSec - earlierPaceSec // negative = faster
        val hrDelta = recent.avgHr - earlier.avgHr // negative = lower cardiac cost
        val distDelta = ((recent.distanceKm - earlier.distanceKm) * 10.0).roundToInt() / 10.0

        val effEarlier = aerobicEfficiency(earlier)
        val effRecent = aerobicEfficiency(recent)
        val effDeltaPct = if (effEarlier > 0.001) {
            (((effRecent - effEarlier) / effEarlier) * 1000.0).roundToInt() / 10.0
        } else {
            0.0
        }

        val verdict = when {
            effDeltaPct >= 2.5 -> "BETTER"
            effDeltaPct <= -2.5 -> "HEAVIER"
            else -> "STEADY"
        }

        return FormComparisonResult(
            earlier = earlier,
            recent = recent,
            paceDeltaSecPerKm = paceDelta,
            hrDeltaBpm = hrDelta,
            distanceDeltaKm = distDelta,
            aerobicEfficiencyDeltaPct = effDeltaPct,
            verdictKey = verdict
        )
    }

    /** Meters traveled per heartbeat: `(distanceMeters / durationMin) / avgHr`. */
    fun aerobicEfficiency(activity: ActivityRecord): Double {
        if (activity.durationMin <= 0 || activity.avgHr <= 0 || activity.distanceMeters <= 0.0) return 0.0
        val speedMPerMin = activity.distanceMeters / activity.durationMin.toDouble()
        return speedMPerMin / activity.avgHr.toDouble()
    }
}
