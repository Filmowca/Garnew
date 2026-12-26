package com.garnew.app.domain.model

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.abs
import java.time.Period

enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    ENGLISH("en"),
    POLISH("pl")
}

/** Indicates whether a displayed metric comes directly from Garmin Personal API or local calculation. */
enum class MetricOrigin {
    GARMIN_API,
    CALCULATED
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
    val intradayHrSamples: List<IntradayHrPoint> = emptyList(),
    val intradayBodyBattery: List<IntradayBbPoint> = emptyList(),
    val bodyBatteryApiEvents: List<ApiBodyBatteryEvent> = emptyList(),
    val nutritionCalories: Int? = null,
    val nutritionProteinG: Double? = null,
    val nutritionCarbsG: Double? = null,
    val nutritionFatG: Double? = null
) {
    val totalIntensityMinutes: Int
        get() = intensityMinutesModerate + intensityMinutesVigorous * 2
}

@Serializable
data class IntradayHrPoint(
    val minuteOfDay: Int,
    val bpm: Int
)

@Serializable
data class IntradayBbPoint(
    val minuteOfDay: Int,
    val level: Int
)

@Serializable
data class ApiBodyBatteryEvent(
    val eventType: String,
    val impactDelta: Int,
    val durationMin: Int = 0
)

data class DailyHeartRateCurveSummary(
    val minHr: Int,
    val maxHr: Int,
    val restingHr: Int,
    val samples: List<IntradayHrPoint>,
    val origin: MetricOrigin = MetricOrigin.GARMIN_API
)

data class Spo2AcclimationSummary(
    val avgSpo2: Double,
    val lowestSpo2: Double?,
    val altitudeAcclimationPct: Int?,
    val origin: MetricOrigin = MetricOrigin.GARMIN_API
)

data class DailyNutritionSummary(
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val origin: MetricOrigin = MetricOrigin.GARMIN_API
)

data class ActivityRecord(
    val id: String,
    val date: LocalDate,
    val name: String,
    val type: String,
    val durationMin: Int,
    val distanceMeters: Double,
    val avgHr: Int,
    val calories: Int,
    val trainingLoad: Int,
    val maxHr: Int = (avgHr + 22).coerceAtMost(200),
    val elevationGainMeters: Double = 0.0,
    val avgCadence: Int = 0,
    val avgPowerWatts: Int = 0,
    val vo2MaxEstimate: Double? = null,
    val aerobicEffect: Double = 0.0,
    val anaerobicEffect: Double = 0.0,
    val rpe: Int? = null,
    val feeling: Int? = null, // 1..5
    val gearId: String? = null,
    val gpsPoints: List<GpsPoint> = emptyList(),
    val splits: List<ActivitySplit> = emptyList(),
    val series: List<ActivitySeriesPoint> = emptyList(),
    val source: String = "GARMIN_API"
) {
    val distanceKm: Double get() = distanceMeters / 1000.0
    val avgSpeedKmh: Double get() = if (durationMin > 0 && distanceMeters > 0) (distanceMeters / 1000.0) / (durationMin / 60.0) else 0.0
    val paceMinPerKm: Double get() = if (distanceMeters >= 100.0) durationMin.toDouble() / (distanceMeters / 1000.0) else 0.0
}

@kotlinx.serialization.Serializable
data class GpsPoint(
    val lat: Double,
    val lon: Double,
    val hr: Int = 0,
    val paceSecPerKm: Int = 0,
    val elevationM: Double = 0.0
)

@kotlinx.serialization.Serializable
data class ActivitySplit(
    val index: Int,
    val distanceMeters: Double,
    val durationSec: Int,
    val avgHr: Int,
    val paceSecPerKm: Int
)

@kotlinx.serialization.Serializable
data class ActivitySeriesPoint(
    val minuteOffset: Double,
    val hr: Int,
    val paceSecPerKm: Int,
    val elevationM: Double,
    val cadence: Int,
    val powerWatts: Int
)

enum class HrZoneMethod {
    PERCENT_HRMAX,
    HRR_KARVONEN,
    PERCENT_LTHR
}

data class HrZoneConfig(
    val method: HrZoneMethod = HrZoneMethod.HRR_KARVONEN,
    val maxHr: Int = 188,
    val lthr: Int = 170,
    val customUpperBounds: List<Int> = emptyList() // optional 4 upper bounds Z1..Z4
)

data class HrZoneBound(
    val zoneNumber: Int, // 1..5
    val minBpm: Int,
    val maxBpm: Int
)

data class HrZoneDistribution(
    val zoneNumber: Int,
    val minBpm: Int,
    val maxBpm: Int,
    val minutes: Int,
    val fraction: Float
)

enum class GearCategory {
    SHOES,
    BIKE,
    OTHER
}

data class GearItem(
    val id: String,
    val name: String,
    val category: GearCategory,
    val defaultActivityType: String, // e.g. CanonicalTags.ACT_TYPE_RUNNING
    val maxDistanceKm: Double,
    val initialDistanceKm: Double = 0.0,
    val isArchived: Boolean = false
)

data class GearStatus(
    val item: GearItem,
    val loggedDistanceKm: Double,
    val totalDistanceKm: Double,
    val wearFraction: Float,
    val isNearLimit: Boolean,
    val isOverLimit: Boolean
)

enum class TrainingStatus {
    PRODUCTIVE,
    MAINTAINING,
    RECOVERY,
    OVERREACHING,
    DETRAINING
}

data class WhatTodaySuggestion(
    val level: String, // REST, WALK, ZONE2, TEMPO
    val shortTitle: String,
    val detailExplanation: String,
    val targetMinutes: Int
)

data class RacePredictions(
    val fiveKmSec: Int,
    val tenKmSec: Int,
    val halfMarathonSec: Int
)

data class PersonalRecord(
    val label: String,
    val valueFormatted: String,
    val date: LocalDate
)

data class HeatmapDay(
    val date: LocalDate,
    val load: Int,
    val intensityLevel: Int // 0..4
)

data class TrainingLoadResult(
    val acuteLoad7d: Double,
    val chronicLoad28d: Double,
    val acwr: Double,
    val status: TrainingStatus,
    val recoveryHoursRemaining: Int,
    val vo2Max: Double,
    val vo2MaxTrend: List<Double>,
    val vo2MaxOrigin: MetricOrigin = MetricOrigin.CALCULATED,
    val racePredictions: RacePredictions,
    val personalRecords: List<PersonalRecord>,
    val whatToday: WhatTodaySuggestion,
    val hiddenFatigueDetected: Boolean,
    val heatmapDays: List<HeatmapDay>,
    val loadFocus: LoadFocusResult? = null
)

data class FormComparisonResult(
    val earlier: ActivityRecord,
    val recent: ActivityRecord,
    val paceDeltaSecPerKm: Int, // negative = faster!
    val hrDeltaBpm: Int, // negative = lower HR!
    val distanceDeltaKm: Double,
    val aerobicEfficiencyDeltaPct: Double, // positive = better efficiency!
    val verdictKey: String // BETTER, STEADY, HEAVIER
)

data class StreakSummary(
    val movementStreakDays: Int,
    val sleepStreakDays: Int,
    val checkInStreakDays: Int,
    val shieldedDaysCount: Int,
    val isCurrentlyShielded: Boolean,
    val badgesEarned: List<String>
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
    val sleepProgressFraction: Float,
    val origin: MetricOrigin = MetricOrigin.CALCULATED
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
    val topLevers: List<FitnessPillar>,
    val origin: MetricOrigin = MetricOrigin.CALCULATED,
    val achievableFitnessAge: Double? = null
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

// =============================================================================
// v1.1.0 Models: Body Weight Trend, Hydration/Caffeine, Circadian, Cycle,
// Supplements, Body Pain Map, Garnew Wrapped & Breathing
// =============================================================================

data class BodyMetric(
    val date: LocalDate,
    val weightKg: Double,
    val bodyFatPct: Double? = null,
    val muscleMassKg: Double? = null,
    val systolicMmHg: Int? = null,
    val diastolicMmHg: Int? = null,
    val source: String = "MANUAL"
)

data class WeightTrendPoint(
    val date: LocalDate,
    val rawKg: Double,
    val trendKg: Double
)

data class WeightTrendResult(
    val latestRawKg: Double,
    val latestTrendKg: Double,
    val weeklyRateKg: Double,
    val latestBodyFatPct: Double?,
    val latestMuscleMassKg: Double?,
    val points: List<WeightTrendPoint>,
    val weightGoalKg: Double? = null
)

data class HydrationLog(
    val id: Long = 0L,
    val date: LocalDate,
    val timestampEpochMs: Long,
    val amountMl: Int,
    val source: String = "MANUAL"
)

data class CaffeineLog(
    val id: Long = 0L,
    val date: LocalDate,
    val timestampEpochMs: Long,
    val amountMg: Int,
    val label: String
)

data class CaffeineCurvePoint(
    val hourOfDay: Double, // 0.0 .. 24.0
    val remainingMg: Double
)

data class HydrationCaffeineResult(
    val waterTodayMl: Int,
    val waterBaseGoalMl: Int,
    val waterWorkoutBonusMl: Int,
    val waterTargetMl: Int,
    val waterProgressFraction: Float,
    val caffeineTodayTotalMg: Int,
    val caffeineActiveNowMg: Int,
    val caffeineAtBedtimeMg: Int,
    val bedtimeHourDecimal: Double,
    val bedtimeCaffeineWarning: Boolean, // true when > 50 mg at bedtime
    val halfLifeHours: Double,
    val curvePoints: List<CaffeineCurvePoint>,
    val highBedtimeCaffeineDates: Set<LocalDate>
)

enum class Chronotype {
    EARLY_LARK,
    BALANCED,
    NIGHT_OWL
}

data class EnergyWindowPhase(
    val startHour: Double,
    val endHour: Double,
    val type: String // PEAK, DIP, WIND_DOWN, SLEEP
)

data class CircadianResult(
    val chronotype: Chronotype,
    val weekdayMidSleepMin: Int, // minutes past midnight (e.g. 195 = 03:15)
    val weekendMidSleepMin: Int,
    val socialJetlagMin: Int,
    val socialJetlagLevel: HealthRadarLevel,
    val peakStartHour: Double,
    val peakEndHour: Double,
    val dipStartHour: Double,
    val dipEndHour: Double,
    val windDownStartHour: Double,
    val phases: List<EnergyWindowPhase>
)

enum class CyclePhase {
    MENSTRUAL,
    FOLLICULAR,
    OVULATORY,
    LUTEAL
}

data class CycleLog(
    val date: LocalDate,
    val isPeriodDay: Boolean = true,
    val flowLevel: Int = 2,
    val note: String = ""
)

data class CycleStatusResult(
    val dayOfCycle: Int,
    val cycleLengthDays: Int,
    val phase: CyclePhase,
    val daysUntilNextPeriod: Int,
    val predictedNextPeriodDate: LocalDate,
    val isLutealToleranceActive: Boolean
)

enum class SupplementTimeOfDay {
    MORNING,
    NOON,
    EVENING
}

data class SupplementItem(
    val id: String,
    val name: String,
    val dosage: String = "",
    val timeOfDay: SupplementTimeOfDay = SupplementTimeOfDay.EVENING,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0
)

data class SupplementIntake(
    val date: LocalDate,
    val supplementId: String,
    val taken: Boolean = true,
    val takenAtEpochMs: Long = 0L
)

enum class BodyRegion {
    NECK,
    SHOULDERS,
    UPPER_BACK,
    LOWER_BACK,
    HIPS,
    THIGHS,
    KNEES,
    CALVES,
    ANKLES_FEET
}

data class PainLog(
    val id: Long = 0L,
    val date: LocalDate,
    val region: BodyRegion,
    val severity: Int, // 1=Mild, 2=Moderate, 3=Severe
    val activityId: String? = null,
    val gearId: String? = null,
    val note: String = ""
)

data class RecurringPainWarning(
    val region: BodyRegion,
    val count30d: Int,
    val associatedGearName: String?,
    val associatedSportType: String?
)

enum class WrappedPeriod {
    WEEKLY_7D,
    MONTHLY_30D
}

data class WrappedSummaryResult(
    val period: WrappedPeriod,
    val avgReadiness: Int,
    val bestDayOfWeek: String,
    val activeDaysCount: Int,
    val streakDays: Int,
    val shieldedDays: Int,
    val fitnessAge: Double,
    val fitnessAgeDeltaFormatted: String,
    val agingPaceFormatted: String,
    val bestPillarName: String,
    val totalDistanceKm: Double,
    val totalWorkoutMinutes: Int,
    val workoutCount: Int,
    val strongestWorkout: ActivityRecord?,
    val acwr: Double,
    val trainingStatus: TrainingStatus,
    val bestSleepMinutes: Int,
    val topHabitDiscovery: HabitCorrelation?
)

enum class BreathingProtocol(
    val inhaleSec: Int,
    val holdInSec: Int,
    val exhaleSec: Int,
    val holdOutSec: Int
) {
    BOX_4_4_4_4(4, 4, 4, 4),
    SLEEP_4_7_8(4, 7, 8, 0),
    RESET_4_6(4, 0, 6, 0)
}

// =============================================================================
// v1.2.0: Compact Today Pulse Models (Sleep Score, Body Battery, ANS, Strain)
// =============================================================================

enum class SleepQualityGrade {
    EXCELLENT,
    GOOD,
    FAIR,
    POOR
}

data class SleepQualityResult(
    val score: Int, // 0..100
    val grade: SleepQualityGrade,
    val durationScore: Int,
    val architectureScore: Int,
    val efficiencyScore: Int,
    val nightRecoveryScore: Int,
    val efficiencyPct: Int,
    val deepPct: Int,
    val remPct: Int,
    val sparkline7d: List<Float>,
    val origin: MetricOrigin = MetricOrigin.CALCULATED
)

data class BodyBatterySummary(
    val currentLevel: Int, // 0..100
    val morningPeak: Int,
    val minToday: Int,
    val overnightCharge: Int,
    val todayDrain: Int,
    val avgStress: Int,
    val stressLevel: HealthRadarLevel,
    val sparkline7d: List<Float>,
    val origin: MetricOrigin = MetricOrigin.CALCULATED
)

enum class AnsBalanceState {
    RESTORATIVE,
    BALANCED,
    STRAINED
}

data class HeartAndAnsSummary(
    val rhrBpm: Int,
    val rhrBaselineBpm: Int,
    val rhrDeltaBpm: Int,
    val hrvMs: Double,
    val hrvBaselineMs: Double,
    val hrvDeltaPct: Int,
    val ansBalanceScore: Int, // -100..+100
    val ansState: AnsBalanceState,
    val rhrSparkline7d: List<Float>,
    val hrvSparkline7d: List<Float>
)

data class DailyStrainSummary(
    val score: Double, // 0.0..21.0 (Whoop/Bevel logarithmic scale)
    val targetLow: Double,
    val targetHigh: Double,
    val inOptimalZone: Boolean,
    val aboveTarget: Boolean,
    val weeklyIntensityMinutes: Int,
    val weeklyIntensityGoal: Int,
    val weeklyIntensityFraction: Float
)

data class DailyPulseResult(
    val sleepQuality: SleepQualityResult,
    val bodyBattery: BodyBatterySummary,
    val heartAns: HeartAndAnsSummary,
    val strain: DailyStrainSummary,
    val hrvStatus: HrvStatusResult? = null,
    val bodyBatteryFactors: List<BodyBatteryFactor> = emptyList(),
    val sleepCoach: SleepCoachResult? = null,
    val intradayHeartRate: DailyHeartRateCurveSummary? = null,
    val intradayBodyBattery: List<IntradayBbPoint> = emptyList(),
    val spo2Acclimation: Spo2AcclimationSummary? = null,
    val nutrition: DailyNutritionSummary? = null
)

// =============================================================================
// v1.3.0: Group A (HRV Status, Load Focus, BB Factors, Sleep Coach/Naps,
//         Morning Report) & Bevel Strength Builder Lite (Strength + Muscles)
// =============================================================================

enum class HrvStatusCategory {
    BALANCED,
    UNBALANCED,
    LOW,
    POOR
}

data class HrvStatusResult(
    val rolling7dAvgMs: Double,
    val baselineLowMs: Double,
    val baselineHighMs: Double,
    val status: HrvStatusCategory,
    val rollingSeries14d: List<Double>,
    val dateLabels14d: List<String>,
    val origin: MetricOrigin = MetricOrigin.CALCULATED
)

data class BodyBatteryFactor(
    val key: String, // SLEEP, NAP, WORKOUT, STRESS, CAFFEINE
    val delta: Int, // positive = charge, negative = drain
    val detailText: String = ""
)

data class NapLog(
    val id: Long = 0L,
    val date: LocalDate,
    val timestampEpochMs: Long,
    val durationMin: Int,
    val note: String = ""
)

data class SleepCoachResult(
    val baseGoalMin: Int,
    val strainBonusMin: Int,
    val debtPaybackMin: Int,
    val napCreditMin: Int,
    val tonightNeedMin: Int,
    val todayNapTotalMin: Int,
    val recommendedBedtime: LocalTime
)

enum class LoadFocusHint {
    BALANCED,
    NEED_LOW_AEROBIC,
    NEED_HIGH_AEROBIC,
    NEED_ANAEROBIC,
    OVERLOADED
}

data class LoadFocusResult(
    val lowAerobicLoad28d: Int,
    val lowAerobicOptimalMin: Int,
    val lowAerobicOptimalMax: Int,
    val highAerobicLoad28d: Int,
    val highAerobicOptimalMin: Int,
    val highAerobicOptimalMax: Int,
    val anaerobicLoad28d: Int,
    val anaerobicOptimalMin: Int,
    val anaerobicOptimalMax: Int,
    val hint: LoadFocusHint
)

enum class MuscleGroup {
    CHEST,
    BACK,
    SHOULDERS,
    QUADS,
    HAMSTRINGS_GLUTES,
    ARMS,
    CORE,
    CALVES
}

data class StrengthSetLog(
    val id: Long = 0L,
    val date: LocalDate,
    val timestampEpochMs: Long,
    val exerciseKey: String,
    val exerciseName: String,
    val muscleGroup: MuscleGroup,
    val setsCount: Int,
    val reps: Int,
    val weightKg: Double,
    val rpe: Int = 7
) {
    val volumeKg: Double get() = setsCount * reps * weightKg
    val estimated1RmKg: Double
        get() = when {
            weightKg <= 0.0 || reps <= 0 -> 0.0
            reps == 1 -> weightKg
            reps <= 10 -> weightKg * (1.0 + reps / 30.0)
            else -> weightKg * Math.pow(reps.toDouble(), 0.10) * 1.04
        }
}

data class MuscleRecoveryStatus(
    val muscleGroup: MuscleGroup,
    val freshnessPct: Int, // 0..100 (100 = fully recovered)
    val volume7dKg: Double,
    val hoursSinceLastTrained: Int?
)

data class ExerciseProgressSummary(
    val exerciseKey: String,
    val exerciseName: String,
    val muscleGroup: MuscleGroup,
    val bestEstimated1RmKg: Double,
    val latestWeightKg: Double,
    val latestReps: Int,
    val totalSets7d: Int
)

data class StrengthSummaryResult(
    val totalVolume7dKg: Double,
    val totalVolumePrev7dKg: Double,
    val volumeDeltaPct: Int,
    val sessions7d: Int,
    val muscleRecoveries: List<MuscleRecoveryStatus>,
    val topExercises: List<ExerciseProgressSummary>,
    val recentLogs: List<StrengthSetLog>
)

// --- v1.4.0: Geek Algorithm Inspector & Live Parameter Tuning ---

data class NormalizedReadinessWeights(
    val hrv: Double,
    val rhr: Double,
    val sleep: Double,
    val bodyBattery: Double
)

data class NormalizedSleepWeights(
    val duration: Double,
    val architecture: Double,
    val efficiency: Double,
    val nightRecovery: Double
)

enum class AlgorithmPreset {
    BALANCED,
    HRV_FIRST,
    SLEEP_FIRST,
    ATHLETE
}

/**
 * Editable local deterministic algorithm parameters for power users ("Algorithm Lab").
 * Defaults match Garnew's calibrated baseline formulas 1:1.
 */
@Serializable
data class AlgorithmConfig(
    // Baseline Engine
    val baselineWindowDays: Int = 30,
    // Readiness Engine weights (auto-normalized to 100%)
    val readinessWeightHrv: Int = 35,
    val readinessWeightRhr: Int = 25,
    val readinessWeightSleep: Int = 25,
    val readinessWeightBodyBattery: Int = 15,
    val readinessZScoreSensitivity: Double = 16.0,
    // Sleep Quality Score weights (auto-normalized to 100%)
    val sleepWeightDuration: Int = 35,
    val sleepWeightArchitecture: Int = 30,
    val sleepWeightEfficiency: Int = 20,
    val sleepWeightNightRecovery: Int = 15,
    // Health Radar Z-score thresholds (SD)
    val radarWarnZThreshold: Double = 1.0,
    val radarAlertZThreshold: Double = 1.5,
    // Daily Strain & Sport Recovery
    val strainScaleFactor: Double = 6.4,
    val recoveryTimeMultiplier: Double = 1.0,
    // Strength & Muscle Recovery (large muscle tau hours)
    val muscleRecoveryBaseHours: Int = 44,
    // Hydration workout sweat replacement rate (moderate ml/h)
    val workoutSweatMlPerHour: Int = 510
) {
    fun clamped(): AlgorithmConfig {
        val warn = radarWarnZThreshold.coerceIn(0.6, 1.6)
        val alert = radarAlertZThreshold.coerceIn(maxOf(warn + 0.25, 1.0), 2.5)
        return copy(
            baselineWindowDays = baselineWindowDays.coerceIn(14, 60),
            readinessWeightHrv = readinessWeightHrv.coerceIn(0, 100),
            readinessWeightRhr = readinessWeightRhr.coerceIn(0, 100),
            readinessWeightSleep = readinessWeightSleep.coerceIn(0, 100),
            readinessWeightBodyBattery = readinessWeightBodyBattery.coerceIn(0, 100),
            readinessZScoreSensitivity = readinessZScoreSensitivity.coerceIn(8.0, 28.0),
            sleepWeightDuration = sleepWeightDuration.coerceIn(0, 100),
            sleepWeightArchitecture = sleepWeightArchitecture.coerceIn(0, 100),
            sleepWeightEfficiency = sleepWeightEfficiency.coerceIn(0, 100),
            sleepWeightNightRecovery = sleepWeightNightRecovery.coerceIn(0, 100),
            radarWarnZThreshold = warn,
            radarAlertZThreshold = alert,
            strainScaleFactor = strainScaleFactor.coerceIn(4.0, 9.0),
            recoveryTimeMultiplier = recoveryTimeMultiplier.coerceIn(0.6, 1.5),
            muscleRecoveryBaseHours = muscleRecoveryBaseHours.coerceIn(24, 72),
            workoutSweatMlPerHour = workoutSweatMlPerHour.coerceIn(300, 1000)
        )
    }

    fun normalizedReadinessWeights(): NormalizedReadinessWeights {
        val sum = (readinessWeightHrv + readinessWeightRhr + readinessWeightSleep + readinessWeightBodyBattery)
        if (sum <= 0) return NormalizedReadinessWeights(0.35, 0.25, 0.25, 0.15)
        val d = sum.toDouble()
        return NormalizedReadinessWeights(
            hrv = readinessWeightHrv / d,
            rhr = readinessWeightRhr / d,
            sleep = readinessWeightSleep / d,
            bodyBattery = readinessWeightBodyBattery / d
        )
    }

    fun normalizedSleepWeights(): NormalizedSleepWeights {
        val sum = (sleepWeightDuration + sleepWeightArchitecture + sleepWeightEfficiency + sleepWeightNightRecovery)
        if (sum <= 0) return NormalizedSleepWeights(0.35, 0.30, 0.20, 0.15)
        val d = sum.toDouble()
        return NormalizedSleepWeights(
            duration = sleepWeightDuration / d,
            architecture = sleepWeightArchitecture / d,
            efficiency = sleepWeightEfficiency / d,
            nightRecovery = sleepWeightNightRecovery / d
        )
    }

    val isDefault: Boolean
        get() = this == DEFAULT

    companion object {
        val DEFAULT = AlgorithmConfig()

        fun fromPreset(preset: AlgorithmPreset): AlgorithmConfig = when (preset) {
            AlgorithmPreset.BALANCED -> DEFAULT
            AlgorithmPreset.HRV_FIRST -> AlgorithmConfig(
                baselineWindowDays = 28,
                readinessWeightHrv = 45,
                readinessWeightRhr = 25,
                readinessWeightSleep = 20,
                readinessWeightBodyBattery = 10,
                readinessZScoreSensitivity = 18.0,
                radarWarnZThreshold = 0.85,
                radarAlertZThreshold = 1.35
            )
            AlgorithmPreset.SLEEP_FIRST -> AlgorithmConfig(
                baselineWindowDays = 30,
                readinessWeightHrv = 25,
                readinessWeightRhr = 20,
                readinessWeightSleep = 40,
                readinessWeightBodyBattery = 15,
                sleepWeightDuration = 40,
                sleepWeightArchitecture = 30,
                sleepWeightEfficiency = 15,
                sleepWeightNightRecovery = 15
            )
            AlgorithmPreset.ATHLETE -> AlgorithmConfig(
                baselineWindowDays = 42,
                readinessWeightHrv = 40,
                readinessWeightRhr = 25,
                readinessWeightSleep = 25,
                readinessWeightBodyBattery = 10,
                strainScaleFactor = 5.8,
                recoveryTimeMultiplier = 1.15,
                muscleRecoveryBaseHours = 54,
                workoutSweatMlPerHour = 750
            )
        }
    }
}

// =============================================================================
// v1.5.0: On-Device ML Engine + Local GGUF AI Coach & Longitudinal Review History
// =============================================================================

enum class TrendDirection {
    RISING,
    STABLE,
    DECLINING
}

data class MetricForecast(
    val metricKey: String,
    val currentValue: Double,
    val projected5dValue: Double,
    val dailySlope: Double,
    val direction: TrendDirection
)

data class PersonalizedWeightSuggestion(
    val hrvWeightPct: Int,
    val rhrWeightPct: Int,
    val sleepWeightPct: Int,
    val bodyBatteryWeightPct: Int,
    val sampleDays: Int,
    val confidenceR2: Double
)

data class LocalMlAnalysisResult(
    val sampleDays: Int,
    val mahalanobisDistance: Double,        // 0..6+ (normal < 2.2, watch 2.2..3.2, high > 3.2)
    val multivariateAnomalyRiskPct: Int,    // 0..100%
    val anomalyLevel: HealthRadarLevel,
    val topAnomalyDrivers: List<String>,    // e.g. ["HRV (-1.1 SD)", "RHR (+0.9 SD)"]
    val hrvForecast: MetricForecast?,
    val rhrForecast: MetricForecast?,
    val sleepForecast: MetricForecast?,
    val suggestedWeights: PersonalizedWeightSuggestion?
)

enum class AiReviewKind {
    MORNING_NIGHT_REVIEW,
    DAY_SUMMARY,
    TREND_CHECK
}

data class AiReviewRecord(
    val id: Long = 0L,
    val date: LocalDate,
    val createdAtEpochMs: Long,
    val kind: AiReviewKind,
    val title: String,
    val content: String,
    val modelName: String,
    val mlAnomalyRiskPct: Int,
    val readinessScore: Int,
    val hrvMs: Double,
    val rhrBpm: Int,
    val sleepMin: Int,
    val sentAsNotification: Boolean = false
)

data class AiChatMessage(
    val id: Long = 0L,
    val timestampEpochMs: Long,
    val role: String, // "user" or "assistant"
    val content: String,
    val modelName: String = ""
)

data class LocalModelPreset(
    val id: String,
    val displayName: String,
    val fileName: String,
    val downloadUrl: String,
    val approxSizeGb: Double,
    val recommendedRamGb: Int,
    val tierTag: String, // FLAGSHIP, POLISH, ULTRA, LIGHT
    val isRecommended: Boolean = false
)

@Serializable
data class LocalAiConfig(
    val activeModelPath: String = "",
    val activeModelName: String = "",
    val contextLength: Int = 4096,
    val numThreads: Int = 4,
    val temperature: Float = 0.45f,
    val maxTokens: Int = 512,
    val enableThinkingMode: Boolean = false,
    val autoReviewNotificationsEnabled: Boolean = true
) {
    val hasModelConfigured: Boolean get() = activeModelPath.isNotBlank()

    fun clamped(): LocalAiConfig = copy(
        contextLength = contextLength.coerceIn(1024, 8192),
        numThreads = numThreads.coerceIn(1, 8),
        temperature = temperature.coerceIn(0.05f, 1.2f),
        maxTokens = maxTokens.coerceIn(128, 1024)
    )
}
