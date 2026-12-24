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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.StatusPill
import com.garnew.app.ui.theme.GarnewThemeExtras
import com.garnew.app.ui.viewmodel.GarnewUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalScreen(
    state: GarnewUiState,
    onSaveCheckIn: (habits: List<String>, symptoms: List<String>, note: String, isSickDay: Boolean) -> Unit,
    onAddCustomTag: (label: String, category: TagCategory) -> Unit,
    onDialogOpenChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic

    val habitTags = remember(state.customTags) {
        state.customTags.filter { it.category == TagCategory.HABIT && !it.isHidden }
    }
    val symptomTags = remember(state.customTags) {
        state.customTags.filter { it.category == TagCategory.SYMPTOM && !it.isHidden }
    }

    var selectedHabitKeys by remember {
        mutableStateOf(state.todayJournal?.habits.orEmpty().map(CanonicalTags::canonicalize).toSet())
    }
    var selectedSymptomKeys by remember {
        mutableStateOf(state.todayJournal?.symptoms.orEmpty().map(CanonicalTags::canonicalize).toSet())
    }
    var note by remember { mutableStateOf(state.todayJournal?.note.orEmpty()) }
    var showAddTagDialog by remember { mutableStateOf(false) }

    LaunchedEffect(showAddTagDialog) {
        onDialogOpenChange(showAddTagDialog)
    }

    LaunchedEffect(state.todayJournal?.updatedAtEpochMs) {
        state.todayJournal?.let { j ->
            selectedHabitKeys = j.habits.map(CanonicalTags::canonicalize).toSet()
            selectedSymptomKeys = j.symptoms.map(CanonicalTags::canonicalize).toSet()
            note = j.note
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GarnewCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.journal_checkin_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.journal_checkin_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { showAddTagDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.journal_btn_custom))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.tag_category_habit),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    habitTags.forEach { tag ->
                        val key = if (tag.isDefault) tag.id else tag.label
                        val isSelected = key in selectedHabitKeys
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedHabitKeys = if (isSelected) selectedHabitKeys - key else selectedHabitKeys + key
                            },
                            leadingIcon = if (isSelected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            label = { Text(tag.label) },
                            shape = CircleShape
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.tag_category_symptom),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    symptomTags.forEach { tag ->
                        val key = if (tag.isDefault) tag.id else tag.label
                        val isSelected = key in selectedSymptomKeys
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedSymptomKeys = if (isSelected) selectedSymptomKeys - key else selectedSymptomKeys + key
                            },
                            leadingIcon = if (isSelected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            label = { Text(tag.label) },
                            shape = CircleShape
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.journal_note_label)) },
                    placeholder = { Text(stringResource(R.string.journal_note_placeholder)) },
                    shape = RoundedCornerShape(16.dp),
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        val isSick = state.preferences.isRecoveryModeActive ||
                            selectedSymptomKeys.any(CanonicalTags::looksLikeInfection)
                        onSaveCheckIn(
                            selectedHabitKeys.toList(),
                            selectedSymptomKeys.toList(),
                            note,
                            isSick
                        )
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.journal_btn_save))
                }
            }
        }

        if (state.habitAnalysis.earlySymptomSignals.isNotEmpty()) {
            item {
                GarnewCard(containerColor = sem.cautionContainer.copy(alpha = 0.72f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = sem.onCautionContainer
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.journal_early_signals_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = sem.onCautionContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    state.habitAnalysis.earlySymptomSignals.forEach { signal ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = stringResource(R.string.journal_early_before_format, signal.symptomLabel),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = signal.observation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoGraph,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.journal_what_works_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        if (state.habitAnalysis.correlations.isEmpty()) {
            item {
                GarnewCard {
                    Text(
                        text = stringResource(R.string.journal_collecting_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.journal_collecting_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.habitAnalysis.correlations.size) { idx ->
                val corr = state.habitAnalysis.correlations[idx]
                val cardBg = if (corr.isPositive) sem.goodContainer.copy(alpha = 0.55f) else sem.alertContainer.copy(alpha = 0.55f)
                val accent = if (corr.isPositive) sem.good else sem.alert
                val pillBg = if (corr.isPositive) sem.goodContainer else sem.alertContainer
                val pillFg = if (corr.isPositive) sem.onGoodContainer else sem.onAlertContainer

                GarnewCard(containerColor = cardBg, cornerRadius = 20.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (corr.isPositive) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                                contentDescription = null,
                                tint = accent
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = corr.tagLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(
                                        R.string.journal_sample_format,
                                        corr.daysWithTag,
                                        corr.daysWithoutTag
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        StatusPill(
                            text = if (corr.isPositive) {
                                stringResource(R.string.journal_helps)
                            } else {
                                stringResource(R.string.journal_strains)
                            },
                            containerColor = pillBg,
                            contentColor = pillFg
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(
                            text = corr.primaryImpactLabel,
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            contentColor = accent
                        )
                        StatusPill(
                            text = corr.secondaryImpactLabel,
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = corr.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (state.habitAnalysis.pendingHabits.isNotEmpty()) {
            item {
                GarnewCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.HourglassBottom,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.journal_pending_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    state.habitAnalysis.pendingHabits.forEach { pending ->
                        val frac = (pending.daysLogged.toFloat() / pending.requiredDays.toFloat()).coerceIn(0f, 1f)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = pending.tagLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(
                                        R.string.journal_pending_progress_format,
                                        pending.daysLogged,
                                        pending.requiredDays
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showAddTagDialog) {
        AddCustomTagDialog(
            onDismiss = { showAddTagDialog = false },
            onConfirm = { label, category ->
                onAddCustomTag(label, category)
                showAddTagDialog = false
            }
        )
    }
}

@Composable
fun AddCustomTagDialog(
    onDismiss: () -> Unit,
    onConfirm: (label: String, category: TagCategory) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(TagCategory.HABIT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_new_tag_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(stringResource(R.string.dialog_new_tag_label)) },
                    placeholder = { Text(stringResource(R.string.dialog_new_tag_placeholder)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedCategory == TagCategory.HABIT,
                        onClick = { selectedCategory = TagCategory.HABIT },
                        label = { Text(stringResource(R.string.dialog_tag_habit)) },
                        shape = CircleShape
                    )
                    FilterChip(
                        selected = selectedCategory == TagCategory.SYMPTOM,
                        onClick = { selectedCategory = TagCategory.SYMPTOM },
                        label = { Text(stringResource(R.string.dialog_tag_symptom)) },
                        shape = CircleShape
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(label, selectedCategory) },
                enabled = label.trim().length >= 2,
                shape = CircleShape
            ) {
                Text(stringResource(R.string.add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
