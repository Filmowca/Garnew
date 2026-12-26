package com.garnew.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.engine.CircadianEngine
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.domain.model.BodyRegion
import com.garnew.app.domain.model.Chronotype
import com.garnew.app.domain.model.CyclePhase
import com.garnew.app.domain.model.FitnessPillar
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.HrvStatusCategory
import com.garnew.app.domain.model.MetricOrigin
import com.garnew.app.domain.model.RadarParameterCheck
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.ui.components.AgingPaceSlider
import com.garnew.app.ui.components.CompactNormSlider
import com.garnew.app.ui.components.CyclePhaseRing
import com.garnew.app.ui.components.DataOriginBadge
import com.garnew.app.ui.components.DetailsPill
import com.garnew.app.ui.components.DivergingPillarRow
import com.garnew.app.ui.components.EnergyWindowBar
import com.garnew.app.ui.components.ExpressiveFilterChip
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.GarnewCardHeader
import com.garnew.app.ui.components.GarnewDetailBottomSheet
import com.garnew.app.ui.components.GarnewSectionHeader
import com.garnew.app.ui.components.GarnewTokens
import com.garnew.app.ui.components.HrvStatusBandChart
import com.garnew.app.ui.components.InteractiveSleepStagesChart
import com.garnew.app.ui.components.InteractiveStressBatteryAreaChart
import com.garnew.app.ui.components.InteractiveTrendLineChart
import com.garnew.app.ui.components.Spo2AcclimationCard
import com.garnew.app.ui.components.StatusPill
import com.garnew.app.ui.components.WeightTrendChart
import com.garnew.app.ui.components.iconForTagKey
import com.garnew.app.ui.components.privacyBlur
import com.garnew.app.ui.components.radarAccentColor
import com.garnew.app.ui.components.radarContainerColor
import com.garnew.app.ui.components.radarContentColor
import com.garnew.app.ui.theme.AnimatedFloatCounter
import com.garnew.app.ui.theme.ExpressiveConnectedSegmentedPill
import com.garnew.app.ui.theme.ExpressiveOrganicHero
import com.garnew.app.ui.theme.ExpressiveShapes
import com.garnew.app.ui.theme.GarnewMotion
import com.garnew.app.ui.theme.GarnewThemeExtras
import com.garnew.app.ui.viewmodel.GarnewUiState
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Material 3 Expressive "Health" Screen organized into 4 logical sections with a 1-tap quick-jump bar:
 * 1. Overnight Vitals & Recovery (Health Radar 5 biomarkers + calm collapsible Recovery Mode & Illness Shield)
 * 2. Fitness Age & Longevity (Organic Scallop Hero + 5-Pillar Diverging Tornado Chart)
 * 3. Circadian Rhythm & Body (24h Energy Window, 7d EMA Weight Trend, optional Cycle Tracking)
 * 4. Visual Health Trends (7D | 30D Sleep, labeled HRV & RHR norm bands, Stress & Body Battery)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HealthScreen(
    state: GarnewUiState,
    onToggleRecoveryMode: (Boolean, List<String>, String) -> Unit,
    onQuickLogSymptoms: (List<String>, Boolean) -> Unit,
    onSelectPeriodDays: (Int) -> Unit,
    onShareFitnessAge: (transparent: Boolean, primaryArgb: Int, surfaceArgb: Int, onSurfaceArgb: Int) -> Unit,
    onLogWeight: (weightKg: Double, bodyFatPct: Double?) -> Unit = { _, _ -> },
    onTogglePeriodToday: () -> Unit = {},
    onLogPain: (region: BodyRegion, severity: Int) -> Unit = { _, _ -> },
    onOpenBreathing: () -> Unit = {},
    onOpenWrapped: () -> Unit = {},
    onExportPdf: (uri: Uri, periodDays: Int, excludeWeight: Boolean, excludeCycle: Boolean) -> Unit = { _, _, _, _ -> },
    onSharePdf: (periodDays: Int, excludeWeight: Boolean, excludeCycle: Boolean) -> Unit = { _, _, _ -> },
    onDialogOpenChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val scheme = MaterialTheme.colorScheme
    val locale = Locale.getDefault()
    val privacy = state.preferences.privacyModeEnabled
    val fitnessAge = state.fitnessAge
    val radar = state.radar
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val symptomTags = remember(state.customTags) {
        state.customTags.filter { it.category == TagCategory.SYMPTOM && !it.isHidden }
    }

    var selectedSymptomKeys by remember(state.todayJournal) {
        mutableStateOf(state.todayJournal?.symptoms.orEmpty().map(CanonicalTags::canonicalize).toSet())
    }
    var symptomTrayExpanded by remember(radar?.isRecoveryModeActive) {
        mutableStateOf(radar?.isRecoveryModeActive == true || selectedSymptomKeys.isNotEmpty())
    }
    var selectedPillar by remember { mutableStateOf<FitnessPillar?>(null) }
    var selectedRadarCheck by remember { mutableStateOf<RadarParameterCheck?>(null) }
    var showRecoveryGuideSheet by remember { mutableStateOf(false) }
    var showShareAgeSheet by remember { mutableStateOf(false) }
    var trendDetailSheet by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showLogWeightDialog by remember { mutableStateOf(false) }
    var showPainSheet by remember { mutableStateOf(false) }
    var showPdfSheet by remember { mutableStateOf(false) }
    var showCircadianSheet by remember { mutableStateOf(false) }
    var showCalendarSheet by remember { mutableStateOf(false) }

    var pdfPeriodDays by remember { mutableIntStateOf(30) }
    var pdfExcludeWeight by remember { mutableStateOf(false) }
    var pdfExcludeCycle by remember { mutableStateOf(true) }
    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onExportPdf(uri, pdfPeriodDays, pdfExcludeWeight, pdfExcludeCycle)
    }

    val manualRecoveryNote = stringResource(R.string.radar_note_manual_recovery)
    val dateFmt = remember(locale) { DateTimeFormatter.ofPattern("d MMM", locale) }
    val shortDateFmt = remember { DateTimeFormatter.ofPattern("dd.MM") }

    val recoverySurfaceTone by animateColorAsState(
        targetValue = if (radar?.isRecoveryModeActive == true) {
            sem.alertContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = GarnewMotion.effects(),
        label = "recovery_tone"
    )

    // Exact section start indices for smooth 1-tap jump chips
    val hasRadar = radar != null
    val hasHrvStatus = state.dailyPulse?.hrvStatus != null
    val hasEpisodes = state.illnessEpisodes.isNotEmpty()
    val hasAge = fitnessAge != null
    val hasCircadian = state.circadian != null
    val hasCycle = state.preferences.cycleTrackingEnabled
    val radarSectionIdx = 1
    val ageSectionIdx = radarSectionIdx + (if (hasRadar) 3 else 0) + (if (hasHrvStatus) 1 else 0) + (if (hasEpisodes) 1 else 0)
    val bodySectionIdx = ageSectionIdx + (if (hasAge) 3 else 0)
    val trendsSectionIdx = bodySectionIdx + 2 + (if (hasCircadian) 1 else 0) + (if (hasCycle) 1 else 0)

    fun jumpTo(targetIndex: Int) {
        coroutineScope.launch {
            val total = listState.layoutInfo.totalItemsCount
            val safe = if (total > 0) targetIndex.coerceIn(0, total - 1) else targetIndex.coerceAtLeast(0)
            listState.animateScrollToItem(safe)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0. Utility Actions (Wrapped + PDF) & Quick Section Jump Chips
        item(key = "health_top_bar") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenWrapped,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.wrapped_short_title),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = { showCalendarSheet = true },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.calendar_history_btn),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = { showPdfSheet = true },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(0.85f)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "PDF",
                            maxLines = 1
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasRadar) {
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { jumpTo(radarSectionIdx) },
                                label = { Text(stringResource(R.string.jump_radar)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                shape = CircleShape
                            )
                        }
                    }
                    if (hasAge) {
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { jumpTo(ageSectionIdx) },
                                label = { Text(stringResource(R.string.jump_age)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                shape = CircleShape
                            )
                        }
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { jumpTo(bodySectionIdx) },
                            label = { Text(stringResource(R.string.jump_body)) },
                            leadingIcon = {
                                Icon(Icons.Rounded.WbTwilight, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            shape = CircleShape
                        )
                    }
                    if (state.trendMetrics.isNotEmpty()) {
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { jumpTo(trendsSectionIdx) },
                                label = { Text(stringResource(R.string.jump_trends)) },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Rounded.ShowChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                shape = CircleShape
                            )
                        }
                    }
                }
            }
        }

        // =====================================================================
        // SECTION 1: OVERNIGHT VITALS & RECOVERY (HEALTH RADAR + RECOVERY MODE)
        // =====================================================================
        if (radar != null) {
            item(key = "section_health_radar") {
                GarnewSectionHeader(
                    title = stringResource(R.string.section_health_radar),
                    icon = Icons.Rounded.HealthAndSafety
                )
            }

            item(key = "health_radar_sliders") {
                val activeLevel = if (radar.isRecoveryModeActive) HealthRadarLevel.ALERT else radar.level
                GarnewCard(
                    entranceIndex = 0,
                    cornerRadius = GarnewTokens.CardRadius
                ) {
                    GarnewCardHeader(
                        title = radar.levelTitle,
                        subtitle = radar.headline,
                        icon = Icons.Rounded.HealthAndSafety,
                        iconTint = radarAccentColor(activeLevel),
                        trailing = {
                            StatusPill(
                                text = "${radar.level.badgeEmoji} ${5 - radar.flaggedCount}/5 OK",
                                containerColor = radarContainerColor(activeLevel),
                                contentColor = radarContentColor(activeLevel)
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    if (state.cycleStatus?.isLutealToleranceActive == true) {
                        StatusPill(
                            text = stringResource(R.string.cycle_luteal_radar_note),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    radar.checks.forEachIndexed { idx, check ->
                        CompactNormSlider(
                            metric = check.metric,
                            isFlagged = check.isFlagged,
                            isSevere = check.isSevere,
                            onClick = {
                                selectedRadarCheck = check
                                onDialogOpenChange(true)
                            }
                        )
                        if (idx != radar.checks.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            )
                        }
                    }
                }
            }

            // Garmin-style 7-day rolling HRV Status vs 21–30d balanced norm band
            state.dailyPulse?.hrvStatus?.let { hrvStat ->
                item(key = "health_hrv_status") {
                    val statLabelRes = when (hrvStat.status) {
                        HrvStatusCategory.BALANCED -> R.string.hrv_status_balanced
                        HrvStatusCategory.UNBALANCED -> R.string.hrv_status_unbalanced
                        HrvStatusCategory.LOW -> R.string.hrv_status_low
                        HrvStatusCategory.POOR -> R.string.hrv_status_poor
                    }
                    val statBg = when (hrvStat.status) {
                        HrvStatusCategory.BALANCED -> sem.goodContainer
                        HrvStatusCategory.UNBALANCED -> sem.cautionContainer
                        else -> sem.alertContainer
                    }
                    val statFg = when (hrvStat.status) {
                        HrvStatusCategory.BALANCED -> sem.onGoodContainer
                        HrvStatusCategory.UNBALANCED -> sem.onCautionContainer
                        else -> sem.onAlertContainer
                    }
                    GarnewCard(cornerRadius = GarnewTokens.CardRadius) {
                        GarnewCardHeader(
                            title = stringResource(R.string.hrv_status_title),
                            subtitle = stringResource(
                                R.string.hrv_status_band_format,
                                hrvStat.rolling7dAvgMs,
                                hrvStat.baselineLowMs,
                                hrvStat.baselineHighMs
                            ),
                            icon = Icons.Rounded.MonitorHeart,
                            iconTint = if (hrvStat.status == HrvStatusCategory.BALANCED) sem.good else sem.caution,
                            modifier = Modifier.privacyBlur(privacy),
                            trailing = {
                                StatusPill(
                                    text = stringResource(statLabelRes),
                                    containerColor = statBg,
                                    contentColor = statFg
                                )
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HrvStatusBandChart(hrvStatus = hrvStat, privacyModeEnabled = privacy)
                        Spacer(modifier = Modifier.height(6.dp))
                        DataOriginBadge(origin = hrvStat.origin)
                    }
                }
            }

            // Calm, Progressive-Disclosure Recovery Mode Card
            item(key = "health_recovery_card") {
                val showSymptomsNow = symptomTrayExpanded || radar.isRecoveryModeActive || selectedSymptomKeys.isNotEmpty()
                GarnewCard(
                    entranceIndex = 1,
                    containerColor = recoverySurfaceTone,
                    cornerRadius = GarnewTokens.CardRadius
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = ExpressiveShapes.cloverBurst(petals = 8),
                                color = if (radar.isRecoveryModeActive) sem.alert else MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SelfImprovement,
                                    contentDescription = null,
                                    tint = if (radar.isRecoveryModeActive) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.health_recovery_toggle_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (radar.isRecoveryModeActive) {
                                    DetailsPill(
                                        onClick = {
                                            showRecoveryGuideSheet = true
                                            onDialogOpenChange(true)
                                        },
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                        Switch(
                            checked = radar.isRecoveryModeActive,
                            onCheckedChange = { enable ->
                                onToggleRecoveryMode(
                                    enable,
                                    selectedSymptomKeys.toList(),
                                    if (enable) manualRecoveryNote else ""
                                )
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = showSymptomsNow,
                            onClick = { symptomTrayExpanded = !showSymptomsNow },
                            label = {
                                Text(
                                    stringResource(
                                        if (showSymptomsNow) R.string.health_hide_symptoms_toggle
                                        else R.string.health_log_symptoms_toggle
                                    )
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = if (showSymptomsNow) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            shape = CircleShape
                        )
                        FilterChip(
                            selected = false,
                            onClick = { showPainSheet = true },
                            label = { Text("+ " + stringResource(R.string.pain_map_btn)) },
                            shape = CircleShape
                        )
                        FilterChip(
                            selected = false,
                            onClick = onOpenBreathing,
                            label = { Text(stringResource(R.string.breathe_quick_chip)) },
                            shape = CircleShape
                        )
                    }

                    AnimatedVisibility(visible = showSymptomsNow) {
                        Column {
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                symptomTags.forEach { tag ->
                                    val key = if (tag.isDefault) tag.id else tag.label
                                    val selected = key in selectedSymptomKeys
                                    ExpressiveFilterChip(
                                        label = tag.label,
                                        icon = iconForTagKey(key),
                                        selected = selected,
                                        selectedContainer = sem.alertContainer,
                                        selectedContent = sem.onAlertContainer,
                                        onClick = {
                                            selectedSymptomKeys = if (selected) {
                                                selectedSymptomKeys - key
                                            } else {
                                                selectedSymptomKeys + key
                                            }
                                        }
                                    )
                                }
                            }

                            if (selectedSymptomKeys.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                val looksLikeInfection = selectedSymptomKeys.any(CanonicalTags::looksLikeInfection)
                                Button(
                                    onClick = { onQuickLogSymptoms(selectedSymptomKeys.toList(), looksLikeInfection) },
                                    shape = CircleShape,
                                    colors = if (looksLikeInfection) {
                                        ButtonDefaults.buttonColors(containerColor = radarAccentColor(HealthRadarLevel.ALERT))
                                    } else {
                                        ButtonDefaults.buttonColors()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        if (looksLikeInfection && !radar.isRecoveryModeActive) {
                                            stringResource(R.string.health_btn_save_recovery)
                                        } else {
                                            stringResource(R.string.health_btn_save_symptoms)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.illnessEpisodes.isNotEmpty()) {
            item(key = "health_episodes_history") {
                GarnewCard(
                    cornerRadius = GarnewTokens.TileRadius,
                    contentPadding = GarnewTokens.CompactTilePadding
                ) {
                    Text(
                        text = stringResource(R.string.health_history_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    state.illnessEpisodes.take(3).forEachIndexed { idx, ep ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = buildString {
                                        append(ep.startDate.format(dateFmt))
                                        ep.endDate?.let { append(" – ${it.format(dateFmt)}") }
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (ep.symptoms.isNotEmpty()) {
                                    Text(
                                        text = ep.symptoms.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            StatusPill(
                                text = if (ep.isActive) stringResource(R.string.health_episode_active) else stringResource(R.string.health_episode_closed),
                                containerColor = if (ep.isActive) sem.alertContainer else sem.goodContainer,
                                contentColor = if (ep.isActive) sem.onAlertContainer else sem.onGoodContainer
                            )
                        }
                        if (idx != state.illnessEpisodes.take(3).lastIndex) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }

        // =====================================================================
        // SECTION 2: FITNESS AGE & 5 PILLARS (ONE DOMINANT EXPRESSIVE HERO)
        // =====================================================================
        if (fitnessAge != null) {
            item(key = "section_health_longevity") {
                GarnewSectionHeader(
                    title = stringResource(R.string.section_health_longevity),
                    icon = Icons.Rounded.AutoAwesome
                )
            }

            item(key = "health_fitness_age_hero") {
                val younger = fitnessAge.deltaYears <= 0.0
                val chronoTxt = String.format(locale, "%.1f", fitnessAge.chronologicalAge)

                GarnewCard(
                    entranceIndex = 2,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f),
                    cornerRadius = GarnewTokens.HeroRadius
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.fitness_age_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusPill(
                                text = fitnessAge.formattedDelta,
                                containerColor = if (younger) sem.goodContainer else sem.cautionContainer,
                                contentColor = if (younger) sem.onGoodContainer else sem.onCautionContainer
                            )
                            IconButton(onClick = {
                                showShareAgeSheet = true
                                onDialogOpenChange(true)
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = stringResource(R.string.share_card_btn),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ExpressiveOrganicHero(
                            containerColor = if (younger) sem.goodContainer else sem.cautionContainer,
                            size = 152.dp,
                            shape = ExpressiveShapes.softScallop(lobes = 12, depthFraction = 0.055f)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                AnimatedFloatCounter(
                                    targetValue = fitnessAge.fitnessAge.toFloat(),
                                    formatter = { String.format(locale, "%.1f", it) },
                                    style = MaterialTheme.typography.displayLarge,
                                    color = if (younger) sem.onGoodContainer else sem.onCautionContainer,
                                    modifier = Modifier.privacyBlur(privacy)
                                )
                                Text(
                                    text = stringResource(R.string.fitness_age_chrono_format, chronoTxt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = (if (younger) sem.onGoodContainer else sem.onCautionContainer).copy(alpha = 0.8f),
                                    modifier = Modifier.privacyBlur(privacy)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = fitnessAge.agingPaceLabel,
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                            DataOriginBadge(origin = fitnessAge.origin)
                        }
                        fitnessAge.achievableFitnessAge?.let { ach ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(
                                    R.string.fitness_age_achievable_format,
                                    String.format(locale, "%.1f", ach)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        AgingPaceSlider(pace = fitnessAge.agingPace)
                    }
                }
            }

            item(key = "health_fitness_pillars") {
                GarnewCard(cornerRadius = GarnewTokens.CardRadius) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.fitness_age_pillars_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "− / +",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    fitnessAge.pillars.forEachIndexed { idx, pillar ->
                        DivergingPillarRow(
                            pillar = pillar,
                            icon = pillarIcon(pillar.id),
                            onClick = {
                                selectedPillar = pillar
                                onDialogOpenChange(true)
                            }
                        )
                        if (idx != fitnessAge.pillars.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            )
                        }
                    }
                }
            }
        }

        // =====================================================================
        // SECTION 3: CIRCADIAN RHYTHM & BODY (CHRONOTYPE, WEIGHT, CYCLE)
        // =====================================================================
        item(key = "section_health_body") {
            GarnewSectionHeader(
                title = stringResource(R.string.section_health_body),
                icon = Icons.Rounded.WbTwilight
            )
        }

        state.circadian?.let { circ ->
            item(key = "health_circadian") {
                val chronoLabel = when (circ.chronotype) {
                    Chronotype.EARLY_LARK -> stringResource(R.string.chronotype_lark)
                    Chronotype.BALANCED -> stringResource(R.string.chronotype_balanced)
                    Chronotype.NIGHT_OWL -> stringResource(R.string.chronotype_owl)
                }
                GarnewCard(
                    cornerRadius = GarnewTokens.CardRadius,
                    onClick = { showCircadianSheet = true }
                ) {
                    GarnewCardHeader(
                        title = stringResource(R.string.circadian_title),
                        subtitle = chronoLabel,
                        icon = Icons.Rounded.WbTwilight,
                        trailing = {
                            StatusPill(
                                text = "${circ.socialJetlagLevel.badgeEmoji} ${stringResource(R.string.social_jetlag_format, circ.socialJetlagMin)}",
                                containerColor = radarContainerColor(circ.socialJetlagLevel),
                                contentColor = radarContentColor(circ.socialJetlagLevel)
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    EnergyWindowBar(circadian = circ)
                }
            }
        }

        // SpO2 & Altitude Acclimation (shown ONLY when Garmin API provides real data!)
        state.dailyPulse?.spo2Acclimation?.let { spo2Acc ->
            item(key = "health_spo2_acclimation") {
                Spo2AcclimationCard(summary = spo2Acc)
            }
        }

        item(key = "health_weight") {
            val wt = state.weightTrend
            GarnewCard(cornerRadius = GarnewTokens.CardRadius) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.weight_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (wt != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${String.format(locale, "%.1f", wt.latestTrendKg)} kg",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.privacyBlur(privacy)
                                )
                                wt.weightGoalKg?.let { goal ->
                                    StatusPill(
                                        text = stringResource(R.string.api_weight_goal_pill, goal),
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                val sign = if (wt.weeklyRateKg > 0.0) "+" else ""
                                StatusPill(
                                    text = stringResource(R.string.weight_rate_format, "$sign${String.format(locale, "%.2f", wt.weeklyRateKg)}"),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.privacyBlur(privacy)
                                )
                            }
                        }
                    }
                    FilledTonalButton(
                        onClick = { showLogWeightDialog = true },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.add))
                    }
                }
                if (wt != null && wt.points.size >= 2) {
                    Spacer(modifier = Modifier.height(10.dp))
                    WeightTrendChart(points = wt.points, privacyModeEnabled = privacy)
                }
            }
        }

        if (state.preferences.cycleTrackingEnabled) {
            item(key = "health_cycle") {
                val cyc = state.cycleStatus
                GarnewCard(cornerRadius = GarnewTokens.CardRadius) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (cyc != null) {
                            CyclePhaseRing(cycle = cyc, privacyModeEnabled = privacy)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.cycle_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (cyc != null) {
                                val phaseRes = when (cyc.phase) {
                                    CyclePhase.MENSTRUAL -> R.string.cycle_phase_menstrual
                                    CyclePhase.FOLLICULAR -> R.string.cycle_phase_follicular
                                    CyclePhase.OVULATORY -> R.string.cycle_phase_ovulatory
                                    CyclePhase.LUTEAL -> R.string.cycle_phase_luteal
                                }
                                Text(
                                    text = "${stringResource(phaseRes)} • ${stringResource(R.string.cycle_next_format, cyc.daysUntilNextPeriod)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.privacyBlur(privacy)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            FilterChip(
                                selected = state.isTodayPeriodLogged,
                                onClick = onTogglePeriodToday,
                                label = { Text(stringResource(R.string.cycle_log_period_btn)) },
                                shape = CircleShape
                            )
                        }
                    }
                }
            }
        }

        // =====================================================================
        // SECTION 4: VISUAL HEALTH TRENDS (7D | 30D | 90D | 1Y)
        // =====================================================================
        if (state.trendMetrics.isNotEmpty()) {
            item(key = "section_health_trends") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GarnewSectionHeader(
                        title = stringResource(R.string.trends_title),
                        icon = Icons.AutoMirrored.Rounded.ShowChart
                    )
                    val periods = listOf(7, 30, 90, 365)
                    val selectedIdx = periods.indexOf(state.trendPeriodDays).coerceAtLeast(0)
                    ExpressiveConnectedSegmentedPill(
                        options = listOf(
                            stringResource(R.string.period_7d_short),
                            stringResource(R.string.period_30d_short),
                            stringResource(R.string.period_90d_short),
                            stringResource(R.string.period_1y_short)
                        ),
                        selectedIndex = selectedIdx,
                        onSelect = { idx -> onSelectPeriodDays(periods[idx]) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            state.readiness?.let { readiness ->
                item(key = "health_trend_sleep") {
                    val lastNight = state.trendMetrics.last()
                    val title = stringResource(R.string.trends_sleep_title)
                    val insights = state.trendInsights
                    GarnewCard(
                        cornerRadius = GarnewTokens.CardRadius,
                        onClick = {
                            insights?.let {
                                trendDetailSheet = title to it.sleepExplanation
                                onDialogOpenChange(true)
                            }
                        }
                    ) {
                        GarnewCardHeader(
                            title = "$title • ${ReadinessEngine.formatDuration(lastNight.sleepDurationMin)}",
                            subtitle = insights?.sleepShortCaption,
                            icon = Icons.Rounded.Bedtime,
                            iconTint = sem.sleepAccent,
                            trailing = {
                                if (insights != null) {
                                    DetailsPill(onClick = {
                                        trendDetailSheet = title to insights.sleepExplanation
                                        onDialogOpenChange(true)
                                    })
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        InteractiveSleepStagesChart(
                            metrics = state.trendMetrics,
                            goalMinutes = readiness.sleepDebt.goalMinutes
                        )
                    }
                }
            }

            if (state.trendMetrics.size >= 2 && state.baseline != null) {
                item(key = "health_trend_heart") {
                    val dateLabels = state.trendMetrics.map { it.date.format(shortDateFmt) }
                    val title = stringResource(R.string.trends_heart_title)
                    val insights = state.trendInsights
                    GarnewCard(
                        cornerRadius = GarnewTokens.CardRadius,
                        onClick = {
                            insights?.let {
                                trendDetailSheet = title to it.heartExplanation
                                onDialogOpenChange(true)
                            }
                        }
                    ) {
                        GarnewCardHeader(
                            title = "HRV ${state.trendMetrics.last().hrv.roundToInt()} ms • RHR ${state.trendMetrics.last().rhr} bpm",
                            subtitle = insights?.heartShortCaption,
                            icon = Icons.Rounded.Favorite,
                            iconTint = sem.alert,
                            modifier = Modifier.privacyBlur(privacy),
                            trailing = {
                                if (insights != null) {
                                    DetailsPill(onClick = {
                                        trendDetailSheet = title to insights.heartExplanation
                                        onDialogOpenChange(true)
                                    })
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.trends_hrv_sub),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = sem.good
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        InteractiveTrendLineChart(
                            values = state.trendMetrics.map { it.hrv },
                            dates = dateLabels,
                            lineColor = sem.good,
                            bandLow = state.baseline.hrv.normalLow,
                            bandHigh = state.baseline.hrv.normalHigh,
                            unit = stringResource(R.string.unit_ms)
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        Text(
                            text = stringResource(R.string.trends_rhr_sub),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = sem.alert
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        InteractiveTrendLineChart(
                            values = state.trendMetrics.map { it.rhr.toDouble() },
                            dates = dateLabels,
                            lineColor = sem.alert,
                            bandLow = state.baseline.rhr.normalLow,
                            bandHigh = state.baseline.rhr.normalHigh,
                            unit = stringResource(R.string.unit_bpm)
                        )
                    }
                }
            }

            if (state.trendMetrics.size >= 2) {
                item(key = "health_trend_stress") {
                    val title = stringResource(R.string.trends_stress_bb_title)
                    val insights = state.trendInsights
                    GarnewCard(
                        cornerRadius = GarnewTokens.CardRadius,
                        onClick = {
                            insights?.let {
                                trendDetailSheet = title to it.stressExplanation
                                onDialogOpenChange(true)
                            }
                        }
                    ) {
                        GarnewCardHeader(
                            title = title,
                            subtitle = insights?.stressShortCaption,
                            icon = Icons.Rounded.BatteryChargingFull,
                            iconTint = sem.good,
                            trailing = {
                                if (insights != null) {
                                    DetailsPill(onClick = {
                                        trendDetailSheet = title to insights.stressExplanation
                                        onDialogOpenChange(true)
                                    })
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        InteractiveStressBatteryAreaChart(metrics = state.trendMetrics)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    // BottomSheet 1: Pillar improvement tip
    selectedPillar?.let { pillar ->
        GarnewDetailBottomSheet(
            title = pillar.name,
            onDismiss = {
                selectedPillar = null
                onDialogOpenChange(false)
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = "${pillar.currentSummary} • ${pillar.formattedImpact}",
                    containerColor = if (pillar.ageImpactYears <= 0.0) sem.goodContainer else sem.alertContainer,
                    contentColor = if (pillar.ageImpactYears <= 0.0) sem.onGoodContainer else sem.onAlertContainer
                )
                DataOriginBadge(origin = MetricOrigin.CALCULATED)
            }
            Text(
                text = pillar.targetSummary,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = pillar.tip,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

    // BottomSheet 2: Radar biomarker explanation
    selectedRadarCheck?.let { check ->
        val m = check.metric
        GarnewDetailBottomSheet(
            title = m.label,
            onDismiss = {
                selectedRadarCheck = null
                onDialogOpenChange(false)
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = m.formattedDelta,
                    containerColor = if (check.isSevere) sem.alertContainer else if (check.isFlagged) sem.cautionContainer else sem.goodContainer,
                    contentColor = if (check.isSevere) sem.onAlertContainer else if (check.isFlagged) sem.onCautionContainer else sem.onGoodContainer
                )
                DataOriginBadge(
                    origin = if (m.currentValue > 0.0) MetricOrigin.GARMIN_API else MetricOrigin.CALCULATED
                )
            }
            Text(
                text = check.humanNote,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            radar?.let {
                Text(
                    text = it.medicalDisclaimer,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    // BottomSheet 3: Recovery Mode gentle tips + medical disclaimer
    if (showRecoveryGuideSheet && radar != null) {
        GarnewDetailBottomSheet(
            title = stringResource(R.string.health_recovery_plan_title),
            onDismiss = {
                showRecoveryGuideSheet = false
                onDialogOpenChange(false)
            }
        ) {
            radar.recoveryTips.forEach { tip ->
                Text(
                    text = "• $tip",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = radar.medicalDisclaimer,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    // BottomSheet 4: Embedded Health Trend detail explanation
    trendDetailSheet?.let { (title, body) ->
        GarnewDetailBottomSheet(
            title = title,
            onDismiss = {
                trendDetailSheet = null
                onDialogOpenChange(false)
            }
        ) {
            Text(text = body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }

    // BottomSheet 5: Share Fitness Age Card (Material You vs Transparent PNG)
    if (showShareAgeSheet) {
        var styleIdx by remember { mutableIntStateOf(0) }
        GarnewDetailBottomSheet(
            title = stringResource(R.string.share_card_title),
            onDismiss = {
                showShareAgeSheet = false
                onDialogOpenChange(false)
            }
        ) {
            ExpressiveConnectedSegmentedPill(
                options = listOf(
                    stringResource(R.string.share_style_material),
                    stringResource(R.string.share_style_transparent)
                ),
                selectedIndex = styleIdx,
                onSelect = { styleIdx = it },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onShareFitnessAge(
                        styleIdx == 1,
                        scheme.primary.toArgb(),
                        scheme.surfaceContainerLow.toArgb(),
                        scheme.onSurface.toArgb()
                    )
                    showShareAgeSheet = false
                    onDialogOpenChange(false)
                },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.share_now_btn))
            }
        }
    }

    // Dialog: Quick 2-second weight entry
    if (showLogWeightDialog) {
        var kgText by remember { mutableStateOf(state.weightTrend?.latestRawKg?.toString() ?: "") }
        var fatText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLogWeightDialog = false },
            title = { Text(stringResource(R.string.weight_add_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kgText,
                        onValueChange = { kgText = it },
                        label = { Text(stringResource(R.string.weight_kg_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = it },
                        label = { Text(stringResource(R.string.weight_fat_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val kg = kgText.replace(',', '.').toDoubleOrNull()
                        val fat = fatText.replace(',', '.').toDoubleOrNull()
                        if (kg != null && kg in 25.0..280.0) {
                            onLogWeight(kg, fat)
                            showLogWeightDialog = false
                        }
                    }
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showLogWeightDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (showPainSheet) {
        BodyPainMapSheet(
            onSavePain = onLogPain,
            onDismiss = { showPainSheet = false }
        )
    }

    if (showCircadianSheet && state.circadian != null) {
        val c = state.circadian
        GarnewDetailBottomSheet(
            title = stringResource(R.string.circadian_title),
            onDismiss = { showCircadianSheet = false }
        ) {
            DataOriginBadge(origin = MetricOrigin.CALCULATED)
            Text(
                text = stringResource(
                    R.string.circadian_detail_body,
                    CircadianEngine.formatMinutesPastMidnight(c.weekdayMidSleepMin),
                    CircadianEngine.formatMinutesPastMidnight(c.weekendMidSleepMin)
                ),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }

    if (showCalendarSheet) {
        DayHistoryCalendarSheet(
            state = state,
            onDismiss = { showCalendarSheet = false }
        )
    }

    if (showPdfSheet) {
        GarnewDetailBottomSheet(
            title = stringResource(R.string.pdf_export_title),
            onDismiss = { showPdfSheet = false }
        ) {
            Text(
                text = stringResource(R.string.pdf_export_sub),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ExpressiveConnectedSegmentedPill(
                options = listOf("30D", "90D"),
                selectedIndex = if (pdfPeriodDays == 30) 0 else 1,
                onSelect = { pdfPeriodDays = if (it == 0) 30 else 90 },
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = pdfExcludeWeight, onCheckedChange = { pdfExcludeWeight = it })
                Text(stringResource(R.string.pdf_exclude_weight), style = MaterialTheme.typography.bodyMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = pdfExcludeCycle, onCheckedChange = { pdfExcludeCycle = it })
                Text(stringResource(R.string.pdf_exclude_cycle), style = MaterialTheme.typography.bodyMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        pdfLauncher.launch("garnew-health-summary-${LocalDate.now()}.pdf")
                        showPdfSheet = false
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.pdf_export_btn)) }
                Button(
                    onClick = {
                        onSharePdf(pdfPeriodDays, pdfExcludeWeight, pdfExcludeCycle)
                        showPdfSheet = false
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.pdf_share_btn)) }
            }
        }
    }
}

private fun pillarIcon(id: String): ImageVector = when (id) {
    "rhr" -> Icons.Rounded.Favorite
    "hrv" -> Icons.Rounded.MonitorHeart
    "sleep" -> Icons.Rounded.Bedtime
    "steps" -> Icons.AutoMirrored.Rounded.DirectionsWalk
    "intensity" -> Icons.AutoMirrored.Rounded.DirectionsRun
    else -> Icons.Rounded.Favorite
}
