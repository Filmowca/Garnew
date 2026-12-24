package com.garnew.app.data.source

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.garnew.app.data.local.dao.ActivityDao
import com.garnew.app.data.local.dao.BodyMetricDao
import com.garnew.app.data.local.dao.DailyMetricDao
import com.garnew.app.data.local.dao.HydrationDao
import com.garnew.app.data.local.entity.ActivityEntity
import com.garnew.app.data.local.entity.BodyMetricEntity
import com.garnew.app.data.local.entity.DailyMetricEntity
import com.garnew.app.data.local.entity.HydrationLogEntity
import com.garnew.app.domain.text.CanonicalTags
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

data class HealthConnectSyncSummary(
    val success: Boolean,
    val mergedDays: Int,
    val weightRecords: Int,
    val activitiesMerged: Int,
    val errorMessage: String? = null
)

/**
 * Pure read-only, opt-in Android Health Connect client + DataSourceMerger.
 * Merges external records (smart scales, third-party gym apps, hydration) while preserving
 * existing Garmin watch telemetry (Body Battery, detailed Garmin HRV) whenever present.
 */
@Singleton
class HealthConnectDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dailyMetricDao: DailyMetricDao,
    private val bodyMetricDao: BodyMetricDao,
    private val hydrationDao: HydrationDao,
    private val activityDao: ActivityDao
) {

    companion object {
        val READ_PERMISSIONS: Set<String> = setOf(
            HealthPermission.getReadPermission(WeightRecord::class),
            HealthPermission.getReadPermission(BodyFatRecord::class),
            HealthPermission.getReadPermission(BloodPressureRecord::class),
            HealthPermission.getReadPermission(SleepSessionRecord::class),
            HealthPermission.getReadPermission(RestingHeartRateRecord::class),
            HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(ExerciseSessionRecord::class),
            HealthPermission.getReadPermission(HydrationRecord::class)
        )
    }

    fun checkAvailability(): HealthConnectAvailability = runCatching {
        when (HealthConnectClient.getSdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.UPDATE_REQUIRED
            else -> HealthConnectAvailability.UNAVAILABLE
        }
    }.getOrDefault(HealthConnectAvailability.UNAVAILABLE)

    suspend fun hasAllPermissions(): Boolean {
        if (checkAvailability() != HealthConnectAvailability.AVAILABLE) return false
        return runCatching {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(READ_PERMISSIONS)
        }.getOrDefault(false)
    }

    suspend fun hasAnyPermission(): Boolean {
        if (checkAvailability() != HealthConnectAvailability.AVAILABLE) return false
        return runCatching {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            READ_PERMISSIONS.any { it in granted }
        }.getOrDefault(false)
    }

    /**
     * Reads opted-in Health Connect records for the last [days] days and merges them
     * cleanly into Room via [DataSourceMerger] logic without clobbering Garmin watch metrics.
     */
    suspend fun syncAndMerge(days: Int = 30): HealthConnectSyncSummary {
        if (checkAvailability() != HealthConnectAvailability.AVAILABLE) {
            return HealthConnectSyncSummary(false, 0, 0, 0, "Health Connect unavailable")
        }

        return runCatching {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            val end = Instant.now()
            val start = end.minus(Duration.ofDays(days.toLong()))
            val range = TimeRangeFilter.between(start, end)
            val zone = ZoneId.systemDefault()

            // 1. Body Composition & Blood Pressure (always safe to upsert from smart scales)
            val weightByDate = mutableMapOf<LocalDate, Double>()
            val fatByDate = mutableMapOf<LocalDate, Double>()
            val bpByDate = mutableMapOf<LocalDate, Pair<Int, Int>>()

            if (HealthPermission.getReadPermission(WeightRecord::class) in granted) {
                client.readRecords(ReadRecordsRequest(WeightRecord::class, range)).records.forEach { rec ->
                    val d = rec.time.atZone(zone).toLocalDate()
                    weightByDate[d] = (rec.weight.inKilograms * 10.0).roundToInt() / 10.0
                }
            }
            if (HealthPermission.getReadPermission(BodyFatRecord::class) in granted) {
                client.readRecords(ReadRecordsRequest(BodyFatRecord::class, range)).records.forEach { rec ->
                    val d = rec.time.atZone(zone).toLocalDate()
                    fatByDate[d] = (rec.percentage.value * 10.0).roundToInt() / 10.0
                }
            }
            if (HealthPermission.getReadPermission(BloodPressureRecord::class) in granted) {
                client.readRecords(ReadRecordsRequest(BloodPressureRecord::class, range)).records.forEach { rec ->
                    val d = rec.time.atZone(zone).toLocalDate()
                    bpByDate[d] = rec.systolic.inMillimetersOfMercury.roundToInt() to
                        rec.diastolic.inMillimetersOfMercury.roundToInt()
                }
            }

            val existingBodies = bodyMetricDao.getAll().associateBy { it.dateIso }
            val mergedBodies = weightByDate.map { (date, kg) ->
                val prev = existingBodies[date.toString()]
                val bp = bpByDate[date]
                BodyMetricEntity(
                    dateIso = date.toString(),
                    weightKg = kg,
                    bodyFatPct = fatByDate[date] ?: prev?.bodyFatPct,
                    muscleMassKg = prev?.muscleMassKg,
                    systolicMmHg = bp?.first ?: prev?.systolicMmHg,
                    diastolicMmHg = bp?.second ?: prev?.diastolicMmHg,
                    source = "HEALTH_CONNECT"
                )
            }
            if (mergedBodies.isNotEmpty()) bodyMetricDao.upsertAll(mergedBodies)

            // 2. Hydration records (deduplicated by timestamp)
            if (HealthPermission.getReadPermission(HydrationRecord::class) in granted) {
                val existingTs = hydrationDao.getAll().map { it.timestampEpochMs }.toSet()
                val newHydro = client.readRecords(ReadRecordsRequest(HydrationRecord::class, range)).records
                    .mapNotNull { rec ->
                        val ts = rec.startTime.toEpochMilli()
                        if (ts in existingTs) return@mapNotNull null
                        val ml = rec.volume.inMilliliters.roundToInt()
                        if (ml <= 0) return@mapNotNull null
                        HydrationLogEntity(
                            dateIso = rec.startTime.atZone(zone).toLocalDate().toString(),
                            timestampEpochMs = ts,
                            amountMl = ml,
                            source = "HEALTH_CONNECT"
                        )
                    }
                if (newHydro.isNotEmpty()) hydrationDao.insertAll(newHydro)
            }

            // 3. Daily Metrics merge (Garmin watch data wins if date already exists; HC fills gaps!)
            val stepsByDate = mutableMapOf<LocalDate, Int>()
            val rhrByDate = mutableMapOf<LocalDate, MutableList<Int>>()
            val hrvByDate = mutableMapOf<LocalDate, MutableList<Double>>()
            val sleepByDate = mutableMapOf<LocalDate, Int>()

            if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
                client.readRecords(ReadRecordsRequest(StepsRecord::class, range)).records.forEach { rec ->
                    val d = rec.startTime.atZone(zone).toLocalDate()
                    stepsByDate[d] = (stepsByDate[d] ?: 0) + rec.count.toInt()
                }
            }
            if (HealthPermission.getReadPermission(RestingHeartRateRecord::class) in granted) {
                client.readRecords(ReadRecordsRequest(RestingHeartRateRecord::class, range)).records.forEach { rec ->
                    val d = rec.time.atZone(zone).toLocalDate()
                    rhrByDate.getOrPut(d) { mutableListOf() }.add(rec.beatsPerMinute.toInt())
                }
            }
            if (HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class) in granted) {
                client.readRecords(ReadRecordsRequest(HeartRateVariabilityRmssdRecord::class, range)).records.forEach { rec ->
                    val d = rec.time.atZone(zone).toLocalDate()
                    hrvByDate.getOrPut(d) { mutableListOf() }.add(rec.heartRateVariabilityMillis)
                }
            }
            if (HealthPermission.getReadPermission(SleepSessionRecord::class) in granted) {
                client.readRecords(ReadRecordsRequest(SleepSessionRecord::class, range)).records.forEach { rec ->
                    val d = rec.endTime.atZone(zone).toLocalDate()
                    val mins = Duration.between(rec.startTime, rec.endTime).toMinutes().toInt().coerceAtLeast(0)
                    sleepByDate[d] = (sleepByDate[d] ?: 0) + mins
                }
            }

            val existingDaily = dailyMetricDao.getAll().associateBy { it.dateIso }
            val allHcDates = (stepsByDate.keys + rhrByDate.keys + hrvByDate.keys + sleepByDate.keys).sorted()
            val mergedDailies = mutableListOf<DailyMetricEntity>()
            for (d in allHcDates) {
                val key = d.toString()
                val existing = existingDaily[key]
                val hcSteps = stepsByDate[d]
                val hcRhr = rhrByDate[d]?.average()?.roundToInt()
                val hcHrv = hrvByDate[d]?.average()?.let { (it * 10.0).roundToInt() / 10.0 }
                val hcSleep = sleepByDate[d]

                if (existing != null) {
                    // Prefer Garmin data; fill only missing/zero values
                    val updated = existing.copy(
                        steps = if (existing.steps == 0 && hcSteps != null) hcSteps else existing.steps,
                        rhr = if (existing.rhr == 0 && hcRhr != null) hcRhr else existing.rhr,
                        hrv = if (existing.hrv <= 0.0 && hcHrv != null) hcHrv else existing.hrv,
                        sleepDurationMin = if (existing.sleepDurationMin == 0 && hcSleep != null) hcSleep else existing.sleepDurationMin
                    )
                    if (updated != existing) mergedDailies += updated
                } else {
                    val sleepMin = (hcSleep ?: 430).coerceIn(180, 720)
                    val deepMin = (sleepMin * 0.19).roundToInt()
                    val remMin = (sleepMin * 0.22).roundToInt()
                    mergedDailies += DailyMetricEntity(
                        dateIso = key,
                        steps = hcSteps ?: 0,
                        rhr = (hcRhr ?: 58).coerceIn(38, 120),
                        hrv = (hcHrv ?: 56.0).coerceIn(12.0, 200.0),
                        sleepDurationMin = sleepMin,
                        deepSleepMin = deepMin,
                        remSleepMin = remMin,
                        lightSleepMin = (sleepMin - deepMin - remMin).coerceAtLeast(60),
                        awakeMin = 18,
                        bedtimeOffsetMin = -45,
                        wakeTimeMin = ((-45 + sleepMin + 1440) % 1440),
                        bodyBatteryMorning = 75,
                        bodyBatteryMin = 28,
                        bodyBatteryMax = 78,
                        avgStress = 28,
                        nightStress = 16,
                        respirationRate = 14.0,
                        spo2 = 96.8,
                        intensityMinutesModerate = 20,
                        intensityMinutesVigorous = 0
                    )
                }
            }
            if (mergedDailies.isNotEmpty()) dailyMetricDao.upsertAll(mergedDailies)

            // 4. Exercise sessions (append external workouts not already imported)
            var activitiesAdded = 0
            if (HealthPermission.getReadPermission(ExerciseSessionRecord::class) in granted) {
                val existingIds = activityDao.getAll().map { it.id }.toSet()
                val hcActs = client.readRecords(ReadRecordsRequest(ExerciseSessionRecord::class, range)).records
                    .mapNotNull { rec ->
                        val id = "hc_${rec.metadata.id}"
                        if (id in existingIds) return@mapNotNull null
                        val durMin = Duration.between(rec.startTime, rec.endTime).toMinutes().toInt().coerceAtLeast(1)
                        val type = mapExerciseType(rec.exerciseType)
                        ActivityEntity(
                            id = id,
                            dateIso = rec.startTime.atZone(zone).toLocalDate().toString(),
                            name = rec.title?.takeIf { it.isNotBlank() } ?: type,
                            type = type,
                            durationMin = durMin,
                            distanceMeters = 0.0,
                            avgHr = 132,
                            calories = (durMin * 7.5).roundToInt(),
                            trainingLoad = (durMin * 1.25).roundToInt().coerceIn(15, 220),
                            source = "HEALTH_CONNECT"
                        )
                    }
                if (hcActs.isNotEmpty()) {
                    activityDao.upsertAll(hcActs)
                    activitiesAdded = hcActs.size
                }
            }

            HealthConnectSyncSummary(
                success = true,
                mergedDays = mergedDailies.size,
                weightRecords = mergedBodies.size,
                activitiesMerged = activitiesAdded
            )
        }.getOrElse { err ->
            HealthConnectSyncSummary(false, 0, 0, 0, err.localizedMessage ?: "Health Connect error")
        }
    }

    private fun mapExerciseType(type: Int): String = when (type) {
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> CanonicalTags.ACT_TYPE_RUNNING
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING,
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> CanonicalTags.ACT_TYPE_WALKING
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING,
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> CanonicalTags.ACT_TYPE_CYCLING
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL,
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> CanonicalTags.ACT_TYPE_SWIMMING
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA,
        ExerciseSessionRecord.EXERCISE_TYPE_PILATES -> CanonicalTags.ACT_TYPE_YOGA
        else -> CanonicalTags.ACT_TYPE_STRENGTH
    }
}
