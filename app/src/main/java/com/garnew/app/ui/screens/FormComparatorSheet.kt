package com.garnew.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.FormComparisonResult
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.theme.GarnewThemeExtras
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormComparatorSheet(
    activities: List<ActivityRecord>,
    resolveText: (String) -> String,
    compareFn: (ActivityRecord, ActivityRecord) -> FormComparisonResult,
    defaultPair: Pair<ActivityRecord, ActivityRecord>?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val comparable = remember(activities) {
        activities.filter { it.distanceMeters >= 500.0 && it.avgHr > 60 }.sortedBy { it.date }
    }
    var earlierId by remember(defaultPair) { mutableStateOf(defaultPair?.first?.id ?: comparable.firstOrNull()?.id) }
    var recentId by remember(defaultPair) { mutableStateOf(defaultPair?.second?.id ?: comparable.lastOrNull()?.id) }

    val earlier = comparable.firstOrNull { it.id == earlierId }
    val recent = comparable.firstOrNull { it.id == recentId }
    val comparison = if (earlier != null && recent != null && earlier.id != recent.id) {
        compareFn(earlier, recent)
    } else null

    val semantic = GarnewThemeExtras.semantic
    val fmt = remember { DateTimeFormatter.ofPattern("d MMM") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.comparator_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )

            if (comparable.size < 2) {
                Text(
                    text = stringResource(R.string.comparator_need_two),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = stringResource(R.string.comparator_earlier),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(comparable, key = { "e_${it.id}" }) { act ->
                        FilterChip(
                            selected = act.id == earlierId,
                            onClick = { earlierId = act.id },
                            label = {
                                Text("${act.date.format(fmt)} • ${String.format(Locale.US, "%.1f km", act.distanceKm)}")
                            }
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.comparator_recent),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(comparable.reversed(), key = { "r_${it.id}" }) { act ->
                        FilterChip(
                            selected = act.id == recentId,
                            onClick = { recentId = act.id },
                            label = {
                                Text("${act.date.format(fmt)} • ${String.format(Locale.US, "%.1f km", act.distanceKm)}")
                            }
                        )
                    }
                }

                comparison?.let { cmp ->
                    val effPositive = cmp.aerobicEfficiencyDeltaPct >= 0.0
                    val verdictColor = when (cmp.verdictKey) {
                        "BETTER" -> semantic.good
                        "HEAVIER" -> semantic.alert
                        else -> semantic.caution
                    }
                    val verdictText = when (cmp.verdictKey) {
                        "BETTER" -> stringResource(R.string.comparator_verdict_better)
                        "HEAVIER" -> stringResource(R.string.comparator_verdict_heavier)
                        else -> stringResource(R.string.comparator_verdict_steady)
                    }

                    GarnewCard(containerColor = verdictColor.copy(alpha = 0.12f)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.comparator_efficiency),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${if (effPositive) "+" else ""}${String.format(Locale.US, "%.1f", cmp.aerobicEfficiencyDeltaPct)}%",
                                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = verdictColor
                            )
                            Surface(shape = CircleShape, color = verdictColor.copy(alpha = 0.18f)) {
                                Text(
                                    text = verdictText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = verdictColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val paceSign = if (cmp.paceDeltaSecPerKm <= 0) "-" else "+"
                        val paceAbs = abs(cmp.paceDeltaSecPerKm)
                        ComparatorMetricTile(
                            label = stringResource(R.string.comparator_pace),
                            value = "$paceSign${paceAbs}s/km",
                            positive = cmp.paceDeltaSecPerKm <= 0,
                            modifier = Modifier.weight(1f)
                        )
                        val hrSign = if (cmp.hrDeltaBpm > 0) "+" else ""
                        ComparatorMetricTile(
                            label = stringResource(R.string.comparator_hr),
                            value = "$hrSign${cmp.hrDeltaBpm} bpm",
                            positive = cmp.hrDeltaBpm <= 0,
                            modifier = Modifier.weight(1f)
                        )
                        val distSign = if (cmp.distanceDeltaKm > 0) "+" else ""
                        ComparatorMetricTile(
                            label = stringResource(R.string.comparator_distance),
                            value = "$distSign${String.format(Locale.US, "%.1f km", cmp.distanceDeltaKm)}",
                            positive = cmp.distanceDeltaKm >= 0,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ComparatorMetricTile(
    label: String,
    value: String,
    positive: Boolean,
    modifier: Modifier = Modifier
) {
    val semantic = GarnewThemeExtras.semantic
    val tint = if (positive) semantic.good else semantic.caution
    GarnewCard(modifier = modifier, cornerRadius = 20.dp) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.ExtraBold,
            color = tint
        )
    }
}
