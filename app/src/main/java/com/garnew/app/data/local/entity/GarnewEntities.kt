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
    val intensityMinutesVigorous: Int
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
    val source: String = "DEMO"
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
