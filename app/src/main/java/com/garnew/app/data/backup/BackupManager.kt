package com.garnew.app.data.backup

import android.content.Context
import android.net.Uri
import com.garnew.app.R
import com.garnew.app.data.local.dao.ActivityDao
import com.garnew.app.data.local.dao.AiReviewDao
import com.garnew.app.data.local.dao.BodyMetricDao
import com.garnew.app.data.local.dao.CaffeineDao
import com.garnew.app.data.local.dao.CustomTagDao
import com.garnew.app.data.local.dao.CycleDao
import com.garnew.app.data.local.dao.DailyMetricDao
import com.garnew.app.data.local.dao.GearDao
import com.garnew.app.data.local.dao.HydrationDao
import com.garnew.app.data.local.dao.IllnessEpisodeDao
import com.garnew.app.data.local.dao.JournalDao
import com.garnew.app.data.local.dao.NapDao
import com.garnew.app.data.local.dao.PainLogDao
import com.garnew.app.data.local.dao.StrengthDao
import com.garnew.app.data.local.dao.SupplementDao
import com.garnew.app.data.local.entity.ActivityEntity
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
import com.garnew.app.data.preferences.UserPreferencesRepository
import com.garnew.app.data.text.AndroidGarnewTextProvider
import com.garnew.app.domain.model.AlgorithmConfig
import com.garnew.app.domain.model.AppLanguage
import com.garnew.app.domain.model.ColorPaletteId
import com.garnew.app.domain.model.Gender
import com.garnew.app.domain.model.HrZoneConfig
import com.garnew.app.domain.model.HrZoneMethod
import com.garnew.app.domain.model.LocalAiConfig
import com.garnew.app.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pretty-printed, versioned JSON backup (`schemaVersion = 2`, backward-compatible with `v1`) via Android SAF.
 * SECURITY: Never exports the encrypted Garmin Personal API key in plain text.
 */
@Serializable
data class GarnewBackupPayload(
    val schemaVersion: Int = 3,
    val exportedAtIso: String,
    val profileBirthDateIso: String,
    val profileGender: String,
    val profileSleepGoalHours: Double,
    val themeMode: String = ThemeMode.SYSTEM.name,
    val colorPalette: String = ColorPaletteId.DYNAMIC.name,
    val amoledTrueBlack: Boolean = false,
    val appLanguage: String = AppLanguage.SYSTEM.name,
    val hrZoneMethod: String = HrZoneMethod.HRR_KARVONEN.name,
    val hrMaxBpm: Int = 188,
    val hrLthrBpm: Int = 170,
    val hrCustomUpperBounds: List<Int> = emptyList(),
    val waterBaseGoalMl: Int = 2200,
    val caffeineHalfLifeHours: Double = 5.0,
    val cycleTrackingEnabled: Boolean = false,
    val cycleTypicalLengthDays: Int = 28,
    val supportPromptDismissedForever: Boolean = false,
    val supportPromptShownCount: Int = 0,
    val lastSupportPromptEpochMs: Long = 0L,
    val dailyMetrics: List<BackupDailyMetric>,
    val activities: List<BackupActivity>,
    val journalEntries: List<BackupJournalEntry>,
    val customTags: List<BackupCustomTag>,
    val illnessEpisodes: List<BackupIllnessEpisode>,
    val gearItems: List<BackupGearItem> = emptyList(),
    val bodyMetrics: List<BackupBodyMetric> = emptyList(),
    val hydrationLogs: List<BackupHydrationLog> = emptyList(),
    val caffeineLogs: List<BackupCaffeineLog> = emptyList(),
    val cycleLogs: List<BackupCycleLog> = emptyList(),
    val supplements: List<BackupSupplement> = emptyList(),
    val supplementIntakes: List<BackupSupplementIntake> = emptyList(),
    val painLogs: List<BackupPainLog> = emptyList(),
    val napLogs: List<BackupNapLog> = emptyList(),
    val strengthSets: List<BackupStrengthSet> = emptyList(),
    val algorithmConfig: AlgorithmConfig? = null,
    val aiReviews: List<BackupAiReview> = emptyList(),
    val localAiConfig: LocalAiConfig? = null
)

@Serializable
data class BackupDailyMetric(
    val dateIso: String,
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

@Serializable
data class BackupActivity(
    val id: String,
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

@Serializable
data class BackupGearItem(
    val id: String,
    val name: String,
    val category: String,
    val defaultActivityType: String,
    val maxDistanceKm: Double,
    val initialDistanceKm: Double = 0.0,
    val isArchived: Boolean = false
)

@Serializable
data class BackupJournalEntry(
    val dateIso: String,
    val habitsCsv: String,
    val symptomsCsv: String,
    val note: String,
    val isSickDay: Boolean,
    val updatedAtEpochMs: Long
)

@Serializable
data class BackupCustomTag(
    val id: String,
    val label: String,
    val category: String,
    val isHidden: Boolean,
    val isDefault: Boolean
)

@Serializable
data class BackupIllnessEpisode(
    val id: Long,
    val startDateIso: String,
    val endDateIso: String?,
    val symptomsCsv: String,
    val note: String,
    val followUpScheduledAtEpochMs: Long?,
    val isActive: Boolean
)

@Serializable
data class BackupBodyMetric(
    val dateIso: String,
    val weightKg: Double,
    val bodyFatPct: Double? = null,
    val muscleMassKg: Double? = null,
    val systolicMmHg: Int? = null,
    val diastolicMmHg: Int? = null,
    val source: String = "MANUAL"
)

@Serializable
data class BackupHydrationLog(
    val dateIso: String,
    val timestampEpochMs: Long,
    val amountMl: Int,
    val source: String = "MANUAL"
)

@Serializable
data class BackupCaffeineLog(
    val dateIso: String,
    val timestampEpochMs: Long,
    val amountMg: Int,
    val label: String
)

@Serializable
data class BackupCycleLog(
    val dateIso: String,
    val isPeriodDay: Boolean = true,
    val flowLevel: Int = 2,
    val note: String = ""
)

@Serializable
data class BackupSupplement(
    val id: String,
    val name: String,
    val dosage: String = "",
    val timeOfDay: String = "EVENING",
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val isArchived: Boolean = false
)

@Serializable
data class BackupSupplementIntake(
    val id: String,
    val dateIso: String,
    val supplementId: String,
    val taken: Boolean = true,
    val takenAtEpochMs: Long = 0L
)

@Serializable
data class BackupPainLog(
    val dateIso: String,
    val region: String,
    val severity: Int,
    val activityId: String? = null,
    val gearId: String? = null,
    val note: String = ""
)

@Serializable
data class BackupNapLog(
    val dateIso: String,
    val timestampEpochMs: Long,
    val durationMin: Int,
    val note: String = ""
)

@Serializable
data class BackupStrengthSet(
    val dateIso: String,
    val timestampEpochMs: Long,
    val exerciseKey: String,
    val exerciseName: String,
    val muscleGroup: String,
    val setsCount: Int,
    val reps: Int,
    val weightKg: Double,
    val rpe: Int = 7
)

@Serializable
data class BackupAiReview(
    val dateIso: String,
    val timestampEpochMs: Long,
    val kind: String,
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

@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dailyMetricDao: DailyMetricDao,
    private val activityDao: ActivityDao,
    private val journalDao: JournalDao,
    private val customTagDao: CustomTagDao,
    private val illnessEpisodeDao: IllnessEpisodeDao,
    private val gearDao: GearDao,
    private val bodyMetricDao: BodyMetricDao,
    private val hydrationDao: HydrationDao,
    private val caffeineDao: CaffeineDao,
    private val cycleDao: CycleDao,
    private val supplementDao: SupplementDao,
    private val painLogDao: PainLogDao,
    private val napDao: NapDao,
    private val strengthDao: StrengthDao,
    private val aiReviewDao: AiReviewDao,
    private val preferencesRepository: UserPreferencesRepository,
    private val text: AndroidGarnewTextProvider,
    private val json: Json
) {
    suspend fun exportToUri(uri: Uri): Result<String> = runCatching {
        val prefs = preferencesRepository.getSnapshot()
        val payload = GarnewBackupPayload(
            schemaVersion = 3,
            exportedAtIso = Instant.now().toString(),
            profileBirthDateIso = prefs.profile.birthDate.toString(),
            profileGender = prefs.profile.gender.name,
            profileSleepGoalHours = prefs.profile.sleepGoalHours,
            themeMode = prefs.themeMode.name,
            colorPalette = prefs.colorPalette.name,
            amoledTrueBlack = prefs.amoledTrueBlack,
            appLanguage = prefs.appLanguage.name,
            hrZoneMethod = prefs.hrZoneConfig.method.name,
            hrMaxBpm = prefs.hrZoneConfig.maxHr,
            hrLthrBpm = prefs.hrZoneConfig.lthr,
            hrCustomUpperBounds = prefs.hrZoneConfig.customUpperBounds,
            waterBaseGoalMl = prefs.waterBaseGoalMl,
            caffeineHalfLifeHours = prefs.caffeineHalfLifeHours,
            cycleTrackingEnabled = prefs.cycleTrackingEnabled,
            cycleTypicalLengthDays = prefs.cycleTypicalLengthDays,
            supportPromptDismissedForever = prefs.supportPromptDismissedForever,
            supportPromptShownCount = prefs.supportPromptShownCount,
            lastSupportPromptEpochMs = prefs.lastSupportPromptEpochMs,
            dailyMetrics = dailyMetricDao.getAll().map {
                BackupDailyMetric(
                    dateIso = it.dateIso,
                    steps = it.steps,
                    rhr = it.rhr,
                    hrv = it.hrv,
                    sleepDurationMin = it.sleepDurationMin,
                    deepSleepMin = it.deepSleepMin,
                    remSleepMin = it.remSleepMin,
                    lightSleepMin = it.lightSleepMin,
                    awakeMin = it.awakeMin,
                    bedtimeOffsetMin = it.bedtimeOffsetMin,
                    wakeTimeMin = it.wakeTimeMin,
                    bodyBatteryMorning = it.bodyBatteryMorning,
                    bodyBatteryMin = it.bodyBatteryMin,
                    bodyBatteryMax = it.bodyBatteryMax,
                    avgStress = it.avgStress,
                    nightStress = it.nightStress,
                    respirationRate = it.respirationRate,
                    spo2 = it.spo2,
                    intensityMinutesModerate = it.intensityMinutesModerate,
                    intensityMinutesVigorous = it.intensityMinutesVigorous
                )
            },
            activities = activityDao.getAll().map {
                BackupActivity(
                    id = it.id,
                    dateIso = it.dateIso,
                    name = it.name,
                    type = it.type,
                    durationMin = it.durationMin,
                    distanceMeters = it.distanceMeters,
                    avgHr = it.avgHr,
                    calories = it.calories,
                    trainingLoad = it.trainingLoad,
                    maxHr = it.maxHr,
                    elevationGainMeters = it.elevationGainMeters,
                    avgCadence = it.avgCadence,
                    avgPowerWatts = it.avgPowerWatts,
                    vo2MaxEstimate = it.vo2MaxEstimate,
                    aerobicEffect = it.aerobicEffect,
                    anaerobicEffect = it.anaerobicEffect,
                    rpe = it.rpe,
                    feeling = it.feeling,
                    gearId = it.gearId,
                    gpsPointsJson = it.gpsPointsJson,
                    splitsJson = it.splitsJson,
                    seriesJson = it.seriesJson,
                    source = it.source
                )
            },
            journalEntries = journalDao.getAll().map {
                BackupJournalEntry(
                    dateIso = it.dateIso,
                    habitsCsv = it.habitsCsv,
                    symptomsCsv = it.symptomsCsv,
                    note = it.note,
                    isSickDay = it.isSickDay,
                    updatedAtEpochMs = it.updatedAtEpochMs
                )
            },
            customTags = customTagDao.getAll().map {
                BackupCustomTag(
                    id = it.id,
                    label = it.label,
                    category = it.category,
                    isHidden = it.isHidden,
                    isDefault = it.isDefault
                )
            },
            illnessEpisodes = illnessEpisodeDao.getAll().map {
                BackupIllnessEpisode(
                    id = it.id,
                    startDateIso = it.startDateIso,
                    endDateIso = it.endDateIso,
                    symptomsCsv = it.symptomsCsv,
                    note = it.note,
                    followUpScheduledAtEpochMs = it.followUpScheduledAtEpochMs,
                    isActive = it.isActive
                )
            },
            gearItems = gearDao.getAll().map {
                BackupGearItem(
                    id = it.id,
                    name = it.name,
                    category = it.category,
                    defaultActivityType = it.defaultActivityType,
                    maxDistanceKm = it.maxDistanceKm,
                    initialDistanceKm = it.initialDistanceKm,
                    isArchived = it.isArchived
                )
            },
            bodyMetrics = bodyMetricDao.getAll().map {
                BackupBodyMetric(it.dateIso, it.weightKg, it.bodyFatPct, it.muscleMassKg, it.systolicMmHg, it.diastolicMmHg, it.source)
            },
            hydrationLogs = hydrationDao.getAll().map {
                BackupHydrationLog(it.dateIso, it.timestampEpochMs, it.amountMl, it.source)
            },
            caffeineLogs = caffeineDao.getAll().map {
                BackupCaffeineLog(it.dateIso, it.timestampEpochMs, it.amountMg, it.label)
            },
            cycleLogs = if (prefs.cycleTrackingEnabled) {
                cycleDao.getAll().map { BackupCycleLog(it.dateIso, it.isPeriodDay, it.flowLevel, it.note) }
            } else emptyList(),
            supplements = supplementDao.getAll().map {
                BackupSupplement(it.id, it.name, it.dosage, it.timeOfDay, it.reminderEnabled, it.reminderHour, it.reminderMinute, it.isArchived)
            },
            supplementIntakes = supplementDao.getAllIntakes().map {
                BackupSupplementIntake(it.id, it.dateIso, it.supplementId, it.taken, it.takenAtEpochMs)
            },
            painLogs = painLogDao.getAll().map {
                BackupPainLog(it.dateIso, it.region, it.severity, it.activityId, it.gearId, it.note)
            },
            napLogs = napDao.getAll().map {
                BackupNapLog(it.dateIso, it.timestampEpochMs, it.durationMin, it.note)
            },
            strengthSets = strengthDao.getAll().map {
                BackupStrengthSet(it.dateIso, it.timestampEpochMs, it.exerciseKey, it.exerciseName, it.muscleGroup, it.setsCount, it.reps, it.weightKg, it.rpe)
            },
            algorithmConfig = prefs.algorithmConfig,
            aiReviews = aiReviewDao.getAll().map {
                BackupAiReview(
                    dateIso = it.dateIso,
                    timestampEpochMs = it.timestampEpochMs,
                    kind = it.kind,
                    title = it.title,
                    body = it.body,
                    modelName = it.modelName,
                    readinessAtTime = it.readinessAtTime,
                    hrvAtTime = it.hrvAtTime,
                    rhrAtTime = it.rhrAtTime,
                    sleepMinAtTime = it.sleepMinAtTime,
                    anomalyRiskPct = it.anomalyRiskPct,
                    sentAsNotification = it.sentAsNotification
                )
            },
            localAiConfig = prefs.localAiConfig.copy(activeModelPath = "", activeModelName = "")
        )

        val serialized = json.encodeToString(payload)
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(serialized.toByteArray(Charsets.UTF_8))
        } ?: error("Output stream unavailable")

        text.string(R.string.msg_backup_exported, payload.dailyMetrics.size, payload.journalEntries.size)
    }

    suspend fun importFromUri(uri: Uri): Result<String> = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("Input stream unavailable")

        val payload = json.decodeFromString<GarnewBackupPayload>(raw)

        val birthDate = runCatching { LocalDate.parse(payload.profileBirthDateIso) }
            .getOrDefault(LocalDate.of(1994, 5, 15))
        val gender = runCatching { Gender.valueOf(payload.profileGender) }
            .getOrDefault(Gender.MALE)
        preferencesRepository.updateProfile(birthDate, gender, payload.profileSleepGoalHours)

        val themeMode = runCatching { ThemeMode.valueOf(payload.themeMode) }.getOrDefault(ThemeMode.SYSTEM)
        val palette = runCatching { ColorPaletteId.valueOf(payload.colorPalette) }.getOrDefault(ColorPaletteId.DYNAMIC)
        val lang = runCatching { AppLanguage.valueOf(payload.appLanguage) }.getOrDefault(AppLanguage.SYSTEM)
        preferencesRepository.updateAppearance(
            themeMode = themeMode,
            colorPalette = palette,
            amoledTrueBlack = payload.amoledTrueBlack,
            appLanguage = lang
        )
        val hrMethod = runCatching { HrZoneMethod.valueOf(payload.hrZoneMethod) }
            .getOrDefault(HrZoneMethod.HRR_KARVONEN)
        preferencesRepository.updateHrZoneConfig(
            HrZoneConfig(
                method = hrMethod,
                maxHr = payload.hrMaxBpm,
                lthr = payload.hrLthrBpm,
                customUpperBounds = payload.hrCustomUpperBounds
            )
        )
        payload.algorithmConfig?.let { preferencesRepository.updateAlgorithmConfig(it) }
        payload.localAiConfig?.let { restored ->
            val current = preferencesRepository.getSnapshot().localAiConfig
            preferencesRepository.updateLocalAiConfig(
                restored.copy(
                    activeModelPath = current.activeModelPath,
                    activeModelName = current.activeModelName
                )
            )
        }
        preferencesRepository.restoreSupportPromptPreference(
            dismissedForever = payload.supportPromptDismissedForever,
            shownCount = payload.supportPromptShownCount,
            lastShownEpochMs = payload.lastSupportPromptEpochMs
        )
        preferencesRepository.updateWellnessPreferences(
            waterBaseGoalMl = payload.waterBaseGoalMl,
            caffeineHalfLifeHours = payload.caffeineHalfLifeHours,
            cycleTrackingEnabled = payload.cycleTrackingEnabled,
            cycleTypicalLengthDays = payload.cycleTypicalLengthDays
        )

        dailyMetricDao.clearAll()
        activityDao.clearAll()
        journalDao.clearAll()
        customTagDao.clearAll()
        illnessEpisodeDao.clearAll()
        gearDao.clearAll()
        bodyMetricDao.clearAll()
        hydrationDao.clearAll()
        caffeineDao.clearAll()
        cycleDao.clearAll()
        supplementDao.clearAllIntakes()
        supplementDao.clearAll()
        painLogDao.clearAll()
        napDao.clearAll()
        strengthDao.clearAll()
        aiReviewDao.clearAll()

        dailyMetricDao.upsertAll(payload.dailyMetrics.map {
            DailyMetricEntity(
                dateIso = it.dateIso,
                steps = it.steps,
                rhr = it.rhr,
                hrv = it.hrv,
                sleepDurationMin = it.sleepDurationMin,
                deepSleepMin = it.deepSleepMin,
                remSleepMin = it.remSleepMin,
                lightSleepMin = it.lightSleepMin,
                awakeMin = it.awakeMin,
                bedtimeOffsetMin = it.bedtimeOffsetMin,
                wakeTimeMin = it.wakeTimeMin,
                bodyBatteryMorning = it.bodyBatteryMorning,
                bodyBatteryMin = it.bodyBatteryMin,
                bodyBatteryMax = it.bodyBatteryMax,
                avgStress = it.avgStress,
                nightStress = it.nightStress,
                respirationRate = it.respirationRate,
                spo2 = it.spo2,
                intensityMinutesModerate = it.intensityMinutesModerate,
                intensityMinutesVigorous = it.intensityMinutesVigorous
            )
        })
        activityDao.upsertAll(payload.activities.map {
            ActivityEntity(
                id = it.id,
                dateIso = it.dateIso,
                name = it.name,
                type = it.type,
                durationMin = it.durationMin,
                distanceMeters = it.distanceMeters,
                avgHr = it.avgHr,
                calories = it.calories,
                trainingLoad = it.trainingLoad,
                maxHr = it.maxHr,
                elevationGainMeters = it.elevationGainMeters,
                avgCadence = it.avgCadence,
                avgPowerWatts = it.avgPowerWatts,
                vo2MaxEstimate = it.vo2MaxEstimate,
                aerobicEffect = it.aerobicEffect,
                anaerobicEffect = it.anaerobicEffect,
                rpe = it.rpe,
                feeling = it.feeling,
                gearId = it.gearId,
                gpsPointsJson = it.gpsPointsJson,
                splitsJson = it.splitsJson,
                seriesJson = it.seriesJson,
                source = it.source
            )
        })
        journalDao.upsertAll(payload.journalEntries.map {
            JournalEntryEntity(
                dateIso = it.dateIso,
                habitsCsv = it.habitsCsv,
                symptomsCsv = it.symptomsCsv,
                note = it.note,
                isSickDay = it.isSickDay,
                updatedAtEpochMs = it.updatedAtEpochMs
            )
        })
        customTagDao.upsertAll(payload.customTags.map {
            CustomTagEntity(
                id = it.id,
                label = it.label,
                category = it.category,
                isHidden = it.isHidden,
                isDefault = it.isDefault
            )
        })
        illnessEpisodeDao.upsertAll(payload.illnessEpisodes.map {
            IllnessEpisodeEntity(
                id = it.id,
                startDateIso = it.startDateIso,
                endDateIso = it.endDateIso,
                symptomsCsv = it.symptomsCsv,
                note = it.note,
                followUpScheduledAtEpochMs = it.followUpScheduledAtEpochMs,
                isActive = it.isActive
            )
        })
        gearDao.upsertAll(payload.gearItems.map {
            GearEntity(
                id = it.id,
                name = it.name,
                category = it.category,
                defaultActivityType = it.defaultActivityType,
                maxDistanceKm = it.maxDistanceKm,
                initialDistanceKm = it.initialDistanceKm,
                isArchived = it.isArchived,
                createdAtEpochMs = System.currentTimeMillis()
            )
        })
        bodyMetricDao.upsertAll(payload.bodyMetrics.map {
            BodyMetricEntity(it.dateIso, it.weightKg, it.bodyFatPct, it.muscleMassKg, it.systolicMmHg, it.diastolicMmHg, it.source)
        })
        hydrationDao.insertAll(payload.hydrationLogs.map {
            HydrationLogEntity(dateIso = it.dateIso, timestampEpochMs = it.timestampEpochMs, amountMl = it.amountMl, source = it.source)
        })
        caffeineDao.insertAll(payload.caffeineLogs.map {
            CaffeineLogEntity(dateIso = it.dateIso, timestampEpochMs = it.timestampEpochMs, amountMg = it.amountMg, label = it.label)
        })
        cycleDao.upsertAll(payload.cycleLogs.map {
            CycleLogEntity(it.dateIso, it.isPeriodDay, it.flowLevel, it.note)
        })
        supplementDao.upsertAll(payload.supplements.map {
            SupplementEntity(it.id, it.name, it.dosage, it.timeOfDay, it.reminderEnabled, it.reminderHour, it.reminderMinute, it.isArchived)
        })
        supplementDao.upsertIntakes(payload.supplementIntakes.map {
            SupplementIntakeEntity(it.id, it.dateIso, it.supplementId, it.taken, it.takenAtEpochMs)
        })
        painLogDao.insertAll(payload.painLogs.map {
            PainLogEntity(dateIso = it.dateIso, region = it.region, severity = it.severity, activityId = it.activityId, gearId = it.gearId, note = it.note)
        })
        napDao.insertAll(payload.napLogs.map {
            NapLogEntity(dateIso = it.dateIso, timestampEpochMs = it.timestampEpochMs, durationMin = it.durationMin, note = it.note)
        })
        strengthDao.insertAll(payload.strengthSets.map {
            StrengthSetEntity(
                dateIso = it.dateIso,
                timestampEpochMs = it.timestampEpochMs,
                exerciseKey = it.exerciseKey,
                exerciseName = it.exerciseName,
                muscleGroup = it.muscleGroup,
                setsCount = it.setsCount,
                reps = it.reps,
                weightKg = it.weightKg,
                rpe = it.rpe
            )
        })
        aiReviewDao.insertAll(payload.aiReviews.map {
            AiReviewEntity(
                dateIso = it.dateIso,
                timestampEpochMs = it.timestampEpochMs,
                kind = it.kind,
                title = it.title,
                body = it.body,
                modelName = it.modelName,
                readinessAtTime = it.readinessAtTime,
                hrvAtTime = it.hrvAtTime,
                rhrAtTime = it.rhrAtTime,
                sleepMinAtTime = it.sleepMinAtTime,
                anomalyRiskPct = it.anomalyRiskPct,
                sentAsNotification = it.sentAsNotification
            )
        })

        val activeEpisode = payload.illnessEpisodes.any { it.isActive }
        preferencesRepository.setRecoveryMode(activeEpisode)

        text.string(R.string.msg_backup_imported, payload.dailyMetrics.size, payload.journalEntries.size)
    }
}
