package com.garnew.app.data.repository

import android.net.Uri
import com.garnew.app.data.backup.BackupManager
import com.garnew.app.data.importer.LocalActivityImporter
import com.garnew.app.data.local.dao.ActivityDao
import com.garnew.app.data.local.dao.AiChatDao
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
import com.garnew.app.data.local.encodeTags
import com.garnew.app.data.local.entity.AiChatMessageEntity
import com.garnew.app.data.local.entity.AiReviewEntity
import com.garnew.app.data.local.entity.BodyMetricEntity
import com.garnew.app.data.local.entity.CaffeineLogEntity
import com.garnew.app.data.local.entity.CustomTagEntity
import com.garnew.app.data.local.entity.CycleLogEntity
import com.garnew.app.data.local.entity.GearEntity
import com.garnew.app.data.local.entity.HydrationLogEntity
import com.garnew.app.data.local.entity.IllnessEpisodeEntity
import com.garnew.app.data.local.entity.JournalEntryEntity
import com.garnew.app.data.local.entity.NapLogEntity
import com.garnew.app.data.local.entity.PainLogEntity
import com.garnew.app.data.local.entity.StrengthSetEntity
import com.garnew.app.data.local.entity.SupplementEntity
import com.garnew.app.data.local.entity.SupplementIntakeEntity
import com.garnew.app.data.local.toDomain
import com.garnew.app.data.preferences.UserPreferences
import com.garnew.app.data.preferences.UserPreferencesRepository
import com.garnew.app.data.source.DefaultTagsCatalog
import com.garnew.app.data.source.GarminApiDiagnostics
import com.garnew.app.data.source.GarminPersonalApiDataSource
import com.garnew.app.data.source.HealthConnectAvailability
import com.garnew.app.data.source.HealthConnectDataSource
import com.garnew.app.data.source.HealthConnectSyncSummary
import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.AiChatMessage
import com.garnew.app.domain.model.AiReviewKind
import com.garnew.app.domain.model.AiReviewRecord
import com.garnew.app.domain.model.AlgorithmConfig
import com.garnew.app.domain.model.AppLanguage
import com.garnew.app.domain.model.BodyMetric
import com.garnew.app.domain.model.BodyRegion
import com.garnew.app.domain.model.CaffeineLog
import com.garnew.app.domain.model.ColorPaletteId
import com.garnew.app.domain.model.ConnectionTestResult
import com.garnew.app.domain.model.CustomTag
import com.garnew.app.domain.model.CycleLog
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.GearCategory
import com.garnew.app.domain.model.GearItem
import com.garnew.app.domain.model.Gender
import com.garnew.app.domain.model.HrZoneConfig
import com.garnew.app.domain.model.HydrationLog
import com.garnew.app.domain.model.IllnessEpisode
import com.garnew.app.domain.model.JournalEntry
import com.garnew.app.domain.model.LocalAiConfig
import com.garnew.app.domain.model.MuscleGroup
import com.garnew.app.domain.model.NapLog
import com.garnew.app.domain.model.PainLog
import com.garnew.app.domain.model.StrengthSetLog
import com.garnew.app.domain.model.SupplementIntake
import com.garnew.app.domain.model.SupplementItem
import com.garnew.app.domain.model.SupplementTimeOfDay
import com.garnew.app.domain.model.SyncResult
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.model.ThemeMode
import com.garnew.app.domain.text.CanonicalTags
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GarnewRepository @Inject constructor(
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
    private val aiChatDao: AiChatDao,
    private val preferencesRepository: UserPreferencesRepository,
    private val apiDataSource: GarminPersonalApiDataSource,
    private val healthConnectDataSource: HealthConnectDataSource,
    private val localActivityImporter: LocalActivityImporter,
    private val backupManager: BackupManager
) {
    val dailyMetricsFlow: Flow<List<DailyMetric>> =
        dailyMetricDao.observeAll().map { list -> list.map { it.toDomain() } }

    val activitiesFlow: Flow<List<ActivityRecord>> =
        activityDao.observeAll().map { list -> list.map { it.toDomain() } }

    val journalEntriesFlow: Flow<List<JournalEntry>> =
        journalDao.observeAll().map { list -> list.map { it.toDomain() } }

    val customTagsFlow: Flow<List<CustomTag>> =
        customTagDao.observeAll().map { list -> list.map { it.toDomain() } }

    val illnessEpisodesFlow: Flow<List<IllnessEpisode>> =
        illnessEpisodeDao.observeAll().map { list -> list.map { it.toDomain() } }

    val gearItemsFlow: Flow<List<GearItem>> =
        gearDao.observeAll().map { list -> list.map { it.toDomain() } }

    val bodyMetricsFlow: Flow<List<BodyMetric>> =
        bodyMetricDao.observeAll().map { list -> list.map { it.toDomain() } }

    val hydrationLogsFlow: Flow<List<HydrationLog>> =
        hydrationDao.observeAll().map { list -> list.map { it.toDomain() } }

    val caffeineLogsFlow: Flow<List<CaffeineLog>> =
        caffeineDao.observeAll().map { list -> list.map { it.toDomain() } }

    val cycleLogsFlow: Flow<List<CycleLog>> =
        cycleDao.observeAll().map { list -> list.map { it.toDomain() } }

    val supplementsFlow: Flow<List<SupplementItem>> =
        supplementDao.observeAll().map { list -> list.map { it.toDomain() } }

    val supplementIntakesFlow: Flow<List<SupplementIntake>> =
        supplementDao.observeIntakes().map { list -> list.map { it.toDomain() } }

    val painLogsFlow: Flow<List<PainLog>> =
        painLogDao.observeAll().map { list -> list.map { it.toDomain() } }

    val napLogsFlow: Flow<List<NapLog>> =
        napDao.observeAll().map { list -> list.map { it.toDomain() } }

    val strengthSetsFlow: Flow<List<StrengthSetLog>> =
        strengthDao.observeAll().map { list -> list.map { it.toDomain() } }

    val aiReviewsFlow: Flow<List<AiReviewRecord>> =
        aiReviewDao.observeAll().map { list -> list.map { it.toDomain() } }

    val aiChatMessagesFlow: Flow<List<AiChatMessage>> =
        aiChatDao.observeAll().map { list -> list.map { it.toDomain() } }

    val preferencesFlow: Flow<UserPreferences> = preferencesRepository.preferencesFlow

    val apiDiagnosticsFlow: Flow<GarminApiDiagnostics?> = apiDataSource.lastDiagnostics

    suspend fun getSnapshotDailyMetrics(): List<DailyMetric> =
        dailyMetricDao.getAll().map { it.toDomain() }

    suspend fun getSnapshotActivities(): List<ActivityRecord> =
        activityDao.getAll().map { it.toDomain() }

    suspend fun getSnapshotJournalEntries(): List<JournalEntry> =
        journalDao.getAll().map { it.toDomain() }

    suspend fun getSnapshotBodyMetrics(): List<BodyMetric> =
        bodyMetricDao.getAll().map { it.toDomain() }

    suspend fun getSnapshotPainLogs(): List<PainLog> =
        painLogDao.getAll().map { it.toDomain() }

    suspend fun getTodayWaterTotalMl(date: LocalDate = LocalDate.now()): Int =
        hydrationDao.getTotalForDate(date.toString())

    suspend fun getSnapshotPreferences(): UserPreferences =
        preferencesRepository.getSnapshot()

    suspend fun ensureInitialized() {
        preferencesRepository.ensureFirstInstallTimestamp()
        if (customTagDao.count() == 0) {
            customTagDao.upsertAll(DefaultTagsCatalog.DEFAULT_TAGS)
        }
        // One-time cleanup on upgrade from earlier versions that had Demo Mode active.
        if (preferencesRepository.consumeLegacyDemoModePurgeFlag()) {
            clearAllLocalData()
        }
    }

    /**
     * Wipes all local metrics, activities, journal entries, gear, supplements, naps, strength sets,
     * and wellness logs so the user can start from a 100% clean slate.
     * Preserves user profile, appearance, custom tag definitions, encrypted API token, and algorithm settings.
     */
    suspend fun clearAllLocalData() {
        dailyMetricDao.clearAll()
        activityDao.clearAll()
        journalDao.clearAll()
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
        aiChatDao.clearAll()
        preferencesRepository.setRecoveryMode(false)
        preferencesRepository.updateSyncStatus(0L, "")
    }

    suspend fun syncNow(days: Int = 45): SyncResult {
        val result = apiDataSource.syncDays(days)
        preferencesRepository.updateSyncStatus(System.currentTimeMillis(), result.message)
        return result
    }

    suspend fun testConnection(): ConnectionTestResult {
        return apiDataSource.testConnection()
    }

    suspend fun saveJournalCheckIn(
        date: LocalDate,
        habits: List<String>,
        symptoms: List<String>,
        note: String,
        isSickDay: Boolean
    ) {
        val entity = JournalEntryEntity(
            dateIso = date.toString(),
            habitsCsv = encodeTags(habits.map(CanonicalTags::canonicalize)),
            symptomsCsv = encodeTags(symptoms.map(CanonicalTags::canonicalize)),
            note = note.trim(),
            isSickDay = isSickDay,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        journalDao.upsert(entity)
    }

    suspend fun logQuickRadarAction(
        symptomOrHabitLabel: String?,
        activateRecoveryMode: Boolean,
        note: String
    ) {
        logQuickSymptoms(
            newSymptoms = listOfNotNull(symptomOrHabitLabel?.takeIf { it.isNotBlank() }),
            activateRecoveryMode = activateRecoveryMode,
            note = note
        )
    }

    suspend fun logQuickSymptoms(
        newSymptoms: List<String>,
        activateRecoveryMode: Boolean,
        note: String
    ) {
        val today = LocalDate.now()
        val existing = journalDao.getByDate(today.toString())?.toDomain()
        val habits = existing?.habits.orEmpty().map(CanonicalTags::canonicalize).toMutableList()
        val symptoms = existing?.symptoms.orEmpty().map(CanonicalTags::canonicalize).toMutableList()

        newSymptoms.map(CanonicalTags::canonicalize).filter { it.isNotEmpty() }.forEach { key ->
            if (key !in symptoms) symptoms.add(key)
        }

        val combinedNote = listOfNotNull(
            existing?.note?.takeIf { it.isNotBlank() },
            note.takeIf { it.isNotBlank() }
        ).distinct().joinToString(" • ")

        saveJournalCheckIn(
            date = today,
            habits = habits,
            symptoms = symptoms,
            note = combinedNote,
            isSickDay = activateRecoveryMode || (existing?.isSickDay == true)
        )

        if (activateRecoveryMode) {
            setRecoveryMode(
                active = true,
                symptoms = symptoms.ifEmpty { listOf(CanonicalTags.SYM_COLD) },
                note = combinedNote
            )
        }
    }

    suspend fun setRecoveryMode(
        active: Boolean,
        symptoms: List<String> = emptyList(),
        note: String = ""
    ) {
        val today = LocalDate.now()
        preferencesRepository.setRecoveryMode(active)
        if (active) {
            val canonicalSymptoms = symptoms.map(CanonicalTags::canonicalize).ifEmpty { listOf(CanonicalTags.SYM_COLD) }
            val activeEpisode = illnessEpisodeDao.getActive()
            if (activeEpisode == null) {
                val followUpAt = System.currentTimeMillis() + 48L * 3600L * 1000L
                illnessEpisodeDao.insert(
                    IllnessEpisodeEntity(
                        startDateIso = today.toString(),
                        endDateIso = null,
                        symptomsCsv = encodeTags(canonicalSymptoms),
                        note = note,
                        followUpScheduledAtEpochMs = followUpAt,
                        isActive = true
                    )
                )
            }
            val existingJournal = journalDao.getByDate(today.toString())?.toDomain()
            val mergedSymptoms = (existingJournal?.symptoms.orEmpty().map(CanonicalTags::canonicalize) + canonicalSymptoms).distinct()
            saveJournalCheckIn(
                date = today,
                habits = existingJournal?.habits.orEmpty(),
                symptoms = mergedSymptoms,
                note = existingJournal?.note.orEmpty().ifBlank { note },
                isSickDay = true
            )
        } else {
            illnessEpisodeDao.closeActiveEpisodes(today.toString())
        }
    }

    suspend fun addCustomTag(label: String, category: TagCategory) {
        val clean = label.trim()
        if (clean.isEmpty()) return
        customTagDao.upsert(
            CustomTagEntity(
                id = "custom_${UUID.randomUUID()}",
                label = clean,
                category = category.name,
                isHidden = false,
                isDefault = false
            )
        )
    }

    suspend fun setTagHidden(id: String, hidden: Boolean) {
        customTagDao.setHidden(id, hidden)
    }

    suspend fun deleteCustomTag(id: String) {
        customTagDao.deleteCustom(id)
    }

    suspend fun updateProfile(birthDate: LocalDate, gender: Gender, sleepGoalHours: Double) {
        preferencesRepository.updateProfile(birthDate, gender, sleepGoalHours)
    }

    suspend fun updateAppearance(
        themeMode: ThemeMode? = null,
        colorPalette: ColorPaletteId? = null,
        amoledTrueBlack: Boolean? = null,
        appLanguage: AppLanguage? = null
    ) {
        preferencesRepository.updateAppearance(themeMode, colorPalette, amoledTrueBlack, appLanguage)
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        preferencesRepository.setOnboardingCompleted(completed)
    }

    suspend fun updateAlgorithmConfig(config: AlgorithmConfig) {
        preferencesRepository.updateAlgorithmConfig(config)
    }

    suspend fun resetAlgorithmConfig() {
        preferencesRepository.resetAlgorithmConfig()
    }

    suspend fun saveApiToken(token: String) {
        preferencesRepository.saveApiToken(token)
    }

    suspend fun updateNotificationSettings(
        morningEnabled: Boolean,
        morningHour: Int,
        morningMinute: Int,
        radarAlertsEnabled: Boolean
    ) {
        preferencesRepository.updateNotificationSettings(
            morningEnabled,
            morningHour,
            morningMinute,
            radarAlertsEnabled
        )
    }

    suspend fun recordSupportPromptDismissed(dontShowAgain: Boolean) {
        preferencesRepository.recordSupportPromptDismissed(dontShowAgain)
    }

    suspend fun updateHrZoneConfig(config: HrZoneConfig) {
        preferencesRepository.updateHrZoneConfig(config)
    }

    suspend fun setPrivacyMode(enabled: Boolean) {
        preferencesRepository.setPrivacyMode(enabled)
    }

    suspend fun updateActivityRpe(activityId: String, rpe: Int?, feeling: Int?) {
        activityDao.updateRpeAndFeeling(activityId, rpe, feeling)
    }

    suspend fun updateActivityGear(activityId: String, gearId: String?) {
        activityDao.updateGear(activityId, gearId)
    }

    suspend fun addGear(
        name: String,
        category: GearCategory,
        defaultActivityType: String,
        maxDistanceKm: Double,
        initialDistanceKm: Double = 0.0
    ) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        gearDao.upsert(
            GearEntity(
                id = "gear_${UUID.randomUUID()}",
                name = clean,
                category = category.name,
                defaultActivityType = defaultActivityType,
                maxDistanceKm = maxDistanceKm.coerceAtLeast(50.0),
                initialDistanceKm = initialDistanceKm.coerceAtLeast(0.0),
                isArchived = false,
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteGear(gearId: String) {
        gearDao.deleteById(gearId)
    }

    suspend fun importActivityFile(uri: Uri): Result<ActivityRecord> {
        return localActivityImporter.importFromUri(uri).map { rawEntity ->
            val matchingGear = gearDao.getAll().firstOrNull {
                !it.isArchived && it.defaultActivityType == rawEntity.type
            }
            val finalEntity = rawEntity.copy(gearId = matchingGear?.id)
            activityDao.upsert(finalEntity)
            finalEntity.toDomain()
        }
    }

    suspend fun exportBackup(uri: Uri): Result<String> = backupManager.exportToUri(uri)

    suspend fun importBackup(uri: Uri): Result<String> = backupManager.importFromUri(uri)

    // --- v1.1.0 Wellness Suite persistence ---
    suspend fun logWeight(date: LocalDate, weightKg: Double, bodyFatPct: Double? = null, source: String = "MANUAL") {
        bodyMetricDao.upsert(
            BodyMetricEntity(
                dateIso = date.toString(),
                weightKg = weightKg.coerceIn(25.0, 280.0),
                bodyFatPct = bodyFatPct?.coerceIn(3.0, 65.0),
                source = source
            )
        )
    }

    suspend fun addWaterMl(amountMl: Int, date: LocalDate = LocalDate.now(), source: String = "MANUAL"): Int {
        hydrationDao.insert(
            HydrationLogEntity(
                dateIso = date.toString(),
                timestampEpochMs = System.currentTimeMillis(),
                amountMl = amountMl.coerceIn(50, 2000),
                source = source
            )
        )
        return hydrationDao.getTotalForDate(date.toString())
    }

    suspend fun undoLastWater(date: LocalDate = LocalDate.now()) {
        hydrationDao.deleteLatestForDate(date.toString())
    }

    suspend fun addCaffeineMg(amountMg: Int, label: String, date: LocalDate = LocalDate.now()) {
        caffeineDao.insert(
            CaffeineLogEntity(
                dateIso = date.toString(),
                timestampEpochMs = System.currentTimeMillis(),
                amountMg = amountMg.coerceIn(5, 600),
                label = label.trim().ifEmpty { "Caffeine" }
            )
        )
    }

    suspend fun toggleCyclePeriodDay(date: LocalDate, isPeriod: Boolean, flowLevel: Int = 2) {
        if (isPeriod) {
            cycleDao.upsert(CycleLogEntity(dateIso = date.toString(), isPeriodDay = true, flowLevel = flowLevel.coerceIn(1, 3)))
        } else {
            cycleDao.deleteByDate(date.toString())
        }
    }

    suspend fun addSupplement(name: String, dosage: String, timeOfDay: SupplementTimeOfDay) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val defaultHour = when (timeOfDay) {
            SupplementTimeOfDay.MORNING -> 8
            SupplementTimeOfDay.NOON -> 13
            SupplementTimeOfDay.EVENING -> 21
        }
        supplementDao.upsert(
            SupplementEntity(
                id = "supp_${UUID.randomUUID()}",
                name = clean,
                dosage = dosage.trim(),
                timeOfDay = timeOfDay.name,
                reminderEnabled = true,
                reminderHour = defaultHour,
                reminderMinute = 0
            )
        )
    }

    suspend fun toggleSupplementTaken(supplementId: String, date: LocalDate = LocalDate.now(), taken: Boolean) {
        if (taken) {
            supplementDao.upsertIntake(
                SupplementIntakeEntity(
                    id = "${date}_$supplementId",
                    dateIso = date.toString(),
                    supplementId = supplementId,
                    taken = true,
                    takenAtEpochMs = System.currentTimeMillis()
                )
            )
        } else {
            supplementDao.deleteIntake(date.toString(), supplementId)
        }
    }

    suspend fun deleteSupplement(id: String) {
        supplementDao.deleteById(id)
    }

    suspend fun logPain(
        region: BodyRegion,
        severity: Int,
        date: LocalDate = LocalDate.now(),
        activityId: String? = null,
        gearId: String? = null,
        note: String = ""
    ) {
        painLogDao.insert(
            PainLogEntity(
                dateIso = date.toString(),
                region = region.name,
                severity = severity.coerceIn(1, 3),
                activityId = activityId,
                gearId = gearId,
                note = note.trim()
            )
        )
    }

    suspend fun deletePain(id: Long) {
        painLogDao.deleteById(id)
    }

    suspend fun logBreathingSession(date: LocalDate = LocalDate.now()) {
        val existing = journalDao.getByDate(date.toString())?.toDomain()
        val habits = (existing?.habits.orEmpty() + CanonicalTags.HABIT_BREATHING).distinct()
        saveJournalCheckIn(
            date = date,
            habits = habits,
            symptoms = existing?.symptoms.orEmpty(),
            note = existing?.note.orEmpty(),
            isSickDay = existing?.isSickDay == true
        )
    }

    suspend fun setHealthConnectEnabled(enabled: Boolean) {
        preferencesRepository.setHealthConnectEnabled(enabled)
    }

    fun checkHealthConnectAvailability(): HealthConnectAvailability =
        healthConnectDataSource.checkAvailability()

    suspend fun hasHealthConnectPermissions(): Boolean =
        healthConnectDataSource.hasAnyPermission()

    suspend fun syncHealthConnect(days: Int = 30): HealthConnectSyncSummary =
        healthConnectDataSource.syncAndMerge(days)

    suspend fun updateWellnessPreferences(
        waterBaseGoalMl: Int? = null,
        caffeineHalfLifeHours: Double? = null,
        cycleTrackingEnabled: Boolean? = null,
        cycleTypicalLengthDays: Int? = null
    ) {
        preferencesRepository.updateWellnessPreferences(
            waterBaseGoalMl = waterBaseGoalMl,
            caffeineHalfLifeHours = caffeineHalfLifeHours,
            cycleTrackingEnabled = cycleTrackingEnabled,
            cycleTypicalLengthDays = cycleTypicalLengthDays
        )
    }

    // --- v1.3.0: Naps, Strength Builder & Morning Report ---
    suspend fun logNap(durationMin: Int, date: LocalDate = LocalDate.now(), note: String = "") {
        napDao.insert(
            NapLogEntity(
                dateIso = date.toString(),
                timestampEpochMs = System.currentTimeMillis(),
                durationMin = durationMin.coerceIn(5, 240),
                note = note.trim()
            )
        )
    }

    suspend fun deleteNap(id: Long) {
        napDao.deleteById(id)
    }

    suspend fun logStrengthSet(
        exerciseKey: String,
        exerciseName: String,
        muscleGroup: MuscleGroup,
        setsCount: Int,
        reps: Int,
        weightKg: Double,
        rpe: Int = 7,
        date: LocalDate = LocalDate.now()
    ) {
        val cleanName = exerciseName.trim()
        if (cleanName.isEmpty()) return
        strengthDao.insert(
            StrengthSetEntity(
                dateIso = date.toString(),
                timestampEpochMs = System.currentTimeMillis(),
                exerciseKey = exerciseKey.ifBlank { cleanName.lowercase().replace(' ', '_') },
                exerciseName = cleanName,
                muscleGroup = muscleGroup.name,
                setsCount = setsCount.coerceIn(1, 20),
                reps = reps.coerceIn(1, 100),
                weightKg = weightKg.coerceIn(0.0, 500.0),
                rpe = rpe.coerceIn(1, 10)
            )
        )
    }

    suspend fun deleteStrengthSet(id: Long) {
        strengthDao.deleteById(id)
    }

    suspend fun setMorningReportEnabled(enabled: Boolean) {
        preferencesRepository.setMorningReportEnabled(enabled)
    }

    suspend fun markMorningReportSeen(date: LocalDate = LocalDate.now()) {
        preferencesRepository.markMorningReportSeen(date.toString())
    }

    // --- v1.5.0: Local AI reviews, chat & config ---
    suspend fun saveAiReview(
        kind: AiReviewKind,
        title: String,
        body: String,
        modelName: String,
        readinessAtTime: Int = 0,
        hrvAtTime: Double = 0.0,
        rhrAtTime: Int = 0,
        sleepMinAtTime: Int = 0,
        anomalyRiskPct: Int = 0,
        sentAsNotification: Boolean = false,
        date: LocalDate = LocalDate.now()
    ): Long {
        return aiReviewDao.insert(
            AiReviewEntity(
                dateIso = date.toString(),
                timestampEpochMs = System.currentTimeMillis(),
                kind = kind.name,
                title = title.trim(),
                body = body.trim(),
                modelName = modelName.trim(),
                readinessAtTime = readinessAtTime,
                hrvAtTime = hrvAtTime,
                rhrAtTime = rhrAtTime,
                sleepMinAtTime = sleepMinAtTime,
                anomalyRiskPct = anomalyRiskPct,
                sentAsNotification = sentAsNotification
            )
        )
    }

    suspend fun deleteAiReview(id: Long) {
        aiReviewDao.deleteById(id)
    }

    suspend fun clearAiReviews() {
        aiReviewDao.clearAll()
    }

    suspend fun saveAiChatMessage(isUser: Boolean, text: String, modelName: String = ""): Long {
        return aiChatDao.insert(
            AiChatMessageEntity(
                timestampEpochMs = System.currentTimeMillis(),
                isUser = isUser,
                text = text.trim(),
                modelName = modelName.trim()
            )
        )
    }

    suspend fun clearAiChat() {
        aiChatDao.clearAll()
    }

    suspend fun updateLocalAiConfig(config: LocalAiConfig) {
        preferencesRepository.updateLocalAiConfig(config)
    }
}
