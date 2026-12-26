package com.garnew.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Modele DTO dla Garmin Connect Personal API.
 * Pola mają wartości domyślne i współpracują z `ignoreUnknownKeys = true`,
 * dzięki czemu ewentualne zmiany w odpowiedziach Garmina nie powodują awarii parsowania.
 */
@Serializable
data class GarminDailySummaryDto(
    @SerialName("calendarDate") val calendarDate: String = "",
    @SerialName("steps") val steps: Int = 0,
    @SerialName("restingHeartRateInBeatsPerMinute") val restingHeartRate: Int? = null,
    @SerialName("averageStressLevel") val averageStressLevel: Int? = null,
    @SerialName("moderateIntensityDurationInSeconds") val moderateIntensitySeconds: Int = 0,
    @SerialName("vigorousIntensityDurationInSeconds") val vigorousIntensitySeconds: Int = 0,
    @SerialName("bodyBatteryHighestValue") val bodyBatteryMax: Int? = null,
    @SerialName("bodyBatteryLowestValue") val bodyBatteryMin: Int? = null,
    @SerialName("bodyBatteryMostRecentValue") val bodyBatteryCurrent: Int? = null,
    @SerialName("bodyBatteryChargedValue") val bodyBatteryCharged: Int? = null,
    @SerialName("bodyBatteryDrainedValue") val bodyBatteryDrained: Int? = null,
    val bodyBatteryMorning: Int? = null,
    @SerialName("averageSpo2") val averageSpo2: Double? = null,
    @SerialName("averageRespirationValue") val averageRespiration: Double? = null
)

@Serializable
data class GarminSleepSummaryDto(
    @SerialName("calendarDate") val calendarDate: String = "",
    @SerialName("durationInSeconds") val durationInSeconds: Int = 0,
    @SerialName("deepSleepDurationInSeconds") val deepSleepSeconds: Int = 0,
    @SerialName("remSleepInSeconds") val remSleepSeconds: Int = 0,
    @SerialName("lightSleepDurationInSeconds") val lightSleepSeconds: Int = 0,
    @SerialName("awakeDurationInSeconds") val awakeSeconds: Int = 0,
    @SerialName("startTimeInSeconds") val startTimeEpochSec: Long? = null,
    @SerialName("startTimeOffsetInSeconds") val startTimeOffsetSec: Int = 0,
    @SerialName("avgSleepStress") val avgSleepStress: Double? = null,
    @SerialName("averageRespirationValue") val avgRespiration: Double? = null,
    @SerialName("averageSpO2Value") val avgSpo2: Double? = null,
    val sleepScoreOverall: Int? = null
)

@Serializable
data class GarminHrvSummaryDto(
    @SerialName("calendarDate") val calendarDate: String = "",
    @SerialName("lastNightAvg") val lastNightAvg: Double? = null,
    @SerialName("weeklyAvg") val weeklyAvg: Double? = null,
    val status: String? = null,
    val balancedLow: Double? = null,
    val balancedUpper: Double? = null
)

data class GarminFitnessAgeDto(
    val calendarDate: String = "",
    val fitnessAge: Double? = null,
    val chronologicalAge: Double? = null,
    val achievableFitnessAge: Double? = null
)

data class GarminVo2MaxDto(
    val calendarDate: String = "",
    val vo2Max: Double? = null
)

data class GarminWeightDto(
    val calendarDate: String = "",
    val weightKg: Double = 0.0,
    val bodyFatPct: Double? = null,
    val muscleMassKg: Double? = null
)

data class GarminHydrationDto(
    val calendarDate: String = "",
    val valueMl: Int = 0
)

data class GarminHrZonesDto(
    val maxHr: Int? = null,
    val restingHr: Int? = null,
    val lthr: Int? = null,
    val upperBounds: List<Int> = emptyList()
)

data class GarminStepGoalDto(
    val calendarDate: String = "",
    val totalSteps: Int = 0,
    val stepGoal: Int? = null
)

data class GarminStressStatDto(
    val calendarDate: String = "",
    val overallStressLevel: Int? = null
)

data class GarminSpo2AcclimationDto(
    val calendarDate: String = "",
    val avgSpo2: Double? = null,
    val lowestSpo2: Double? = null,
    val altitudeAcclimationPct: Int? = null
)

data class GarminWeightGoalDto(
    val targetWeightKg: Double? = null
)

data class GarminDailyHrSample(
    val minuteOfDay: Int,
    val bpm: Int
)

data class GarminDailyHeartRateDto(
    val calendarDate: String = "",
    val minHr: Int? = null,
    val maxHr: Int? = null,
    val restingHr: Int? = null,
    val samples: List<GarminDailyHrSample> = emptyList()
)

data class GarminBodyBatteryPointDto(
    val minuteOfDay: Int,
    val level: Int
)

data class GarminBodyBatteryEventDto(
    val eventType: String,
    val impactDelta: Int,
    val durationMin: Int = 0
)

data class GarminBodyBatteryReportDto(
    val calendarDate: String = "",
    val charged: Int? = null,
    val drained: Int? = null,
    val points: List<GarminBodyBatteryPointDto> = emptyList(),
    val events: List<GarminBodyBatteryEventDto> = emptyList()
)

data class GarminNutritionDto(
    val calendarDate: String = "",
    val calories: Int = 0,
    val proteinGrams: Double = 0.0,
    val carbsGrams: Double = 0.0,
    val fatGrams: Double = 0.0
)

data class GarminCycleSummaryDto(
    val periodStartDates: List<String> = emptyList(),
    val typicalCycleLengthDays: Int? = null
)

@Serializable
data class GarminActivityDto(
    @SerialName("activityId") val activityId: String = "",
    @SerialName("activityName") val activityName: String = "Activity",
    @SerialName("activityType") val activityType: String = "OTHER",
    @SerialName("startTimeInSeconds") val startTimeEpochSec: Long = 0L,
    @SerialName("durationInSeconds") val durationInSeconds: Int = 0,
    @SerialName("distanceInMeters") val distanceInMeters: Double = 0.0,
    @SerialName("averageHeartRateInBeatsPerMinute") val averageHeartRate: Int = 0,
    val maxHeartRate: Int = 0,
    val elevationGainMeters: Double = 0.0,
    val avgCadence: Int = 0,
    val avgPowerWatts: Int = 0,
    val aerobicEffect: Double = 0.0,
    val anaerobicEffect: Double = 0.0,
    val vo2MaxEstimate: Double? = null,
    @SerialName("activeKilocalories") val calories: Int = 0,
    @SerialName("activityTrainingLoad") val trainingLoad: Double = 0.0
)
