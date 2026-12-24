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
    val trainingLoad: Int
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
