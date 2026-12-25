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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.engine.StrengthAndMuscleEngine
import com.garnew.app.domain.model.MuscleGroup
import com.garnew.app.domain.model.StrengthSummaryResult
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.GarnewCardHeader
import com.garnew.app.ui.components.GarnewSectionHeader
import com.garnew.app.ui.components.GarnewTokens
import com.garnew.app.ui.components.MuscleRecoveryGrid
import com.garnew.app.ui.components.StatusPill
import com.garnew.app.ui.components.muscleGroupLabelRes
import com.garnew.app.ui.theme.GarnewThemeExtras
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class ExercisePreset(
    val key: String,
    val labelRes: Int,
    val muscle: MuscleGroup,
    val defaultWeightKg: Double
)

private val EXERCISE_PRESETS = listOf(
    ExercisePreset("bench_press", R.string.ex_bench_press, MuscleGroup.CHEST, 70.0),
    ExercisePreset("squat", R.string.ex_squat, MuscleGroup.QUADS, 90.0),
    ExercisePreset("deadlift", R.string.ex_deadlift, MuscleGroup.HAMSTRINGS_GLUTES, 100.0),
    ExercisePreset("pull_ups", R.string.ex_pull_ups, MuscleGroup.BACK, 75.0),
    ExercisePreset("barbell_row", R.string.ex_barbell_row, MuscleGroup.BACK, 65.0),
    ExercisePreset("overhead_press", R.string.ex_overhead_press, MuscleGroup.SHOULDERS, 42.5),
    ExercisePreset("push_ups", R.string.ex_push_ups, MuscleGroup.ARMS, 25.0),
    ExercisePreset("lunges", R.string.ex_lunges, MuscleGroup.QUADS, 30.0),
    ExercisePreset("plank", R.string.ex_plank, MuscleGroup.CORE, 15.0),
    ExercisePreset("calf_raise", R.string.ex_calf_raise, MuscleGroup.CALVES, 45.0)
)

/**
 * Bevel Strength Builder Lite Screen:
 * - Weekly Tonnage (kg) & week-over-week delta
 * - 8-Muscle Group Exponential Recovery Freshness Map (0–100%)
 * - Estimated 1RM (Epley) PRs per exercise
 * - Fast Set Logger dialog with presets + custom exercise support
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StrengthBuilderScreen(
    summary: StrengthSummaryResult?,
    onLogSet: (exerciseKey: String, exerciseName: String, muscleGroup: MuscleGroup, sets: Int, reps: Int, weightKg: Double, rpe: Int) -> Unit,
    onDeleteSet: (Long) -> Unit,
    onBack: () -> Unit
) {
    val sem = GarnewThemeExtras.semantic
    val locale = Locale.getDefault()
    val fmt = remember(locale) { DateTimeFormatter.ofPattern("d MMM", locale) }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.strength_title), fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.strength_add_set_title))
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (summary != null) {
                // 1. Weekly Volume (Tonnage) Hero Card
                item(key = "str_volume_hero") {
                    val deltaSign = if (summary.volumeDeltaPct >= 0) "+" else ""
                    val deltaTint = if (summary.volumeDeltaPct >= 0) sem.good else sem.caution
                    GarnewCard(cornerRadius = GarnewTokens.HeroRadius) {
                        GarnewCardHeader(
                            title = stringResource(R.string.strength_volume_7d_format, summary.totalVolume7dKg),
                            subtitle = stringResource(R.string.strength_sessions_7d_format, summary.sessions7d),
                            icon = Icons.Rounded.FitnessCenter,
                            trailing = {
                                if (summary.totalVolumePrev7dKg > 0.0) {
                                    StatusPill(
                                        text = "$deltaSign${summary.volumeDeltaPct}%",
                                        containerColor = deltaTint.copy(alpha = 0.16f),
                                        contentColor = deltaTint
                                    )
                                }
                            }
                        )
                    }
                }

                // 2. 8-Muscle Recovery Freshness Map
                item(key = "str_muscle_map") {
                    GarnewCard(cornerRadius = GarnewTokens.CardRadius) {
                        Text(
                            text = stringResource(R.string.strength_muscle_recovery_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        MuscleRecoveryGrid(recoveries = summary.muscleRecoveries)
                    }
                }

                // 3. Estimated 1RM & Progression PRs
                if (summary.topExercises.isNotEmpty()) {
                    item(key = "str_prs_header") {
                        GarnewSectionHeader(
                            title = stringResource(R.string.strength_prs_title),
                            icon = Icons.Rounded.EmojiEvents
                        )
                    }
                    items(summary.topExercises.take(8), key = { "pr_${it.exerciseKey}" }) { ex ->
                        GarnewCard(
                            cornerRadius = GarnewTokens.TileRadius,
                            contentPadding = GarnewTokens.CompactTilePadding
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ex.exerciseName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${stringResource(muscleGroupLabelRes(ex.muscleGroup))} · ${String.format(locale, "%.1f", ex.latestWeightKg)} kg × ${ex.latestReps}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = stringResource(R.string.strength_est_1rm_format, ex.bestEstimated1RmKg),
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                // 4. Recent Logged Sets
                if (summary.recentLogs.isNotEmpty()) {
                    item(key = "str_recent_header") {
                        GarnewSectionHeader(
                            title = stringResource(R.string.strength_recent_title),
                            badgeText = summary.recentLogs.size.toString()
                        )
                    }
                    items(summary.recentLogs, key = { "set_${it.id}" }) { log ->
                        GarnewCard(
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = log.exerciseName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${log.date.format(fmt)} · ${log.setsCount}×${log.reps} @ ${String.format(locale, "%.1f", log.weightKg)} kg · RPE ${log.rpe}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteSet(log.id) }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.cd_delete),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item {
                        GarnewCard {
                            Text(
                                text = stringResource(R.string.strength_empty_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showAddDialog) {
        AddStrengthSetDialog(
            onDismiss = { showAddDialog = false },
            onSave = { key, name, muscle, sets, reps, kg, rpe ->
                onLogSet(key, name, muscle, sets, reps, kg, rpe)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddStrengthSetDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, MuscleGroup, Int, Int, Double, Int) -> Unit
) {
    var selectedPresetIdx by remember { mutableIntStateOf(0) }
    val preset = EXERCISE_PRESETS[selectedPresetIdx]
    val presetLocalizedName = stringResource(preset.labelRes)

    var customName by remember(selectedPresetIdx) { mutableStateOf(presetLocalizedName) }
    var muscle by remember(selectedPresetIdx) { mutableStateOf(preset.muscle) }
    var setsText by remember { mutableStateOf("3") }
    var repsText by remember { mutableStateOf("8") }
    var weightText by remember(selectedPresetIdx) { mutableStateOf(preset.defaultWeightKg.toString()) }
    var rpe by remember { mutableIntStateOf(8) }

    val parsedWeight = weightText.replace(',', '.').toDoubleOrNull() ?: 0.0
    val parsedReps = repsText.toIntOrNull() ?: 0
    val est1Rm = StrengthAndMuscleEngine.estimate1RmEpley(parsedWeight, parsedReps)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.strength_add_set_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EXERCISE_PRESETS.take(6).forEachIndexed { idx, p ->
                        FilterChip(
                            selected = selectedPresetIdx == idx,
                            onClick = { selectedPresetIdx = idx },
                            label = { Text(stringResource(p.labelRes), maxLines = 1) },
                            shape = CircleShape
                        )
                    }
                }
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text(stringResource(R.string.strength_exercise_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = setsText,
                        onValueChange = { setsText = it.filter(Char::isDigit).take(2) },
                        label = { Text(stringResource(R.string.strength_sets_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = repsText,
                        onValueChange = { repsText = it.filter(Char::isDigit).take(3) },
                        label = { Text(stringResource(R.string.strength_reps_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text(stringResource(R.string.strength_weight_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }
                if (est1Rm > 0.0) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.strength_est_1rm_format, est1Rm),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val s = setsText.toIntOrNull()?.coerceIn(1, 20) ?: 3
                    val r = repsText.toIntOrNull()?.coerceIn(1, 100) ?: 8
                    val w = parsedWeight.coerceIn(0.0, 500.0)
                    if (customName.isNotBlank()) {
                        onSave(preset.key, customName.trim(), muscle, s, r, w, rpe)
                    }
                },
                shape = CircleShape
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
