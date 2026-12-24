package com.garnew.app.ui.navigation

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.garnew.app.ui.screens.HealthScreen
import com.garnew.app.ui.screens.JournalScreen
import com.garnew.app.ui.screens.SettingsScreen
import com.garnew.app.ui.screens.TodayScreen
import com.garnew.app.ui.screens.TrendsScreen
import com.garnew.app.ui.viewmodel.GarnewViewModel

enum class GarnewTab(
    val route: String,
    val labelPl: String,
    val icon: ImageVector
) {
    TODAY("today", "Dziś", Icons.Rounded.WbSunny),
    HEALTH("health", "Zdrowie", Icons.Rounded.Favorite),
    JOURNAL("journal", "Dziennik", Icons.Rounded.EditNote),
    TRENDS("trends", "Trendy", Icons.Rounded.Insights)
}

private const val SETTINGS_ROUTE = "settings"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarnewAppRoot(
    viewModel: GarnewViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: GarnewTab.TODAY.route
    val isSettings = currentRoute == SETTINGS_ROUTE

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
        GarnewTab.TODAY.route -> "Garnew"
        GarnewTab.HEALTH.route -> "Zdrowie"
        GarnewTab.JOURNAL.route -> "Dziennik"
        GarnewTab.TRENDS.route -> "Trendy"
        SETTINGS_ROUTE -> "Ustawienia"
        else -> "Garnew"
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
                    if (isSettings) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Wróć"
                            )
                        }
                    }
                },
                actions = {
                    if (!isSettings) {
                        IconButton(onClick = { navController.navigate(SETTINGS_ROUTE) }) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Ustawienia"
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
            if (!isSettings) {
                NavigationBar {
                    GarnewTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navigateToTab(tab) },
                            icon = { Icon(tab.icon, contentDescription = tab.labelPl) },
                            label = { Text(tab.labelPl) }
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
                    onAddCustomTag = viewModel::addCustomTag
                )
            }
            composable(GarnewTab.TRENDS.route) {
                TrendsScreen(
                    state = state,
                    onSelectPeriodDays = viewModel::setTrendPeriodDays
                )
            }
            composable(SETTINGS_ROUTE) {
                SettingsScreen(
                    state = state,
                    onUpdateProfile = viewModel::updateProfile,
                    onSetDataSourceMode = viewModel::setDataSourceMode,
                    onSaveApiToken = viewModel::saveApiToken,
                    onTestAndSyncApi = viewModel::testAndSyncApi,
                    onRegenerateDemo = viewModel::regenerateDemoData,
                    onUpdateNotificationSettings = viewModel::updateNotificationSettings,
                    onSendTestNotification = viewModel::sendTestWatchNotification,
                    onAddCustomTag = viewModel::addCustomTag,
                    onSetTagHidden = viewModel::setTagHidden,
                    onDeleteCustomTag = viewModel::deleteCustomTag,
                    onExportBackup = viewModel::exportBackup,
                    onImportBackup = viewModel::importBackup
                )
            }
        }
    }
}
