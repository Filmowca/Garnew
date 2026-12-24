package com.garnew.app.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.model.FitnessPillar
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.RadarParameterCheck
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.ui.components.AgingPaceSlider
import com.garnew.app.ui.components.CompactNormSlider
import com.garnew.app.ui.components.DetailsPill
import com.garnew.app.ui.components.DivergingPillarRow
import com.garnew.app.ui.components.ExpressiveFilterChip
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.GarnewDetailBottomSheet
import com.garnew.app.ui.components.StatusPill
import com.garnew.app.ui.components.iconForTagKey
import com.garnew.app.ui.components.radarAccentColor
import com.garnew.app.ui.components.radarContainerColor
import com.garnew.app.ui.components.radarContentColor
import com.garnew.app.ui.theme.AnimatedFloatCounter
import com.garnew.app.ui.theme.ExpressiveOrganicHero
import com.garnew.app.ui.theme.ExpressiveShapes
import com.garnew.app.ui.theme.GarnewMotion
import com.garnew.app.ui.theme.GarnewThemeExtras
import com.garnew.app.ui.viewmodel.GarnewUiState
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    onDialogOpenChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val locale = Locale.getDefault()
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

    val manualRecoveryNote = stringResource(R.string.radar_note_manual_recovery)
    val dateFmt = DateTimeFormatter.ofPattern("d MMM", locale)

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
                        StatusPill(
                            text = fitnessAge.formattedDelta,
                            containerColor = if (younger) sem.goodContainer else sem.cautionContainer,
                            contentColor = if (younger) sem.onGoodContainer else sem.onCautionContainer
                        )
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
                                    color = if (younger) sem.onGoodContainer else sem.onCautionContainer
                                )
                                Text(
                                    text = stringResource(R.string.fitness_age_chrono_format, chronoTxt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = (if (younger) sem.onGoodContainer else sem.onCautionContainer).copy(alpha = 0.8f)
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

                    Spacer(modifier = Modifier.height(14.dp))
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
}

private fun pillarIcon(id: String): ImageVector = when (id) {
    "rhr" -> Icons.Rounded.Favorite
    "hrv" -> Icons.Rounded.MonitorHeart
    "sleep" -> Icons.Rounded.Bedtime
    "steps" -> Icons.AutoMirrored.Rounded.DirectionsWalk
    "intensity" -> Icons.AutoMirrored.Rounded.DirectionsRun
    else -> Icons.Rounded.Favorite
}
