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
import com.garnew.app.data.ai.InstalledLocalModel
import com.garnew.app.data.ai.LocalLlmManager
import com.garnew.app.data.ai.ModelDownloadState
import com.garnew.app.data.preferences.UserPreferences
import com.garnew.app.data.report.HealthPdfReportGenerator
import com.garnew.app.data.repository.GarnewRepository
import com.garnew.app.data.source.GarminApiDiagnostics
import com.garnew.app.data.source.HealthConnectAvailability
import com.garnew.app.data.text.AndroidGarnewTextProvider
import com.garnew.app.data.updater.ApkInstallResult
import com.garnew.app.data.updater.AvailableUpdate
import com.garnew.app.data.updater.GitHubReleaseUpdater
import com.garnew.app.data.updater.UpdateCheckResult
import com.garnew.app.domain.engine.AiContextBuilder
import com.garnew.app.domain.engine.BaselineEngine
import com.garnew.app.domain.engine.CircadianEngine
import com.garnew.app.domain.engine.CycleEngine
import com.garnew.app.domain.engine.DailyPulseEngine
import com.garnew.app.domain.engine.FitnessAgeEngine
import com.garnew.app.domain.engine.FormComparatorEngine
import com.garnew.app.domain.engine.HabitCorrelationEngine
import com.garnew.app.domain.engine.HealthRadarEngine
import com.garnew.app.domain.engine.HeartRateZoneCalculator
import com.garnew.app.domain.engine.HydrationAndCaffeineEngine
import com.garnew.app.domain.engine.InsightsTranslatorEngine
import com.garnew.app.domain.engine.LocalMlAnalyticsEngine
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.domain.engine.StreakAndBadgeEngine
import com.garnew.app.domain.engine.StrengthAndMuscleEngine
import com.garnew.app.domain.engine.TrainingLoadEngine
import com.garnew.app.domain.engine.WeightTrendEngine
import com.garnew.app.domain.engine.WrappedSummaryEngine
import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.AiChatMessage
import com.garnew.app.domain.model.AiReviewKind
import com.garnew.app.domain.model.AiReviewRecord
import com.garnew.app.domain.model.AlgorithmConfig
import com.garnew.app.domain.model.AppLanguage
import com.garnew.app.domain.model.BaselineSnapshot
import com.garnew.app.domain.model.BodyMetric
import com.garnew.app.domain.model.BodyRegion
import com.garnew.app.domain.model.CaffeineLog
import com.garnew.app.domain.model.CircadianResult
import com.garnew.app.domain.model.ColorPaletteId
import com.garnew.app.domain.model.CustomTag
import com.garnew.app.domain.model.CycleLog
import com.garnew.app.domain.model.CycleStatusResult
import com.garnew.app.domain.model.DailyInsights
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.DailyPulseResult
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
import com.garnew.app.domain.model.HydrationCaffeineResult
import com.garnew.app.domain.model.HydrationLog
import com.garnew.app.domain.model.IllnessEpisode
import com.garnew.app.domain.model.JournalEntry
import com.garnew.app.domain.model.LocalAiConfig
import com.garnew.app.domain.model.LocalMlAnalysisResult
import com.garnew.app.domain.model.LocalModelPreset
import com.garnew.app.domain.model.MetricOrigin
import com.garnew.app.domain.model.MuscleGroup
import com.garnew.app.domain.model.NapLog
import com.garnew.app.domain.model.PainLog
import com.garnew.app.domain.model.ReadinessResult
import com.garnew.app.domain.model.RecurringPainWarning
import com.garnew.app.domain.model.StreakSummary
import com.garnew.app.domain.model.StrengthSetLog
import com.garnew.app.domain.model.StrengthSummaryResult
import com.garnew.app.domain.model.SupplementIntake
import com.garnew.app.domain.model.SupplementItem
import com.garnew.app.domain.model.SupplementTimeOfDay
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.model.ThemeMode
import com.garnew.app.domain.model.TrainingLoadResult
import com.garnew.app.domain.model.TrendInsights
import com.garnew.app.domain.model.WeightTrendResult
import com.garnew.app.domain.model.WrappedPeriod
import com.garnew.app.domain.model.WrappedSummaryResult
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.notification.GarnewNotificationManager
import com.garnew.app.ui.share.ShareCardGenerator
import com.garnew.app.widget.GarnewGlanceWidget
import com.garnew.app.worker.WorkScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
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
    val dailyPulse: DailyPulseResult? = null,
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
    val weightTrend: WeightTrendResult? = null,
    val hydrationCaffeine: HydrationCaffeineResult? = null,
    val circadian: CircadianResult? = null,
    val cycleStatus: CycleStatusResult? = null,
    val isTodayPeriodLogged: Boolean = false,
    val supplements: List<SupplementItem> = emptyList(),
    val todayTakenSupplementIds: Set<String> = emptySet(),
    val painLogs: List<PainLog> = emptyList(),
    val recurringPainWarnings: List<RecurringPainWarning> = emptyList(),
    val napLogs: List<NapLog> = emptyList(),
    val hydrationLogs: List<HydrationLog> = emptyList(),
    val strengthSummary: StrengthSummaryResult? = null,
    val showMorningReport: Boolean = false,
    val wrappedWeekly: WrappedSummaryResult? = null,
    val wrappedMonthly: WrappedSummaryResult? = null,
    val healthConnectAvailability: HealthConnectAvailability = HealthConnectAvailability.UNAVAILABLE,
    val healthConnectConnected: Boolean = false,
    val apiDiagnostics: GarminApiDiagnostics? = null,
    val apiAlertMessage: String? = null,
    val updater: UpdaterUiState = UpdaterUiState(),
    val showSupportPrompt: Boolean = false,
    val showSupportDontShowCheckbox: Boolean = false,
    // v1.5.0: On-Device ML + Local GGUF AI Coach & Longitudinal Reviews
    val localMl: LocalMlAnalysisResult? = null,
    val aiReviews: List<AiReviewRecord> = emptyList(),
    val aiChatMessages: List<AiChatMessage> = emptyList(),
    val aiStreamingText: String = "",
    val isAiGenerating: Boolean = false,
    val installedModels: List<InstalledLocalModel> = emptyList(),
    val loadedModelPath: String? = null,
    val modelDownloadState: ModelDownloadState = ModelDownloadState()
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
    private val strengthAndMuscleEngine: StrengthAndMuscleEngine,
    private val hrZoneCalculator: HeartRateZoneCalculator,
    private val weightTrendEngine: WeightTrendEngine,
    private val hydrationAndCaffeineEngine: HydrationAndCaffeineEngine,
    private val circadianEngine: CircadianEngine,
    private val cycleEngine: CycleEngine,
    private val dailyPulseEngine: DailyPulseEngine,
    private val wrappedSummaryEngine: WrappedSummaryEngine,
    private val localMlAnalyticsEngine: LocalMlAnalyticsEngine,
    private val aiContextBuilder: AiContextBuilder,
    private val localLlmManager: LocalLlmManager,
    private val pdfReportGenerator: HealthPdfReportGenerator,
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
    private val morningReportForceOpenFlow = MutableStateFlow(false)
    private val morningReportDismissedThisSession = MutableStateFlow(false)
    private val localeRefreshCounter = MutableStateFlow(0)
    private val healthConnectConnectedFlow = MutableStateFlow(false)
    private val aiStreamingTextFlow = MutableStateFlow("")
    private val isAiGeneratingFlow = MutableStateFlow(false)
    private var aiGenerationJob: Job? = null

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            runCatching { repository.ensureInitialized() }
            healthConnectConnectedFlow.value = runCatching {
                repository.hasHealthConnectPermissions()
            }.getOrDefault(false)
            runCatching {
                val prefs = repository.getSnapshotPreferences()
                workScheduler.schedulePeriodicSync()
                workScheduler.scheduleMorningSummary(
                    enabled = prefs.morningSummaryEnabled,
                    hour = prefs.morningSummaryHour,
                    minute = prefs.morningSummaryMinute
                )
                // Immediate Garmin API health check on launch: Garnew requires a working API!
                if (prefs.onboardingCompleted) {
                    if (!prefs.hasApiToken) {
                        _messages.emit(text.string(R.string.api_banner_missing_key_body))
                    } else {
                        val staleMs = System.currentTimeMillis() - prefs.lastSyncEpochMs
                        if (prefs.lastSyncEpochMs == 0L || staleMs > 15L * 60L * 1000L) {
                            val check = repository.testConnection()
                            if (!check.success) {
                                _messages.emit(text.string(R.string.api_banner_error_toast, check.message))
                            }
                        }
                    }
                }
            }
            runCatching { GarnewGlanceWidget.refreshAll(appContext) }
        }
    }

    private data class WellnessSuiteBundle(
        val gear: List<GearItem>,
        val bodyMetrics: List<BodyMetric>,
        val hydrationLogs: List<HydrationLog>,
        val caffeineLogs: List<CaffeineLog>,
        val cycleLogs: List<CycleLog>,
        val supplements: List<SupplementItem>,
        val supplementIntakes: List<SupplementIntake>,
        val painLogs: List<PainLog>,
        val napLogs: List<NapLog>,
        val strengthSets: List<StrengthSetLog>
    )

    private val wellnessPart1Flow = combine(
        repository.gearItemsFlow,
        repository.bodyMetricsFlow,
        repository.hydrationLogsFlow,
        repository.caffeineLogsFlow
    ) { gear, body, hydro, caf ->
        arrayOf(gear, body, hydro, caf)
    }

    private val wellnessPart2Flow = combine(
        repository.cycleLogsFlow,
        repository.supplementsFlow,
        repository.supplementIntakesFlow,
        repository.painLogsFlow
    ) { cycle, supps, intakes, pain ->
        arrayOf(cycle, supps, intakes, pain)
    }

    private val wellnessPart3Flow = combine(
        repository.napLogsFlow,
        repository.strengthSetsFlow
    ) { naps, strength ->
        naps to strength
    }

    @Suppress("UNCHECKED_CAST")
    private val wellnessBundleFlow = combine(wellnessPart1Flow, wellnessPart2Flow, wellnessPart3Flow) { p1, p2, p3 ->
        WellnessSuiteBundle(
            gear = p1[0] as List<GearItem>,
            bodyMetrics = p1[1] as List<BodyMetric>,
            hydrationLogs = p1[2] as List<HydrationLog>,
            caffeineLogs = p1[3] as List<CaffeineLog>,
            cycleLogs = p2[0] as List<CycleLog>,
            supplements = p2[1] as List<SupplementItem>,
            supplementIntakes = p2[2] as List<SupplementIntake>,
            painLogs = p2[3] as List<PainLog>,
            napLogs = p3.first,
            strengthSets = p3.second
        )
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
        val localeTick: Int,
        val apiDiagnostics: GarminApiDiagnostics?,
        val morningForceOpen: Boolean,
        val morningDismissedSession: Boolean,
        val aiBundle: AiRuntimeBundle
    )

    private data class AiRuntimeBundle(
        val reviews: List<AiReviewRecord>,
        val chatMessages: List<AiChatMessage>,
        val streamingText: String,
        val isGenerating: Boolean,
        val installedModels: List<InstalledLocalModel>,
        val loadedModelPath: String?,
        val downloadState: ModelDownloadState
    )

    private val aiDataFlow = combine(
        repository.aiReviewsFlow,
        repository.aiChatMessagesFlow,
        aiStreamingTextFlow,
        isAiGeneratingFlow
    ) { reviews, chat, stream, generating ->
        arrayOf(reviews, chat, stream, generating)
    }

    private val aiModelFlow = combine(
        localLlmManager.installedModels,
        localLlmManager.loadedPathFlow,
        localLlmManager.downloadState
    ) { installed, loaded, dl ->
        Triple(installed, loaded, dl)
    }

    @Suppress("UNCHECKED_CAST")
    private val aiRuntimeFlow = combine(aiDataFlow, aiModelFlow) { data, model ->
        AiRuntimeBundle(
            reviews = data[0] as List<AiReviewRecord>,
            chatMessages = data[1] as List<AiChatMessage>,
            streamingText = data[2] as String,
            isGenerating = data[3] as Boolean,
            installedModels = model.first,
            loadedModelPath = model.second,
            downloadState = model.third
        )
    }

    private val coreDataFlow = combine(
        repository.dailyMetricsFlow,
        repository.activitiesFlow,
        repository.journalEntriesFlow,
        repository.customTagsFlow,
        repository.illnessEpisodesFlow
    ) { metrics, activities, journals, tags, episodes ->
        CoreDataBundle(metrics, activities, journals, tags, episodes)
    }

    private val morningControlFlow = combine(
        localeRefreshCounter,
        repository.apiDiagnosticsFlow,
        morningReportForceOpenFlow,
        morningReportDismissedThisSession,
        aiRuntimeFlow
    ) { tick, diag, forceOpen, dismissed, ai ->
        arrayOf(tick, diag, forceOpen, dismissed, ai)
    }

    @Suppress("UNCHECKED_CAST")
    private val controlFlow = combine(
        isSyncingFlow,
        trendPeriodDaysFlow,
        updaterStateFlow,
        supportPromptDismissedThisSession,
        morningControlFlow
    ) { syncing, periodDays, updaterState, dismissedSession, extra ->
        ControlBundle(
            syncing = syncing,
            periodDays = periodDays,
            updater = updaterState,
            dismissedSupportSession = dismissedSession,
            localeTick = extra[0] as Int,
            apiDiagnostics = extra[1] as GarminApiDiagnostics?,
            morningForceOpen = extra[2] as Boolean,
            morningDismissedSession = extra[3] as Boolean,
            aiBundle = extra[4] as AiRuntimeBundle
        )
    }

    val uiState: StateFlow<GarnewUiState> = combine(
        coreDataFlow,
        wellnessBundleFlow,
        repository.preferencesFlow,
        controlFlow,
        healthConnectConnectedFlow
    ) { core, suite, prefs, ctrl, hcConnected ->
        val sortedMetrics = core.metrics.sortedBy { it.date }
        val today = LocalDate.now()
        val todayMetric = sortedMetrics.lastOrNull()
        val todayJournal = core.journals.firstOrNull { it.date == today }
        val sickDates = core.journals.filter { it.isSickDay }.map { it.date }.toSet()
        val hcAvail = repository.checkHealthConnectAvailability()

        val localizedTags = core.tags.map { tag ->
            tag.copy(label = if (tag.isDefault) text.resolveTagLabel(tag.id) else tag.label)
        }
        val localizedActivities = core.activities.map { act ->
            act.copy(name = text.resolveDynamicText(act.name))
        }
        val localizedEpisodes = core.episodes.map { ep ->
            ep.copy(
                symptoms = ep.symptoms.map(text::resolveTagLabel),
                note = text.resolveDynamicText(ep.note)
            )
        }
        val localizedSupplements = suite.supplements.map { s ->
            s.copy(name = text.resolveDynamicText(s.name))
        }

        val gearStatuses = computeGearStatuses(suite.gear, core.activities)
        val weightTrend = weightTrendEngine.compute(suite.bodyMetrics, prefs.garminWeightGoalKg)
        val circadian = circadianEngine.analyze(sortedMetrics)
        val cycleStatus = if (prefs.cycleTrackingEnabled) {
            cycleEngine.evaluate(suite.cycleLogs, prefs.cycleTypicalLengthDays, today)
        } else null
        val isTodayPeriod = suite.cycleLogs.any { it.date == today && it.isPeriodDay }
        val todayTakenSuppIds = suite.supplementIntakes
            .filter { it.date == today && it.taken }
            .map { it.supplementId }
            .toSet()

        val now = System.currentTimeMillis()
        val eligibleForSupport = prefs.onboardingCompleted &&
            !prefs.supportPromptDismissedForever &&
            !ctrl.dismissedSupportSession &&
            prefs.firstInstallEpochMs > 0L &&
            (
                (prefs.supportPromptShownCount == 0 && now - prefs.firstInstallEpochMs >= TWO_DAYS_MS) ||
                    (prefs.supportPromptShownCount > 0 && now - prefs.lastSupportPromptEpochMs >= NINETY_DAYS_MS)
                )

        val apiAlertMsg = when {
            !prefs.hasApiToken -> text.string(R.string.api_banner_missing_key_body)
            ctrl.apiDiagnostics != null && !ctrl.apiDiagnostics.succeeded -> {
                val codeTxt = ctrl.apiDiagnostics.httpCode?.let { "HTTP $it" } ?: "Network"
                text.string(R.string.api_banner_failed_body, codeTxt)
            }
            else -> null
        }

        if (todayMetric == null) {
            return@combine GarnewUiState(
                isLoading = false,
                isSyncing = ctrl.syncing,
                preferences = prefs,
                customTags = localizedTags,
                illnessEpisodes = localizedEpisodes,
                gearStatuses = gearStatuses,
                weightTrend = weightTrend,
                circadian = circadian,
                cycleStatus = cycleStatus,
                isTodayPeriodLogged = isTodayPeriod,
                supplements = localizedSupplements,
                todayTakenSupplementIds = todayTakenSuppIds,
                painLogs = suite.painLogs,
                healthConnectAvailability = hcAvail,
                healthConnectConnected = hcConnected,
                apiDiagnostics = ctrl.apiDiagnostics,
                apiAlertMessage = apiAlertMsg,
                trendPeriodDays = ctrl.periodDays,
                updater = ctrl.updater,
                showSupportPrompt = eligibleForSupport,
                showSupportDontShowCheckbox = prefs.supportPromptShownCount >= 1,
                aiReviews = ctrl.aiBundle.reviews,
                aiChatMessages = ctrl.aiBundle.chatMessages,
                aiStreamingText = ctrl.aiBundle.streamingText,
                isAiGenerating = ctrl.aiBundle.isGenerating,
                installedModels = ctrl.aiBundle.installedModels,
                loadedModelPath = ctrl.aiBundle.loadedModelPath,
                modelDownloadState = ctrl.aiBundle.downloadState
            )
        }

        val algoCfg = prefs.algorithmConfig
        val baseline = baselineEngine.compute(sortedMetrics, sickDates, config = algoCfg)
        val rawRadar = baseline?.let {
            healthRadarEngine.evaluate(
                baseline = it,
                isRecoveryModeActive = prefs.isRecoveryModeActive,
                isLutealPhase = cycleStatus?.isLutealToleranceActive == true,
                config = algoCfg
            )
        }
        // Zero-guesswork: hide Health Radar if 0 real overnight biomarkers exist
        val radar = rawRadar?.takeIf { it.checks.isNotEmpty() || it.isRecoveryModeActive }
        val rawReadiness = if (baseline != null) {
            readinessEngine.compute(
                metrics = sortedMetrics,
                baseline = baseline,
                profile = prefs.profile,
                radarLevel = radar?.level ?: HealthRadarLevel.NORMAL,
                isRecoveryModeActive = prefs.isRecoveryModeActive,
                config = algoCfg
            )
        } else null
        val readiness = rawReadiness?.takeIf { it.score > 0 }

        val rawFitnessAge = fitnessAgeEngine.compute(
            metrics = sortedMetrics,
            sickDates = sickDates,
            profile = prefs.profile,
            today = today
        )
        // Zero-guesswork: hide Fitness Age if neither API Fitness Age nor any real biometric pillar exists
        val fitnessAge = rawFitnessAge.takeIf { it.origin == MetricOrigin.GARMIN_API || it.pillars.isNotEmpty() }

        val suggestedBedtime = readiness?.sleepDebt?.suggestedBedtime ?: java.time.LocalTime.of(22, 45)
        val hydroCaf = hydrationAndCaffeineEngine.analyze(
            hydrationLogs = suite.hydrationLogs,
            caffeineLogs = suite.caffeineLogs,
            todayActivities = localizedActivities,
            baseWaterGoalMl = prefs.waterBaseGoalMl,
            halfLifeHours = prefs.caffeineHalfLifeHours,
            suggestedBedtime = suggestedBedtime,
            today = today,
            config = algoCfg
        )

        // Feed high bedtime caffeine (>50mg) and supplement intakes into HabitCorrelationEngine!
        val syntheticHabits = mutableMapOf<LocalDate, MutableSet<String>>()
        val syntheticLabels = mutableMapOf<String, String>()
        hydroCaf.highBedtimeCaffeineDates.forEach { d ->
            syntheticHabits.getOrPut(d) { mutableSetOf() }.add(CanonicalTags.HABIT_LATE_CAFFEINE)
        }
        val suppNameById = localizedSupplements.associate { it.id to it.name }
        suite.supplementIntakes.filter { it.taken }.forEach { intake ->
            val key = "supp_corr_${intake.supplementId}"
            syntheticHabits.getOrPut(intake.date) { mutableSetOf() }.add(key)
            suppNameById[intake.supplementId]?.let { syntheticLabels[key] = it }
        }

        val habitAnalysis = habitCorrelationEngine.analyze(
            metrics = sortedMetrics,
            journalEntries = core.journals,
            availableTags = localizedTags,
            sleepGoalHours = prefs.profile.sleepGoalHours,
            syntheticDailyHabits = syntheticHabits,
            syntheticLabels = syntheticLabels
        )

        val dailyInsights = if (baseline != null && readiness != null && radar != null) {
            insightsTranslatorEngine.buildDailyInsights(
                today = todayMetric,
                baseline = baseline,
                readiness = readiness,
                radar = radar,
                fitnessAge = fitnessAge ?: rawFitnessAge
            )
        } else null

        val periodSlice = aggregateTrendMetrics(sortedMetrics.takeLast(ctrl.periodDays), ctrl.periodDays)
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
            today = today,
            config = algoCfg,
            profile = prefs.profile,
            hrZonesSyncedFromApi = prefs.hrZonesSyncedFromApi
        )

        val recurringPain = trainingLoadEngine.detectRecurringPainPatterns(
            painLogs = suite.painLogs,
            activities = localizedActivities,
            gearItems = suite.gear.map { it.copy(name = text.resolveDynamicText(it.name)) },
            today = today
        )

        val streakSummary = streakAndBadgeEngine.evaluate(
            dailyMetrics = sortedMetrics,
            journalEntries = core.journals,
            sleepGoalHours = prefs.profile.sleepGoalHours,
            isRecoveryModeActive = prefs.isRecoveryModeActive,
            today = today
        )

        val wrappedWeekly = wrappedSummaryEngine.build(
            period = WrappedPeriod.WEEKLY_7D,
            dailyMetrics = sortedMetrics,
            activities = localizedActivities,
            readiness = readiness,
            fitnessAge = fitnessAge,
            trainingLoad = trainingLoad,
            streakSummary = streakSummary,
            habitAnalysis = habitAnalysis,
            locale = text.currentLocale()
        )
        val wrappedMonthly = wrappedSummaryEngine.build(
            period = WrappedPeriod.MONTHLY_30D,
            dailyMetrics = sortedMetrics,
            activities = localizedActivities,
            readiness = readiness,
            fitnessAge = fitnessAge,
            trainingLoad = trainingLoad,
            streakSummary = streakSummary,
            habitAnalysis = habitAnalysis,
            locale = text.currentLocale()
        )

        val defaultPair = formComparatorEngine.findDefaultPair(localizedActivities)
        val dailyPulse = dailyPulseEngine.compute(
            dailyMetrics = sortedMetrics,
            activities = localizedActivities,
            baseline = baseline,
            readiness = readiness,
            profile = prefs.profile,
            isRecoveryModeActive = prefs.isRecoveryModeActive,
            napLogs = suite.napLogs,
            bedtimeCaffeineMg = hydroCaf.caffeineAtBedtimeMg,
            today = today,
            config = algoCfg
        )
        val strengthSummary = strengthAndMuscleEngine.analyze(
            logs = suite.strengthSets,
            today = today,
            config = algoCfg
        )
        val localMl = localMlAnalyticsEngine.analyze(sortedMetrics, sickDates)
        val nowHour = java.time.LocalTime.now().hour
        val autoMorningEligible = prefs.onboardingCompleted &&
            prefs.morningReportEnabled &&
            !ctrl.morningDismissedSession &&
            prefs.lastMorningReportDateIso != today.toString() &&
            nowHour in 5..13
        val showMorningReport = ctrl.morningForceOpen || autoMorningEligible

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
            dailyPulse = dailyPulse,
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
            weightTrend = weightTrend,
            hydrationCaffeine = hydroCaf,
            circadian = circadian,
            cycleStatus = cycleStatus,
            isTodayPeriodLogged = isTodayPeriod,
            supplements = localizedSupplements,
            todayTakenSupplementIds = todayTakenSuppIds,
            painLogs = suite.painLogs,
            recurringPainWarnings = recurringPain,
            napLogs = suite.napLogs,
            hydrationLogs = suite.hydrationLogs,
            strengthSummary = strengthSummary,
            showMorningReport = showMorningReport,
            wrappedWeekly = wrappedWeekly,
            wrappedMonthly = wrappedMonthly,
            healthConnectAvailability = hcAvail,
            healthConnectConnected = hcConnected,
            apiDiagnostics = ctrl.apiDiagnostics,
            apiAlertMessage = apiAlertMsg,
            updater = ctrl.updater,
            showSupportPrompt = eligibleForSupport,
            showSupportDontShowCheckbox = prefs.supportPromptShownCount >= 1,
            localMl = localMl,
            aiReviews = ctrl.aiBundle.reviews,
            aiChatMessages = ctrl.aiBundle.chatMessages,
            aiStreamingText = ctrl.aiBundle.streamingText,
            isAiGenerating = ctrl.aiBundle.isGenerating,
            installedModels = ctrl.aiBundle.installedModels,
            loadedModelPath = ctrl.aiBundle.loadedModelPath,
            modelDownloadState = ctrl.aiBundle.downloadState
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

    fun testAndSyncApi(pendingToken: String? = null) {
        viewModelScope.launch {
            isSyncingFlow.value = true
            if (!pendingToken.isNullOrBlank()) {
                repository.saveApiToken(pendingToken)
            }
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

    fun showInfoMessage(message: String) {
        viewModelScope.launch { _messages.emit(message) }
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

    fun completeOnboardingGarminApi(
        birthDate: LocalDate,
        gender: Gender,
        sleepGoalHours: Double,
        token: String
    ) {
        viewModelScope.launch {
            isSyncingFlow.value = true
            repository.updateProfile(birthDate, gender, sleepGoalHours)
            if (token.isNotBlank()) {
                repository.saveApiToken(token)
            }
            repository.setOnboardingCompleted(true)
            val sync = if (token.isNotBlank()) repository.syncNow(45) else null
            isSyncingFlow.value = false
            sync?.let { _messages.emit(it.message) }
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun skipOnboarding() {
        viewModelScope.launch {
            repository.setOnboardingCompleted(true)
            repository.ensureInitialized()
            GarnewGlanceWidget.refreshAll(appContext)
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

    fun clearAllLocalData() {
        viewModelScope.launch {
            repository.clearAllLocalData()
            _messages.emit(text.string(R.string.msg_local_data_cleared))
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun updateAlgorithmConfig(config: AlgorithmConfig) {
        viewModelScope.launch {
            repository.updateAlgorithmConfig(config)
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun resetAlgorithmConfig() {
        viewModelScope.launch {
            repository.resetAlgorithmConfig()
            repository.updateWellnessPreferences(caffeineHalfLifeHours = 5.0)
            _messages.emit(text.string(R.string.algo_reset_done))
            GarnewGlanceWidget.refreshAll(appContext)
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

    // --- v1.1.0 Wellness Suite Actions ---
    fun logWeight(weightKg: Double, bodyFatPct: Double?) {
        viewModelScope.launch {
            repository.logWeight(LocalDate.now(), weightKg, bodyFatPct)
            _messages.emit(text.string(R.string.weight_saved_msg))
        }
    }

    fun addWater250ml() {
        viewModelScope.launch {
            repository.addWaterMl(250)
            _messages.emit(text.string(R.string.water_added_msg))
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun addCaffeine(amountMg: Int, label: String) {
        viewModelScope.launch {
            repository.addCaffeineMg(amountMg, label)
            _messages.emit(text.string(R.string.caffeine_logged_msg, amountMg))
        }
    }

    fun toggleTodayPeriodDay() {
        val next = !uiState.value.isTodayPeriodLogged
        viewModelScope.launch {
            repository.toggleCyclePeriodDay(LocalDate.now(), next)
            _messages.emit(text.string(R.string.cycle_logged_msg))
        }
    }

    fun updateWellnessPrefs(
        waterBaseGoalMl: Int? = null,
        caffeineHalfLifeHours: Double? = null,
        cycleTrackingEnabled: Boolean? = null,
        cycleTypicalLengthDays: Int? = null
    ) {
        viewModelScope.launch {
            repository.updateWellnessPreferences(
                waterBaseGoalMl = waterBaseGoalMl,
                caffeineHalfLifeHours = caffeineHalfLifeHours,
                cycleTrackingEnabled = cycleTrackingEnabled,
                cycleTypicalLengthDays = cycleTypicalLengthDays
            )
            _messages.emit(text.string(R.string.msg_profile_updated))
        }
    }

    fun toggleSupplementTaken(supplementId: String) {
        val currentlyTaken = supplementId in uiState.value.todayTakenSupplementIds
        viewModelScope.launch {
            repository.toggleSupplementTaken(supplementId, LocalDate.now(), !currentlyTaken)
        }
    }

    fun addSupplement(name: String, dosage: String, timeOfDay: SupplementTimeOfDay) {
        viewModelScope.launch {
            repository.addSupplement(name, dosage, timeOfDay)
            _messages.emit(text.string(R.string.msg_tag_added, name.trim()))
        }
    }

    fun deleteSupplement(id: String) {
        viewModelScope.launch {
            repository.deleteSupplement(id)
        }
    }

    fun logPain(region: BodyRegion, severity: Int, activityId: String? = null, gearId: String? = null) {
        viewModelScope.launch {
            repository.logPain(region, severity, LocalDate.now(), activityId, gearId)
            _messages.emit(text.string(R.string.pain_saved_msg))
        }
    }

    fun completeBreathingSession() {
        viewModelScope.launch {
            repository.logBreathingSession(LocalDate.now())
            _messages.emit(text.string(R.string.breathe_done_msg))
        }
    }

    fun onHealthConnectPermissionsResult() {
        viewModelScope.launch {
            val granted = repository.hasHealthConnectPermissions()
            healthConnectConnectedFlow.value = granted
            repository.setHealthConnectEnabled(granted)
            if (granted) {
                syncHealthConnectNow()
            }
        }
    }

    fun syncHealthConnectNow() {
        viewModelScope.launch {
            isSyncingFlow.value = true
            val res = repository.syncHealthConnect(30)
            healthConnectConnectedFlow.value = repository.hasHealthConnectPermissions()
            isSyncingFlow.value = false
            if (res.success) {
                _messages.emit(text.string(R.string.hc_synced_msg, res.mergedDays, res.weightRecords))
                GarnewGlanceWidget.refreshAll(appContext)
            } else {
                _messages.emit(res.errorMessage ?: text.string(R.string.hc_status_unavailable))
            }
        }
    }

    fun exportHealthPdf(uri: Uri, periodDays: Int, excludeWeight: Boolean, excludeCycle: Boolean) {
        viewModelScope.launch {
            val s = uiState.value
            val input = HealthPdfReportGenerator.ReportInput(
                periodDays = periodDays,
                metrics = s.dailyMetrics,
                weightTrend = s.weightTrend,
                episodes = s.illnessEpisodes,
                painLogs = s.painLogs,
                excludeWeight = excludeWeight,
                excludeCycle = excludeCycle,
                disclaimerText = text.medicalDisclaimer()
            )
            pdfReportGenerator.exportToUri(uri, input).fold(
                onSuccess = { _messages.emit(text.string(R.string.pdf_exported_msg)) },
                onFailure = { _messages.emit(text.string(R.string.pdf_error_msg)) }
            )
        }
    }

    fun shareHealthPdf(periodDays: Int, excludeWeight: Boolean, excludeCycle: Boolean) {
        val s = uiState.value
        val input = HealthPdfReportGenerator.ReportInput(
            periodDays = periodDays,
            metrics = s.dailyMetrics,
            weightTrend = s.weightTrend,
            episodes = s.illnessEpisodes,
            painLogs = s.painLogs,
            excludeWeight = excludeWeight,
            excludeCycle = excludeCycle,
            disclaimerText = text.medicalDisclaimer()
        )
        pdfReportGenerator.sharePdf(input).onFailure {
            viewModelScope.launch { _messages.emit(text.string(R.string.pdf_error_msg)) }
        }
    }

    // --- v1.3.0: Naps, Strength Builder, Morning Report & 90D/1Y Downsampling ---
    private fun aggregateTrendMetrics(slice: List<DailyMetric>, periodDays: Int): List<DailyMetric> {
        if (periodDays <= 30 || slice.size <= 30) return slice
        val bucketSize = if (periodDays >= 365) 14 else 7
        return slice.chunked(bucketSize).map { chunk ->
            val anchor = chunk.last()
            anchor.copy(
                steps = chunk.map { it.steps }.average().toInt(),
                rhr = chunk.map { it.rhr }.average().toInt(),
                hrv = chunk.map { it.hrv }.average(),
                sleepDurationMin = chunk.map { it.sleepDurationMin }.average().toInt(),
                deepSleepMin = chunk.map { it.deepSleepMin }.average().toInt(),
                remSleepMin = chunk.map { it.remSleepMin }.average().toInt(),
                lightSleepMin = chunk.map { it.lightSleepMin }.average().toInt(),
                awakeMin = chunk.map { it.awakeMin }.average().toInt(),
                bodyBatteryMorning = chunk.map { it.bodyBatteryMorning }.average().toInt(),
                bodyBatteryMin = chunk.map { it.bodyBatteryMin }.average().toInt(),
                bodyBatteryMax = chunk.map { it.bodyBatteryMax }.average().toInt(),
                avgStress = chunk.map { it.avgStress }.average().toInt(),
                nightStress = chunk.map { it.nightStress }.average().toInt()
            )
        }
    }

    fun logNap(durationMin: Int) {
        viewModelScope.launch {
            repository.logNap(durationMin)
            _messages.emit(text.string(R.string.nap_logged_msg, durationMin))
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun logStrengthSet(
        exerciseKey: String,
        exerciseName: String,
        muscleGroup: MuscleGroup,
        setsCount: Int,
        reps: Int,
        weightKg: Double,
        rpe: Int = 7
    ) {
        viewModelScope.launch {
            repository.logStrengthSet(
                exerciseKey = exerciseKey,
                exerciseName = exerciseName,
                muscleGroup = muscleGroup,
                setsCount = setsCount,
                reps = reps,
                weightKg = weightKg,
                rpe = rpe
            )
            _messages.emit(text.string(R.string.strength_logged_msg, exerciseName))
        }
    }

    fun deleteStrengthSet(id: Long) {
        viewModelScope.launch {
            repository.deleteStrengthSet(id)
        }
    }

    fun setMorningReportEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setMorningReportEnabled(enabled)
        }
    }

    fun openMorningReportNow() {
        morningReportForceOpenFlow.value = true
    }

    fun dismissMorningReport() {
        morningReportForceOpenFlow.value = false
        morningReportDismissedThisSession.value = true
        viewModelScope.launch {
            repository.markMorningReportSeen(LocalDate.now())
        }
    }

    // =========================================================================
    // v1.5.0: On-Device ML + Local GGUF AI Coach, Reviews & Model Manager
    // =========================================================================

    private fun isPolishLocale(): Boolean =
        text.currentLocale().language.equals("pl", ignoreCase = true)

    private fun resolveActiveModel(state: GarnewUiState): InstalledLocalModel? {
        val cfg = state.preferences.localAiConfig
        if (cfg.activeModelPath.isNotBlank()) {
            state.installedModels.firstOrNull { it.absolutePath == cfg.activeModelPath }?.let { return it }
        }
        return state.installedModels.firstOrNull()
    }

    private fun buildAiContext(state: GarnewUiState): String = aiContextBuilder.buildContextBlock(
        dailyMetrics = state.dailyMetrics,
        baseline = state.baseline,
        readiness = state.readiness,
        pulse = state.dailyPulse,
        radar = state.radar,
        fitnessAge = state.fitnessAge,
        trainingLoad = state.trainingLoad,
        ml = state.localMl,
        habits = state.habitAnalysis,
        hydroCaf = state.hydrationCaffeine,
        recentActivities = state.activities,
        recentJournals = state.journalEntries,
        recentReviews = state.aiReviews
    )

    private fun buildDeterministicReviewText(state: GarnewUiState, kind: AiReviewKind, isPolish: Boolean): String {
        val m = state.todayMetric
        val readiness = state.readiness?.score ?: 0
        val ml = state.localMl
        val sleepScore = state.dailyPulse?.sleepQuality?.score ?: 0
        val bb = state.dailyPulse?.bodyBattery?.currentLevel ?: 0
        val strain = state.dailyPulse?.strain?.score ?: 0.0
        val acwr = state.trainingLoad?.acwr ?: 0.0
        val prev = state.aiReviews.firstOrNull()

        if (m == null) {
            return if (isPolish) {
                "Brak zsynchronizowanych danych z Garmin API — zsynchronizuj dane, aby wygenerować przegląd."
            } else {
                "No Garmin API data synced yet — sync your data first to generate a review."
            }
        }

        val sleepH = m.sleepDurationMin / 60
        val sleepM = m.sleepDurationMin % 60
        val hrvText = if (m.hrv > 0) "${m.hrv.toInt()} ms" else "—"
        val rhrText = if (m.rhr > 0) "${m.rhr} bpm" else "—"
        val anomalyNote = ml?.let {
            if (isPolish) {
                "Lokalny ML (Mahalanobis): ryzyko anomalii ${it.multivariateAnomalyRiskPct}%" +
                    (if (it.topAnomalyDrivers.isNotEmpty()) " (${it.topAnomalyDrivers.joinToString()})" else "") + "."
            } else {
                "On-device ML (Mahalanobis): anomaly risk ${it.multivariateAnomalyRiskPct}%" +
                    (if (it.topAnomalyDrivers.isNotEmpty()) " (${it.topAnomalyDrivers.joinToString()})" else "") + "."
            }
        }.orEmpty()

        val prevDelta = if (prev != null && prev.readinessScore > 0 && readiness > 0) {
            val d = readiness - prev.readinessScore
            val sign = if (d >= 0) "+" else ""
            if (isPolish) " Zmiana vs poprzedni raport (${prev.date}): gotowość ${sign}${d}%."
            else " Change vs previous review (${prev.date}): readiness ${sign}${d}%."
        } else ""

        return when (kind) {
            AiReviewKind.MORNING_NIGHT_REVIEW -> if (isPolish) {
                "Sen: ${sleepH}h ${sleepM}m (ocena ${if (sleepScore > 0) "$sleepScore/100" else "—"}), " +
                    "HRV: $hrvText, RHR: $rhrText, Body Battery: ${if (bb > 0) "$bb%" else "—"}, Gotowość: ${if (readiness > 0) "$readiness%" else "—"}. " +
                    "$anomalyNote$prevDelta " +
                    (state.trainingLoad?.whatToday?.shortTitle?.let { "Plan na dziś: $it." } ?: "")
            } else {
                "Sleep: ${sleepH}h ${sleepM}m (score ${if (sleepScore > 0) "$sleepScore/100" else "—"}), " +
                    "HRV: $hrvText, RHR: $rhrText, Body Battery: ${if (bb > 0) "$bb%" else "—"}, Readiness: ${if (readiness > 0) "$readiness%" else "—"}. " +
                    "$anomalyNote$prevDelta " +
                    (state.trainingLoad?.whatToday?.shortTitle?.let { "Plan today: $it." } ?: "")
            }

            AiReviewKind.DAY_SUMMARY -> if (isPolish) {
                "Podsumowanie dnia: ${m.steps} kroków, wysiłek ${String.format(java.util.Locale.getDefault(), "%.1f", strain)}/21, " +
                    "Body Battery: ${if (bb > 0) "$bb%" else "—"}, stres średni: ${if (m.avgStress > 0) m.avgStress else "—"}. " +
                    "Woda: ${state.hydrationCaffeine?.waterTodayMl ?: 0}/${state.hydrationCaffeine?.waterTargetMl ?: 2200} ml, " +
                    "kofeina o porze snu: ${state.hydrationCaffeine?.caffeineAtBedtimeMg ?: 0} mg. $anomalyNote"
            } else {
                "Day summary: ${m.steps} steps, strain ${String.format(java.util.Locale.getDefault(), "%.1f", strain)}/21, " +
                    "Body Battery: ${if (bb > 0) "$bb%" else "—"}, avg stress: ${if (m.avgStress > 0) m.avgStress else "—"}. " +
                    "Water: ${state.hydrationCaffeine?.waterTodayMl ?: 0}/${state.hydrationCaffeine?.waterTargetMl ?: 2200} ml, " +
                    "caffeine at bedtime: ${state.hydrationCaffeine?.caffeineAtBedtimeMg ?: 0} mg. $anomalyNote"
            }

            AiReviewKind.TREND_CHECK -> {
                val hrvF = ml?.hrvForecast?.let {
                    if (isPolish) "Prognoza HRV 5d: ${it.currentValue.toInt()}→${it.projected5dValue.toInt()} ms"
                    else "HRV 5d forecast: ${it.currentValue.toInt()}→${it.projected5dValue.toInt()} ms"
                }
                val rhrF = ml?.rhrForecast?.let {
                    if (isPolish) "RHR 5d: ${it.currentValue.toInt()}→${it.projected5dValue.toInt()} bpm"
                    else "RHR 5d: ${it.currentValue.toInt()}→${it.projected5dValue.toInt()} bpm"
                }
                val parts = listOfNotNull(hrvF, rhrF).joinToString(" • ")
                if (isPolish) {
                    "Analiza trendów (ACWR ${String.format(java.util.Locale.getDefault(), "%.2f", acwr)}): " +
                        (if (parts.isNotBlank()) "$parts. " else "") +
                        "$anomalyNote$prevDelta"
                } else {
                    "Trend analysis (ACWR ${String.format(java.util.Locale.getDefault(), "%.2f", acwr)}): " +
                        (if (parts.isNotBlank()) "$parts. " else "") +
                        "$anomalyNote$prevDelta"
                }
            }
        }.trim()
    }

    fun generateAiReview(
        kind: AiReviewKind,
        sendNotification: Boolean = uiState.value.preferences.localAiConfig.autoReviewNotificationsEnabled
    ) {
        if (isAiGeneratingFlow.value) return
        val state = uiState.value
        val isPl = isPolishLocale()
        val reviewTitle = when (kind) {
            AiReviewKind.MORNING_NIGHT_REVIEW -> text.string(R.string.ai_review_title_morning)
            AiReviewKind.DAY_SUMMARY -> text.string(R.string.ai_review_title_day)
            AiReviewKind.TREND_CHECK -> text.string(R.string.ai_review_title_trend)
        }
        val activeModel = resolveActiveModel(state)

        aiGenerationJob?.cancel()
        aiGenerationJob = viewModelScope.launch {
            isAiGeneratingFlow.value = true
            aiStreamingTextFlow.value = ""
            try {
                val finalText: String
                val usedModelName: String
                if (activeModel != null) {
                    usedModelName = activeModel.displayName
                    val cfg = state.preferences.localAiConfig
                    val sys = aiContextBuilder.buildSystemPrompt(isPolish = isPl, enableThinking = cfg.enableThinkingMode)
                    val ctx = buildAiContext(state)
                    val prompt = aiContextBuilder.buildReviewPrompt(kind, isPolish = isPl)
                    var latest = ""
                    localLlmManager.streamResponse(
                        modelPath = activeModel.absolutePath,
                        systemPrompt = sys,
                        contextBlock = ctx,
                        userPrompt = prompt,
                        config = cfg
                    ).collect { partial ->
                        latest = partial
                        aiStreamingTextFlow.value = partial
                    }
                    finalText = latest.ifBlank { buildDeterministicReviewText(state, kind, isPl) }
                } else {
                    usedModelName = text.string(R.string.ai_model_local_ml_only)
                    finalText = buildDeterministicReviewText(state, kind, isPl)
                    aiStreamingTextFlow.value = finalText
                }

                val notifPosted = if (sendNotification) {
                    notificationManager.showAiReviewNotification(
                        title = "Garnew AI • $reviewTitle",
                        body = finalText
                    )
                } else false

                repository.saveAiReview(
                    kind = kind,
                    title = reviewTitle,
                    body = finalText,
                    modelName = usedModelName,
                    readinessAtTime = state.readiness?.score ?: 0,
                    hrvAtTime = state.todayMetric?.hrv ?: 0.0,
                    rhrAtTime = state.todayMetric?.rhr ?: 0,
                    sleepMinAtTime = state.todayMetric?.sleepDurationMin ?: 0,
                    anomalyRiskPct = state.localMl?.multivariateAnomalyRiskPct ?: 0,
                    sentAsNotification = notifPosted
                )
                _messages.emit(
                    text.string(
                        if (notifPosted) R.string.ai_review_saved_and_notified else R.string.ai_review_saved_only
                    )
                )
            } catch (t: Throwable) {
                if (t !is kotlinx.coroutines.CancellationException) {
                    _messages.emit(t.message ?: text.string(R.string.ai_generation_error))
                }
            } finally {
                isAiGeneratingFlow.value = false
                aiStreamingTextFlow.value = ""
            }
        }
    }

    fun sendAiChatMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || isAiGeneratingFlow.value) return
        val state = uiState.value
        val isPl = isPolishLocale()
        val activeModel = resolveActiveModel(state)

        aiGenerationJob?.cancel()
        aiGenerationJob = viewModelScope.launch {
            repository.saveAiChatMessage(isUser = true, text = prompt)
            if (activeModel == null) {
                val fallback = text.string(R.string.ai_chat_no_model_reply) + "\n\n" +
                    buildDeterministicReviewText(state, AiReviewKind.TREND_CHECK, isPl)
                repository.saveAiChatMessage(
                    isUser = false,
                    text = fallback,
                    modelName = text.string(R.string.ai_model_local_ml_only)
                )
                return@launch
            }

            isAiGeneratingFlow.value = true
            aiStreamingTextFlow.value = ""
            try {
                val cfg = state.preferences.localAiConfig
                val sys = aiContextBuilder.buildSystemPrompt(isPolish = isPl, enableThinking = cfg.enableThinkingMode)
                val ctx = buildAiContext(state)
                var latest = ""
                localLlmManager.streamResponse(
                    modelPath = activeModel.absolutePath,
                    systemPrompt = sys,
                    contextBlock = ctx,
                    userPrompt = prompt,
                    config = cfg
                ).collect { partial ->
                    latest = partial
                    aiStreamingTextFlow.value = partial
                }
                if (latest.isNotBlank()) {
                    repository.saveAiChatMessage(
                        isUser = false,
                        text = latest,
                        modelName = activeModel.displayName
                    )
                }
            } catch (t: Throwable) {
                if (t !is kotlinx.coroutines.CancellationException) {
                    _messages.emit(t.message ?: text.string(R.string.ai_generation_error))
                }
            } finally {
                isAiGeneratingFlow.value = false
                aiStreamingTextFlow.value = ""
            }
        }
    }

    fun stopAiGeneration() {
        localLlmManager.cancelGeneration()
        aiGenerationJob?.cancel()
        isAiGeneratingFlow.value = false
        aiStreamingTextFlow.value = ""
    }

    fun deleteAiReview(id: Long) {
        viewModelScope.launch { repository.deleteAiReview(id) }
    }

    fun clearAiReviews() {
        viewModelScope.launch {
            repository.clearAiReviews()
            _messages.emit(text.string(R.string.ai_history_cleared))
        }
    }

    fun clearAiChat() {
        viewModelScope.launch {
            repository.clearAiChat()
            _messages.emit(text.string(R.string.ai_chat_cleared))
        }
    }

    fun applyMlSuggestedWeights() {
        val suggested = uiState.value.localMl?.suggestedWeights ?: return
        viewModelScope.launch {
            val current = uiState.value.preferences.algorithmConfig
            repository.updateAlgorithmConfig(
                current.copy(
                    readinessWeightHrv = suggested.hrvWeightPct,
                    readinessWeightRhr = suggested.rhrWeightPct,
                    readinessWeightSleep = suggested.sleepWeightPct,
                    readinessWeightBodyBattery = suggested.bodyBatteryWeightPct
                )
            )
            _messages.emit(text.string(R.string.ai_ml_weights_applied))
        }
    }

    fun downloadModelPreset(preset: LocalModelPreset) {
        viewModelScope.launch {
            localLlmManager.downloadPreset(preset).fold(
                onSuccess = { installed ->
                    selectInstalledModel(installed)
                    _messages.emit(text.string(R.string.ai_model_downloaded_msg, installed.displayName))
                },
                onFailure = { err ->
                    if (err !is kotlinx.coroutines.CancellationException) {
                        _messages.emit(err.message ?: text.string(R.string.ai_model_download_error))
                    }
                }
            )
        }
    }

    fun cancelModelDownload() {
        localLlmManager.cancelDownload()
    }

    fun importCustomGguf(uri: Uri) {
        viewModelScope.launch {
            localLlmManager.importCustomGguf(uri).fold(
                onSuccess = { installed ->
                    selectInstalledModel(installed)
                    _messages.emit(text.string(R.string.ai_model_imported_msg, installed.displayName))
                },
                onFailure = { err ->
                    _messages.emit(err.message ?: text.string(R.string.ai_model_import_error))
                }
            )
        }
    }

    fun selectInstalledModel(model: InstalledLocalModel) {
        viewModelScope.launch {
            val current = uiState.value.preferences.localAiConfig
            repository.updateLocalAiConfig(
                current.copy(
                    activeModelPath = model.absolutePath,
                    activeModelName = model.displayName
                )
            )
            _messages.emit(text.string(R.string.ai_model_activated_msg, model.displayName))
        }
    }

    fun deleteInstalledModel(fileName: String) {
        viewModelScope.launch {
            val current = uiState.value.preferences.localAiConfig
            val wasActive = current.activeModelPath.endsWith("/$fileName")
            localLlmManager.deleteModel(fileName)
            if (wasActive) {
                val next = localLlmManager.installedModels.value.firstOrNull()
                repository.updateLocalAiConfig(
                    current.copy(
                        activeModelPath = next?.absolutePath.orEmpty(),
                        activeModelName = next?.displayName.orEmpty()
                    )
                )
            }
            _messages.emit(text.string(R.string.ai_model_deleted_msg, fileName))
        }
    }

    fun unloadAiModel() {
        viewModelScope.launch {
            localLlmManager.unloadModel()
            _messages.emit(text.string(R.string.ai_model_unloaded_msg))
        }
    }

    fun updateLocalAiConfig(config: LocalAiConfig) {
        viewModelScope.launch {
            repository.updateLocalAiConfig(config)
        }
    }
}
