package com.garnew.app.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garnew.app.BuildConfig
import com.garnew.app.R
import com.garnew.app.data.preferences.UserPreferences
import com.garnew.app.data.repository.GarnewRepository
import com.garnew.app.data.text.AndroidGarnewTextProvider
import com.garnew.app.data.updater.ApkInstallResult
import com.garnew.app.data.updater.AvailableUpdate
import com.garnew.app.data.updater.GitHubReleaseUpdater
import com.garnew.app.data.updater.UpdateCheckResult
import com.garnew.app.domain.engine.BaselineEngine
import com.garnew.app.domain.engine.FitnessAgeEngine
import com.garnew.app.domain.engine.FormComparatorEngine
import com.garnew.app.domain.engine.HabitCorrelationEngine
import com.garnew.app.domain.engine.HealthRadarEngine
import com.garnew.app.domain.engine.HeartRateZoneCalculator
import com.garnew.app.domain.engine.InsightsTranslatorEngine
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.domain.engine.StreakAndBadgeEngine
import com.garnew.app.domain.engine.TrainingLoadEngine
import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.AppLanguage
import com.garnew.app.domain.model.BaselineSnapshot
import com.garnew.app.domain.model.ColorPaletteId
import com.garnew.app.domain.model.CustomTag
import com.garnew.app.domain.model.DailyInsights
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.DataSourceMode
import com.garnew.app.domain.model.FitnessAgeResult
import com.garnew.app.domain.model.FormComparisonResult
import com.garnew.app.domain.model.GearCategory
import com.garnew.app.domain.model.GearItem
import com.garnew.app.domain.model.GearStatus
import com.garnew.app.domain.model.Gender
import com.garnew.app.domain.model.HabitAnalysisResult
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.HealthRadarResult
import com.garnew.app.domain.model.HrZoneConfig
import com.garnew.app.domain.model.HrZoneDistribution
import com.garnew.app.domain.model.IllnessEpisode
import com.garnew.app.domain.model.JournalEntry
import com.garnew.app.domain.model.ReadinessResult
import com.garnew.app.domain.model.StreakSummary
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.model.ThemeMode
import com.garnew.app.domain.model.TrainingLoadResult
import com.garnew.app.domain.model.TrendInsights
import com.garnew.app.notification.GarnewNotificationManager
import com.garnew.app.ui.share.ShareCardGenerator
import com.garnew.app.widget.GarnewGlanceWidget
import com.garnew.app.worker.WorkScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import javax.inject.Inject

data class UpdaterUiState(
    val isChecking: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Int = 0,
    val availableUpdate: AvailableUpdate? = null,
    val downloadedApkFile: File? = null,
    val needsInstallPermission: Boolean = false,
    val statusMessage: String? = null
)

data class GarnewUiState(
    val isLoading: Boolean = true,
    val isSyncing: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val dailyMetrics: List<DailyMetric> = emptyList(),
    val todayMetric: DailyMetric? = null,
    val activities: List<ActivityRecord> = emptyList(),
    val journalEntries: List<JournalEntry> = emptyList(),
    val todayJournal: JournalEntry? = null,
    val customTags: List<CustomTag> = emptyList(),
    val illnessEpisodes: List<IllnessEpisode> = emptyList(),
    val baseline: BaselineSnapshot? = null,
    val radar: HealthRadarResult? = null,
    val readiness: ReadinessResult? = null,
    val fitnessAge: FitnessAgeResult? = null,
    val habitAnalysis: HabitAnalysisResult = HabitAnalysisResult(emptyList(), emptyList(), emptyList()),
    val dailyInsights: DailyInsights? = null,
    val trendPeriodDays: Int = 7,
    val trendMetrics: List<DailyMetric> = emptyList(),
    val trendInsights: TrendInsights? = null,
    val trainingLoad: TrainingLoadResult? = null,
    val streakSummary: StreakSummary? = null,
    val gearStatuses: List<GearStatus> = emptyList(),
    val defaultComparisonPair: Pair<ActivityRecord, ActivityRecord>? = null,
    val updater: UpdaterUiState = UpdaterUiState(),
    val showSupportPrompt: Boolean = false,
    val showSupportDontShowCheckbox: Boolean = false
)

@HiltViewModel
class GarnewViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: GarnewRepository,
    private val baselineEngine: BaselineEngine,
    private val readinessEngine: ReadinessEngine,
    private val fitnessAgeEngine: FitnessAgeEngine,
    private val healthRadarEngine: HealthRadarEngine,
    private val habitCorrelationEngine: HabitCorrelationEngine,
    private val insightsTranslatorEngine: InsightsTranslatorEngine,
    private val trainingLoadEngine: TrainingLoadEngine,
    private val formComparatorEngine: FormComparatorEngine,
    private val streakAndBadgeEngine: StreakAndBadgeEngine,
    private val hrZoneCalculator: HeartRateZoneCalculator,
    private val shareCardGenerator: ShareCardGenerator,
    private val notificationManager: GarnewNotificationManager,
    private val workScheduler: WorkScheduler,
    private val text: AndroidGarnewTextProvider,
    private val updater: GitHubReleaseUpdater
) : ViewModel() {

    private companion object {
        const val TWO_DAYS_MS = 2L * 24L * 3600L * 1000L
        const val NINETY_DAYS_MS = 90L * 24L * 3600L * 1000L
    }

    private val isSyncingFlow = MutableStateFlow(false)
    private val trendPeriodDaysFlow = MutableStateFlow(7)
    private val updaterStateFlow = MutableStateFlow(UpdaterUiState())
    private val supportPromptDismissedThisSession = MutableStateFlow(false)
    private val localeRefreshCounter = MutableStateFlow(0)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            val prefs = repository.getSnapshotPreferences()
            workScheduler.schedulePeriodicSync()
            workScheduler.scheduleMorningSummary(
                enabled = prefs.morningSummaryEnabled,
                hour = prefs.morningSummaryHour,
                minute = prefs.morningSummaryMinute
            )
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    private data class CoreDataBundle(
        val metrics: List<DailyMetric>,
        val activities: List<ActivityRecord>,
        val journals: List<JournalEntry>,
        val tags: List<CustomTag>,
        val episodes: List<IllnessEpisode>
    )

    private data class ControlBundle(
        val syncing: Boolean,
        val periodDays: Int,
        val updater: UpdaterUiState,
        val dismissedSupportSession: Boolean,
        val localeTick: Int
    )

    private val coreDataFlow = combine(
        repository.dailyMetricsFlow,
        repository.activitiesFlow,
        repository.journalEntriesFlow,
        repository.customTagsFlow,
        repository.illnessEpisodesFlow
    ) { metrics, activities, journals, tags, episodes ->
        CoreDataBundle(metrics, activities, journals, tags, episodes)
    }

    private val controlFlow = combine(
        isSyncingFlow,
        trendPeriodDaysFlow,
        updaterStateFlow,
        supportPromptDismissedThisSession,
        localeRefreshCounter
    ) { syncing, periodDays, updaterState, dismissedSession, localeTick ->
        ControlBundle(syncing, periodDays, updaterState, dismissedSession, localeTick)
    }

    val uiState: StateFlow<GarnewUiState> = combine(
        coreDataFlow,
        repository.gearItemsFlow,
        repository.preferencesFlow,
        controlFlow
    ) { core, gearItems, prefs, ctrl ->
        val sortedMetrics = core.metrics.sortedBy { it.date }
        val today = LocalDate.now()
        val todayMetric = sortedMetrics.lastOrNull()
        val todayJournal = core.journals.firstOrNull { it.date == today }
        val sickDates = core.journals.filter { it.isSickDay }.map { it.date }.toSet()

        val localizedTags = core.tags.map { tag ->
            tag.copy(label = if (tag.isDefault) text.resolveTagLabel(tag.id) else tag.label)
        }
        val localizedActivities = core.activities.map { act ->
            act.copy(
                name = text.resolveDynamicText(act.name)
            )
        }
        val localizedEpisodes = core.episodes.map { ep ->
            ep.copy(
                symptoms = ep.symptoms.map(text::resolveTagLabel),
                note = text.resolveDynamicText(ep.note)
            )
        }

        val gearStatuses = computeGearStatuses(gearItems, core.activities)

        val now = System.currentTimeMillis()
        val eligibleForSupport = prefs.onboardingCompleted &&
            !prefs.supportPromptDismissedForever &&
            !ctrl.dismissedSupportSession &&
            prefs.firstInstallEpochMs > 0L &&
            (
                (prefs.supportPromptShownCount == 0 && now - prefs.firstInstallEpochMs >= TWO_DAYS_MS) ||
                    (prefs.supportPromptShownCount > 0 && now - prefs.lastSupportPromptEpochMs >= NINETY_DAYS_MS)
                )

        if (todayMetric == null) {
            return@combine GarnewUiState(
                isLoading = false,
                isSyncing = ctrl.syncing,
                preferences = prefs,
                customTags = localizedTags,
                illnessEpisodes = localizedEpisodes,
                gearStatuses = gearStatuses,
                trendPeriodDays = ctrl.periodDays,
                updater = ctrl.updater,
                showSupportPrompt = eligibleForSupport,
                showSupportDontShowCheckbox = prefs.supportPromptShownCount >= 1
            )
        }

        val baseline = baselineEngine.compute(sortedMetrics, sickDates)
        val radar = baseline?.let { healthRadarEngine.evaluate(it, prefs.isRecoveryModeActive) }
        val readiness = if (baseline != null && radar != null) {
            readinessEngine.compute(
                metrics = sortedMetrics,
                baseline = baseline,
                profile = prefs.profile,
                radarLevel = radar.level,
                isRecoveryModeActive = prefs.isRecoveryModeActive
            )
        } else null

        val fitnessAge = fitnessAgeEngine.compute(
            metrics = sortedMetrics,
            sickDates = sickDates,
            profile = prefs.profile,
            today = today
        )

        val habitAnalysis = habitCorrelationEngine.analyze(
            metrics = sortedMetrics,
            journalEntries = core.journals,
            availableTags = localizedTags,
            sleepGoalHours = prefs.profile.sleepGoalHours
        )

        val dailyInsights = if (baseline != null && readiness != null && radar != null) {
            insightsTranslatorEngine.buildDailyInsights(
                today = todayMetric,
                baseline = baseline,
                readiness = readiness,
                radar = radar,
                fitnessAge = fitnessAge
            )
        } else null

        val periodSlice = sortedMetrics.takeLast(ctrl.periodDays)
        val trendInsights = if (baseline != null && readiness != null) {
            insightsTranslatorEngine.buildTrendInsights(
                periodMetrics = periodSlice,
                baseline = baseline,
                readiness = readiness,
                activities = localizedActivities,
                periodDays = ctrl.periodDays
            )
        } else null

        val trainingLoad = trainingLoadEngine.analyze(
            activities = localizedActivities,
            dailyMetrics = sortedMetrics,
            baseline = baseline,
            readiness = readiness,
            radar = radar,
            hrConfig = prefs.hrZoneConfig,
            today = today
        )

        val streakSummary = streakAndBadgeEngine.evaluate(
            dailyMetrics = sortedMetrics,
            journalEntries = core.journals,
            sleepGoalHours = prefs.profile.sleepGoalHours,
            isRecoveryModeActive = prefs.isRecoveryModeActive,
            today = today
        )

        val defaultPair = formComparatorEngine.findDefaultPair(localizedActivities)

        GarnewUiState(
            isLoading = false,
            isSyncing = ctrl.syncing,
            preferences = prefs,
            dailyMetrics = sortedMetrics,
            todayMetric = todayMetric,
            activities = localizedActivities,
            journalEntries = core.journals,
            todayJournal = todayJournal,
            customTags = localizedTags,
            illnessEpisodes = localizedEpisodes,
            baseline = baseline,
            radar = radar,
            readiness = readiness,
            fitnessAge = fitnessAge,
            habitAnalysis = habitAnalysis,
            dailyInsights = dailyInsights,
            trendPeriodDays = ctrl.periodDays,
            trendMetrics = periodSlice,
            trendInsights = trendInsights,
            trainingLoad = trainingLoad,
            streakSummary = streakSummary,
            gearStatuses = gearStatuses,
            defaultComparisonPair = defaultPair,
            updater = ctrl.updater,
            showSupportPrompt = eligibleForSupport,
            showSupportDontShowCheckbox = prefs.supportPromptShownCount >= 1
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GarnewUiState()
    )

    private fun computeGearStatuses(
        gearItems: List<GearItem>,
        activities: List<ActivityRecord>
    ): List<GearStatus> = gearItems.filter { !it.isArchived }.map { gear ->
        val loggedKm = activities
            .filter { act ->
                act.gearId == gear.id ||
                    (act.gearId == null && act.type == gear.defaultActivityType)
            }
            .sumOf { it.distanceKm }
        val total = gear.initialDistanceKm + loggedKm
        val frac = (total / gear.maxDistanceKm.coerceAtLeast(1.0)).toFloat().coerceAtLeast(0f)
        GearStatus(
            item = gear,
            loggedDistanceKm = loggedKm,
            totalDistanceKm = total,
            wearFraction = frac,
            isNearLimit = frac in 0.85f..0.999f,
            isOverLimit = frac >= 1.0f
        )
    }

    fun resolveDynamicText(raw: String): String = text.resolveDynamicText(raw)

    fun resolveTagDisplay(idOrLabel: String): String = text.resolveTagLabel(idOrLabel)

    fun compareActivities(earlier: ActivityRecord, recent: ActivityRecord): FormComparisonResult =
        formComparatorEngine.compare(earlier, recent)

    fun hrZoneDistributionFor(activity: ActivityRecord): List<HrZoneDistribution> {
        val prefs = uiState.value.preferences
        val rhr = uiState.value.baseline?.rhr?.mean30d?.toInt()
            ?: uiState.value.todayMetric?.rhr
            ?: 56
        return hrZoneCalculator.computeDistribution(activity, prefs.hrZoneConfig, rhr)
    }

    fun togglePrivacyMode() {
        val next = !uiState.value.preferences.privacyModeEnabled
        viewModelScope.launch {
            repository.setPrivacyMode(next)
            _messages.emit(
                text.string(if (next) R.string.privacy_mode_on else R.string.privacy_mode_off)
            )
        }
    }

    fun updateHrZoneConfig(config: HrZoneConfig) {
        viewModelScope.launch {
            repository.updateHrZoneConfig(config)
            _messages.emit(text.string(R.string.msg_profile_updated))
        }
    }

    fun saveActivityRpe(activityId: String, rpe: Int, feeling: Int) {
        viewModelScope.launch {
            repository.updateActivityRpe(activityId, rpe, feeling)
            _messages.emit(text.string(R.string.activity_rpe_saved))
        }
    }

    fun addGear(name: String, category: GearCategory, defaultActivityType: String, maxKm: Double) {
        viewModelScope.launch {
            repository.addGear(name, category, defaultActivityType, maxKm)
            _messages.emit(text.string(R.string.gear_added_msg))
        }
    }

    fun deleteGear(gearId: String) {
        viewModelScope.launch {
            repository.deleteGear(gearId)
            _messages.emit(text.string(R.string.gear_deleted_msg))
        }
    }

    fun importActivityFile(uri: Uri) {
        viewModelScope.launch {
            repository.importActivityFile(uri).fold(
                onSuccess = { imported ->
                    _messages.emit(text.string(R.string.import_success_msg, imported.name, imported.distanceKm))
                    notificationManager.showPostWorkoutRpeNotification(imported.id, imported.name)
                    // Check if matching gear is now near/over limit
                    uiState.value.gearStatuses
                        .firstOrNull { it.item.id == imported.gearId && (it.isNearLimit || it.isOverLimit) }
                        ?.let { status ->
                            notificationManager.showGearWearAlertNotification(
                                gearName = text.resolveDynamicText(status.item.name),
                                totalKm = (status.totalDistanceKm + imported.distanceKm).toInt(),
                                maxKm = status.item.maxDistanceKm.toInt()
                            )
                        }
                    GarnewGlanceWidget.refreshAll(appContext)
                },
                onFailure = { err ->
                    _messages.emit(text.string(R.string.import_error_msg, err.localizedMessage ?: "format"))
                }
            )
        }
    }

    fun shareWorkoutCard(
        activity: ActivityRecord,
        resolvedTitle: String,
        transparent: Boolean,
        primaryArgb: Int,
        surfaceArgb: Int,
        onSurfaceArgb: Int
    ) {
        val privacy = uiState.value.preferences.privacyModeEnabled
        shareCardGenerator.shareWorkoutCard(
            activity = activity,
            resolvedTitle = resolvedTitle,
            transparent = transparent,
            privacyTrimGps = privacy,
            primaryColorArgb = primaryArgb,
            surfaceColorArgb = surfaceArgb,
            onSurfaceColorArgb = onSurfaceArgb
        ).onFailure {
            viewModelScope.launch { _messages.emit(text.string(R.string.share_error)) }
        }
    }

    fun shareFitnessAgeCard(
        transparent: Boolean,
        primaryArgb: Int,
        surfaceArgb: Int,
        onSurfaceArgb: Int
    ) {
        val fa = uiState.value.fitnessAge ?: return
        shareCardGenerator.shareFitnessAgeCard(
            fitnessAge = fa,
            titleLabel = text.string(R.string.fitness_age_title),
            transparent = transparent,
            primaryColorArgb = primaryArgb,
            surfaceColorArgb = surfaceArgb,
            onSurfaceColorArgb = onSurfaceArgb
        ).onFailure {
            viewModelScope.launch { _messages.emit(text.string(R.string.share_error)) }
        }
    }

    fun setTrendPeriodDays(days: Int) {
        trendPeriodDaysFlow.value = days
    }

    fun syncNow() {
        viewModelScope.launch {
            isSyncingFlow.value = true
            val result = repository.syncNow(45)
            isSyncingFlow.value = false
            _messages.emit(result.message)
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun testAndSyncApi() {
        viewModelScope.launch {
            isSyncingFlow.value = true
            val test = repository.testConnection()
            if (test.success) {
                val sync = repository.syncNow(45)
                _messages.emit(sync.message)
            } else {
                _messages.emit(test.message)
            }
            isSyncingFlow.value = false
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun regenerateDemoData() {
        viewModelScope.launch {
            isSyncingFlow.value = true
            val result = repository.regenerateDemoData()
            isSyncingFlow.value = false
            _messages.emit(result.message)
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun saveTodayCheckIn(
        habits: List<String>,
        symptoms: List<String>,
        note: String,
        isSickDay: Boolean
    ) {
        saveCheckInForDate(LocalDate.now(), habits, symptoms, note, isSickDay)
    }

    fun saveCheckInForDate(
        date: LocalDate,
        habits: List<String>,
        symptoms: List<String>,
        note: String,
        isSickDay: Boolean
    ) {
        viewModelScope.launch {
            repository.saveJournalCheckIn(
                date = date,
                habits = habits,
                symptoms = symptoms,
                note = note,
                isSickDay = isSickDay
            )
            _messages.emit(text.string(R.string.msg_checkin_saved))
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun toggleTodayHabitQuick(habitKey: String) {
        viewModelScope.launch {
            val today = LocalDate.now()
            val existing = uiState.value.todayJournal
            val canonical = com.garnew.app.domain.text.CanonicalTags.canonicalize(habitKey)
            val currentHabits = existing?.habits.orEmpty()
                .map(com.garnew.app.domain.text.CanonicalTags::canonicalize)
                .toMutableSet()
            if (canonical in currentHabits) currentHabits.remove(canonical) else currentHabits.add(canonical)
            repository.saveJournalCheckIn(
                date = today,
                habits = currentHabits.toList(),
                symptoms = existing?.symptoms.orEmpty(),
                note = existing?.note.orEmpty(),
                isSickDay = existing?.isSickDay == true
            )
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun toggleRecoveryMode(
        enable: Boolean,
        symptoms: List<String> = emptyList(),
        note: String = ""
    ) {
        viewModelScope.launch {
            repository.setRecoveryMode(enable, symptoms, note)
            if (enable) {
                workScheduler.scheduleRecoveryFollowUp48h()
                _messages.emit(text.string(R.string.msg_recovery_enabled))
            } else {
                workScheduler.cancelRecoveryFollowUp()
                _messages.emit(text.string(R.string.msg_recovery_disabled))
            }
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun quickLogSymptomsAndRecovery(symptoms: List<String>, enableRecovery: Boolean) {
        viewModelScope.launch {
            repository.logQuickSymptoms(
                newSymptoms = symptoms,
                activateRecoveryMode = enableRecovery,
                note = if (enableRecovery) text.string(R.string.radar_note_manual_recovery) else ""
            )
            if (enableRecovery) {
                workScheduler.scheduleRecoveryFollowUp48h()
                _messages.emit(text.string(R.string.msg_symptoms_saved_recovery))
            } else {
                _messages.emit(text.string(R.string.msg_symptoms_saved))
            }
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun addCustomTag(label: String, category: TagCategory) {
        viewModelScope.launch {
            repository.addCustomTag(label, category)
            _messages.emit(text.string(R.string.msg_tag_added, label.trim()))
        }
    }

    fun setTagHidden(id: String, hidden: Boolean) {
        viewModelScope.launch {
            repository.setTagHidden(id, hidden)
        }
    }

    fun deleteCustomTag(id: String) {
        viewModelScope.launch {
            repository.deleteCustomTag(id)
            _messages.emit(text.string(R.string.msg_tag_deleted))
        }
    }

    fun updateProfile(birthDate: LocalDate, gender: Gender, sleepGoalHours: Double) {
        viewModelScope.launch {
            repository.updateProfile(birthDate, gender, sleepGoalHours)
            _messages.emit(text.string(R.string.msg_profile_updated))
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.updateAppearance(themeMode = mode) }
    }

    fun setColorPalette(palette: ColorPaletteId) {
        viewModelScope.launch { repository.updateAppearance(colorPalette = palette) }
    }

    fun setAmoledTrueBlack(enabled: Boolean) {
        viewModelScope.launch { repository.updateAppearance(amoledTrueBlack = enabled) }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.updateAppearance(appLanguage = language)
            val locales = if (language == AppLanguage.SYSTEM) {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(language.tag)
            }
            AppCompatDelegate.setApplicationLocales(locales)
            notificationManager.createChannels()
            localeRefreshCounter.value += 1
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun completeOnboardingDemo(birthDate: LocalDate, gender: Gender, sleepGoalHours: Double) {
        viewModelScope.launch {
            repository.updateProfile(birthDate, gender, sleepGoalHours)
            repository.setDataSourceMode(DataSourceMode.DEMO)
            repository.ensureInitialized()
            repository.setOnboardingCompleted(true)
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun completeOnboardingGarminApi(
        birthDate: LocalDate,
        gender: Gender,
        sleepGoalHours: Double,
        token: String
    ) {
        viewModelScope.launch {
            repository.updateProfile(birthDate, gender, sleepGoalHours)
            repository.saveApiToken(token)
            repository.setDataSourceMode(DataSourceMode.GARMIN_API)
            repository.setOnboardingCompleted(true)
            val sync = repository.syncNow(45)
            _messages.emit(sync.message)
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun skipOnboarding() {
        viewModelScope.launch {
            repository.ensureInitialized()
            repository.setOnboardingCompleted(true)
        }
    }

    fun replayOnboarding() {
        viewModelScope.launch {
            repository.setOnboardingCompleted(false)
        }
    }

    fun dismissSupportPrompt(dontShowAgain: Boolean) {
        supportPromptDismissedThisSession.value = true
        viewModelScope.launch {
            repository.recordSupportPromptDismissed(dontShowAgain)
        }
    }

    fun setDataSourceMode(mode: DataSourceMode) {
        viewModelScope.launch {
            repository.setDataSourceMode(mode)
            val label = if (mode == DataSourceMode.DEMO) {
                text.string(R.string.source_demo)
            } else {
                text.string(R.string.source_garmin_api)
            }
            _messages.emit(text.string(R.string.msg_source_switched, label))
        }
    }

    fun saveApiToken(token: String) {
        viewModelScope.launch {
            repository.saveApiToken(token)
            _messages.emit(
                if (token.isBlank()) text.string(R.string.msg_key_cleared)
                else text.string(R.string.msg_key_saved)
            )
        }
    }

    fun updateNotificationSettings(
        morningEnabled: Boolean,
        morningHour: Int,
        morningMinute: Int,
        radarAlertsEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.updateNotificationSettings(
                morningEnabled,
                morningHour,
                morningMinute,
                radarAlertsEnabled
            )
            workScheduler.scheduleMorningSummary(morningEnabled, morningHour, morningMinute)
            _messages.emit(text.string(R.string.msg_notif_saved))
        }
    }

    fun sendTestWatchNotification() {
        val state = uiState.value
        val readiness = state.readiness
        val fitnessAge = state.fitnessAge
        val radar = state.radar
        if (readiness != null && fitnessAge != null && radar != null) {
            val (title, body) = insightsTranslatorEngine.formatMorningWatchNotification(
                readiness,
                fitnessAge,
                radar
            )
            notificationManager.showTestNotification(title, body)
            if (radar.level != HealthRadarLevel.NORMAL) {
                notificationManager.showHealthRadarAlertNotification(
                    headline = "Garnew • ${radar.levelTitle} ${radar.level.badgeEmoji}",
                    body = radar.summary
                )
            }
        } else {
            notificationManager.showTestNotification(
                title = text.string(R.string.notif_test_fallback_title),
                body = text.string(R.string.notif_test_fallback_body)
            )
        }
        viewModelScope.launch {
            _messages.emit(text.string(R.string.msg_notif_test_sent))
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val result = repository.exportBackup(uri)
            _messages.emit(
                result.getOrElse { text.string(R.string.msg_backup_export_err, it.localizedMessage ?: "error") }
            )
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val result = repository.importBackup(uri)
            _messages.emit(
                result.getOrElse { text.string(R.string.msg_backup_import_err, it.localizedMessage ?: "error") }
            )
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    // --- Built-in In-App Updater (GitHub flavor only) ---
    fun checkForAppUpdate() {
        if (!BuildConfig.ENABLE_IN_APP_UPDATER) return
        viewModelScope.launch {
            updaterStateFlow.value = UpdaterUiState(
                isChecking = true,
                statusMessage = text.string(R.string.updater_checking)
            )
            when (val res = updater.checkForUpdate()) {
                is UpdateCheckResult.UpToDate -> {
                    updaterStateFlow.value = UpdaterUiState(
                        statusMessage = text.string(R.string.updater_up_to_date, res.currentVersion)
                    )
                }
                is UpdateCheckResult.UpdateAvailable -> {
                    updaterStateFlow.value = UpdaterUiState(
                        availableUpdate = res.update,
                        statusMessage = text.string(R.string.updater_available_title, res.update.versionName)
                    )
                }
                is UpdateCheckResult.Error -> {
                    updaterStateFlow.value = UpdaterUiState(statusMessage = res.message)
                }
            }
        }
    }

    fun downloadAndInstallUpdate() {
        if (!BuildConfig.ENABLE_IN_APP_UPDATER) return
        val current = updaterStateFlow.value
        val existingApk = current.downloadedApkFile
        if (existingApk != null && existingApk.exists()) {
            triggerInstall(existingApk)
            return
        }
        val available = current.availableUpdate ?: return
        viewModelScope.launch {
            updaterStateFlow.value = current.copy(
                isDownloading = true,
                downloadProgress = 0,
                needsInstallPermission = false,
                statusMessage = text.string(R.string.updater_downloading, 0)
            )
            val downloadResult = updater.downloadAndVerifyApk(available) { pct ->
                updaterStateFlow.value = updaterStateFlow.value.copy(
                    downloadProgress = pct,
                    statusMessage = text.string(R.string.updater_downloading, pct)
                )
            }
            downloadResult.fold(
                onSuccess = { apkFile ->
                    updaterStateFlow.value = updaterStateFlow.value.copy(
                        isDownloading = false,
                        downloadProgress = 100,
                        downloadedApkFile = apkFile
                    )
                    triggerInstall(apkFile)
                },
                onFailure = { err ->
                    updaterStateFlow.value = updaterStateFlow.value.copy(
                        isDownloading = false,
                        statusMessage = text.string(R.string.updater_error_format, err.localizedMessage ?: "error")
                    )
                }
            )
        }
    }

    private fun triggerInstall(apkFile: File) {
        when (val res = updater.launchApkInstaller(apkFile)) {
            ApkInstallResult.InstallerLaunched -> {
                updaterStateFlow.value = updaterStateFlow.value.copy(needsInstallPermission = false)
            }
            ApkInstallResult.NeedsInstallPermission -> {
                updaterStateFlow.value = updaterStateFlow.value.copy(
                    needsInstallPermission = true,
                    statusMessage = text.string(R.string.updater_permission_needed)
                )
            }
            is ApkInstallResult.Error -> {
                updaterStateFlow.value = updaterStateFlow.value.copy(statusMessage = res.message)
            }
        }
    }

    fun getInstallPermissionIntent(): Intent = updater.createInstallPermissionIntent()
}
