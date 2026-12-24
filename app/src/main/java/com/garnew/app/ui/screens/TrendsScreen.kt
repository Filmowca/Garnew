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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.SleepStagesChart
import com.garnew.app.ui.components.StatusPill
import com.garnew.app.ui.components.StressBodyBatteryChart
import com.garnew.app.ui.components.TrendLineChart
import com.garnew.app.ui.theme.GarnewThemeExtras
import com.garnew.app.ui.viewmodel.GarnewUiState
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrendsScreen(
    state: GarnewUiState,
    onSelectPeriodDays: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val metrics = state.trendMetrics
    val baseline = state.baseline
    val readiness = state.readiness
    val trendInsights = state.trendInsights
    val shortDateFmt = DateTimeFormatter.ofPattern("dd.MM")
    val activityDateFmt = DateTimeFormatter.ofPattern("d MMM", Locale("pl", "PL"))

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Przełącznik okresu: 7 dni / 30 dni
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Twoje trendy",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                SingleChoiceSegmentedButtonRow {
                    listOf(7 to "7 dni", 30 to "30 dni").forEachIndexed { idx, (days, label) ->
                        SegmentedButton(
                            selected = state.trendPeriodDays == days,
                            onClick = { onSelectPeriodDays(days) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                        ) {
                            Text(label)
                        }
                    }
                }
            }
        }

        // Karta 1: Sen (fazy, dług senny, regularność)
        if (metrics.isNotEmpty() && readiness != null) {
            item {
                val lastNight = metrics.last()
                val goalMin = readiness.sleepDebt.goalMinutes
                GarnewCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = null,
                                tint = sem.sleepAccent
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Sen i regeneracja nocna",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        StatusPill(
                            text = if (readiness.sleepDebt.debtMinutes7d >= 30) {
                                "Dług: ${ReadinessEngine.formatDurationPl(readiness.sleepDebt.debtMinutes7d)}"
                            } else {
                                "Brak długu"
                            },
                            containerColor = if (readiness.sleepDebt.debtMinutes7d >= 90) sem.cautionContainer else sem.goodContainer,
                            contentColor = if (readiness.sleepDebt.debtMinutes7d >= 90) sem.onCautionContainer else sem.onGoodContainer
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MiniStatTile(
                            label = "Ostatnia noc",
                            value = ReadinessEngine.formatDurationPl(lastNight.sleepDurationMin),
                            modifier = Modifier.weight(1f)
                        )
                        MiniStatTile(
                            label = "Głęboki + REM",
                            value = ReadinessEngine.formatDurationPl(lastNight.deepSleepMin + lastNight.remSleepMin),
                            modifier = Modifier.weight(1f)
                        )
                        MiniStatTile(
                            label = "Sugerowana pora",
                            value = ReadinessEngine.formatTime(readiness.sleepDebt.suggestedBedtime),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    SleepStagesChart(metrics = metrics, goalMinutes = goalMin)

                    if (trendInsights != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        WhyChartBox(explanation = trendInsights.sleepExplanationPl)
                    }
                }
            }
        }

        // Karta 2: Serce i Regeneracja (HRV + RHR z pasmem osobistej normy)
        if (metrics.size >= 2 && baseline != null) {
            item {
                val dateLabels = metrics.map { it.date.format(shortDateFmt) }
                GarnewCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = sem.alert
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Serce i Regeneracja (HRV / RHR)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Nocne HRV (pasmo = Twoja norma 30d)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${metrics.last().hrv.roundToInt()} ms (${baseline.hrv.formattedDelta})",
                            style = MaterialTheme.typography.labelLarge,
                            color = sem.good
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TrendLineChart(
                        values = metrics.map { it.hrv },
                        dates = dateLabels,
                        lineColor = sem.good,
                        bandLow = baseline.hrv.normalLow,
                        bandHigh = baseline.hrv.normalHigh,
                        unit = "ms"
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tętno spoczynkowe (RHR)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${metrics.last().rhr} bpm (${baseline.rhr.formattedDelta})",
                            style = MaterialTheme.typography.labelLarge,
                            color = sem.alert
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TrendLineChart(
                        values = metrics.map { it.rhr.toDouble() },
                        dates = dateLabels,
                        lineColor = sem.alert,
                        bandLow = baseline.rhr.normalLow,
                        bandHigh = baseline.rhr.normalHigh,
                        unit = "bpm"
                    )

                    if (trendInsights != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        WhyChartBox(explanation = trendInsights.heartExplanationPl)
                    }
                }
            }
        }

        // Karta 3: Stres i Body Battery
        if (metrics.size >= 2) {
            item {
                val avgStress = metrics.map { it.avgStress }.average().roundToInt()
                val avgBb = metrics.map { it.bodyBatteryMorning }.average().roundToInt()
                GarnewCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryChargingFull,
                                contentDescription = null,
                                tint = sem.good
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Stres i Body Battery",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        StatusPill(
                            text = "Poranek śr. $avgBb/100",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MiniStatTile(
                            label = "Dziś rano BB",
                            value = "${metrics.last().bodyBatteryMorning}/100",
                            modifier = Modifier.weight(1f)
                        )
                        MiniStatTile(
                            label = "Śr. stres dzienny",
                            value = "$avgStress pkt",
                            modifier = Modifier.weight(1f)
                        )
                        MiniStatTile(
                            label = "Stres w nocy",
                            value = "${metrics.last().nightStress} pkt",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    StressBodyBatteryChart(metrics = metrics)

                    if (trendInsights != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        WhyChartBox(explanation = trendInsights.stressExplanationPl)
                    }
                }
            }
        }

        // Karta 4: Aktywności i Kroki
        if (metrics.isNotEmpty()) {
            item {
                val avgSteps = metrics.map { it.steps }.average().roundToInt()
                val dateLabels = metrics.map { it.date.format(shortDateFmt) }
                val periodStart = metrics.first().date
                val periodActivities = state.activities.filter { !it.date.isBefore(periodStart) }.take(8)

                GarnewCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsRun,
                                contentDescription = null,
                                tint = sem.movementAccent
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Aktywności i Kroki",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        StatusPill(
                            text = "Śr. $avgSteps / dzień",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    if (metrics.size >= 2) {
                        TrendLineChart(
                            values = metrics.map { it.steps.toDouble() },
                            dates = dateLabels,
                            lineColor = sem.movementAccent,
                            bandLow = state.baseline?.steps?.normalLow,
                            bandHigh = state.baseline?.steps?.normalHigh,
                            unit = "kroków"
                        )
                    }

                    if (trendInsights != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        WhyChartBox(explanation = trendInsights.activityExplanationPl)
                    }

                    if (periodActivities.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Ostatnie aktywności z Garmina",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        periodActivities.forEachIndexed { idx, act ->
                            val impactPl = when {
                                act.trainingLoad >= 75 -> "Mocniejszy bodziec — zadbaj o sen"
                                act.trainingLoad >= 40 -> "Solidny bodziec kondycyjny"
                                else -> "Lekki ruch regeneracyjny"
                            }
                            val distText = if (act.distanceMeters >= 100.0) {
                                " • ${String.format(Locale("pl", "PL"), "%.1f km", act.distanceMeters / 1000.0)}"
                            } else ""

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = if (idx == periodActivities.lastIndex) 0.dp else 8.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = act.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = act.date.format(activityDateFmt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${act.type} • ${act.durationMin} min$distText • śr. tętno ${act.avgHr} bpm",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = impactPl,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun MiniStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun WhyChartBox(explanation: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Lightbulb,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(18.dp)
                    .padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "Dlaczego ten wykres tak wygląda?",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
