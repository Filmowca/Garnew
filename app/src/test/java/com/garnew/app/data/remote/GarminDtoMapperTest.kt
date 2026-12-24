package com.garnew.app.data.remote

import com.garnew.app.domain.text.CanonicalTags
import org.junit.Assert.assertEquals
import org.junit.Test

class GarminDtoMapperTest {

    @Test
    fun mergeToDailyEntities_combinesDailySleepAndHrvByCalendarDate() {
        val dailies = listOf(
            GarminDailySummaryDto(
                calendarDate = "2026-04-20",
                steps = 9450,
                restingHeartRate = 54,
                averageStressLevel = 26,
                moderateIntensitySeconds = 1800,
                vigorousIntensitySeconds = 600,
                bodyBatteryMax = 88,
                bodyBatteryMin = 24,
                bodyBatteryMorning = 85,
                averageSpo2 = 97.1,
                averageRespiration = 13.7
            )
        )
        val sleeps = listOf(
            GarminSleepSummaryDto(
                calendarDate = "2026-04-20",
                durationInSeconds = 27600,
                deepSleepSeconds = 5400,
                remSleepSeconds = 6000,
                lightSleepSeconds = 16200,
                awakeSeconds = 900,
                avgSleepStress = 14.2,
                avgRespiration = 13.5,
                avgSpo2 = 97.3
            )
        )
        val hrvs = listOf(
            GarminHrvSummaryDto(
                calendarDate = "2026-04-20",
                lastNightAvg = 68.5
            )
        )

        val result = GarminDtoMapper.mergeToDailyEntities(dailies, sleeps, hrvs)
        assertEquals(1, result.size)
        val item = result.first()
        assertEquals("2026-04-20", item.dateIso)
        assertEquals(9450, item.steps)
        assertEquals(54, item.rhr)
        assertEquals(68.5, item.hrv, 0.01)
        assertEquals(460, item.sleepDurationMin)
        assertEquals(90, item.deepSleepMin)
        assertEquals(100, item.remSleepMin)
        assertEquals(30, item.intensityMinutesModerate)
        assertEquals(10, item.intensityMinutesVigorous)
        assertEquals(13.5, item.respirationRate, 0.01)
        assertEquals(97.3, item.spo2, 0.01)
    }

    @Test
    fun mapActivity_mapsGarminTypeToCanonicalKey() {
        val entity = GarminDtoMapper.mapActivity(
            GarminActivityDto(
                activityId = "123",
                activityName = "Morning run",
                activityType = "RUNNING",
                startTimeEpochSec = 1776672000L,
                durationInSeconds = 2100,
                distanceInMeters = 5300.0,
                averageHeartRate = 148,
                calories = 410,
                trainingLoad = 82.4
            )
        )
        assertEquals(CanonicalTags.ACT_TYPE_RUNNING, entity.type)
        assertEquals(35, entity.durationMin)
        assertEquals(82, entity.trainingLoad)
    }
}
