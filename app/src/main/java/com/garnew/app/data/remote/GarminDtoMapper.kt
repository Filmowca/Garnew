package com.garnew.app.data.remote

import com.garnew.app.data.local.entity.ActivityEntity
import com.garnew.app.data.local.entity.DailyMetricEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.roundToInt

/**
 * Izolowany mapper DTO (Garmin Personal API) -> encje Room.
 * Wszystkie przeliczenia jednostek i bezpieczne wartości domyślne znajdują się w jednym pliku,
 * co ułatwia dostosowanie w przypadku zmian schematu JSON po stronie Garmina.
 */
object GarminDtoMapper {

    fun mergeToDailyEntities(
        dailies: List<GarminDailySummaryDto>,
        sleeps: List<GarminSleepSummaryDto>,
        hrvs: List<GarminHrvSummaryDto>
    ): List<DailyMetricEntity> {
        val dailyByDate = dailies
            .filter { it.calendarDate.isNotBlank() }
            .associateBy { it.calendarDate }
        val sleepByDate = sleeps
            .filter { it.calendarDate.isNotBlank() }
            .associateBy { it.calendarDate }
        val hrvByDate = hrvs
            .filter { it.calendarDate.isNotBlank() }
            .associateBy { it.calendarDate }

        val allDates = (dailyByDate.keys + sleepByDate.keys + hrvByDate.keys).sorted()

        return allDates.mapNotNull { dateIso ->
            if (runCatching { LocalDate.parse(dateIso) }.isFailure) return@mapNotNull null

            val daily = dailyByDate[dateIso]
            val sleep = sleepByDate[dateIso]
            val hrv = hrvByDate[dateIso]

            val sleepDurationMin = ((sleep?.durationInSeconds ?: 0) / 60).coerceAtLeast(0)
            val deepMin = ((sleep?.deepSleepSeconds ?: 0) / 60).coerceAtLeast(0)
            val remMin = ((sleep?.remSleepSeconds ?: 0) / 60).coerceAtLeast(0)
            val lightMin = ((sleep?.lightSleepSeconds ?: 0) / 60).coerceAtLeast(0)
            val awakeMin = ((sleep?.awakeSeconds ?: 0) / 60).coerceAtLeast(0)

            val (bedtimeOffsetMin, wakeTimeMin) = computeBedAndWakeMinutes(sleep)

            val bbMax = (daily?.bodyBatteryMax ?: daily?.bodyBatteryMorning ?: 75).coerceIn(5, 100)
            val bbMorning = (daily?.bodyBatteryMorning ?: bbMax).coerceIn(5, 100)
            val bbMin = (daily?.bodyBatteryMin ?: (bbMorning - 45).coerceAtLeast(10)).coerceIn(5, 100)

            DailyMetricEntity(
                dateIso = dateIso,
                steps = (daily?.steps ?: 0).coerceAtLeast(0),
                rhr = (daily?.restingHeartRate ?: 58).coerceIn(35, 130),
                hrv = (hrv?.lastNightAvg ?: hrv?.weeklyAvg ?: 55.0).coerceIn(10.0, 200.0),
                sleepDurationMin = if (sleepDurationMin > 0) sleepDurationMin else 420,
                deepSleepMin = deepMin,
                remSleepMin = remMin,
                lightSleepMin = if (lightMin > 0) lightMin else (sleepDurationMin - deepMin - remMin).coerceAtLeast(0),
                awakeMin = awakeMin,
                bedtimeOffsetMin = bedtimeOffsetMin,
                wakeTimeMin = wakeTimeMin,
                bodyBatteryMorning = bbMorning,
                bodyBatteryMin = bbMin,
                bodyBatteryMax = bbMax,
                avgStress = (daily?.averageStressLevel ?: 30).coerceIn(1, 100),
                nightStress = (sleep?.avgSleepStress?.roundToInt() ?: ((daily?.averageStressLevel ?: 28) / 2)).coerceIn(1, 100),
                respirationRate = (sleep?.avgRespiration ?: daily?.averageRespiration ?: 14.0).coerceIn(8.0, 30.0),
                spo2 = (sleep?.avgSpo2 ?: daily?.averageSpo2 ?: 96.5).coerceIn(80.0, 100.0),
                intensityMinutesModerate = ((daily?.moderateIntensitySeconds ?: 0) / 60).coerceAtLeast(0),
                intensityMinutesVigorous = ((daily?.vigorousIntensitySeconds ?: 0) / 60).coerceAtLeast(0)
            )
        }
    }

    fun mapActivity(dto: GarminActivityDto): ActivityEntity {
        val date = if (dto.startTimeEpochSec > 0L) {
            Instant.ofEpochSecond(dto.startTimeEpochSec)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
        } else {
            LocalDate.now()
        }

        val polishType = when (dto.activityType.uppercase()) {
            "RUNNING", "TRAIL_RUNNING", "TREADMILL_RUNNING" -> "Bieganie"
            "WALKING", "HIKING" -> "Spacer / Marsz"
            "CYCLING", "INDOOR_CYCLING", "MOUNTAIN_BIKING" -> "Rower"
            "STRENGTH_TRAINING", "FITNESS_EQUIPMENT" -> "Trening siłowy"
            "SWIMMING", "LAP_SWIMMING" -> "Pływanie"
            "YOGA", "PILATES", "BREATHWORK" -> "Mobilność / Joga"
            else -> dto.activityType.replace('_', ' ').lowercase()
                .replaceFirstChar { it.uppercase() }
        }

        return ActivityEntity(
            id = dto.activityId.ifBlank { "${date}_${dto.startTimeEpochSec}" },
            dateIso = date.toString(),
            name = dto.activityName.ifBlank { polishType },
            type = polishType,
            durationMin = (dto.durationInSeconds / 60).coerceAtLeast(1),
            distanceMeters = dto.distanceInMeters.coerceAtLeast(0.0),
            avgHr = dto.averageHeartRate.coerceIn(0, 230),
            calories = dto.calories.coerceAtLeast(0),
            trainingLoad = dto.trainingLoad.roundToInt().coerceAtLeast(0)
        )
    }

    private fun computeBedAndWakeMinutes(sleep: GarminSleepSummaryDto?): Pair<Int, Int> {
        val startSec = sleep?.startTimeEpochSec ?: return (-45 to 415) // domyślnie 23:15 -> 06:55
        val zoneOffset = ZoneOffset.ofTotalSeconds(sleep.startTimeOffsetSec)
        val startLocal = Instant.ofEpochSecond(startSec).atOffset(zoneOffset).toLocalTime()
        val rawMinutes = startLocal.hour * 60 + startLocal.minute
        // Konwersja na offset względem północy (np. 23:00 -> -60, 00:30 -> +30)
        val bedtimeOffset = if (rawMinutes >= 12 * 60) rawMinutes - 24 * 60 else rawMinutes
        val durationMin = (sleep.durationInSeconds / 60).coerceAtLeast(180)
        val wakeTime = ((bedtimeOffset + durationMin + 24 * 60) % (24 * 60))
        return bedtimeOffset to wakeTime
    }
}
