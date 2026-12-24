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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.garnew.app.domain.engine.FitnessAgeEngine
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.TagCategory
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
    val fitnessAge = state.fitnessAge
    val radar = state.radar
    val symptomTags = remember(state.customTags) {
        state.customTags.filter { it.category == TagCategory.SYMPTOM && !it.isHidden }.map { it.label }
            .ifEmpty {
                listOf(
                    "Ból gardła", "Katar / infekcja", "Gorączka", "Alergia",
                    "Stres / Przemęczenie", "Alkohol / Kac", "Ból mięśni", "Ból głowy"
                )
            }
    }

    var selectedSymptoms by remember(state.todayJournal) {
        mutableStateOf(state.todayJournal?.symptoms.orEmpty().toSet())
    }
    val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("pl", "PL"))

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // SEKCJA 1: Wiek Sprawnościowy i Tempo Starzenia
        if (fitnessAge != null) {
            item {
                val ageTxt = String.format(Locale("pl", "PL"), "%.1f", fitnessAge.fitnessAge)
                val chronoTxt = String.format(Locale("pl", "PL"), "%.1f", fitnessAge.chronologicalAge)
                val isYounger = fitnessAge.deltaYears <= 0.0

                GarnewCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Wiek Sprawnościowy",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPill(
                            text = fitnessAge.agingPaceLabelPl,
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
                            text = "$ageTxt lat",
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Column(modifier = Modifier.padding(bottom = 8.dp)) {
                            Text(
                                text = "Wiek metrykalny: $chronoTxt lat",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isYounger) {
                                    "Młodszy o ${String.format(Locale("pl", "PL"), "%.1f", -fitnessAge.deltaYears)} roku"
                                } else {
                                    "Wyższy o +${String.format(Locale("pl", "PL"), "%.1f", fitnessAge.deltaYears)} roku"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isYounger) sem.good else sem.caution
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Obliczane lokalnie z ostatnich 30 dni (z pominięciem dni choroby) na bazie 5 filarów zdrowia.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 5 filarów Wieku Sprawnościowego
            item {
                GarnewCard {
                    Text(
                        text = "5 filarów Twojej formy",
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
                                        text = pillar.namePl,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = pillar.currentSummaryPl,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = FitnessAgeEngine.formatYearsDeltaPl(pillar.ageImpactYears),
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
                                text = pillar.targetSummaryPl,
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

            // Sekcja "Co teraz da Ci najwięcej?"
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
                                text = "Co teraz da Ci najwięcej?",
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
                                        text = "${idx + 1}. ${lever.namePl} (${FitnessAgeEngine.formatYearsDeltaPl(lever.ageImpactYears)})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = lever.tipPl,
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

        // SEKCJA 2: Radar Zdrowia i Tryb Regeneracji (Choroby)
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
                                text = "Radar Zdrowia • ${radar.level.titlePl}",
                                style = MaterialTheme.typography.titleMedium,
                                color = radarContentColor(activeLevel)
                            )
                        }
                        Text(text = radar.level.badgeEmoji, style = MaterialTheme.typography.titleMedium)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = radar.summaryPl,
                        style = MaterialTheme.typography.bodyMedium,
                        color = radarContentColor(activeLevel).copy(alpha = 0.92f)
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    // Przełącznik Trybu Regeneracji (Choroby)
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
                                        text = "Tryb Regeneracji (Choroby)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Zawiesza cele kroków i chroni Twoją bazę 30d",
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
                                        selectedSymptoms.toList(),
                                        if (enable) "Włączono ręcznie w Radarze Zdrowia" else ""
                                    )
                                }
                            )
                        }
                    }

                    // Wskazówki regeneracyjne + zastrzeżenie niemedyczne, gdy Tryb Regeneracji aktywny
                    if (radar.isRecoveryModeActive) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Spokojny plan regeneracji (przypomnienie za 48h)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                radar.recoveryTipsPl.forEach { tip ->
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
                                        text = radar.medicalDisclaimerPl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Szybki wybór objawów na dziś
            item {
                GarnewCard {
                    Text(
                        text = "Jak się dziś czujesz?",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Zaznacz objawy — pomoże to Garnew rozpoznać wczesne sygnały w przyszłości.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        symptomTags.forEach { symptom ->
                            val isSelected = symptom in selectedSymptoms
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedSymptoms = if (isSelected) {
                                        selectedSymptoms - symptom
                                    } else {
                                        selectedSymptoms + symptom
                                    }
                                },
                                label = { Text(symptom) },
                                shape = CircleShape
                            )
                        }
                    }
                    if (selectedSymptoms.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        val looksLikeInfection = selectedSymptoms.any {
                            it.contains("infekc", ignoreCase = true) ||
                                it.contains("gardł", ignoreCase = true) ||
                                it.contains("gorączk", ignoreCase = true)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    onQuickLogSymptoms(selectedSymptoms.toList(), looksLikeInfection)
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
                                        "Zapisz i włącz Tryb Regeneracji"
                                    } else {
                                        "Zapisz objawy na dziś"
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 5 parametrów nocnych względem osobistej normy użytkownika
            item {
                GarnewCard {
                    Text(
                        text = "Parametry nocne względem Twojej normy (30 dni)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    radar.checks.forEachIndexed { idx, check ->
                        PersonalNormBar(
                            metric = check.metric,
                            explanationPl = check.humanNotePl,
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

        // Historia ostatnich epizodów regeneracji / infekcji
        if (state.illnessEpisodes.isNotEmpty()) {
            item {
                GarnewCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Historia epizodów",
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
                                append(" – trwa")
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
                                    text = if (ep.isActive) "Aktywny" else "Zakończony",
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
