package com.garnew.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import com.garnew.app.BuildConfig
import com.garnew.app.R
import com.garnew.app.config.SupportLinks
import com.garnew.app.data.source.HealthConnectAvailability
import com.garnew.app.data.source.HealthConnectDataSource
import com.garnew.app.domain.model.AppLanguage
import com.garnew.app.domain.model.ColorPaletteId
import com.garnew.app.domain.model.DataSourceMode
import com.garnew.app.domain.model.Gender
import com.garnew.app.domain.model.HrZoneConfig
import com.garnew.app.domain.model.HrZoneMethod
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.model.ThemeMode
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.StaticSupportCard
import com.garnew.app.ui.theme.paletteSwatchColor
import com.garnew.app.ui.viewmodel.GarnewUiState
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

enum class SettingsSection(val route: String) {
    APPEARANCE("settings/appearance"),
    PROFILE("settings/profile"),
    TAGS("settings/tags"),
    NOTIFICATIONS("settings/notifications"),
    DATA_SOURCE("settings/source"),
    ALGORITHM_LAB("settings/algorithms"),
    BACKUP_UPDATES("settings/backup"),
    ABOUT("settings/about")
}

@Composable
fun SettingsHubScreen(
    state: GarnewUiState,
    onOpenSection: (SettingsSection) -> Unit,
    onOpenGearTracker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences
    val paletteName = paletteLabel(prefs.colorPalette)
    val themeName = themeModeLabel(prefs.themeMode)
    val amoledSuffix = if (prefs.amoledTrueBlack) stringResource(R.string.settings_summary_amoled_suffix) else ""
    val appearanceSummary = stringResource(R.string.settings_summary_appearance, paletteName, themeName, amoledSuffix)

    val genderLabel = genderDisplayName(prefs.profile.gender)
    val sleepGoalFmt = String.format(Locale.getDefault(), "%.1f", prefs.profile.sleepGoalHours)
    val profileSummary = stringResource(R.string.settings_summary_profile, genderLabel, sleepGoalFmt)

    val activeTagsCount = state.customTags.count { !it.isHidden }
    val tagsSummary = stringResource(R.string.settings_summary_tags, activeTagsCount)

    val notifSummary = if (prefs.morningSummaryEnabled) {
        val timeText = "%02d:%02d".format(prefs.morningSummaryHour, prefs.morningSummaryMinute)
        val radarFlag = if (prefs.healthRadarAlertsEnabled) stringResource(R.string.settings_summary_on) else stringResource(R.string.settings_summary_off)
        stringResource(R.string.settings_summary_notifications_on, timeText, radarFlag)
    } else {
        stringResource(R.string.settings_summary_notifications_off)
    }

    val sourceSummary = when {
        prefs.dataSourceMode == DataSourceMode.DEMO -> stringResource(R.string.settings_summary_source_demo)
        prefs.hasApiToken -> stringResource(R.string.settings_summary_source_api_ok)
        else -> stringResource(R.string.settings_summary_source_api_missing)
    }

    val backupSummary = if (BuildConfig.ENABLE_IN_APP_UPDATER) {
        stringResource(R.string.settings_summary_backup_github)
    } else {
        stringResource(R.string.settings_summary_backup_galaxy)
    }

    val aboutSummary = stringResource(R.string.settings_summary_about, BuildConfig.VERSION_NAME)
    val context = LocalContext.current
    val isPolish = Locale.getDefault().language.equals("pl", ignoreCase = true)

    fun openCoffeeUrl(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // First section: Buy me a coffee (Suppi.pl / Ko-fi)
        item {
            SettingsGroupTitle(stringResource(R.string.settings_group_coffee))
            Spacer(modifier = Modifier.height(8.dp))
            GarnewCard(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                cornerRadius = 24.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.LocalCafe,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_coffee_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings_coffee_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                val primaryLabel = stringResource(if (isPolish) R.string.support_suppi_short else R.string.support_kofi_short)
                val primaryUrl = if (isPolish) SupportLinks.SUPPI_URL else SupportLinks.KOFI_URL
                val secondaryLabel = stringResource(if (isPolish) R.string.support_kofi_short else R.string.support_suppi_short)
                val secondaryUrl = if (isPolish) SupportLinks.KOFI_URL else SupportLinks.SUPPI_URL
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { openCoffeeUrl(primaryUrl) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(primaryLabel)
                    }
                    FilledTonalButton(
                        onClick = { openCoffeeUrl(secondaryUrl) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(secondaryLabel)
                    }
                }
            }
        }

        item {
            SettingsGroupTitle(stringResource(R.string.settings_group_personalization))
            Spacer(modifier = Modifier.height(8.dp))
            GarnewCard(cornerRadius = 24.dp) {
                SettingsHubRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.settings_appearance_title),
                    summary = appearanceSummary,
                    onClick = { onOpenSection(SettingsSection.APPEARANCE) }
                )
                SettingsHubDivider()
                SettingsHubRow(
                    icon = Icons.Rounded.Person,
                    title = stringResource(R.string.settings_profile_title),
                    summary = profileSummary,
                    onClick = { onOpenSection(SettingsSection.PROFILE) }
                )
                SettingsHubDivider()
                SettingsHubRow(
                    icon = Icons.Rounded.FitnessCenter,
                    title = stringResource(R.string.settings_gear_title),
                    summary = stringResource(R.string.settings_summary_gear, state.gearStatuses.size),
                    onClick = onOpenGearTracker
                )
                SettingsHubDivider()
                SettingsHubRow(
                    icon = Icons.Rounded.Tag,
                    title = stringResource(R.string.settings_tags_title),
                    summary = tagsSummary,
                    onClick = { onOpenSection(SettingsSection.TAGS) }
                )
                SettingsHubDivider()
                SettingsHubRow(
                    icon = Icons.Rounded.Notifications,
                    title = stringResource(R.string.settings_notifications_title),
                    summary = notifSummary,
                    onClick = { onOpenSection(SettingsSection.NOTIFICATIONS) }
                )
            }
        }

        item {
            SettingsGroupTitle(stringResource(R.string.settings_group_system))
            Spacer(modifier = Modifier.height(8.dp))
            GarnewCard(cornerRadius = 24.dp) {
                SettingsHubRow(
                    icon = Icons.Rounded.Key,
                    title = stringResource(R.string.settings_data_source_title),
                    summary = sourceSummary,
                    onClick = { onOpenSection(SettingsSection.DATA_SOURCE) }
                )
                SettingsHubDivider()
                SettingsHubRow(
                    icon = Icons.Rounded.Science,
                    title = stringResource(R.string.settings_algo_lab_title),
                    summary = stringResource(
                        if (prefs.algorithmConfig.isDefault && prefs.caffeineHalfLifeHours == 5.0) {
                            R.string.settings_summary_algo_default
                        } else {
                            R.string.settings_summary_algo_custom
                        }
                    ),
                    onClick = { onOpenSection(SettingsSection.ALGORITHM_LAB) }
                )
                SettingsHubDivider()
                SettingsHubRow(
                    icon = Icons.Rounded.Backup,
                    title = stringResource(R.string.settings_backup_updates_title),
                    summary = backupSummary,
                    onClick = { onOpenSection(SettingsSection.BACKUP_UPDATES) }
                )
                SettingsHubDivider()
                SettingsHubRow(
                    icon = Icons.Rounded.Info,
                    title = stringResource(R.string.settings_about_title),
                    summary = aboutSummary,
                    onClick = { onOpenSection(SettingsSection.ABOUT) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingsGroupTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 8.dp)
    )
}

@Composable
private fun SettingsHubDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 10.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    )
}

@Composable
private fun SettingsHubRow(
    icon: ImageVector,
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// =============================================================================
// Sub-screen 1: Appearance & Colors (+ Language + 8 Swatches + AMOLED)
// =============================================================================
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppearanceSettingsScreen(
    state: GarnewUiState,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetPalette: (ColorPaletteId) -> Unit,
    onSetAmoled: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GarnewCard {
                Text(
                    text = stringResource(R.string.appearance_language_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val langs = listOf(
                        AppLanguage.SYSTEM to stringResource(R.string.lang_system),
                        AppLanguage.ENGLISH to stringResource(R.string.lang_english),
                        AppLanguage.POLISH to stringResource(R.string.lang_polish)
                    )
                    langs.forEachIndexed { idx, (lang, label) ->
                        SegmentedButton(
                            selected = prefs.appLanguage == lang,
                            onClick = { onSetLanguage(lang) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = langs.size)
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item {
            GarnewCard {
                Text(
                    text = stringResource(R.string.appearance_theme_mode_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = listOf(
                        ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                        ThemeMode.LIGHT to stringResource(R.string.theme_light),
                        ThemeMode.DARK to stringResource(R.string.theme_dark)
                    )
                    modes.forEachIndexed { idx, (mode, label) ->
                        SegmentedButton(
                            selected = prefs.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size)
                        ) {
                            Text(label)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.appearance_amoled_title),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = stringResource(R.string.appearance_amoled_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = prefs.amoledTrueBlack,
                        onCheckedChange = onSetAmoled
                    )
                }
            }
        }

        item {
            GarnewCard {
                Text(
                    text = stringResource(R.string.appearance_palette_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.appearance_palette_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ColorPaletteId.entries.forEach { palette ->
                        val selected = prefs.colorPalette == palette
                        val swatchColor = paletteSwatchColor(palette)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(72.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSetPalette(palette) }
                                .padding(vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .then(
                                        if (selected) {
                                            Modifier.border(
                                                width = 3.dp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                shape = CircleShape
                                            )
                                        } else {
                                            Modifier
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = paletteLabel(palette),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// Sub-screen 2: Profile & Goals
// =============================================================================
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsScreen(
    state: GarnewUiState,
    onUpdateProfile: (LocalDate, Gender, Double) -> Unit,
    onUpdateHrZoneConfig: (HrZoneConfig) -> Unit,
    onUpdateWellnessPrefs: (waterBaseGoalMl: Int?, caffeineHalfLifeHours: Double?, cycleTrackingEnabled: Boolean?, cycleTypicalLengthDays: Int?) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences
    var birthDateText by remember(prefs.profile.birthDate) { mutableStateOf(prefs.profile.birthDate.toString()) }
    var birthDateError by remember { mutableStateOf(false) }
    var selectedGender by remember(prefs.profile.gender) { mutableStateOf(prefs.profile.gender) }
    var sleepGoalHours by remember(prefs.profile.sleepGoalHours) { mutableDoubleStateOf(prefs.profile.sleepGoalHours) }

    var hrMethod by remember(prefs.hrZoneConfig.method) { mutableStateOf(prefs.hrZoneConfig.method) }
    var maxHrText by remember(prefs.hrZoneConfig.maxHr) { mutableStateOf(prefs.hrZoneConfig.maxHr.toString()) }
    var lthrText by remember(prefs.hrZoneConfig.lthr) { mutableStateOf(prefs.hrZoneConfig.lthr.toString()) }
    var waterGoalMl by remember(prefs.waterBaseGoalMl) { mutableIntStateOf(prefs.waterBaseGoalMl) }
    var cafHalfLife by remember(prefs.caffeineHalfLifeHours) { mutableDoubleStateOf(prefs.caffeineHalfLifeHours) }
    var cycleEnabled by remember(prefs.cycleTrackingEnabled) { mutableStateOf(prefs.cycleTrackingEnabled) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GarnewCard {
                OutlinedTextField(
                    value = birthDateText,
                    onValueChange = {
                        birthDateText = it
                        birthDateError = runCatching { LocalDate.parse(it) }.isFailure
                    },
                    label = { Text(stringResource(R.string.profile_birthdate_label)) },
                    supportingText = {
                        Text(
                            if (birthDateError) stringResource(R.string.profile_birthdate_error)
                            else stringResource(R.string.profile_birthdate_help)
                        )
                    },
                    isError = birthDateError,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(stringResource(R.string.profile_gender_label), style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Gender.entries.forEach { g ->
                        FilterChip(
                            selected = selectedGender == g,
                            onClick = { selectedGender = g },
                            label = { Text(genderDisplayName(g)) },
                            shape = CircleShape
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.profile_sleep_goal_label), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = stringResource(
                            R.string.profile_sleep_goal_value,
                            String.format(Locale.getDefault(), "%.1f", sleepGoalHours)
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = sleepGoalHours.toFloat(),
                    onValueChange = { raw -> sleepGoalHours = (raw * 2f).roundToInt() / 2.0 },
                    valueRange = 5.5f..10.0f,
                    steps = 8
                )

                Button(
                    onClick = {
                        val parsed = runCatching { LocalDate.parse(birthDateText) }.getOrNull()
                        if (parsed != null) {
                            onUpdateProfile(parsed, selectedGender, sleepGoalHours)
                        } else {
                            birthDateError = true
                        }
                    },
                    enabled = !birthDateError,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.profile_save_btn))
                }
            }
        }

        // Heart Rate Zone Configuration (%HRmax / HRR Karvonen / %LTHR)
        item {
            GarnewCard {
                Text(
                    text = stringResource(R.string.settings_hr_zones_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val methods = listOf(
                        HrZoneMethod.PERCENT_HRMAX to stringResource(R.string.hr_method_hrmax),
                        HrZoneMethod.HRR_KARVONEN to stringResource(R.string.hr_method_hrr),
                        HrZoneMethod.PERCENT_LTHR to stringResource(R.string.hr_method_lthr)
                    )
                    methods.forEachIndexed { idx, (method, label) ->
                        SegmentedButton(
                            selected = hrMethod == method,
                            onClick = { hrMethod = method },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = methods.size)
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = maxHrText,
                        onValueChange = { maxHrText = it.filter(Char::isDigit).take(3) },
                        label = { Text(stringResource(R.string.hr_max_label)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lthrText,
                        onValueChange = { lthrText = it.filter(Char::isDigit).take(3) },
                        label = { Text(stringResource(R.string.hr_lthr_label)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = {
                        onUpdateHrZoneConfig(
                            HrZoneConfig(
                                method = hrMethod,
                                maxHr = maxHrText.toIntOrNull()?.coerceIn(130, 225) ?: 188,
                                lthr = lthrText.toIntOrNull()?.coerceIn(110, 210) ?: 170
                            )
                        )
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.profile_save_btn))
                }
            }
        }

        // Hydration Goal, Caffeine Half-life & Optional Offline Cycle Tracking (Opt-In)
        item {
            GarnewCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.water_goal_label), style = MaterialTheme.typography.titleSmall)
                    Text("$waterGoalMl ml", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = waterGoalMl.toFloat(),
                    onValueChange = { waterGoalMl = ((it / 100f).roundToInt() * 100).coerceIn(1200, 4500) },
                    onValueChangeFinished = { onUpdateWellnessPrefs(waterGoalMl, null, null, null) },
                    valueRange = 1200f..4500f
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.caffeine_half_life_label, cafHalfLife),
                    style = MaterialTheme.typography.titleSmall
                )
                Slider(
                    value = cafHalfLife.toFloat().coerceIn(3.0f, 8.0f),
                    onValueChange = { cafHalfLife = (it * 2f).roundToInt() / 2.0 },
                    onValueChangeFinished = { onUpdateWellnessPrefs(null, cafHalfLife, null, null) },
                    valueRange = 3.0f..8.0f,
                    steps = 9
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.cycle_opt_in_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = stringResource(R.string.cycle_opt_in_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = cycleEnabled,
                        onCheckedChange = {
                            cycleEnabled = it
                            onUpdateWellnessPrefs(null, null, it, null)
                        }
                    )
                }
            }
        }
    }
}

// =============================================================================
// Sub-screen 3: Journal & Custom Tags
// =============================================================================
@Composable
fun TagsSettingsScreen(
    state: GarnewUiState,
    onAddCustomTag: (String, TagCategory) -> Unit,
    onSetTagHidden: (String, Boolean) -> Unit,
    onDeleteCustomTag: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddTagDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GarnewCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_tags_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = { showAddTagDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.add))
                    }
                }
                Text(
                    text = stringResource(R.string.tags_manage_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                val hiddenSuffix = stringResource(R.string.tags_hidden_suffix)
                state.customTags.forEachIndexed { idx, tag ->
                    val categoryName = if (tag.category == TagCategory.HABIT) {
                        stringResource(R.string.tag_category_habit)
                    } else {
                        stringResource(R.string.tag_category_symptom)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tag.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (tag.isHidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = categoryName + if (tag.isHidden) hiddenSuffix else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!tag.isDefault) {
                                IconButton(onClick = { onDeleteCustomTag(tag.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.cd_delete_tag),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            Switch(
                                checked = !tag.isHidden,
                                onCheckedChange = { visible -> onSetTagHidden(tag.id, !visible) }
                            )
                        }
                    }
                    if (idx != state.customTags.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                    }
                }
            }
        }
    }

    if (showAddTagDialog) {
        AddCustomTagDialog(
            onDismiss = { showAddTagDialog = false },
            onConfirm = { label, category ->
                onAddCustomTag(label, category)
                showAddTagDialog = false
            }
        )
    }
}

// =============================================================================
// Sub-screen 4: Notifications & Garmin Watch
// =============================================================================
@Composable
fun NotificationsSettingsScreen(
    state: GarnewUiState,
    onUpdateNotificationSettings: (Boolean, Int, Int, Boolean) -> Unit,
    onSetMorningReportEnabled: (Boolean) -> Unit = {},
    onSendTestNotification: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences
    var morningEnabled by remember(prefs.morningSummaryEnabled) { mutableStateOf(prefs.morningSummaryEnabled) }
    var morningHour by remember(prefs.morningSummaryHour) { mutableIntStateOf(prefs.morningSummaryHour) }
    var morningMinute by remember(prefs.morningSummaryMinute) { mutableIntStateOf(prefs.morningSummaryMinute) }
    var radarAlertsEnabled by remember(prefs.healthRadarAlertsEnabled) { mutableStateOf(prefs.healthRadarAlertsEnabled) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GarnewCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.notif_morning_title), style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = stringResource(R.string.notif_morning_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = morningEnabled,
                        onCheckedChange = {
                            morningEnabled = it
                            onUpdateNotificationSettings(it, morningHour, morningMinute, radarAlertsEnabled)
                        }
                    )
                }

                if (morningEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.notif_time_format, morningHour, morningMinute),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    val total = (morningHour * 60 + morningMinute - 30 + 1440) % 1440
                                    morningHour = total / 60
                                    morningMinute = total % 60
                                    onUpdateNotificationSettings(morningEnabled, morningHour, morningMinute, radarAlertsEnabled)
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) { Text("-30m") }
                            FilledTonalButton(
                                onClick = {
                                    val total = (morningHour * 60 + morningMinute + 30) % 1440
                                    morningHour = total / 60
                                    morningMinute = total % 60
                                    onUpdateNotificationSettings(morningEnabled, morningHour, morningMinute, radarAlertsEnabled)
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) { Text("+30m") }
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.notif_radar_title), style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = stringResource(R.string.notif_radar_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = radarAlertsEnabled,
                        onCheckedChange = {
                            radarAlertsEnabled = it
                            onUpdateNotificationSettings(morningEnabled, morningHour, morningMinute, it)
                        }
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.morning_report_setting_title), style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = stringResource(R.string.morning_report_setting_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.morningReportEnabled,
                        onCheckedChange = onSetMorningReportEnabled
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onSendTestNotification,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.notif_test_btn))
                }
            }
        }
    }
}

// =============================================================================
// Sub-screen 5: Data Source (Demo Mode / Garmin Personal API)
// =============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataSourceSettingsScreen(
    state: GarnewUiState,
    onSetDataSourceMode: (DataSourceMode) -> Unit,
    onSaveApiToken: (String) -> Unit,
    onTestAndSyncApi: (pendingToken: String?) -> Unit,
    onRegenerateDemo: () -> Unit,
    onClearLocalData: () -> Unit = {},
    onImportActivityFile: (Uri) -> Unit,
    onHealthConnectPermissionsResult: () -> Unit = {},
    onSyncHealthConnect: () -> Unit = {},
    onNotifyMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences
    val context = LocalContext.current
    var tokenInput by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }
    val diag = state.apiDiagnostics
    var debugExpanded by remember(diag?.timestamp) {
        mutableStateOf(diag != null && !diag.succeeded)
    }
    val copiedMsg = stringResource(R.string.api_debug_copied)
    val importActivityLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportActivityFile(uri)
    }
    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { _ ->
        onHealthConnectPermissionsResult()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GarnewCard {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = listOf(
                        DataSourceMode.DEMO to stringResource(R.string.source_demo),
                        DataSourceMode.GARMIN_API to stringResource(R.string.source_garmin_api)
                    )
                    modes.forEachIndexed { idx, (mode, label) ->
                        SegmentedButton(
                            selected = prefs.dataSourceMode == mode,
                            onClick = { onSetDataSourceMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                        ) {
                            Text(label)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (prefs.dataSourceMode == DataSourceMode.DEMO) {
                    Text(
                        text = stringResource(R.string.source_demo_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = onRegenerateDemo,
                        enabled = !state.isSyncing,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.source_regenerate_demo))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { importActivityLauncher.launch(arrayOf("*/*")) },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.sport_import_btn))
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(stringResource(R.string.source_api_guide_title), style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.source_api_guide_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = {
                            Text(
                                if (prefs.hasApiToken) stringResource(R.string.source_token_label_saved)
                                else stringResource(R.string.source_token_label_empty)
                            )
                        },
                        placeholder = { Text(stringResource(R.string.source_token_placeholder)) },
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showToken = !showToken }) {
                                Icon(
                                    imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showToken) stringResource(R.string.cd_hide_key) else stringResource(R.string.cd_show_key)
                                )
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSaveApiToken(tokenInput)
                                tokenInput = ""
                            },
                            enabled = tokenInput.isNotBlank(),
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.source_save_key))
                        }
                        Button(
                            onClick = {
                                val pending = tokenInput.takeIf { it.isNotBlank() }
                                if (pending != null) tokenInput = ""
                                onTestAndSyncApi(pending)
                            },
                            enabled = !state.isSyncing,
                            shape = CircleShape,
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Text(stringResource(R.string.source_test_sync))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onClearLocalData,
                        enabled = !state.isSyncing,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.source_clear_local_btn))
                    }

                    // Expandable Token-Safe Connection Diagnostics (API Debug)
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { debugExpanded = !debugExpanded }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BugReport,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.api_debug_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Icon(
                                    imageVector = if (debugExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            AnimatedVisibility(visible = debugExpanded) {
                                Column(
                                    modifier = Modifier.padding(top = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (diag == null) {
                                        Text(
                                            text = stringResource(R.string.api_debug_empty),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        ApiDebugLine(stringResource(R.string.api_debug_url_label), diag.calledUrl)
                                        ApiDebugLine(stringResource(R.string.api_debug_auth_label), "${diag.authHeaderDescription} • ${diag.tokenStatusMasked}")
                                        ApiDebugLine(
                                            stringResource(R.string.api_debug_http_label),
                                            diag.httpCode?.toString() ?: stringResource(R.string.api_debug_no_http)
                                        )
                                        if (!diag.wwwAuthenticateHeader.isNullOrBlank()) {
                                            ApiDebugLine("WWW-Authenticate", diag.wwwAuthenticateHeader)
                                        }
                                        if (diag.rawErrorOrBodyPreview.isNotBlank()) {
                                            ApiDebugLine(stringResource(R.string.api_debug_body_label), diag.rawErrorOrBodyPreview)
                                        }
                                        if (diag.stepSummary.isNotEmpty()) {
                                            ApiDebugLine(
                                                stringResource(R.string.api_debug_steps_label),
                                                diag.stepSummary.joinToString("\n")
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        FilledTonalButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(
                                                    ClipData.newPlainText("Garnew API Diagnostics", diag.toCopyableReport())
                                                )
                                                onNotifyMessage(copiedMsg)
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.api_debug_copy_btn))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(
                        R.string.source_status_format,
                        prefs.lastSyncStatus.ifBlank { stringResource(R.string.msg_ready_to_sync) }
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Optional Android Health Connect Card (Read-Only, Opt-In)
        item {
            GarnewCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.hc_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.hc_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                when (state.healthConnectAvailability) {
                    HealthConnectAvailability.AVAILABLE -> {
                        Text(
                            text = if (state.healthConnectConnected) stringResource(R.string.hc_status_connected)
                            else stringResource(R.string.hc_status_disconnected),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            FilledTonalButton(
                                onClick = {
                                    runCatching { hcPermissionLauncher.launch(HealthConnectDataSource.READ_PERMISSIONS) }
                                },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) { Text(stringResource(R.string.hc_connect_btn)) }
                            if (state.healthConnectConnected) {
                                Button(
                                    onClick = onSyncHealthConnect,
                                    enabled = !state.isSyncing,
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f)
                                ) { Text(stringResource(R.string.hc_sync_btn)) }
                            }
                        }
                    }
                    else -> {
                        Text(
                            text = stringResource(R.string.hc_status_unavailable),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// =============================================================================
// Sub-screen 6: Backup (SAF JSON) & In-App Updater (GitHub flavor only!)
// =============================================================================
@Composable
fun BackupAndUpdatesSettingsScreen(
    state: GarnewUiState,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onExportPdf: (uri: Uri, periodDays: Int, excludeWeight: Boolean, excludeCycle: Boolean) -> Unit = { _, _, _, _ -> },
    onSharePdf: (periodDays: Int, excludeWeight: Boolean, excludeCycle: Boolean) -> Unit = { _, _, _ -> },
    onCheckForUpdate: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onOpenInstallPermissionSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportBackup(uri) }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> if (uri != null) onExportPdf(uri, 30, false, true) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GarnewCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.backup_title), style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.backup_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.backup_no_api_key_notice),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { exportLauncher.launch("garnew-backup-${LocalDate.now()}.json") },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.backup_export_btn))
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.backup_import_btn))
                    }
                }
            }
        }

        // Health Summary A4 PDF Export Card
        item {
            GarnewCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.pdf_export_title), style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.pdf_export_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = { pdfExportLauncher.launch("garnew-health-summary-${LocalDate.now()}.pdf") },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.pdf_export_btn)) }
                    OutlinedButton(
                        onClick = { onSharePdf(30, false, true) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.pdf_share_btn)) }
                }
            }
        }

        // Built-in In-App Updater is compiled & shown ONLY in the `github` distribution flavor
        if (BuildConfig.ENABLE_IN_APP_UPDATER) {
            item {
                val u = state.updater
                GarnewCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.updater_title), style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(
                            R.string.updater_current_version,
                            BuildConfig.VERSION_NAME,
                            BuildConfig.DISTRIBUTION_CHANNEL
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!u.statusMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = u.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (u.isDownloading) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { u.downloadProgress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    if (u.needsInstallPermission) {
                        Button(
                            onClick = onOpenInstallPermissionSettings,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.updater_open_settings_btn))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    if (u.availableUpdate != null) {
                        Button(
                            onClick = onDownloadAndInstallUpdate,
                            enabled = !u.isDownloading,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.updater_download_btn))
                        }
                    } else {
                        FilledTonalButton(
                            onClick = onCheckForUpdate,
                            enabled = !u.isChecking && !u.isDownloading,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (u.isChecking) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(stringResource(R.string.updater_check_btn))
                        }
                    }
                }
            }
        } else {
            item {
                GarnewCard {
                    Text(
                        text = stringResource(R.string.updater_galaxy_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// =============================================================================
// Sub-screen 7: About Garnew (Replay Onboarding, Privacy, License, Support)
// =============================================================================
@Composable
fun AboutSettingsScreen(
    onReplayOnboarding: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    fun openUrl(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GarnewCard {
                Text(
                    text = "Garnew v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.about_header_sub),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                FilledTonalButton(
                    onClick = onReplayOnboarding,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.about_replay_onboarding))
                }
            }
        }

        item {
            StaticSupportCard()
        }

        item {
            GarnewCard {
                Text(stringResource(R.string.about_privacy_title), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.about_privacy_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(stringResource(R.string.about_license_title), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.about_license_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { openUrl(SupportLinks.PRIVACY_POLICY_URL) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.about_open_privacy_policy), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { openUrl(SupportLinks.GITHUB_REPO_URL) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.about_open_repo), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun paletteLabel(palette: ColorPaletteId): String = when (palette) {
    ColorPaletteId.DYNAMIC -> stringResource(R.string.palette_dynamic)
    ColorPaletteId.SAGE -> stringResource(R.string.palette_sage)
    ColorPaletteId.LAVENDER -> stringResource(R.string.palette_lavender)
    ColorPaletteId.PEACH -> stringResource(R.string.palette_peach)
    ColorPaletteId.SKY -> stringResource(R.string.palette_sky)
    ColorPaletteId.SAND -> stringResource(R.string.palette_sand)
    ColorPaletteId.BLUSH -> stringResource(R.string.palette_blush)
    ColorPaletteId.MONOCHROME -> stringResource(R.string.palette_monochrome)
}

@Composable
private fun themeModeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
    ThemeMode.LIGHT -> stringResource(R.string.theme_light)
    ThemeMode.DARK -> stringResource(R.string.theme_dark)
}

@Composable
private fun genderDisplayName(gender: Gender): String = when (gender) {
    Gender.FEMALE -> stringResource(R.string.gender_female)
    Gender.MALE -> stringResource(R.string.gender_male)
    Gender.OTHER -> stringResource(R.string.gender_other)
}

@Composable
private fun ApiDebugLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
