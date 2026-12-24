package com.garnew.app.ui.screens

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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.PersonalNormBar
import com.garnew.app.ui.components.StatusPill
import com.garnew.app.ui.components.radarAccentColor
import com.garnew.app.ui.components.radarContainerColor
import com.garnew.app.ui.components.radarContentColor
import com.garnew.app.ui.theme.GarnewThemeExtras
import com.garnew.app.ui.viewmodel.GarnewUiState
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HealthScreen(
    state: GarnewUiState,
    onToggleRecoveryMode: (Boolean, List<String>, String) -> Unit,
    onQuickLogSymptoms: (List<String>, Boolean) -> Unit,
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
        mutableStateOf(
            state.todayJournal?.symptoms.orEmpty().map(CanonicalTags::canonicalize).toSet()
        )
    }
    val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
    val manualRecoveryNote = stringResource(R.string.radar_note_manual_recovery)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (fitnessAge != null) {
            item {
                val ageTxt = String.format(locale, "%.1f", fitnessAge.fitnessAge)
                val chronoTxt = String.format(locale, "%.1f", fitnessAge.chronologicalAge)
                val isYounger = fitnessAge.deltaYears <= 0.0

                GarnewCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)) {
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
                            text = fitnessAge.agingPaceLabel,
                            containerColor = if (fitnessAge.agingPace <= 1.0) sem.goodContainer else sem.cautionContainer,
                            contentColor = if (fitnessAge.agingPace <= 1.0) sem.onGoodContainer else sem.onCautionContainer
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.fitness_age_years_format, ageTxt),
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Column(modifier = Modifier.padding(bottom = 8.dp)) {
                            Text(
                                text = stringResource(R.string.fitness_age_chrono_format, chronoTxt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isYounger) {
                                    stringResource(
                                        R.string.fitness_age_younger_format,
                                        String.format(locale, "%.1f", -fitnessAge.deltaYears)
                                    )
                                } else {
                                    stringResource(
                                        R.string.fitness_age_older_format,
                                        String.format(locale, "%.1f", fitnessAge.deltaYears)
                                    )
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isYounger) sem.good else sem.caution
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.fitness_age_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                GarnewCard {
                    Text(
                        text = stringResource(R.string.fitness_age_pillars_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    fitnessAge.pillars.forEachIndexed { idx, pillar ->
                        val good = pillar.ageImpactYears <= 0.0
                        val impactColor = if (good) sem.good else sem.caution
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pillar.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = pillar.currentSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = pillar.formattedImpact,
                                    containerColor = if (good) sem.goodContainer else sem.cautionContainer,
                                    contentColor = if (good) sem.onGoodContainer else sem.onCautionContainer
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { pillar.scoreNormalized },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape),
                                color = impactColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = pillar.targetSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (idx != fitnessAge.pillars.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }

            if (fitnessAge.topLevers.isNotEmpty()) {
                item {
                    GarnewCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.48f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.fitness_age_top_levers_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        fitnessAge.topLevers.forEachIndexed { idx, lever ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "${idx + 1}. ${lever.name} (${lever.formattedImpact})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = lever.tip,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (idx != fitnessAge.topLevers.lastIndex) {
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        }
                    }
                }
            }
        }

        if (radar != null) {
            item {
                val activeLevel = if (radar.isRecoveryModeActive) HealthRadarLevel.ALERT else radar.level
                GarnewCard(containerColor = radarContainerColor(activeLevel)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.HealthAndSafety,
                                contentDescription = null,
                                tint = radarContentColor(activeLevel)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.today_radar_alert_title, radar.levelTitle),
                                style = MaterialTheme.typography.titleMedium,
                                color = radarContentColor(activeLevel)
                            )
                        }
                        Text(text = radar.level.badgeEmoji, style = MaterialTheme.typography.titleMedium)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = radar.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = radarContentColor(activeLevel).copy(alpha = 0.92f)
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SelfImprovement,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.health_recovery_toggle_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.health_recovery_toggle_sub),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
                    }

                    if (radar.isRecoveryModeActive) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = stringResource(R.string.health_recovery_plan_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                radar.recoveryTips.forEach { tip ->
                                    Text(
                                        text = "• $tip",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .padding(top = 2.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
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
            }

            item {
                GarnewCard {
                    Text(
                        text = stringResource(R.string.health_how_feel_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.health_how_feel_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        symptomTags.forEach { tag ->
                            val key = if (tag.isDefault) tag.id else tag.label
                            val isSelected = key in selectedSymptomKeys
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedSymptomKeys = if (isSelected) {
                                        selectedSymptomKeys - key
                                    } else {
                                        selectedSymptomKeys + key
                                    }
                                },
                                label = { Text(tag.label) },
                                shape = CircleShape
                            )
                        }
                    }
                    if (selectedSymptomKeys.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        val looksLikeInfection = selectedSymptomKeys.any(CanonicalTags::looksLikeInfection)
                        Button(
                            onClick = {
                                onQuickLogSymptoms(selectedSymptomKeys.toList(), looksLikeInfection)
                            },
                            shape = CircleShape,
                            colors = if (looksLikeInfection) {
                                ButtonDefaults.buttonColors(containerColor = radarAccentColor(HealthRadarLevel.ALERT))
                            } else {
                                ButtonDefaults.buttonColors()
                            }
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

            item {
                GarnewCard {
                    Text(
                        text = stringResource(R.string.health_overnight_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    radar.checks.forEachIndexed { idx, check ->
                        PersonalNormBar(
                            metric = check.metric,
                            explanation = check.humanNote,
                            isFlagged = check.isFlagged,
                            isSevere = check.isSevere
                        )
                        if (idx != radar.checks.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 14.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }

        if (state.illnessEpisodes.isNotEmpty()) {
            item {
                val ongoingSuffix = stringResource(R.string.health_episode_ongoing)
                GarnewCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.health_history_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    state.illnessEpisodes.take(6).forEachIndexed { idx, ep ->
                        val dateRange = buildString {
                            append(ep.startDate.format(dateFmt))
                            if (ep.endDate != null) {
                                append(" – ")
                                append(ep.endDate.format(dateFmt))
                            } else if (ep.isActive) {
                                append(ongoingSuffix)
                            }
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dateRange,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                StatusPill(
                                    text = if (ep.isActive) {
                                        stringResource(R.string.health_episode_active)
                                    } else {
                                        stringResource(R.string.health_episode_closed)
                                    },
                                    containerColor = if (ep.isActive) sem.alertContainer else sem.goodContainer,
                                    contentColor = if (ep.isActive) sem.onAlertContainer else sem.onGoodContainer
                                )
                            }
                            if (ep.symptoms.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = ep.symptoms.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (ep.note.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = ep.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (idx != state.illnessEpisodes.take(6).lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
