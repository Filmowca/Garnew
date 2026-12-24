package com.garnew.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.engine.CircadianEngine
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.domain.model.BodyRegion
import com.garnew.app.domain.model.Chronotype
import com.garnew.app.domain.model.CyclePhase
import com.garnew.app.domain.model.FitnessPillar
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.RadarParameterCheck
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.ui.components.AgingPaceSlider
import com.garnew.app.ui.components.CompactNormSlider
import com.garnew.app.ui.components.CyclePhaseRing
import com.garnew.app.ui.components.DetailsPill
import com.garnew.app.ui.components.DivergingPillarRow
import com.garnew.app.ui.components.EnergyWindowBar
import com.garnew.app.ui.components.ExpressiveFilterChip
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.GarnewDetailBottomSheet
import com.garnew.app.ui.components.InteractiveSleepStagesChart
import com.garnew.app.ui.components.InteractiveStressBatteryAreaChart
import com.garnew.app.ui.components.InteractiveTrendLineChart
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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Material 3 Expressive "Health" Screen (Visual-First):
 * 1. Organic Scallop Fitness Age Hero + Graphical Aging Pace Slider (Slower <- | -> Faster)
 * 2. 5 Pillars as Diverging (Tornado) Bars — tap any pillar for actionable tip BottomSheet
 * 3. Health Radar as 5 compact Personal Norm Sliders — tap any metric for explanation BottomSheet
 * 4. Expressive Recovery Mode Toggle Card + visual icon Symptom Grid + Recovery Guide sheet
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
    val symptomTags = remember(state.customTags) {
        state.customTags.filter { it.category == TagCategory.SYMPTOM && !it.isHidden }
    }

    var selectedSymptomKeys by remember(state.todayJournal) {
        mutableStateOf(state.todayJournal?.symptoms.orEmpty().map(CanonicalTags::canonicalize).toSet())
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

    var pdfPeriodDays by remember { mutableIntStateOf(30) }
    var pdfExcludeWeight by remember { mutableStateOf(false) }
    var pdfExcludeCycle by remember { mutableStateOf(true) }
    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onExportPdf(uri, pdfPeriodDays, pdfExcludeWeight, pdfExcludeCycle)
    }

    val manualRecoveryNote = stringResource(R.string.radar_note_manual_recovery)
    val dateFmt = DateTimeFormatter.ofPattern("d MMM", locale)
    val shortDateFmt = DateTimeFormatter.ofPattern("dd.MM")

    val recoverySurfaceTone by animateColorAsState(
        targetValue = if (radar?.isRecoveryModeActive == true) {
            sem.alertContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = GarnewMotion.effects(),
        label = "recovery_tone"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Quick Action Pills: Garnew Wrapped + PDF Health Summary
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenWrapped,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Wrapped")
                }
                FilledTonalButton(
                    onClick = { showPdfSheet = true },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.pdf_export_btn))
                }
            }
        }

        // 1. FITNESS AGE HERO (Organic Scallop + Pace Slider)
        if (fitnessAge != null) {
            item {
                val younger = fitnessAge.deltaYears <= 0.0
                val chronoTxt = String.format(locale, "%.1f", fitnessAge.chronologicalAge)

                GarnewCard(
                    entranceIndex = 0,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
                    cornerRadius = 32.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.fitness_age_title),
                            style = MaterialTheme.typography.titleMedium,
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

                    Spacer(modifier = Modifier.height(14.dp))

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
                        StatusPill(
                            text = fitnessAge.agingPaceLabel,
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AgingPaceSlider(pace = fitnessAge.agingPace)
                    }
                }
            }

            // 2. 5 PILLARS — Diverging Tornado Bar Chart (Tap any row for tip BottomSheet)
            item {
                GarnewCard(entranceIndex = 1, cornerRadius = 28.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.fitness_age_pillars_title),
                            style = MaterialTheme.typography.titleMedium,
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

        // 3. HEALTH RADAR — 5 Compact Personal Norm Sliders (Tap any slider for BottomSheet)
        if (radar != null) {
            item {
                val activeLevel = if (radar.isRecoveryModeActive) HealthRadarLevel.ALERT else radar.level
                GarnewCard(entranceIndex = 2, cornerRadius = 28.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HealthAndSafety,
                                contentDescription = null,
                                tint = radarAccentColor(activeLevel)
                            )
                            Text(
                                text = radar.levelTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        StatusPill(
                            text = "${radar.level.badgeEmoji} ${5 - radar.flaggedCount}/5 OK",
                            containerColor = radarContainerColor(activeLevel),
                            contentColor = radarContentColor(activeLevel)
                        )
                    }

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

            // 4. RECOVERY MODE EXPRESSIVE TOGGLE CARD + VISUAL SYMPTOM GRID
            item {
                GarnewCard(
                    entranceIndex = 3,
                    containerColor = recoverySurfaceTone,
                    cornerRadius = 28.dp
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
                                modifier = Modifier.size(44.dp)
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

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

        // Compact Episodes Timeline Pills
        if (state.illnessEpisodes.isNotEmpty()) {
            item {
                GarnewCard(entranceIndex = 4, cornerRadius = 24.dp) {
                    Text(
                        text = stringResource(R.string.health_history_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    state.illnessEpisodes.take(4).forEachIndexed { idx, ep ->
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
                        if (idx != state.illnessEpisodes.take(4).lastIndex) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }

        // 4B. SMOOTHED WEIGHT TREND CARD (Happy Scale / Libra style, blurred in Privacy Mode)
        item {
            val wt = state.weightTrend
            GarnewCard(cornerRadius = 26.dp) {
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
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${String.format(locale, "%.1f", wt.latestTrendKg)} kg",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.privacyBlur(privacy)
                                )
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
                    IconButton(onClick = { showLogWeightDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.weight_add_title))
                    }
                }
                if (wt != null && wt.points.size >= 2) {
                    Spacer(modifier = Modifier.height(8.dp))
                    WeightTrendChart(points = wt.points, privacyModeEnabled = privacy)
                }
            }
        }

        // 4C. CIRCADIAN CHRONOTYPE, SOCIAL JETLAG & 24H ENERGY WINDOW
        state.circadian?.let { circ ->
            item {
                val chronoLabel = when (circ.chronotype) {
                    Chronotype.EARLY_LARK -> stringResource(R.string.chronotype_lark)
                    Chronotype.BALANCED -> stringResource(R.string.chronotype_balanced)
                    Chronotype.NIGHT_OWL -> stringResource(R.string.chronotype_owl)
                }
                GarnewCard(
                    cornerRadius = 26.dp,
                    onClick = { showCircadianSheet = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.WbTwilight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(stringResource(R.string.circadian_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(chronoLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        StatusPill(
                            text = "${circ.socialJetlagLevel.badgeEmoji} ${stringResource(R.string.social_jetlag_format, circ.socialJetlagMin)}",
                            containerColor = radarContainerColor(circ.socialJetlagLevel),
                            contentColor = radarContentColor(circ.socialJetlagLevel)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    EnergyWindowBar(circadian = circ)
                }
            }
        }

        // 4D. OPTIONAL 100% OFFLINE CYCLE CARD (Opt-in only — hidden by default!)
        if (state.preferences.cycleTrackingEnabled) {
            item {
                val cyc = state.cycleStatus
                GarnewCard(cornerRadius = 26.dp) {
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

        // 5. EMBEDDED VISUAL HEALTH TRENDS (7D | 30D: Sleep, HRV/RHR, Stress & Body Battery)
        if (state.trendMetrics.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.trends_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    ExpressiveConnectedSegmentedPill(
                        options = listOf(
                            stringResource(R.string.period_7d_short),
                            stringResource(R.string.period_30d_short)
                        ),
                        selectedIndex = if (state.trendPeriodDays == 7) 0 else 1,
                        onSelect = { idx -> onSelectPeriodDays(if (idx == 0) 7 else 30) },
                        modifier = Modifier.width(126.dp)
                    )
                }
            }

            // Sleep Stages Chart
            state.readiness?.let { readiness ->
                item {
                    val lastNight = state.trendMetrics.last()
                    val title = stringResource(R.string.trends_sleep_title)
                    val insights = state.trendInsights
                    GarnewCard(
                        cornerRadius = 26.dp,
                        onClick = {
                            insights?.let {
                                trendDetailSheet = title to it.sleepExplanation
                                onDialogOpenChange(true)
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = sem.sleepAccent)
                                Text(
                                    text = ReadinessEngine.formatDuration(lastNight.sleepDurationMin),
                                    style = MaterialTheme.typography.headlineSmall
                                )
                            }
                            if (insights != null) {
                                DetailsPill(onClick = {
                                    trendDetailSheet = title to insights.sleepExplanation
                                    onDialogOpenChange(true)
                                })
                            }
                        }
                        if (insights != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(insights.sleepShortCaption, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        InteractiveSleepStagesChart(
                            metrics = state.trendMetrics,
                            goalMinutes = readiness.sleepDebt.goalMinutes
                        )
                    }
                }
            }

            // HRV & RHR Personal Norm Band Chart
            if (state.trendMetrics.size >= 2 && state.baseline != null) {
                item {
                    val dateLabels = state.trendMetrics.map { it.date.format(shortDateFmt) }
                    val title = stringResource(R.string.trends_heart_title)
                    val insights = state.trendInsights
                    GarnewCard(
                        cornerRadius = 26.dp,
                        onClick = {
                            insights?.let {
                                trendDetailSheet = title to it.heartExplanation
                                onDialogOpenChange(true)
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = sem.alert)
                                Text(
                                    text = "HRV ${state.trendMetrics.last().hrv.roundToInt()} • RHR ${state.trendMetrics.last().rhr}",
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.privacyBlur(privacy)
                                )
                            }
                            if (insights != null) {
                                DetailsPill(onClick = {
                                    trendDetailSheet = title to insights.heartExplanation
                                    onDialogOpenChange(true)
                                })
                            }
                        }
                        if (insights != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(insights.heartShortCaption, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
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

            // Stress & Body Battery Gradient Area Chart
            if (state.trendMetrics.size >= 2) {
                item {
                    val title = stringResource(R.string.trends_stress_bb_title)
                    val insights = state.trendInsights
                    GarnewCard(
                        cornerRadius = 26.dp,
                        onClick = {
                            insights?.let {
                                trendDetailSheet = title to it.stressExplanation
                                onDialogOpenChange(true)
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = sem.good)
                                Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            if (insights != null) {
                                DetailsPill(onClick = {
                                    trendDetailSheet = title to insights.stressExplanation
                                    onDialogOpenChange(true)
                                })
                            }
                        }
                        if (insights != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(insights.stressShortCaption, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        InteractiveStressBatteryAreaChart(metrics = state.trendMetrics)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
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
            StatusPill(
                text = "${pillar.currentSummary} • ${pillar.formattedImpact}",
                containerColor = if (pillar.ageImpactYears <= 0.0) sem.goodContainer else sem.alertContainer,
                contentColor = if (pillar.ageImpactYears <= 0.0) sem.onGoodContainer else sem.onAlertContainer
            )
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
            StatusPill(
                text = m.formattedDelta,
                containerColor = if (check.isSevere) sem.alertContainer else if (check.isFlagged) sem.cautionContainer else sem.goodContainer,
                contentColor = if (check.isSevere) sem.onAlertContainer else if (check.isFlagged) sem.onCautionContainer else sem.onGoodContainer
            )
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

    // BottomSheet: Body Pain Map
    if (showPainSheet) {
        BodyPainMapSheet(
            onSavePain = onLogPain,
            onDismiss = { showPainSheet = false }
        )
    }

    // BottomSheet: Circadian details
    if (showCircadianSheet && state.circadian != null) {
        val c = state.circadian
        GarnewDetailBottomSheet(
            title = stringResource(R.string.circadian_title),
            onDismiss = { showCircadianSheet = false }
        ) {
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

    // BottomSheet: Health Summary PDF Export (A4)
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
