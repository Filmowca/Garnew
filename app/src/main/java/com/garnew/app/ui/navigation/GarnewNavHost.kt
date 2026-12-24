package com.garnew.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.garnew.app.R
import com.garnew.app.ui.components.VoluntarySupportDialog
import com.garnew.app.ui.screens.AboutSettingsScreen
import com.garnew.app.ui.screens.AppearanceSettingsScreen
import com.garnew.app.ui.screens.BackupAndUpdatesSettingsScreen
import com.garnew.app.ui.screens.DataSourceSettingsScreen
import com.garnew.app.ui.screens.HealthScreen
import com.garnew.app.ui.screens.JournalScreen
import com.garnew.app.ui.screens.NotificationsSettingsScreen
import com.garnew.app.ui.screens.OnboardingScreen
import com.garnew.app.ui.screens.ProfileSettingsScreen
import com.garnew.app.ui.screens.SettingsHubScreen
import com.garnew.app.ui.screens.SettingsSection
import com.garnew.app.ui.screens.TagsSettingsScreen
import com.garnew.app.ui.screens.TodayScreen
import com.garnew.app.ui.screens.TrendsScreen
import com.garnew.app.ui.viewmodel.GarnewViewModel

enum class GarnewTab(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    TODAY("today", R.string.nav_today, Icons.Rounded.WbSunny),
    HEALTH("health", R.string.nav_health, Icons.Rounded.Favorite),
    JOURNAL("journal", R.string.nav_journal, Icons.Rounded.EditNote),
    TRENDS("trends", R.string.nav_trends, Icons.Rounded.Insights)
}

private const val SETTINGS_HUB_ROUTE = "settings"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarnewAppRoot(
    viewModel: GarnewViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Show calm 3-step onboarding on first launch (or when replayed from About)
    if (!state.isLoading && !state.preferences.onboardingCompleted) {
        OnboardingScreen(
            initialBirthDate = state.preferences.profile.birthDate,
            initialGender = state.preferences.profile.gender,
            initialSleepGoalHours = state.preferences.profile.sleepGoalHours,
            onCompleteDemo = viewModel::completeOnboardingDemo,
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

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: GarnewTab.TODAY.route
    val isMainTab = GarnewTab.entries.any { it.route == currentRoute }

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
        GarnewTab.HEALTH.route -> stringResource(R.string.nav_health)
        GarnewTab.JOURNAL.route -> stringResource(R.string.nav_journal)
        GarnewTab.TRENDS.route -> stringResource(R.string.nav_trends)
        SETTINGS_HUB_ROUTE -> stringResource(R.string.nav_settings)
        SettingsSection.APPEARANCE.route -> stringResource(R.string.settings_appearance_title)
        SettingsSection.PROFILE.route -> stringResource(R.string.settings_profile_title)
        SettingsSection.TAGS.route -> stringResource(R.string.settings_tags_title)
        SettingsSection.NOTIFICATIONS.route -> stringResource(R.string.settings_notifications_title)
        SettingsSection.DATA_SOURCE.route -> stringResource(R.string.settings_data_source_title)
        SettingsSection.BACKUP_UPDATES.route -> stringResource(R.string.settings_backup_updates_title)
        SettingsSection.ABOUT.route -> stringResource(R.string.settings_about_title)
        else -> stringResource(R.string.app_name)
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = topBarTitle,
                        style = MaterialTheme.typography.titleLarge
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
        },
        bottomBar = {
            if (isMainTab) {
                NavigationBar {
                    GarnewTab.entries.forEach { tab ->
                        val label = stringResource(tab.labelRes)
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navigateToTab(tab) },
                            icon = { Icon(tab.icon, contentDescription = label) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = GarnewTab.TODAY.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(GarnewTab.TODAY.route) {
                TodayScreen(
                    state = state,
                    resolveTagLabel = viewModel::resolveTagDisplay,
                    onSyncNow = viewModel::syncNow,
                    onOpenHealth = { navigateToTab(GarnewTab.HEALTH) },
                    onOpenJournal = { navigateToTab(GarnewTab.JOURNAL) },
                    onOpenTrends = { navigateToTab(GarnewTab.TRENDS) }
                )
            }
            composable(GarnewTab.HEALTH.route) {
                HealthScreen(
                    state = state,
                    onToggleRecoveryMode = viewModel::toggleRecoveryMode,
                    onQuickLogSymptoms = viewModel::quickLogSymptomsAndRecovery
                )
            }
            composable(GarnewTab.JOURNAL.route) {
                JournalScreen(
                    state = state,
                    onSaveCheckIn = viewModel::saveTodayCheckIn,
                    onAddCustomTag = viewModel::addCustomTag,
                    onDialogOpenChange = { isChildDialogOpen = it }
                )
            }
            composable(GarnewTab.TRENDS.route) {
                TrendsScreen(
                    state = state,
                    onSelectPeriodDays = viewModel::setTrendPeriodDays
                )
            }

            // Settings Hub + 7 categorized sub-screens
            composable(SETTINGS_HUB_ROUTE) {
                SettingsHubScreen(
                    state = state,
                    onOpenSection = { section -> navController.navigate(section.route) }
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
                    onUpdateProfile = viewModel::updateProfile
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
                    onSendTestNotification = viewModel::sendTestWatchNotification
                )
            }
            composable(SettingsSection.DATA_SOURCE.route) {
                DataSourceSettingsScreen(
                    state = state,
                    onSetDataSourceMode = viewModel::setDataSourceMode,
                    onSaveApiToken = viewModel::saveApiToken,
                    onTestAndSyncApi = viewModel::testAndSyncApi,
                    onRegenerateDemo = viewModel::regenerateDemoData
                )
            }
            composable(SettingsSection.BACKUP_UPDATES.route) {
                BackupAndUpdatesSettingsScreen(
                    state = state,
                    onExportBackup = viewModel::exportBackup,
                    onImportBackup = viewModel::importBackup,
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

    // Voluntary support prompt: never shown during onboarding, in settings, or over open dialogs
    if (state.showSupportPrompt && isMainTab && !isChildDialogOpen) {
        VoluntarySupportDialog(
            showDontShowAgainCheckbox = state.showSupportDontShowCheckbox,
            onDismiss = viewModel::dismissSupportPrompt
        )
    }
}
