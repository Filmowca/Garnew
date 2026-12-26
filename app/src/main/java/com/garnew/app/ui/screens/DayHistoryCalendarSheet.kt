package com.garnew.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.ui.components.GarnewDetailBottomSheet
import com.garnew.app.ui.components.privacyBlur
import com.garnew.app.ui.theme.GarnewThemeExtras
import com.garnew.app.ui.viewmodel.GarnewUiState
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Monthly Calendar History sheet: tap any date in any month to inspect that day's
 * full wellness & workout snapshot (Sleep, HRV, RHR, Body Battery, Steps, Water, Naps & Workouts).
 */
@Composable
fun DayHistoryCalendarSheet(
    state: GarnewUiState,
    onDismiss: () -> Unit
) {
    val sem = GarnewThemeExtras.semantic
    val locale = Locale.getDefault()
    val privacy = state.preferences.privacyModeEnabled
    val metricsByDate = remember(state.dailyMetrics) { state.dailyMetrics.associateBy { it.date } }
    val actsByDate = remember(state.activities) { state.activities.groupBy { it.date } }
    val waterByDate = remember(state.hydrationLogs) {
        state.hydrationLogs.groupBy { it.date }.mapValues { (_, list) -> list.sumOf { it.amountMl } }
    }
    val napsByDate = remember(state.napLogs) {
        state.napLogs.groupBy { it.date }.mapValues { (_, list) -> list.sumOf { it.durationMin } }
    }

    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val monthFmt = remember(locale) { DateTimeFormatter.ofPattern("LLLL yyyy", locale) }
    val dayFmt = remember(locale) { DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale) }

    GarnewDetailBottomSheet(
        title = stringResource(R.string.calendar_history_title),
        onDismiss = onDismiss
    ) {
        // Month switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
            }
            Text(
                text = currentMonth.format(monthFmt).replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            IconButton(
                onClick = { if (currentMonth < YearMonth.now()) currentMonth = currentMonth.plusMonths(1) },
                enabled = currentMonth < YearMonth.now()
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
            }
        }

        // Calendar grid (Monday-first)
        val firstDayOfMonth = currentMonth.atDay(1)
        val leadingEmpty = firstDayOfMonth.dayOfWeek.value - 1
        val daysInMonth = currentMonth.lengthOfMonth()
        val cells = List(leadingEmpty) { null } + (1..daysInMonth).map { currentMonth.atDay(it) }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            cells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (col in 0 until 7) {
                        val date = week.getOrNull(col)
                        if (date == null) {
                            Spacer(modifier = Modifier.weight(1f))
                        } else {
                            val isSelected = date == selectedDate
                            val hasMetric = metricsByDate.containsKey(date)
                            val hasWorkout = !actsByDate[date].isNullOrEmpty()
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else if (hasMetric) MaterialTheme.colorScheme.surfaceContainerHigh
                                        else MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                                    .clickable { selectedDate = date }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                hasWorkout && isSelected -> MaterialTheme.colorScheme.onPrimary
                                                hasWorkout -> sem.good
                                                hasMetric -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0f)
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Selected Day Snapshot
        val dayMetric = metricsByDate[selectedDate]
        val dayActs = actsByDate[selectedDate].orEmpty()
        val dayWater = waterByDate[selectedDate] ?: 0
        val dayNaps = napsByDate[selectedDate] ?: 0

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = selectedDate.format(dayFmt).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (dayMetric == null) {
                    Text(
                        text = stringResource(R.string.calendar_no_data),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val sleepStr = if (dayMetric.sleepDurationMin > 0) ReadinessEngine.formatDuration(dayMetric.sleepDurationMin) else "—"
                    val bbVal = dayMetric.bodyBatteryCurrent ?: dayMetric.bodyBatteryMorning
                    val bbStr = if (bbVal > 0) "BB: $bbVal (${dayMetric.bodyBatteryMin}–${dayMetric.bodyBatteryMax})" else "BB: —"
                    val hrvStr = if (dayMetric.hrv > 0.0) "${dayMetric.hrv.toInt()} ms" else "—"
                    val rhrStr = if (dayMetric.rhr > 0) "${dayMetric.rhr} bpm" else "—"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${stringResource(R.string.ring_sleep)}: $sleepStr",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = bbStr,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .privacyBlur(privacy),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "HRV $hrvStr · RHR $rhrStr",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${dayMetric.steps} ${stringResource(R.string.unit_steps)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (dayWater > 0 || dayNaps > 0) {
                        Text(
                            text = buildString {
                                if (dayWater > 0) append("💧 $dayWater ml")
                                if (dayWater > 0 && dayNaps > 0) append("  ·  ")
                                if (dayNaps > 0) append("😴 +${dayNaps}m")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (dayActs.isNotEmpty()) {
                        dayActs.forEach { act ->
                            Text(
                                text = "🏃 ${act.name} · ${act.durationMin} min (${act.avgHr} bpm)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = sem.good
                            )
                        }
                    }
                }
            }
        }
    }
}
