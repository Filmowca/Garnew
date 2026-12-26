package com.garnew.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.garnew.app.R
import com.garnew.app.ui.components.VoluntarySupportDialog
import com.garnew.app.ui.screens.AboutSettingsScreen
import com.garnew.app.ui.screens.ActivityDetailScreen
import com.garnew.app.ui.screens.AiCoachScreen
import com.garnew.app.ui.screens.AlgorithmLabScreen
import com.garnew.app.ui.screens.AppearanceSettingsScreen
import com.garnew.app.ui.screens.BackupAndUpdatesSettingsScreen
import com.garnew.app.ui.screens.BreathingExerciseScreen
import com.garnew.app.ui.screens.DataSourceSettingsScreen
import com.garnew.app.ui.screens.GearTrackerScreen
import com.garnew.app.ui.screens.HealthScreen
import com.garnew.app.ui.screens.JournalScreen
import com.garnew.app.ui.screens.NotificationsSettingsScreen
import com.garnew.app.ui.screens.OnboardingScreen
import com.garnew.app.ui.screens.ProfileSettingsScreen
import com.garnew.app.ui.screens.SettingsHubScreen
import com.garnew.app.ui.screens.SettingsSection
import com.garnew.app.ui.screens.SportScreen
import com.garnew.app.ui.screens.StrengthBuilderScreen
import com.garnew.app.ui.screens.MorningReportSheet
import com.garnew.app.ui.screens.TagsSettingsScreen
import com.garnew.app.ui.screens.TodayScreen
import com.garnew.app.ui.screens.WrappedScreen
import com.garnew.app.ui.viewmodel.GarnewViewModel

enum class GarnewTab(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    TODAY("today", R.string.nav_today, Icons.Rounded.WbSunny),
    SPORT("sport", R.string.nav_sport, Icons.AutoMirrored.Rounded.DirectionsRun),
    HEALTH("health", R.string.nav_health, Icons.Rounded.Favorite),
    JOURNAL("journal", R.string.nav_journal, Icons.Rounded.EditNote)
}

private const val SETTINGS_HUB_ROUTE = "settings"
private const val ACTIVITY_DETAIL_ROUTE = "activity/{activityId}"
private const val GEAR_TRACKER_ROUTE = "settings/gear"
private const val STRENGTH_BUILDER_ROUTE = "sport/strength"
private const val AI_COACH_ROUTE = "ai_coach/{tab}"
const val BREATHING_ROUTE = "breathing"
const val WRAPPED_ROUTE = "wrapped"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarnewAppRoot(
    viewModel: GarnewViewModel = hiltViewModel(),
    initialExternalRoute: String? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    if (!state.isLoading && !state.preferences.onboardingCompleted) {
        OnboardingScreen(
            initialBirthDate = state.preferences.profile.birthDate,
            initialGender = state.preferences.profile.gender,
            initialSleepGoalHours = state.preferences.profile.sleepGoalHours,
            onCompleteGarminApi = viewModel::completeOnboardingGarminApi,
            onSkip = viewModel::skipOnboarding
        )
        return
    }

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    var isChildDialogOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(initialExternalRoute) {
        if (!initialExternalRoute.isNullOrBlank()) {
            navController.navigate(initialExternalRoute) {
                launchSingleTop = true
            }
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: GarnewTab.TODAY.route
    val isMainTab = GarnewTab.entries.any { it.route == currentRoute }
    val hasOwnScaffold = currentRoute == ACTIVITY_DETAIL_ROUTE ||
        currentRoute == GEAR_TRACKER_ROUTE ||
        currentRoute == STRENGTH_BUILDER_ROUTE ||
        currentRoute == AI_COACH_ROUTE ||
        currentRoute == BREATHING_ROUTE ||
        currentRoute == WRAPPED_ROUTE

    fun navigateToTab(tab: GarnewTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val topBarTitle = when (currentRoute) {
        GarnewTab.TODAY.route -> stringResource(R.string.app_name)
        GarnewTab.SPORT.route -> stringResource(R.string.nav_sport)
        GarnewTab.HEALTH.route -> stringResource(R.string.nav_health)
        GarnewTab.JOURNAL.route -> stringResource(R.string.nav_journal)
        SETTINGS_HUB_ROUTE -> stringResource(R.string.nav_settings)
        SettingsSection.APPEARANCE.route -> stringResource(R.string.settings_appearance_title)
        SettingsSection.PROFILE.route -> stringResource(R.string.settings_profile_title)
        SettingsSection.TAGS.route -> stringResource(R.string.settings_tags_title)
        SettingsSection.NOTIFICATIONS.route -> stringResource(R.string.settings_notifications_title)
        SettingsSection.DATA_SOURCE.route -> stringResource(R.string.settings_data_source_title)
        SettingsSection.ALGORITHM_LAB.route -> stringResource(R.string.settings_algo_lab_title)
        SettingsSection.BACKUP_UPDATES.route -> stringResource(R.string.settings_backup_updates_title)
        SettingsSection.ABOUT.route -> stringResource(R.string.settings_about_title)
        else -> stringResource(R.string.app_name)
    }

    val privacyEnabled = state.preferences.privacyModeEnabled

    Scaffold(
        topBar = {
            if (!hasOwnScaffold) {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = topBarTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    },
                    navigationIcon = {
                        if (!isMainTab) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back)
                                )
                            }
                        }
                    },
                    actions = {
                        if (isMainTab) {
                            IconButton(onClick = { navController.navigate("ai_coach/0") }) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = stringResource(R.string.ai_coach_title),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (privacyEnabled) {
                                Surface(
                                    onClick = viewModel::togglePrivacyMode,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VisibilityOff,
                                            contentDescription = stringResource(R.string.cd_privacy_mode),
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.privacy_badge_short),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(2.dp))
                            } else {
                                IconButton(onClick = viewModel::togglePrivacyMode) {
                                    Icon(
                                        imageVector = Icons.Rounded.Visibility,
                                        contentDescription = stringResource(R.string.cd_privacy_mode),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { navController.navigate(SETTINGS_HUB_ROUTE) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = stringResource(R.string.nav_settings)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        },
        bottomBar = {
            if (isMainTab) {
                Column {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 0.dp
                    ) {
                        GarnewTab.entries.forEach { tab ->
                            val label = stringResource(tab.labelRes)
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = { Icon(tab.icon, contentDescription = label) },
                                label = {
                                    Text(
                                        text = label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = GarnewTab.TODAY.route,
            modifier = if (hasOwnScaffold) Modifier else Modifier.padding(innerPadding)
        ) {
            composable(GarnewTab.TODAY.route) {
                TodayScreen(
                    state = state,
                    onSyncNow = viewModel::syncNow,
                    onOpenDataSourceSettings = { navController.navigate(SettingsSection.DATA_SOURCE.route) },
                    onToggleQuickHabit = viewModel::toggleTodayHabitQuick,
                    onAddWater250 = viewModel::addWater250ml,
                    onAddCaffeine = viewModel::addCaffeine,
                    onLogNap = viewModel::logNap,
                    onOpenMorningReport = viewModel::openMorningReportNow,
                    onOpenBreathing = { navController.navigate(BREATHING_ROUTE) },
                    onOpenWrapped = { navController.navigate(WRAPPED_ROUTE) },
                    onOpenSport = { navigateToTab(GarnewTab.SPORT) },
                    onOpenHealth = { navigateToTab(GarnewTab.HEALTH) },
                    onOpenJournal = { navigateToTab(GarnewTab.JOURNAL) },
                    onOpenAiCoach = { navController.navigate("ai_coach/0") },
                    onDialogOpenChange = { isChildDialogOpen = it }
                )
            }
            composable(GarnewTab.SPORT.route) {
                SportScreen(
                    trainingLoad = state.trainingLoad,
                    activities = state.activities,
                    gearStatuses = state.gearStatuses,
                    strengthSummary = state.strengthSummary,
                    recurringPainWarnings = state.recurringPainWarnings,
                    privacyModeEnabled = privacyEnabled,
                    resolveText = viewModel::resolveDynamicText,
                    compareActivities = viewModel::compareActivities,
                    defaultComparisonPair = state.defaultComparisonPair,
                    onOpenActivity = { id -> navController.navigate("activity/$id") },
                    onImportActivityFile = viewModel::importActivityFile,
                    onOpenGearTracker = { navController.navigate(GEAR_TRACKER_ROUTE) },
                    onOpenStrengthBuilder = { navController.navigate(STRENGTH_BUILDER_ROUTE) }
                )
            }
            composable(STRENGTH_BUILDER_ROUTE) {
                StrengthBuilderScreen(
                    summary = state.strengthSummary,
                    onLogSet = viewModel::logStrengthSet,
                    onDeleteSet = viewModel::deleteStrengthSet,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(GarnewTab.HEALTH.route) {
                HealthScreen(
                    state = state,
                    onToggleRecoveryMode = viewModel::toggleRecoveryMode,
                    onQuickLogSymptoms = viewModel::quickLogSymptomsAndRecovery,
                    onSelectPeriodDays = viewModel::setTrendPeriodDays,
                    onShareFitnessAge = viewModel::shareFitnessAgeCard,
                    onLogWeight = viewModel::logWeight,
                    onTogglePeriodToday = viewModel::toggleTodayPeriodDay,
                    onLogPain = { region, sev -> viewModel.logPain(region, sev) },
                    onOpenBreathing = { navController.navigate(BREATHING_ROUTE) },
                    onOpenWrapped = { navController.navigate(WRAPPED_ROUTE) },
                    onExportPdf = viewModel::exportHealthPdf,
                    onSharePdf = viewModel::shareHealthPdf,
                    onDialogOpenChange = { isChildDialogOpen = it }
                )
            }
            composable(GarnewTab.JOURNAL.route) {
                JournalScreen(
                    state = state,
                    onSaveCheckInForDate = viewModel::saveCheckInForDate,
                    onAddCustomTag = viewModel::addCustomTag,
                    onToggleSupplement = viewModel::toggleSupplementTaken,
                    onAddSupplement = viewModel::addSupplement,
                    onAddCaffeine = viewModel::addCaffeine,
                    onTogglePeriodToday = viewModel::toggleTodayPeriodDay,
                    onDialogOpenChange = { isChildDialogOpen = it }
                )
            }
            composable(BREATHING_ROUTE) {
                BreathingExerciseScreen(
                    onSessionCompleted = {
                        viewModel.completeBreathingSession()
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(WRAPPED_ROUTE) {
                WrappedScreen(
                    weekly = state.wrappedWeekly,
                    monthly = state.wrappedMonthly,
                    resolveText = viewModel::resolveDynamicText,
                    onShareFitnessAgeCard = viewModel::shareFitnessAgeCard,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = ACTIVITY_DETAIL_ROUTE,
                arguments = listOf(navArgument("activityId") { type = NavType.StringType })
            ) { entry ->
                val actId = entry.arguments?.getString("activityId")
                val activity = state.activities.firstOrNull { it.id == actId }
                val hrZones = remember(activity, state.preferences.hrZoneConfig, state.baseline) {
                    activity?.let { viewModel.hrZoneDistributionFor(it) }.orEmpty()
                }
                ActivityDetailScreen(
                    activity = activity,
                    hrZones = hrZones,
                    privacyModeEnabled = privacyEnabled,
                    resolveText = viewModel::resolveDynamicText,
                    onSaveRpe = viewModel::saveActivityRpe,
                    onLogPain = { region, sev ->
                        viewModel.logPain(region, sev, activityId = activity?.id, gearId = activity?.gearId)
                    },
                    onShareCard = viewModel::shareWorkoutCard,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(GEAR_TRACKER_ROUTE) {
                GearTrackerScreen(
                    gearStatuses = state.gearStatuses,
                    resolveText = viewModel::resolveDynamicText,
                    onAddGear = viewModel::addGear,
                    onDeleteGear = viewModel::deleteGear,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = AI_COACH_ROUTE,
                arguments = listOf(navArgument("tab") { type = NavType.IntType })
            ) { entry ->
                val initialTab = entry.arguments?.getInt("tab") ?: 0
                AiCoachScreen(
                    state = state,
                    initialTab = initialTab,
                    onGenerateReview = { kind -> viewModel.generateAiReview(kind) },
                    onSendChat = viewModel::sendAiChatMessage,
                    onStopGeneration = viewModel::stopAiGeneration,
                    onDeleteReview = viewModel::deleteAiReview,
                    onClearReviews = viewModel::clearAiReviews,
                    onClearChat = viewModel::clearAiChat,
                    onApplyMlWeights = viewModel::applyMlSuggestedWeights,
                    onDownloadPreset = viewModel::downloadModelPreset,
                    onCancelDownload = viewModel::cancelModelDownload,
                    onImportCustomGguf = viewModel::importCustomGguf,
                    onSelectModel = viewModel::selectInstalledModel,
                    onDeleteModel = viewModel::deleteInstalledModel,
                    onUnloadModel = viewModel::unloadAiModel,
                    onUpdateAiConfig = viewModel::updateLocalAiConfig,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(SETTINGS_HUB_ROUTE) {
                SettingsHubScreen(
                    state = state,
                    onOpenSection = { section -> navController.navigate(section.route) },
                    onOpenGearTracker = { navController.navigate(GEAR_TRACKER_ROUTE) },
                    onOpenLocalAi = { navController.navigate("ai_coach/2") }
                )
            }
            composable(SettingsSection.APPEARANCE.route) {
                AppearanceSettingsScreen(
                    state = state,
                    onSetLanguage = viewModel::setAppLanguage,
                    onSetThemeMode = viewModel::setThemeMode,
                    onSetPalette = viewModel::setColorPalette,
                    onSetAmoled = viewModel::setAmoledTrueBlack
                )
            }
            composable(SettingsSection.PROFILE.route) {
                ProfileSettingsScreen(
                    state = state,
                    onUpdateProfile = viewModel::updateProfile,
                    onUpdateHrZoneConfig = viewModel::updateHrZoneConfig,
                    onUpdateWellnessPrefs = viewModel::updateWellnessPrefs
                )
            }
            composable(SettingsSection.TAGS.route) {
                TagsSettingsScreen(
                    state = state,
                    onAddCustomTag = viewModel::addCustomTag,
                    onSetTagHidden = viewModel::setTagHidden,
                    onDeleteCustomTag = viewModel::deleteCustomTag
                )
            }
            composable(SettingsSection.NOTIFICATIONS.route) {
                NotificationsSettingsScreen(
                    state = state,
                    onUpdateNotificationSettings = viewModel::updateNotificationSettings,
                    onSetMorningReportEnabled = viewModel::setMorningReportEnabled,
                    onSendTestNotification = viewModel::sendTestWatchNotification
                )
            }
            composable(SettingsSection.DATA_SOURCE.route) {
                DataSourceSettingsScreen(
                    state = state,
                    onSaveApiToken = viewModel::saveApiToken,
                    onTestAndSyncApi = viewModel::testAndSyncApi,
                    onClearLocalData = viewModel::clearAllLocalData,
                    onImportActivityFile = viewModel::importActivityFile,
                    onHealthConnectPermissionsResult = viewModel::onHealthConnectPermissionsResult,
                    onSyncHealthConnect = viewModel::syncHealthConnectNow,
                    onNotifyMessage = viewModel::showInfoMessage
                )
            }
            composable(SettingsSection.ALGORITHM_LAB.route) {
                AlgorithmLabScreen(
                    state = state,
                    onUpdateAlgorithmConfig = viewModel::updateAlgorithmConfig,
                    onUpdateCaffeineHalfLife = { hl -> viewModel.updateWellnessPrefs(caffeineHalfLifeHours = hl) },
                    onResetDefaults = viewModel::resetAlgorithmConfig,
                    onNotifyMessage = viewModel::showInfoMessage
                )
            }
            composable(SettingsSection.BACKUP_UPDATES.route) {
                BackupAndUpdatesSettingsScreen(
                    state = state,
                    onExportBackup = viewModel::exportBackup,
                    onImportBackup = viewModel::importBackup,
                    onExportPdf = viewModel::exportHealthPdf,
                    onSharePdf = viewModel::shareHealthPdf,
                    onCheckForUpdate = viewModel::checkForAppUpdate,
                    onDownloadAndInstallUpdate = viewModel::downloadAndInstallUpdate,
                    onOpenInstallPermissionSettings = {
                        runCatching { context.startActivity(viewModel.getInstallPermissionIntent()) }
                    }
                )
            }
            composable(SettingsSection.ABOUT.route) {
                AboutSettingsScreen(
                    onReplayOnboarding = viewModel::replayOnboarding
                )
            }
        }
    }

    if (state.showMorningReport && isMainTab && !isChildDialogOpen) {
        MorningReportSheet(
            state = state,
            onDismiss = viewModel::dismissMorningReport
        )
    } else if (state.showSupportPrompt && isMainTab && !isChildDialogOpen) {
        VoluntarySupportDialog(
            showDontShowAgainCheckbox = state.showSupportDontShowCheckbox,
            onDismiss = viewModel::dismissSupportPrompt
        )
    }
}
