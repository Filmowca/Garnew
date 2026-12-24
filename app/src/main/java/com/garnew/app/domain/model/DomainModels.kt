package com.garnew.app.domain.model

import java.time.LocalDate
import java.time.LocalTime
import java.time.Period

enum class DataSourceMode {
    DEMO,
    GARMIN_API
}

enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    ENGLISH("en"),
    POLISH("pl")
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class ColorPaletteId {
    DYNAMIC,
    SAGE,
    LAVENDER,
    PEACH,
    SKY,
    SAND,
    BLUSH,
    MONOCHROME
}

enum class Gender {
    FEMALE,
    MALE,
    OTHER
}

enum class TagCategory {
    HABIT,
    SYMPTOM
}

enum class MetricStatus {
    BELOW_NORMAL,
    NORMAL,
    ABOVE_NORMAL
}

enum class HealthRadarLevel(val badgeEmoji: String) {
    NORMAL("🟢"),
    CAUTION("🟡"),
    ALERT("🔴")
}

data class UserProfile(
    val birthDate: LocalDate = LocalDate.of(1994, 5, 15),
    val gender: Gender = Gender.MALE,
    val sleepGoalHours: Double = 7.5
) {
    fun chronologicalAgeYears(today: LocalDate = LocalDate.now()): Double {
        val period = Period.between(birthDate, today)
        return period.years + period.months / 12.0 + period.days / 365.25
    }
}

data class DailyMetric(
    val date: LocalDate,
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
) {
    val totalIntensityMinutes: Int
        get() = intensityMinutesModerate + intensityMinutesVigorous * 2
}

data class ActivityRecord(
    val id: String,
    val date: LocalDate,
    val name: String,
    val type: String,
    val durationMin: Int,
    val distanceMeters: Double,
    val avgHr: Int,
    val calories: Int,
    val trainingLoad: Int
)

data class JournalEntry(
    val date: LocalDate,
    val habits: List<String>,
    val symptoms: List<String>,
    val note: String,
    val isSickDay: Boolean,
    val updatedAtEpochMs: Long
) {
    val allTags: List<String> get() = habits + symptoms
}

data class CustomTag(
    val id: String,
    val label: String,
    val category: TagCategory,
    val isHidden: Boolean = false,
    val isDefault: Boolean = true
)

data class IllnessEpisode(
    val id: Long = 0L,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val symptoms: List<String>,
    val note: String = "",
    val followUpScheduledAtEpochMs: Long? = null,
    val isActive: Boolean = true
)

data class BaselineMetric(
    val key: String,
    val label: String,
    val unit: String,
    val currentValue: Double,
    val mean30d: Double,
    val sd30d: Double,
    val zScore: Double,
    val status: MetricStatus,
    val formattedDelta: String,
    val normalLow: Double,
    val normalHigh: Double,
    val higherIsBetter: Boolean,
    val sampleSize: Int
)

data class BaselineSnapshot(
    val hrv: BaselineMetric,
    val rhr: BaselineMetric,
    val respirationRate: BaselineMetric,
    val sleepDuration: BaselineMetric,
    val nightStress: BaselineMetric,
    val spo2: BaselineMetric,
    val steps: BaselineMetric
)

data class MovementGoal(
    val targetSteps: Int,
    val currentSteps: Int,
    val progressFraction: Float,
    val headline: String,
    val suggestion: String,
    val isSuspendedForRecovery: Boolean
)

data class SleepDebtInfo(
    val debtMinutes7d: Int,
    val avgSleepMin7d: Int,
    val goalMinutes: Int,
    val suggestedBedtime: LocalTime,
    val explanation: String
)

data class ReadinessResult(
    val score: Int,
    val statusLevel: HealthRadarLevel,
    val label: String,
    val hrvContribution: Int,
    val rhrContribution: Int,
    val sleepContribution: Int,
    val bodyBatteryContribution: Int,
    val movementGoal: MovementGoal,
    val sleepDebt: SleepDebtInfo,
    val sleepProgressFraction: Float
)

data class FitnessPillar(
    val id: String,
    val name: String,
    val currentSummary: String,
    val targetSummary: String,
    val ageImpactYears: Double,
    val formattedImpact: String,
    val scoreNormalized: Float,
    val tip: String
)

data class FitnessAgeResult(
    val chronologicalAge: Double,
    val fitnessAge: Double,
    val deltaYears: Double,
    val formattedDelta: String,
    val agingPace: Double,
    val agingPaceLabel: String,
    val pillars: List<FitnessPillar>,
    val topLevers: List<FitnessPillar>
)

data class RadarParameterCheck(
    val metric: BaselineMetric,
    val isFlagged: Boolean,
    val isSevere: Boolean,
    val humanNote: String
)

data class HealthRadarResult(
    val level: HealthRadarLevel,
    val levelTitle: String,
    val headline: String,
    val summary: String,
    val checks: List<RadarParameterCheck>,
    val flaggedCount: Int,
    val severeCount: Int,
    val isRecoveryModeActive: Boolean,
    val recoveryTips: List<String>,
    val medicalDisclaimer: String
)

data class HabitCorrelation(
    val tagKey: String,
    val tagLabel: String,
    val daysWithTag: Int,
    val daysWithoutTag: Int,
    val readinessDeltaPct: Double,
    val hrvDeltaPct: Double,
    val rhrDeltaBpm: Double,
    val deepSleepDeltaMin: Double,
    val sleepDurationDeltaMin: Double,
    val isPositive: Boolean,
    val primaryImpactLabel: String,
    val secondaryImpactLabel: String,
    val summary: String
)

data class PendingHabitProgress(
    val tagKey: String,
    val tagLabel: String,
    val daysLogged: Int,
    val requiredDays: Int
)

data class EarlySymptomSignal(
    val symptomKey: String,
    val symptomLabel: String,
    val occurrences: Int,
    val hrvChangeDayBeforePct: Double,
    val rhrChangeDayBeforeBpm: Double,
    val observation: String
)

data class HabitAnalysisResult(
    val correlations: List<HabitCorrelation>,
    val pendingHabits: List<PendingHabitProgress>,
    val earlySymptomSignals: List<EarlySymptomSignal>
)

data class DailyInsights(
    val greeting: String,
    val shortCaption: String,
    val headline: String,
    val summarySentences: List<String>,
    val bedtimeShort: String,
    val bedtimeAdvice: String,
    val widgetMotto: String
)

data class TrendInsights(
    val sleepShortCaption: String,
    val sleepExplanation: String,
    val heartShortCaption: String,
    val heartExplanation: String,
    val stressShortCaption: String,
    val stressExplanation: String,
    val activityShortCaption: String,
    val activityExplanation: String
)

data class SyncResult(
    val success: Boolean,
    val syncedDays: Int,
    val message: String
)

data class ConnectionTestResult(
    val success: Boolean,
    val message: String
)
