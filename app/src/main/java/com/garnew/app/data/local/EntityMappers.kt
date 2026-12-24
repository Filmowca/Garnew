package com.garnew.app.data.local

import com.garnew.app.data.local.entity.ActivityEntity
import com.garnew.app.data.local.entity.CustomTagEntity
import com.garnew.app.data.local.entity.DailyMetricEntity
import com.garnew.app.data.local.entity.IllnessEpisodeEntity
import com.garnew.app.data.local.entity.JournalEntryEntity
import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.CustomTag
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.IllnessEpisode
import com.garnew.app.domain.model.JournalEntry
import com.garnew.app.domain.model.TagCategory
import java.time.LocalDate

private const val TAG_SEPARATOR = "||"

fun encodeTags(tags: List<String>): String =
    tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(TAG_SEPARATOR)

fun decodeTags(raw: String): List<String> =
    if (raw.isBlank()) emptyList() else raw.split(TAG_SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }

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
    intensityMinutesVigorous = intensityMinutesVigorous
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
    intensityMinutesVigorous = intensityMinutesVigorous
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
    trainingLoad = trainingLoad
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
    trainingLoad = trainingLoad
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
