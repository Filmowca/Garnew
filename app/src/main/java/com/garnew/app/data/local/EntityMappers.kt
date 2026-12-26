package com.garnew.app.data.local

import com.garnew.app.data.local.entity.ActivityEntity
import com.garnew.app.data.local.entity.AiChatMessageEntity
import com.garnew.app.data.local.entity.AiReviewEntity
import com.garnew.app.data.local.entity.BodyMetricEntity
import com.garnew.app.data.local.entity.CaffeineLogEntity
import com.garnew.app.data.local.entity.CustomTagEntity
import com.garnew.app.data.local.entity.CycleLogEntity
import com.garnew.app.data.local.entity.DailyMetricEntity
import com.garnew.app.data.local.entity.GearEntity
import com.garnew.app.data.local.entity.HydrationLogEntity
import com.garnew.app.data.local.entity.IllnessEpisodeEntity
import com.garnew.app.data.local.entity.JournalEntryEntity
import com.garnew.app.data.local.entity.NapLogEntity
import com.garnew.app.data.local.entity.PainLogEntity
import com.garnew.app.data.local.entity.StrengthSetEntity
import com.garnew.app.data.local.entity.SupplementEntity
import com.garnew.app.data.local.entity.SupplementIntakeEntity
import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.ActivitySeriesPoint
import com.garnew.app.domain.model.ActivitySplit
import com.garnew.app.domain.model.AiChatMessage
import com.garnew.app.domain.model.AiReviewKind
import com.garnew.app.domain.model.AiReviewRecord
import com.garnew.app.domain.model.ApiBodyBatteryEvent
import com.garnew.app.domain.model.BodyMetric
import com.garnew.app.domain.model.BodyRegion
import com.garnew.app.domain.model.CaffeineLog
import com.garnew.app.domain.model.CustomTag
import com.garnew.app.domain.model.CycleLog
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.GearCategory
import com.garnew.app.domain.model.GearItem
import com.garnew.app.domain.model.GpsPoint
import com.garnew.app.domain.model.HydrationLog
import com.garnew.app.domain.model.IllnessEpisode
import com.garnew.app.domain.model.IntradayBbPoint
import com.garnew.app.domain.model.IntradayHrPoint
import com.garnew.app.domain.model.JournalEntry
import com.garnew.app.domain.model.MuscleGroup
import com.garnew.app.domain.model.NapLog
import com.garnew.app.domain.model.PainLog
import com.garnew.app.domain.model.StrengthSetLog
import com.garnew.app.domain.model.SupplementIntake
import com.garnew.app.domain.model.SupplementItem
import com.garnew.app.domain.model.SupplementTimeOfDay
import com.garnew.app.domain.model.TagCategory
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

private const val TAG_SEPARATOR = "||"

private val compactJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = false
}

fun encodeTags(tags: List<String>): String =
    tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(TAG_SEPARATOR)

fun decodeTags(raw: String): List<String> =
    if (raw.isBlank()) emptyList() else raw.split(TAG_SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }

fun encodeGpsPoints(points: List<GpsPoint>): String =
    if (points.isEmpty()) "" else runCatching { compactJson.encodeToString(points) }.getOrDefault("")

fun decodeGpsPoints(raw: String): List<GpsPoint> =
    if (raw.isBlank()) emptyList() else runCatching { compactJson.decodeFromString<List<GpsPoint>>(raw) }.getOrDefault(emptyList())

fun encodeSplits(splits: List<ActivitySplit>): String =
    if (splits.isEmpty()) "" else runCatching { compactJson.encodeToString(splits) }.getOrDefault("")

fun decodeSplits(raw: String): List<ActivitySplit> =
    if (raw.isBlank()) emptyList() else runCatching { compactJson.decodeFromString<List<ActivitySplit>>(raw) }.getOrDefault(emptyList())

fun encodeSeries(series: List<ActivitySeriesPoint>): String =
    if (series.isEmpty()) "" else runCatching { compactJson.encodeToString(series) }.getOrDefault("")

fun decodeSeries(raw: String): List<ActivitySeriesPoint> =
    if (raw.isBlank()) emptyList() else runCatching { compactJson.decodeFromString<List<ActivitySeriesPoint>>(raw) }.getOrDefault(emptyList())

fun encodeIntradayHr(points: List<IntradayHrPoint>): String? =
    if (points.isEmpty()) null else runCatching { compactJson.encodeToString(points) }.getOrNull()

fun decodeIntradayHr(raw: String?): List<IntradayHrPoint> =
    if (raw.isNullOrBlank()) emptyList() else runCatching { compactJson.decodeFromString<List<IntradayHrPoint>>(raw) }.getOrDefault(emptyList())

fun encodeIntradayBb(points: List<IntradayBbPoint>): String? =
    if (points.isEmpty()) null else runCatching { compactJson.encodeToString(points) }.getOrNull()

fun decodeIntradayBb(raw: String?): List<IntradayBbPoint> =
    if (raw.isNullOrBlank()) emptyList() else runCatching { compactJson.decodeFromString<List<IntradayBbPoint>>(raw) }.getOrDefault(emptyList())

fun encodeBbEvents(events: List<ApiBodyBatteryEvent>): String? =
    if (events.isEmpty()) null else runCatching { compactJson.encodeToString(events) }.getOrNull()

fun decodeBbEvents(raw: String?): List<ApiBodyBatteryEvent> =
    if (raw.isNullOrBlank()) emptyList() else runCatching { compactJson.decodeFromString<List<ApiBodyBatteryEvent>>(raw) }.getOrDefault(emptyList())

fun DailyMetricEntity.toDomain(): DailyMetric = DailyMetric(
    date = LocalDate.parse(dateIso),
    steps = steps,
    rhr = rhr,
    hrv = hrv,
    sleepDurationMin = sleepDurationMin,
    deepSleepMin = deepSleepMin,
    remSleepMin = remSleepMin,
    lightSleepMin = lightSleepMin,
    awakeMin = awakeMin,
    bedtimeOffsetMin = bedtimeOffsetMin,
    wakeTimeMin = wakeTimeMin,
    bodyBatteryMorning = bodyBatteryMorning,
    bodyBatteryMin = bodyBatteryMin,
    bodyBatteryMax = bodyBatteryMax,
    avgStress = avgStress,
    nightStress = nightStress,
    respirationRate = respirationRate,
    spo2 = spo2,
    intensityMinutesModerate = intensityMinutesModerate,
    intensityMinutesVigorous = intensityMinutesVigorous,
    bodyBatteryCurrent = bodyBatteryCurrent,
    bodyBatteryCharged = bodyBatteryCharged,
    bodyBatteryDrained = bodyBatteryDrained,
    garminSleepScore = garminSleepScore,
    garminFitnessAge = garminFitnessAge,
    garminChronologicalAge = garminChronologicalAge,
    garminAchievableFitnessAge = garminAchievableFitnessAge,
    garminVo2Max = garminVo2Max,
    garminHrvStatus = garminHrvStatus,
    garminHrvBalancedLow = garminHrvBalancedLow,
    garminHrvBalancedHigh = garminHrvBalancedHigh,
    garminStepGoal = garminStepGoal,
    spo2Lowest = spo2Lowest,
    altitudeAcclimationPct = altitudeAcclimationPct,
    dailyMinHr = dailyMinHr,
    dailyMaxHr = dailyMaxHr,
    intradayHrSamples = decodeIntradayHr(intradayHrJson),
    intradayBodyBattery = decodeIntradayBb(intradayBodyBatteryJson),
    bodyBatteryApiEvents = decodeBbEvents(bodyBatteryEventsJson),
    nutritionCalories = nutritionCalories,
    nutritionProteinG = nutritionProteinG,
    nutritionCarbsG = nutritionCarbsG,
    nutritionFatG = nutritionFatG
)

fun DailyMetric.toEntity(): DailyMetricEntity = DailyMetricEntity(
    dateIso = date.toString(),
    steps = steps,
    rhr = rhr,
    hrv = hrv,
    sleepDurationMin = sleepDurationMin,
    deepSleepMin = deepSleepMin,
    remSleepMin = remSleepMin,
    lightSleepMin = lightSleepMin,
    awakeMin = awakeMin,
    bedtimeOffsetMin = bedtimeOffsetMin,
    wakeTimeMin = wakeTimeMin,
    bodyBatteryMorning = bodyBatteryMorning,
    bodyBatteryMin = bodyBatteryMin,
    bodyBatteryMax = bodyBatteryMax,
    avgStress = avgStress,
    nightStress = nightStress,
    respirationRate = respirationRate,
    spo2 = spo2,
    intensityMinutesModerate = intensityMinutesModerate,
    intensityMinutesVigorous = intensityMinutesVigorous,
    bodyBatteryCurrent = bodyBatteryCurrent,
    bodyBatteryCharged = bodyBatteryCharged,
    bodyBatteryDrained = bodyBatteryDrained,
    garminSleepScore = garminSleepScore,
    garminFitnessAge = garminFitnessAge,
    garminChronologicalAge = garminChronologicalAge,
    garminAchievableFitnessAge = garminAchievableFitnessAge,
    garminVo2Max = garminVo2Max,
    garminHrvStatus = garminHrvStatus,
    garminHrvBalancedLow = garminHrvBalancedLow,
    garminHrvBalancedHigh = garminHrvBalancedHigh,
    garminStepGoal = garminStepGoal,
    spo2Lowest = spo2Lowest,
    altitudeAcclimationPct = altitudeAcclimationPct,
    dailyMinHr = dailyMinHr,
    dailyMaxHr = dailyMaxHr,
    intradayHrJson = encodeIntradayHr(intradayHrSamples),
    intradayBodyBatteryJson = encodeIntradayBb(intradayBodyBattery),
    bodyBatteryEventsJson = encodeBbEvents(bodyBatteryApiEvents),
    nutritionCalories = nutritionCalories,
    nutritionProteinG = nutritionProteinG,
    nutritionCarbsG = nutritionCarbsG,
    nutritionFatG = nutritionFatG
)

fun ActivityEntity.toDomain(): ActivityRecord = ActivityRecord(
    id = id,
    date = LocalDate.parse(dateIso),
    name = name,
    type = type,
    durationMin = durationMin,
    distanceMeters = distanceMeters,
    avgHr = avgHr,
    calories = calories,
    trainingLoad = trainingLoad,
    maxHr = if (maxHr > 0) maxHr else (avgHr + 20).coerceAtMost(200),
    elevationGainMeters = elevationGainMeters,
    avgCadence = avgCadence,
    avgPowerWatts = avgPowerWatts,
    vo2MaxEstimate = vo2MaxEstimate,
    aerobicEffect = aerobicEffect,
    anaerobicEffect = anaerobicEffect,
    rpe = rpe,
    feeling = feeling,
    gearId = gearId,
    gpsPoints = decodeGpsPoints(gpsPointsJson),
    splits = decodeSplits(splitsJson),
    series = decodeSeries(seriesJson),
    source = source
)

fun ActivityRecord.toEntity(): ActivityEntity = ActivityEntity(
    id = id,
    dateIso = date.toString(),
    name = name,
    type = type,
    durationMin = durationMin,
    distanceMeters = distanceMeters,
    avgHr = avgHr,
    calories = calories,
    trainingLoad = trainingLoad,
    maxHr = maxHr,
    elevationGainMeters = elevationGainMeters,
    avgCadence = avgCadence,
    avgPowerWatts = avgPowerWatts,
    vo2MaxEstimate = vo2MaxEstimate,
    aerobicEffect = aerobicEffect,
    anaerobicEffect = anaerobicEffect,
    rpe = rpe,
    feeling = feeling,
    gearId = gearId,
    gpsPointsJson = encodeGpsPoints(gpsPoints),
    splitsJson = encodeSplits(splits),
    seriesJson = encodeSeries(series),
    source = source
)

fun GearEntity.toDomain(): GearItem = GearItem(
    id = id,
    name = name,
    category = runCatching { GearCategory.valueOf(category) }.getOrDefault(GearCategory.SHOES),
    defaultActivityType = defaultActivityType,
    maxDistanceKm = maxDistanceKm,
    initialDistanceKm = initialDistanceKm,
    isArchived = isArchived
)

fun GearItem.toEntity(createdAtEpochMs: Long = System.currentTimeMillis()): GearEntity = GearEntity(
    id = id,
    name = name,
    category = category.name,
    defaultActivityType = defaultActivityType,
    maxDistanceKm = maxDistanceKm,
    initialDistanceKm = initialDistanceKm,
    isArchived = isArchived,
    createdAtEpochMs = createdAtEpochMs
)

fun JournalEntryEntity.toDomain(): JournalEntry = JournalEntry(
    date = LocalDate.parse(dateIso),
    habits = decodeTags(habitsCsv),
    symptoms = decodeTags(symptomsCsv),
    note = note,
    isSickDay = isSickDay,
    updatedAtEpochMs = updatedAtEpochMs
)

fun JournalEntry.toEntity(): JournalEntryEntity = JournalEntryEntity(
    dateIso = date.toString(),
    habitsCsv = encodeTags(habits),
    symptomsCsv = encodeTags(symptoms),
    note = note,
    isSickDay = isSickDay,
    updatedAtEpochMs = updatedAtEpochMs
)

fun CustomTagEntity.toDomain(): CustomTag = CustomTag(
    id = id,
    label = label,
    category = runCatching { TagCategory.valueOf(category) }.getOrDefault(TagCategory.HABIT),
    isHidden = isHidden,
    isDefault = isDefault
)

fun CustomTag.toEntity(): CustomTagEntity = CustomTagEntity(
    id = id,
    label = label,
    category = category.name,
    isHidden = isHidden,
    isDefault = isDefault
)

fun IllnessEpisodeEntity.toDomain(): IllnessEpisode = IllnessEpisode(
    id = id,
    startDate = LocalDate.parse(startDateIso),
    endDate = endDateIso?.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) },
    symptoms = decodeTags(symptomsCsv),
    note = note,
    followUpScheduledAtEpochMs = followUpScheduledAtEpochMs,
    isActive = isActive
)

fun IllnessEpisode.toEntity(): IllnessEpisodeEntity = IllnessEpisodeEntity(
    id = id,
    startDateIso = startDate.toString(),
    endDateIso = endDate?.toString(),
    symptomsCsv = encodeTags(symptoms),
    note = note,
    followUpScheduledAtEpochMs = followUpScheduledAtEpochMs,
    isActive = isActive
)

fun BodyMetricEntity.toDomain(): BodyMetric = BodyMetric(
    date = LocalDate.parse(dateIso),
    weightKg = weightKg,
    bodyFatPct = bodyFatPct,
    muscleMassKg = muscleMassKg,
    systolicMmHg = systolicMmHg,
    diastolicMmHg = diastolicMmHg,
    source = source
)

fun BodyMetric.toEntity(): BodyMetricEntity = BodyMetricEntity(
    dateIso = date.toString(),
    weightKg = weightKg,
    bodyFatPct = bodyFatPct,
    muscleMassKg = muscleMassKg,
    systolicMmHg = systolicMmHg,
    diastolicMmHg = diastolicMmHg,
    source = source
)

fun HydrationLogEntity.toDomain(): HydrationLog = HydrationLog(
    id = id,
    date = LocalDate.parse(dateIso),
    timestampEpochMs = timestampEpochMs,
    amountMl = amountMl,
    source = source
)

fun CaffeineLogEntity.toDomain(): CaffeineLog = CaffeineLog(
    id = id,
    date = LocalDate.parse(dateIso),
    timestampEpochMs = timestampEpochMs,
    amountMg = amountMg,
    label = label
)

fun CycleLogEntity.toDomain(): CycleLog = CycleLog(
    date = LocalDate.parse(dateIso),
    isPeriodDay = isPeriodDay,
    flowLevel = flowLevel,
    note = note
)

fun SupplementEntity.toDomain(): SupplementItem = SupplementItem(
    id = id,
    name = name,
    dosage = dosage,
    timeOfDay = runCatching { SupplementTimeOfDay.valueOf(timeOfDay) }.getOrDefault(SupplementTimeOfDay.EVENING),
    reminderEnabled = reminderEnabled,
    reminderHour = reminderHour,
    reminderMinute = reminderMinute
)

fun SupplementIntakeEntity.toDomain(): SupplementIntake = SupplementIntake(
    date = LocalDate.parse(dateIso),
    supplementId = supplementId,
    taken = taken,
    takenAtEpochMs = takenAtEpochMs
)

fun PainLogEntity.toDomain(): PainLog = PainLog(
    id = id,
    date = LocalDate.parse(dateIso),
    region = runCatching { BodyRegion.valueOf(region) }.getOrDefault(BodyRegion.KNEES),
    severity = severity.coerceIn(1, 3),
    activityId = activityId,
    gearId = gearId,
    note = note
)

fun NapLogEntity.toDomain(): NapLog = NapLog(
    id = id,
    date = LocalDate.parse(dateIso),
    timestampEpochMs = timestampEpochMs,
    durationMin = durationMin.coerceIn(5, 240),
    note = note
)

fun StrengthSetEntity.toDomain(): StrengthSetLog = StrengthSetLog(
    id = id,
    date = LocalDate.parse(dateIso),
    timestampEpochMs = timestampEpochMs,
    exerciseKey = exerciseKey,
    exerciseName = exerciseName,
    muscleGroup = runCatching { MuscleGroup.valueOf(muscleGroup) }.getOrDefault(MuscleGroup.CHEST),
    setsCount = setsCount.coerceAtLeast(1),
    reps = reps.coerceAtLeast(1),
    weightKg = weightKg.coerceAtLeast(0.0),
    rpe = rpe.coerceIn(1, 10)
)

fun AiReviewEntity.toDomain(): AiReviewRecord = AiReviewRecord(
    id = id,
    date = runCatching { LocalDate.parse(dateIso) }.getOrDefault(LocalDate.now()),
    createdAtEpochMs = timestampEpochMs,
    kind = runCatching { AiReviewKind.valueOf(kind) }.getOrDefault(AiReviewKind.MORNING_NIGHT_REVIEW),
    title = title,
    content = body,
    modelName = modelName,
    mlAnomalyRiskPct = anomalyRiskPct,
    readinessScore = readinessAtTime,
    hrvMs = hrvAtTime,
    rhrBpm = rhrAtTime,
    sleepMin = sleepMinAtTime,
    sentAsNotification = sentAsNotification
)

fun AiChatMessageEntity.toDomain(): AiChatMessage = AiChatMessage(
    id = id,
    timestampEpochMs = timestampEpochMs,
    role = if (isUser) "user" else "assistant",
    content = text,
    modelName = modelName
)
