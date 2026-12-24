package com.garnew.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.garnew.app.domain.engine.FitnessAgeEngine
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.domain.model.DataSourceMode
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.MetricProgressRing
import com.garnew.app.ui.components.StatusPill
import com.garnew.app.ui.components.radarAccentColor
import com.garnew.app.ui.components.radarContainerColor
import com.garnew.app.ui.components.radarContentColor
import com.garnew.app.ui.theme.GarnewThemeExtras
import com.garnew.app.ui.viewmodel.GarnewUiState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(
    state: GarnewUiState,
    onSyncNow: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTrends: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val todayDateText = LocalDate.now().format(
        DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("pl", "PL"))
    ).replaceFirstChar { it.uppercase() }

    val syncTimeText = if (state.preferences.lastSyncEpochMs > 0L) {
        val t = Instant.ofEpochMilli(state.preferences.lastSyncEpochMs)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
        "Zsynchronizowano ${ReadinessEngine.formatTime(t)}"
    } else {
        "Brak synchronizacji"
    }

    if (state.isLoading) {
        Column(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(12.dp))
            Text("Przygotowuję Twoje dane wellness...", style = MaterialTheme.typography.bodyMedium)
        }
        return
    }

    val readiness = state.readiness
    val radar = state.radar
    val fitnessAge = state.fitnessAge
    val insights = state.dailyInsights
    val todayMetric = state.todayMetric

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Nagłówek: powitanie, data, status synchronizacji i dyskretny badge Tryb Demo
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = insights?.greetingPl ?: "Dzień dobry",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$todayDateText • $syncTimeText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.preferences.dataSourceMode == DataSourceMode.DEMO) {
                        StatusPill(
                            text = "Tryb Demo",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    IconButton(onClick = onSyncNow, enabled = !state.isSyncing) {
                        if (state.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Synchronizuj teraz"
                            )
                        }
                    }
                }
            }
        }

        // Karta 3 pierścieni (styl Whoop w Material You): Gotowość, Ruch, Sen
        if (readiness != null && todayMetric != null) {
            item {
                GarnewCard(onClick = onOpenTrends) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Dzisiejszy rytm",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPill(
                            text = readiness.labelPl,
                            containerColor = radarContainerColor(readiness.statusLevel),
                            contentColor = radarContentColor(readiness.statusLevel)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MetricProgressRing(
                            progress = readiness.score / 100f,
                            valueText = "${readiness.score}%",
                            label = "Gotowość",
                            subLabel = "HRV ${todayMetric.hrv.toInt()} ms",
                            ringColor = radarAccentColor(readiness.statusLevel),
                            modifier = Modifier.weight(1f)
                        )
                        MetricProgressRing(
                            progress = readiness.movementGoal.progressFraction,
                            valueText = if (readiness.movementGoal.isSuspendedForRecovery) {
                                "Pauza"
                            } else {
                                "${(readiness.movementGoal.progressFraction * 100).toInt()}%"
                            },
                            label = "Ruch",
                            subLabel = if (readiness.movementGoal.isSuspendedForRecovery) {
                                "Regeneracja"
                            } else {
                                "${todayMetric.steps} / ${readiness.movementGoal.targetSteps}"
                            },
                            ringColor = sem.movementAccent,
                            modifier = Modifier.weight(1f)
                        )
                        MetricProgressRing(
                            progress = readiness.sleepProgressFraction,
                            valueText = ReadinessEngine.formatDurationPl(todayMetric.sleepDurationMin),
                            label = "Sen",
                            subLabel = "Cel ${ReadinessEngine.formatDurationPl(readiness.sleepDebt.goalMinutes)}",
                            ringColor = sem.sleepAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = readiness.movementGoal.headlinePl,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = readiness.movementGoal.suggestionPl,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Karta "W skrócie" — 2 konkretne zdania + sugerowana pora snu
        if (insights != null) {
            item {
                GarnewCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "W skrócie",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    insights.summarySentencesPl.forEachIndexed { idx, sentence ->
                        Text(
                            text = sentence,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (idx == 0 && insights.summarySentencesPl.size > 1) {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = null,
                                tint = sem.sleepAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = insights.bedtimeAdvicePl,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Karta Radaru Zdrowia (kompaktowa pigułka w normie lub rozwinięty alert)
        if (radar != null) {
            item {
                val isExpanded = radar.level != HealthRadarLevel.NORMAL || radar.isRecoveryModeActive
                val containerColor = radarContainerColor(
                    if (radar.isRecoveryModeActive) HealthRadarLevel.ALERT else radar.level
                )
                val contentColor = radarContentColor(
                    if (radar.isRecoveryModeActive) HealthRadarLevel.ALERT else radar.level
                )

                if (!isExpanded) {
                    GarnewCard(
                        containerColor = containerColor,
                        cornerRadius = 20.dp,
                        onClick = onOpenHealth
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HealthAndSafety,
                                    contentDescription = null,
                                    tint = contentColor
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Radar Zdrowia: W normie",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = contentColor
                                    )
                                    Text(
                                        text = "Wszystkie 5 parametrów nocnych w Twoim paśmie",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = contentColor.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = contentColor
                            )
                        }
                    }
                } else {
                    GarnewCard(containerColor = containerColor) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.HealthAndSafety,
                                    contentDescription = null,
                                    tint = contentColor
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (radar.isRecoveryModeActive) {
                                        "Tryb Regeneracji aktywny"
                                    } else {
                                        "Radar Zdrowia • ${radar.level.titlePl}"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = contentColor
                                )
                            }
                            Text(text = radar.level.badgeEmoji, style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = radar.summaryPl,
                            style = MaterialTheme.typography.bodyMedium,
                            color = contentColor.copy(alpha = 0.92f)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onOpenHealth,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = radarAccentColor(
                                    if (radar.isRecoveryModeActive) HealthRadarLevel.ALERT else radar.level
                                )
                            )
                        ) {
                            Text(
                                text = if (radar.isRecoveryModeActive) {
                                    "Otwórz wskazówki regeneracji"
                                } else {
                                    "Zaznacz jak się czujesz"
                                }
                            )
                        }
                    }
                }
            }
        }

        // Karta szybkiego Check-in (pokazywana, gdy użytkownik jeszcze dziś nie uzupełnił Dziennika)
        item {
            val todayDone = state.todayJournal != null &&
                (state.todayJournal.habits.isNotEmpty() || state.todayJournal.symptoms.isNotEmpty() || state.todayJournal.note.isNotBlank())
            if (!todayDone) {
                GarnewCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    onClick = onOpenJournal
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Szybki check-in (5 sekund)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Zaznacz wczorajsze nawyki lub samopoczucie, aby Garnew uczył się, co najlepiej na Ciebie działa.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    FilledTonalButton(onClick = onOpenJournal, shape = CircleShape) {
                        Text("Uzupełnij dzisiejszy Dziennik")
                    }
                }
            } else {
                GarnewCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    cornerRadius = 18.dp,
                    onClick = onOpenJournal
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = sem.good
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dzisiejszy check-in zapisany",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = state.todayJournal?.allTags.orEmpty().joinToString(" • ")
                                    .ifBlank { "Notatka zapisana w Dzienniku" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Mini-karta Wieku Sprawnościowego (przenosi do zakładki Zdrowie)
        if (fitnessAge != null) {
            item {
                val ageFormatted = String.format(Locale("pl", "PL"), "%.1f", fitnessAge.fitnessAge)
                val deltaText = FitnessAgeEngine.formatYearsDeltaPl(fitnessAge.deltaYears)
                val younger = fitnessAge.deltaYears <= 0.0
                GarnewCard(onClick = onOpenHealth) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = if (younger) sem.good else sem.caution,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Wiek Sprawnościowy",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "$ageFormatted lat",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                StatusPill(
                                    text = deltaText,
                                    containerColor = if (younger) sem.goodContainer else sem.cautionContainer,
                                    contentColor = if (younger) sem.onGoodContainer else sem.onCautionContainer,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tempo zmian: ${fitnessAge.agingPaceLabelPl}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Zobacz szczegóły",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
