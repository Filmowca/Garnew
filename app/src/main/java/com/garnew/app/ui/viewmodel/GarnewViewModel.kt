package com.garnew.app.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garnew.app.data.preferences.UserPreferences
import com.garnew.app.data.repository.GarnewRepository
import com.garnew.app.domain.engine.BaselineEngine
import com.garnew.app.domain.engine.FitnessAgeEngine
import com.garnew.app.domain.engine.HabitCorrelationEngine
import com.garnew.app.domain.engine.HealthRadarEngine
import com.garnew.app.domain.engine.InsightsTranslatorEngine
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.BaselineSnapshot
import com.garnew.app.domain.model.CustomTag
import com.garnew.app.domain.model.DailyInsights
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.DataSourceMode
import com.garnew.app.domain.model.FitnessAgeResult
import com.garnew.app.domain.model.Gender
import com.garnew.app.domain.model.HabitAnalysisResult
import com.garnew.app.domain.model.HealthRadarResult
import com.garnew.app.domain.model.IllnessEpisode
import com.garnew.app.domain.model.JournalEntry
import com.garnew.app.domain.model.ReadinessResult
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.model.TrendInsights
import com.garnew.app.notification.GarnewNotificationManager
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
import java.time.LocalDate
import javax.inject.Inject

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
    val trendInsights: TrendInsights? = null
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
    private val notificationManager: GarnewNotificationManager,
    private val workScheduler: WorkScheduler
) : ViewModel() {

    private val isSyncingFlow = MutableStateFlow(false)
    private val trendPeriodDaysFlow = MutableStateFlow(7)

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

    private val coreDataFlow = combine(
        repository.dailyMetricsFlow,
        repository.activitiesFlow,
        repository.journalEntriesFlow,
        repository.customTagsFlow,
        repository.illnessEpisodesFlow
    ) { metrics, activities, journals, tags, episodes ->
        CoreDataBundle(metrics, activities, journals, tags, episodes)
    }

    val uiState: StateFlow<GarnewUiState> = combine(
        coreDataFlow,
        repository.preferencesFlow,
        isSyncingFlow,
        trendPeriodDaysFlow
    ) { core, prefs, syncing, periodDays ->
        val sortedMetrics = core.metrics.sortedBy { it.date }
        val today = LocalDate.now()
        val todayMetric = sortedMetrics.lastOrNull()
        val todayJournal = core.journals.firstOrNull { it.date == today }
        val sickDates = core.journals.filter { it.isSickDay }.map { it.date }.toSet()

        if (todayMetric == null) {
            return@combine GarnewUiState(
                isLoading = false,
                isSyncing = syncing,
                preferences = prefs,
                customTags = core.tags,
                illnessEpisodes = core.episodes,
                trendPeriodDays = periodDays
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
            availableTags = core.tags,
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

        val periodSlice = sortedMetrics.takeLast(periodDays)
        val trendInsights = if (baseline != null && readiness != null) {
            insightsTranslatorEngine.buildTrendInsights(
                periodMetrics = periodSlice,
                baseline = baseline,
                readiness = readiness,
                activities = core.activities,
                periodDays = periodDays
            )
        } else null

        GarnewUiState(
            isLoading = false,
            isSyncing = syncing,
            preferences = prefs,
            dailyMetrics = sortedMetrics,
            todayMetric = todayMetric,
            activities = core.activities,
            journalEntries = core.journals,
            todayJournal = todayJournal,
            customTags = core.tags,
            illnessEpisodes = core.episodes,
            baseline = baseline,
            radar = radar,
            readiness = readiness,
            fitnessAge = fitnessAge,
            habitAnalysis = habitAnalysis,
            dailyInsights = dailyInsights,
            trendPeriodDays = periodDays,
            trendMetrics = periodSlice,
            trendInsights = trendInsights
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GarnewUiState()
    )

    fun setTrendPeriodDays(days: Int) {
        trendPeriodDaysFlow.value = days
    }

    fun syncNow() {
        viewModelScope.launch {
            isSyncingFlow.value = true
            val result = repository.syncNow(45)
            isSyncingFlow.value = false
            _messages.emit(result.messagePl)
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun testAndSyncApi() {
        viewModelScope.launch {
            isSyncingFlow.value = true
            val test = repository.testConnection()
            if (test.success) {
                val sync = repository.syncNow(45)
                _messages.emit(sync.messagePl)
            } else {
                _messages.emit(test.messagePl)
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
            _messages.emit(result.messagePl)
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun saveTodayCheckIn(
        habits: List<String>,
        symptoms: List<String>,
        note: String,
        isSickDay: Boolean
    ) {
        viewModelScope.launch {
            repository.saveJournalCheckIn(
                date = LocalDate.now(),
                habits = habits,
                symptoms = symptoms,
                note = note,
                isSickDay = isSickDay
            )
            _messages.emit("Zapisano dzisiejszy check-in.")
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
                _messages.emit("Włączono Tryb Regeneracji. Przypomnimy o sprawdzeniu samopoczucia za 48 godz.")
            } else {
                workScheduler.cancelRecoveryFollowUp()
                _messages.emit("Zakończono Tryb Regeneracji — witamy z powrotem!")
            }
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun quickLogSymptomsAndRecovery(symptoms: List<String>, enableRecovery: Boolean) {
        viewModelScope.launch {
            repository.logQuickSymptoms(
                newSymptoms = symptoms,
                activateRecoveryMode = enableRecovery,
                note = if (enableRecovery) "Aktywowano z Radaru Zdrowia" else ""
            )
            if (enableRecovery) {
                workScheduler.scheduleRecoveryFollowUp48h()
                _messages.emit("Zapisano objawy i włączono Tryb Regeneracji (sprawdzenie za 48h).")
            } else {
                _messages.emit("Zapisano objawy w dzisiejszym Dzienniku.")
            }
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun addCustomTag(label: String, category: TagCategory) {
        viewModelScope.launch {
            repository.addCustomTag(label, category)
            _messages.emit("Dodano tag „${label.trim()}”.")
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
            _messages.emit("Usunięto własny tag.")
        }
    }

    fun updateProfile(birthDate: LocalDate, gender: Gender, sleepGoalHours: Double) {
        viewModelScope.launch {
            repository.updateProfile(birthDate, gender, sleepGoalHours)
            _messages.emit("Zaktualizowano profil użytkownika.")
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }

    fun setDataSourceMode(mode: DataSourceMode) {
        viewModelScope.launch {
            repository.setDataSourceMode(mode)
            val label = if (mode == DataSourceMode.DEMO) "Tryb Demo" else "Garmin Personal API"
            _messages.emit("Przełączono źródło danych na: $label.")
        }
    }

    fun saveApiToken(token: String) {
        viewModelScope.launch {
            repository.saveApiToken(token)
            _messages.emit(
                if (token.isBlank()) "Usunięto klucz API." else "Bezpiecznie zapisano klucz API (Android Keystore)."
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
            _messages.emit("Zapisano ustawienia powiadomień.")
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
            if (radar.level != com.garnew.app.domain.model.HealthRadarLevel.NORMAL) {
                notificationManager.showHealthRadarAlertNotification(
                    headline = "Garnew • ${radar.level.titlePl} ${radar.level.badgeEmoji}",
                    body = radar.summaryPl
                )
            }
        } else {
            notificationManager.showTestNotification(
                title = "Garnew • Gotowość 84% 🟢 | Wiek: 30,2 lat",
                body = "Świetny dzień na 30 min aktywności. Sugerowany sen: 22:45."
            )
        }
        viewModelScope.launch {
            _messages.emit("Wysłano testowe powiadomienie (sprawdź na telefonie i zegarku Garmin).")
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val result = repository.exportBackup(uri)
            _messages.emit(result.getOrElse { "Błąd eksportu: ${it.localizedMessage}" })
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val result = repository.importBackup(uri)
            _messages.emit(result.getOrElse { "Błąd importu: ${it.localizedMessage}" })
            GarnewGlanceWidget.refreshAll(appContext)
        }
    }
}
