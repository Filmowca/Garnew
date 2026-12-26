package com.garnew.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_metrics")
data class DailyMetricEntity(
    @PrimaryKey val dateIso: String,
    val steps: Int,
    val rhr: Int,
    val hrv: Double,
    val sleepDurationMin: Int,
    val deepSleepMin: Int,
    val remSleepMin: Int,
    val lightSleepMin: Int,
    val awakeMin: Int,
    val bedtimeOffsetMin: Int,
    val wakeTimeMin: Int,
    val bodyBatteryMorning: Int,
    val bodyBatteryMin: Int,
    val bodyBatteryMax: Int,
    val avgStress: Int,
    val nightStress: Int,
    val respirationRate: Double,
    val spo2: Double,
    val intensityMinutesModerate: Int,
    val intensityMinutesVigorous: Int,
    val bodyBatteryCurrent: Int? = null,
    val bodyBatteryCharged: Int? = null,
    val bodyBatteryDrained: Int? = null,
    val garminSleepScore: Int? = null,
    val garminFitnessAge: Double? = null,
    val garminChronologicalAge: Double? = null,
    val garminAchievableFitnessAge: Double? = null,
    val garminVo2Max: Double? = null,
    val garminHrvStatus: String? = null,
    val garminHrvBalancedLow: Double? = null,
    val garminHrvBalancedHigh: Double? = null,
    val garminStepGoal: Int? = null,
    val spo2Lowest: Double? = null,
    val altitudeAcclimationPct: Int? = null,
    val dailyMinHr: Int? = null,
    val dailyMaxHr: Int? = null,
    val intradayHrJson: String? = null,
    val intradayBodyBatteryJson: String? = null,
    val bodyBatteryEventsJson: String? = null,
    val nutritionCalories: Int? = null,
    val nutritionProteinG: Double? = null,
    val nutritionCarbsG: Double? = null,
    val nutritionFatG: Double? = null
)

@Entity(tableName = "activities")
data class ActivityEntity(
    @PrimaryKey val id: String,
    val dateIso: String,
    val name: String,
    val type: String,
    val durationMin: Int,
    val distanceMeters: Double,
    val avgHr: Int,
    val calories: Int,
    val trainingLoad: Int,
    val maxHr: Int = 0,
    val elevationGainMeters: Double = 0.0,
    val avgCadence: Int = 0,
    val avgPowerWatts: Int = 0,
    val vo2MaxEstimate: Double? = null,
    val aerobicEffect: Double = 0.0,
    val anaerobicEffect: Double = 0.0,
    val rpe: Int? = null,
    val feeling: Int? = null,
    val gearId: String? = null,
    val gpsPointsJson: String = "",
    val splitsJson: String = "",
    val seriesJson: String = "",
    val source: String = "GARMIN_API"
)

@Entity(tableName = "gear_items")
data class GearEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val defaultActivityType: String,
    val maxDistanceKm: Double,
    val initialDistanceKm: Double = 0.0,
    val isArchived: Boolean = false,
    val createdAtEpochMs: Long = 0L
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey val dateIso: String,
    val habitsCsv: String,
    val symptomsCsv: String,
    val note: String,
    val isSickDay: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "custom_tags")
data class CustomTagEntity(
    @PrimaryKey val id: String,
    val label: String,
    val category: String,
    val isHidden: Boolean,
    val isDefault: Boolean
)

@Entity(tableName = "illness_episodes")
data class IllnessEpisodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val startDateIso: String,
    val endDateIso: String?,
    val symptomsCsv: String,
    val note: String,
    val followUpScheduledAtEpochMs: Long?,
    val isActive: Boolean
)

@Entity(tableName = "body_metrics")
data class BodyMetricEntity(
    @PrimaryKey val dateIso: String,
    val weightKg: Double,
    val bodyFatPct: Double? = null,
    val muscleMassKg: Double? = null,
    val systolicMmHg: Int? = null,
    val diastolicMmHg: Int? = null,
    val source: String = "MANUAL"
)

@Entity(tableName = "hydration_logs")
data class HydrationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateIso: String,
    val timestampEpochMs: Long,
    val amountMl: Int,
    val source: String = "MANUAL"
)

@Entity(tableName = "caffeine_logs")
data class CaffeineLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateIso: String,
    val timestampEpochMs: Long,
    val amountMg: Int,
    val label: String
)

@Entity(tableName = "cycle_logs")
data class CycleLogEntity(
    @PrimaryKey val dateIso: String,
    val isPeriodDay: Boolean = true,
    val flowLevel: Int = 2, // 1=light, 2=medium, 3=heavy
    val note: String = ""
)

@Entity(tableName = "supplements")
data class SupplementEntity(
    @PrimaryKey val id: String,
    val name: String,
    val dosage: String = "",
    val timeOfDay: String = "EVENING", // MORNING, NOON, EVENING
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val isArchived: Boolean = false
)

@Entity(tableName = "supplement_intakes")
data class SupplementIntakeEntity(
    @PrimaryKey val id: String, // "${dateIso}_${supplementId}"
    val dateIso: String,
    val supplementId: String,
    val taken: Boolean = true,
    val takenAtEpochMs: Long = 0L
)

@Entity(tableName = "pain_logs")
data class PainLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateIso: String,
    val region: String, // BodyRegion.name
    val severity: Int, // 1..3
    val activityId: String? = null,
    val gearId: String? = null,
    val note: String = ""
)

@Entity(tableName = "nap_logs")
data class NapLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateIso: String,
    val timestampEpochMs: Long,
    val durationMin: Int,
    val note: String = ""
)

@Entity(tableName = "strength_sets")
data class StrengthSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateIso: String,
    val timestampEpochMs: Long,
    val exerciseKey: String,
    val exerciseName: String,
    val muscleGroup: String, // MuscleGroup.name
    val setsCount: Int,
    val reps: Int,
    val weightKg: Double,
    val rpe: Int = 7
)

@Entity(tableName = "ai_reviews")
data class AiReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateIso: String,
    val timestampEpochMs: Long,
    val kind: String, // AiReviewKind.name
    val title: String,
    val body: String,
    val modelName: String,
    val readinessAtTime: Int = 0,
    val hrvAtTime: Double = 0.0,
    val rhrAtTime: Int = 0,
    val sleepMinAtTime: Int = 0,
    val anomalyRiskPct: Int = 0,
    val sentAsNotification: Boolean = false
)

@Entity(tableName = "ai_chat_messages")
data class AiChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampEpochMs: Long,
    val isUser: Boolean,
    val text: String,
    val modelName: String = ""
)
