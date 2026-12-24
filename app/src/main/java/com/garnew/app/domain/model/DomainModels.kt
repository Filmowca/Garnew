package com.garnew.app.domain.model

import java.time.LocalDate
import java.time.LocalTime
import java.time.Period

enum class DataSourceMode {
    DEMO,
    GARMIN_API
}

enum class Gender(val displayNamePl: String) {
    FEMALE("Kobieta"),
    MALE("Mężczyzna"),
    OTHER("Inna / Nie podaję")
}

enum class TagCategory(val displayNamePl: String) {
    HABIT("Nawyki"),
    SYMPTOM("Samopoczucie i objawy")
}

enum class MetricStatus(val labelPl: String) {
    BELOW_NORMAL("Poniżej normy"),
    NORMAL("W normie"),
    ABOVE_NORMAL("Powyżej normy")
}

enum class HealthRadarLevel(val titlePl: String, val badgeEmoji: String) {
    NORMAL("W normie", "🟢"),
    CAUTION("Uwaga / Obciążenie", "🟡"),
    ALERT("Alert zdrowotny", "🔴")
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
    val rhr: Int, // Tętno spoczynkowe (bpm)
    val hrv: Double, // Zmienność rytmu serca (ms, nocna średnia)
    val sleepDurationMin: Int,
    val deepSleepMin: Int,
    val remSleepMin: Int,
    val lightSleepMin: Int,
    val awakeMin: Int,
    /** Minuty względem północy (np. 23:00 = -60, 00:30 = +30) */
    val bedtimeOffsetMin: Int,
    /** Minuty od północy (np. 07:00 = 420) */
    val wakeTimeMin: Int,
    val bodyBatteryMorning: Int,
    val bodyBatteryMin: Int,
    val bodyBatteryMax: Int,
    val avgStress: Int,
    val nightStress: Int,
    val respirationRate: Double, // oddechy/min w nocy
    val spo2: Double, // % SpO2 w nocy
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
    val labelPl: String,
    val unit: String,
    val currentValue: Double,
    val mean30d: Double,
    val sd30d: Double,
    val zScore: Double,
    val status: MetricStatus,
    val formattedDelta: String,
    val normalLow: Double,
    val normalHigh: Double,
    /** Czy wyższa wartość oznacza lepszy wynik (np. HRV = true, RHR = false) */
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
    val headlinePl: String,
    val suggestionPl: String,
    val isSuspendedForRecovery: Boolean
)

data class SleepDebtInfo(
    val debtMinutes7d: Int,
    val avgSleepMin7d: Int,
    val goalMinutes: Int,
    val suggestedBedtime: LocalTime,
    val explanationPl: String
)

data class ReadinessResult(
    val score: Int, // 0..100
    val statusLevel: HealthRadarLevel,
    val labelPl: String,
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
    val namePl: String,
    val currentSummaryPl: String,
    val targetSummaryPl: String,
    /** Ujemna wartość = odmładza (np. -1.2 roku), dodatnia = postarza (+0.8 roku) */
    val ageImpactYears: Double,
    val scoreNormalized: Float, // 0f..1f
    val tipPl: String
)

data class FitnessAgeResult(
    val chronologicalAge: Double,
    val fitnessAge: Double,
    val deltaYears: Double, // fitnessAge - chronologicalAge
    val agingPace: Double, // np. 0.85x (spowalniasz), 1.15x (przyspieszasz)
    val agingPaceLabelPl: String,
    val pillars: List<FitnessPillar>,
    val topLevers: List<FitnessPillar>
)

data class RadarParameterCheck(
    val metric: BaselineMetric,
    val isFlagged: Boolean,
    val isSevere: Boolean,
    val humanNotePl: String
)

data class HealthRadarResult(
    val level: HealthRadarLevel,
    val headlinePl: String,
    val summaryPl: String,
    val checks: List<RadarParameterCheck>,
    val flaggedCount: Int,
    val severeCount: Int,
    val isRecoveryModeActive: Boolean,
    val recoveryTipsPl: List<String>,
    val medicalDisclaimerPl: String
)

data class HabitCorrelation(
    val tagLabel: String,
    val daysWithTag: Int,
    val daysWithoutTag: Int,
    val readinessDeltaPct: Double,
    val hrvDeltaPct: Double,
    val rhrDeltaBpm: Double,
    val deepSleepDeltaMin: Double,
    val sleepDurationDeltaMin: Double,
    val isPositive: Boolean,
    val primaryImpactLabelPl: String,
    val secondaryImpactLabelPl: String,
    val summaryPl: String
)

data class PendingHabitProgress(
    val tagLabel: String,
    val daysLogged: Int,
    val requiredDays: Int
)

data class EarlySymptomSignal(
    val symptomLabel: String,
    val occurrences: Int,
    val hrvChangeDayBeforePct: Double,
    val rhrChangeDayBeforeBpm: Double,
    val observationPl: String
)

data class HabitAnalysisResult(
    val correlations: List<HabitCorrelation>,
    val pendingHabits: List<PendingHabitProgress>,
    val earlySymptomSignals: List<EarlySymptomSignal>
)

data class DailyInsights(
    val greetingPl: String,
    val headlinePl: String,
    val summarySentencesPl: List<String>,
    val bedtimeAdvicePl: String,
    val widgetMottoPl: String
)

data class TrendInsights(
    val sleepExplanationPl: String,
    val heartExplanationPl: String,
    val stressExplanationPl: String,
    val activityExplanationPl: String
)

data class SyncResult(
    val success: Boolean,
    val syncedDays: Int,
    val messagePl: String
)

data class ConnectionTestResult(
    val success: Boolean,
    val messagePl: String
)
