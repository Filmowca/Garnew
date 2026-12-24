package com.garnew.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.ui.components.DetailsPill
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.GarnewDetailBottomSheet
import com.garnew.app.ui.components.InteractiveSleepStagesChart
import com.garnew.app.ui.components.InteractiveStressBatteryAreaChart
import com.garnew.app.ui.components.InteractiveTrendLineChart
import com.garnew.app.ui.components.StatusPill
import com.garnew.app.ui.components.iconForActivityType
import com.garnew.app.ui.theme.ExpressiveConnectedSegmentedPill
import com.garnew.app.ui.theme.GarnewThemeExtras
import com.garnew.app.ui.theme.expressiveEntrance
import com.garnew.app.ui.viewmodel.GarnewUiState
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Material 3 Expressive "Trends" Screen (Bento Charts + Touch Scrubbing + BottomSheet Details):
 * - Floating spring-sliding `7D | 30D` pill switcher
 * - Interactive touch-scrubbable charts with CLOCK_TICK haptics
 * - Max 1 micro-caption (3–6 words) per chart; full explanation opens in ModalBottomSheet on tap
 */
@Composable
fun TrendsScreen(
    state: GarnewUiState,
    onSelectPeriodDays: (Int) -> Unit,
    onDialogOpenChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val locale = Locale.getDefault()
    val metrics = state.trendMetrics
    val baseline = state.baseline
    val readiness = state.readiness
    val trendInsights = state.trendInsights
    val shortDateFmt = DateTimeFormatter.ofPattern("dd.MM")
    val activityDateFmt = DateTimeFormatter.ofPattern("d MMM", locale)

    var detailSheetContent by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun openDetail(title: String, body: String) {
        detailSheetContent = title to body
        onDialogOpenChange(true)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Floating spring-sliding 7D | 30D pill switcher
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .expressiveEntrance(0),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.trends_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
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

        // 1. SLEEP BENTO CARD (Touch-scrubbable Sleep Stages + 1 micro-caption + ? Details)
        if (metrics.isNotEmpty() && readiness != null) {
            item {
                val lastNight = metrics.last()
                val title = stringResource(R.string.trends_sleep_title)
                GarnewCard(
                    entranceIndex = 1,
                    cornerRadius = 28.dp,
                    onClick = { trendInsights?.let { openDetail(title, it.sleepExplanation) } }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = sem.sleepAccent)
                            Text(
                                text = ReadinessEngine.formatDuration(lastNight.sleepDurationMin),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (trendInsights != null) {
                            DetailsPill(onClick = { openDetail(title, trendInsights.sleepExplanation) })
                        }
                    }

                    if (trendInsights != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = trendInsights.sleepShortCaption,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    InteractiveSleepStagesChart(
                        metrics = metrics,
                        goalMinutes = readiness.sleepDebt.goalMinutes
                    )
                }
            }
        }

        // 2. HEART & RECOVERY (HRV + RHR Interactive Bézier Curves over Personal 30d Norm Band)
        if (metrics.size >= 2 && baseline != null) {
            item {
                val dateLabels = metrics.map { it.date.format(shortDateFmt) }
                val title = stringResource(R.string.trends_heart_title)
                GarnewCard(
                    entranceIndex = 2,
                    cornerRadius = 28.dp,
                    onClick = { trendInsights?.let { openDetail(title, it.heartExplanation) } }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = sem.alert)
                            Text(
                                text = "HRV ${metrics.last().hrv.roundToInt()} • RHR ${metrics.last().rhr}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (trendInsights != null) {
                            DetailsPill(onClick = { openDetail(title, trendInsights.heartExplanation) })
                        }
                    }

                    if (trendInsights != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = trendInsights.heartShortCaption,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    InteractiveTrendLineChart(
                        values = metrics.map { it.hrv },
                        dates = dateLabels,
                        lineColor = sem.good,
                        bandLow = baseline.hrv.normalLow,
                        bandHigh = baseline.hrv.normalHigh,
                        unit = stringResource(R.string.unit_ms)
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )

                    InteractiveTrendLineChart(
                        values = metrics.map { it.rhr.toDouble() },
                        dates = dateLabels,
                        lineColor = sem.alert,
                        bandLow = baseline.rhr.normalLow,
                        bandHigh = baseline.rhr.normalHigh,
                        unit = stringResource(R.string.unit_bpm)
                    )
                }
            }
        }

        // 3. STRESS & BODY BATTERY (Interactive Gradient Area Chart)
        if (metrics.size >= 2) {
            item {
                val title = stringResource(R.string.trends_stress_bb_title)
                GarnewCard(
                    entranceIndex = 3,
                    cornerRadius = 28.dp,
                    onClick = { trendInsights?.let { openDetail(title, it.stressExplanation) } }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = sem.good)
                            Text(
                                text = "BB ${metrics.last().bodyBatteryMorning} • ${metrics.last().avgStress} ${stringResource(R.string.unit_pts)}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (trendInsights != null) {
                            DetailsPill(onClick = { openDetail(title, trendInsights.stressExplanation) })
                        }
                    }

                    if (trendInsights != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = trendInsights.stressShortCaption,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    InteractiveStressBatteryAreaChart(metrics = metrics)
                }
            }
        }

        // 4. ACTIVITIES & STEPS (Compact visual list: sport icon + duration/distance pill + load dot)
        if (metrics.isNotEmpty()) {
            item {
                val avgSteps = metrics.map { it.steps }.average().roundToInt()
                val periodStart = metrics.first().date
                val periodActivities = state.activities.filter { !it.date.isBefore(periodStart) }.take(6)
                val title = stringResource(R.string.trends_activities_title)

                GarnewCard(
                    entranceIndex = 4,
                    cornerRadius = 28.dp,
                    onClick = { trendInsights?.let { openDetail(title, it.activityExplanation) } }
                ) {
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
                                imageVector = Icons.AutoMirrored.Rounded.DirectionsRun,
                                contentDescription = null,
                                tint = sem.movementAccent
                            )
                            Text(
                                text = stringResource(R.string.trends_steps_avg_badge, avgSteps),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (trendInsights != null) {
                            DetailsPill(onClick = { openDetail(title, trendInsights.activityExplanation) })
                        }
                    }

                    if (trendInsights != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = trendInsights.activityShortCaption,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (periodActivities.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        periodActivities.forEachIndexed { idx, act ->
                            val (loadLabel, loadColor, loadBg) = when {
                                act.trainingLoad >= 75 -> Triple(stringResource(R.string.load_high), sem.alert, sem.alertContainer)
                                act.trainingLoad >= 40 -> Triple(stringResource(R.string.load_medium), sem.caution, sem.cautionContainer)
                                else -> Triple(stringResource(R.string.load_light), sem.good, sem.goodContainer)
                            }
                            val distPart = if (act.distanceMeters >= 100.0) {
                                " · ${String.format(locale, "%.1f km", act.distanceMeters / 1000.0)}"
                            } else ""

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = if (idx == periodActivities.lastIndex) 0.dp else 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = iconForActivityType(act.type),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = act.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${act.date.format(activityDateFmt)} · ${act.durationMin} min$distPart",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(loadBg)
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(loadColor)
                                        )
                                        Text(
                                            text = loadLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = loadColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }

    // Progressive Disclosure BottomSheet for Trends detailed explanation
    detailSheetContent?.let { (title, body) ->
        GarnewDetailBottomSheet(
            title = title,
            onDismiss = {
                detailSheetContent = null
                onDialogOpenChange(false)
            }
        ) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
