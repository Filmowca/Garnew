package com.garnew.app.data.remote

import com.garnew.app.data.local.toDomain
import com.garnew.app.domain.engine.DailyPulseEngine
import com.garnew.app.domain.model.UserProfile
import com.garnew.app.domain.text.CanonicalTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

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

    @Test
    fun mergeToDailyEntities_neverFabricatesDefaultsForMissingFields() {
        val dailies = listOf(GarminDailySummaryDto(calendarDate = "2026-12-26", steps = 1200))
        val merged = GarminDtoMapper.mergeToDailyEntities(dailies, emptyList(), emptyList())
        assertEquals(1, merged.size)
        val day = merged.first()
        assertEquals(1200, day.steps)
        assertEquals(0, day.rhr)
        assertEquals(0.0, day.hrv, 0.001)
        assertEquals(0, day.sleepDurationMin)
        assertEquals(0, day.bodyBatteryMorning)
        assertEquals(0, day.bodyBatteryMax)
        assertEquals(0, day.avgStress)
        assertEquals(0, day.nightStress)
        assertEquals(0.0, day.respirationRate, 0.001)
        assertEquals(0.0, day.spo2, 0.001)
        assertNull(day.bodyBatteryCurrent)
        assertNull(day.garminSleepScore)

        val pulse = DailyPulseEngine().compute(
            dailyMetrics = listOf(day.toDomain()),
            activities = emptyList(),
            baseline = null,
            readiness = null,
            profile = UserProfile(),
            isRecoveryModeActive = false,
            today = LocalDate.of(2026, 12, 26)
        )!!
        assertEquals(0, pulse.bodyBattery.currentLevel)
        assertEquals(0, pulse.sleepQuality.score)
        assertEquals(0, pulse.heartAns.rhrBpm)
    }

    @Test
    fun exactGarminBodyBatteryCurrentAndSleepScoreUsedWithoutClockSimulation() {
        val dailyJson = """
            {"data":[{"calendarDate":"2026-12-26","movement":{"steps":{"value":4300}},"heartRate":{"restingValue":51},
            "bodyBattery":{"mostRecentValue":62,"maxValue":89,"minValue":28,"chargedValue":61,"drainedValue":27}}]}
        """.trimIndent()
        val sleepJson = """
            {"dailySleepDto":[{"calendarDate":"2026-12-26","sleepTimeSeconds":27000,"deepSleepSeconds":4800,
            "remSleepSeconds":5400,"lightSleepSeconds":16800,"awakeSleepSeconds":600,
            "sleepScores":{"overall":{"value":87}}}]}
        """.trimIndent()
        val dailies = GarminDtoMapper.parseDailySummariesJson(dailyJson)
        val sleeps = GarminDtoMapper.parseSleepSummariesJson(sleepJson)
        val entity = GarminDtoMapper.mergeToDailyEntities(dailies, sleeps, emptyList()).first()

        assertEquals(62, entity.bodyBatteryCurrent)
        assertEquals(61, entity.bodyBatteryCharged)
        assertEquals(27, entity.bodyBatteryDrained)
        assertEquals(87, entity.garminSleepScore)

        // Regardless of clock time (e.g. 01:30 AM or 21:00 PM), live BB stays exact Garmin mostRecentValue (62)
        val pulse = DailyPulseEngine().compute(
            dailyMetrics = listOf(entity.toDomain()),
            activities = emptyList(),
            baseline = null,
            readiness = null,
            profile = UserProfile(),
            isRecoveryModeActive = false,
            today = LocalDate.of(2026, 12, 26),
            nowTime = LocalTime.of(21, 0)
        )!!
        assertEquals(62, pulse.bodyBattery.currentLevel)
        assertEquals(61, pulse.bodyBattery.overnightCharge)
        assertEquals(27, pulse.bodyBattery.todayDrain)
        assertEquals(87, pulse.sleepQuality.score)
    }

    @Test
    fun parseActivityGpsPolylineJson_parsesRealCoordinatesAndReturnsEmptyWhenMissing() {
        val raw = """
            {"geoPolylineDTO":{"polyline":[
              {"lat":52.2301,"lon":21.0101,"altitude":110.5},
              {"lat":52.2310,"lon":21.0115,"altitude":112.0},
              {"lat":52.2322,"lon":21.0130,"altitude":114.2},
              {"lat":52.2335,"lon":21.0144,"altitude":115.0}
            ]}}
        """.trimIndent()
        val pts = GarminDtoMapper.parseActivityGpsPolylineJson(raw)
        assertEquals(4, pts.size)
        assertEquals(52.2301, pts.first().lat, 0.0001)
        assertTrue(GarminDtoMapper.parseActivityGpsPolylineJson("{}").isEmpty())
    }
}
