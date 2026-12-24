package com.garnew.app.data.repository

import android.net.Uri
import com.garnew.app.data.backup.BackupManager
import com.garnew.app.data.importer.LocalActivityImporter
import com.garnew.app.data.local.dao.ActivityDao
import com.garnew.app.data.local.dao.CustomTagDao
import com.garnew.app.data.local.dao.DailyMetricDao
import com.garnew.app.data.local.dao.GearDao
import com.garnew.app.data.local.dao.IllnessEpisodeDao
import com.garnew.app.data.local.dao.JournalDao
import com.garnew.app.data.local.encodeTags
import com.garnew.app.data.local.entity.CustomTagEntity
import com.garnew.app.data.local.entity.GearEntity
import com.garnew.app.data.local.entity.IllnessEpisodeEntity
import com.garnew.app.data.local.entity.JournalEntryEntity
import com.garnew.app.data.local.toDomain
import com.garnew.app.data.preferences.UserPreferences
import com.garnew.app.data.preferences.UserPreferencesRepository
import com.garnew.app.data.source.DemoGarminDataSource
import com.garnew.app.data.source.GarminDataSource
import com.garnew.app.data.source.GarminPersonalApiDataSource
import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.AppLanguage
import com.garnew.app.domain.model.ColorPaletteId
import com.garnew.app.domain.model.ConnectionTestResult
import com.garnew.app.domain.model.CustomTag
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.DataSourceMode
import com.garnew.app.domain.model.GearCategory
import com.garnew.app.domain.model.GearItem
import com.garnew.app.domain.model.Gender
import com.garnew.app.domain.model.HrZoneConfig
import com.garnew.app.domain.model.IllnessEpisode
import com.garnew.app.domain.model.JournalEntry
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
    private val preferencesRepository: UserPreferencesRepository,
    private val demoDataSource: DemoGarminDataSource,
    private val apiDataSource: GarminPersonalApiDataSource,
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

    val preferencesFlow: Flow<UserPreferences> = preferencesRepository.preferencesFlow

    suspend fun getSnapshotDailyMetrics(): List<DailyMetric> =
        dailyMetricDao.getAll().map { it.toDomain() }

    suspend fun getSnapshotActivities(): List<ActivityRecord> =
        activityDao.getAll().map { it.toDomain() }

    suspend fun getSnapshotJournalEntries(): List<JournalEntry> =
        journalDao.getAll().map { it.toDomain() }

    suspend fun getSnapshotPreferences(): UserPreferences =
        preferencesRepository.getSnapshot()

    suspend fun ensureInitialized() {
        preferencesRepository.ensureFirstInstallTimestamp()
        demoDataSource.ensureDefaultTags()
        demoDataSource.ensureDefaultGear()
        val prefs = preferencesRepository.getSnapshot()
        if (prefs.dataSourceMode == DataSourceMode.DEMO && dailyMetricDao.count() == 0) {
            val result = demoDataSource.syncDays(45)
            preferencesRepository.updateSyncStatus(System.currentTimeMillis(), result.message)
        }
    }

    private suspend fun activeDataSource(): GarminDataSource {
        return when (preferencesRepository.getSnapshot().dataSourceMode) {
            DataSourceMode.DEMO -> demoDataSource
            DataSourceMode.GARMIN_API -> apiDataSource
        }
    }

    suspend fun syncNow(days: Int = 45): SyncResult {
        val result = activeDataSource().syncDays(days)
        preferencesRepository.updateSyncStatus(System.currentTimeMillis(), result.message)
        return result
    }

    suspend fun testConnection(): ConnectionTestResult {
        return activeDataSource().testConnection()
    }

    suspend fun regenerateDemoData(): SyncResult {
        val nextVersion = preferencesRepository.incrementDemoSeedVersion()
        val result = demoDataSource.regenerateDemoData(seed = 2026042L + nextVersion * 7919L)
        preferencesRepository.setRecoveryMode(false)
        preferencesRepository.updateSyncStatus(System.currentTimeMillis(), result.message)
        return result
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

    suspend fun setDataSourceMode(mode: DataSourceMode) {
        preferencesRepository.setDataSourceMode(mode)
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
}
