package com.garnew.app.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.model.EarlySymptomSignal
import com.garnew.app.domain.model.HabitCorrelation
import com.garnew.app.domain.model.SupplementTimeOfDay
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.ui.components.ExpressiveFilterChip
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.GarnewCardHeader
import com.garnew.app.ui.components.GarnewDetailBottomSheet
import com.garnew.app.ui.components.GarnewSectionHeader
import com.garnew.app.ui.components.GarnewTokens
import com.garnew.app.ui.components.MiniComparisonBar
import com.garnew.app.ui.components.StatusPill
import com.garnew.app.ui.components.WavyProgressBar
import com.garnew.app.ui.components.iconForTagKey
import com.garnew.app.ui.components.privacyBlur
import com.garnew.app.ui.theme.GarnewMotion
import com.garnew.app.ui.theme.GarnewThemeExtras
import com.garnew.app.ui.theme.expressiveEntrance
import com.garnew.app.ui.viewmodel.GarnewUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Material 3 Expressive "Journal" Screen organized into 2 crystal-clear sections:
 * - Section 1: Daily Log (Symmetric 7-Day Strip + Check-in Card with selected date context + 1-tap Supplements)
 * - Section 2: What Works For You (Early Symptom Signals + Ranked Habit Correlations + Pending Wavy Progress)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalScreen(
    state: GarnewUiState,
    onSaveCheckInForDate: (date: LocalDate, habits: List<String>, symptoms: List<String>, note: String, isSickDay: Boolean) -> Unit,
    onAddCustomTag: (label: String, category: TagCategory) -> Unit,
    onToggleSupplement: (String) -> Unit = {},
    onAddSupplement: (name: String, dosage: String, timeOfDay: SupplementTimeOfDay) -> Unit = { _, _, _ -> },
    onAddCaffeine: (Int, String) -> Unit = { _, _ -> },
    onTogglePeriodToday: () -> Unit = {},
    onDialogOpenChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val view = LocalView.current
    val locale = Locale.getDefault()
    val today = LocalDate.now()
    val last7Days = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }
    val entriesByDate = remember(state.journalEntries) { state.journalEntries.associateBy { it.date } }
    val dateFmt = remember(locale) { DateTimeFormatter.ofPattern("EEE, d MMM", locale) }

    var selectedDate by remember { mutableStateOf(today) }
    val activeEntry = entriesByDate[selectedDate]

    val habitTags = remember(state.customTags) {
        state.customTags.filter { it.category == TagCategory.HABIT && !it.isHidden }
    }
    val symptomTags = remember(state.customTags) {
        state.customTags.filter { it.category == TagCategory.SYMPTOM && !it.isHidden }
    }

    var selectedHabitKeys by remember { mutableStateOf(emptySet<String>()) }
    var selectedSymptomKeys by remember { mutableStateOf(emptySet<String>()) }
    var note by remember { mutableStateOf("") }
    var showNoteField by remember { mutableStateOf(false) }
    var showAddTagDialog by remember { mutableStateOf(false) }
    var showAddSuppDialog by remember { mutableStateOf(false) }
    var inspectedCorrelation by remember { mutableStateOf<HabitCorrelation?>(null) }
    var inspectedSignal by remember { mutableStateOf<EarlySymptomSignal?>(null) }

    LaunchedEffect(selectedDate, activeEntry?.updatedAtEpochMs) {
        selectedHabitKeys = activeEntry?.habits.orEmpty().map(CanonicalTags::canonicalize).toSet()
        selectedSymptomKeys = activeEntry?.symptoms.orEmpty().map(CanonicalTags::canonicalize).toSet()
        note = activeEntry?.note.orEmpty()
        showNoteField = note.isNotBlank()
    }

    LaunchedEffect(showAddTagDialog, showAddSuppDialog, inspectedCorrelation, inspectedSignal) {
        onDialogOpenChange(
            showAddTagDialog || showAddSuppDialog || inspectedCorrelation != null || inspectedSignal != null
        )
    }

    val totalSelectedCount = selectedHabitKeys.size + selectedSymptomKeys.size
    val selectedDateLabel = if (selectedDate == today) {
        stringResource(R.string.journal_selected_today)
    } else {
        selectedDate.format(dateFmt).replaceFirstChar { it.uppercase() }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // =====================================================================
        // SECTION 1: DAILY LOG (7-DAY STRIP + CHECK-IN + SUPPLEMENTS)
        // =====================================================================
        item(key = "section_journal_today") {
            GarnewSectionHeader(
                title = stringResource(R.string.section_journal_today),
                icon = Icons.Rounded.EditNote,
                badgeText = selectedDateLabel,
                modifier = Modifier.expressiveEntrance(0)
            )
        }

        // 1. Symmetric 7-day calendar strip (weight(1f) per day -> balanced across every phone width)
        item(key = "journal_7day_strip") {
            GarnewCard(
                entranceIndex = 0,
                cornerRadius = GarnewTokens.TileRadius,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    last7Days.forEach { date ->
                        val isSelected = date == selectedDate
                        val hasEntry = entriesByDate[date]?.let {
                            it.habits.isNotEmpty() || it.symptoms.isNotEmpty() || it.note.isNotBlank()
                        } == true
                        val bg by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            animationSpec = GarnewMotion.effects(),
                            label = "day_bg"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            animationSpec = GarnewMotion.effects(),
                            label = "day_fg"
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(bg)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    selectedDate = date
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).take(2).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = fg.copy(alpha = 0.78f),
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = fg,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            hasEntry && isSelected -> MaterialTheme.colorScheme.onPrimary
                                            hasEntry -> sem.good
                                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                        }
                                    )
                            )
                        }
                    }
                }
            }
        }

        // 2. Uncramped Check-in Card (Habits + Symptoms + Clean Utility Chips + Save CTA)
        item(key = "journal_checkin_card") {
            GarnewCard(
                entranceIndex = 1,
                cornerRadius = GarnewTokens.CardRadius
            ) {
                GarnewCardHeader(
                    title = stringResource(R.string.journal_checkin_title),
                    subtitle = selectedDateLabel,
                    icon = Icons.Rounded.EditNote,
                    trailing = {
                        if (totalSelectedCount > 0) {
                            StatusPill(
                                text = stringResource(R.string.journal_tags_selected_format, totalSelectedCount),
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.tag_category_habit),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    habitTags.forEach { tag ->
                        val key = if (tag.isDefault) tag.id else tag.label
                        val selected = key in selectedHabitKeys
                        ExpressiveFilterChip(
                            label = tag.label,
                            icon = iconForTagKey(key),
                            selected = selected,
                            onClick = {
                                selectedHabitKeys = if (selected) selectedHabitKeys - key else selectedHabitKeys + key
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f))
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.tag_category_symptom),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Spacer(modifier = Modifier.height(8.dp))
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
                                selectedSymptomKeys = if (selected) selectedSymptomKeys - key else selectedSymptomKeys + key
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = showNoteField,
                        onClick = { showNoteField = !showNoteField },
                        leadingIcon = {
                            Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(stringResource(R.string.journal_add_note_chip)) },
                        shape = CircleShape
                    )
                    FilterChip(
                        selected = false,
                        onClick = { showAddTagDialog = true },
                        leadingIcon = {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(stringResource(R.string.journal_btn_custom)) },
                        shape = CircleShape
                    )
                }

                AnimatedVisibility(visible = showNoteField) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text(stringResource(R.string.journal_note_label)) },
                            placeholder = { Text(stringResource(R.string.journal_note_placeholder)) },
                            shape = RoundedCornerShape(18.dp),
                            maxLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .privacyBlur(state.preferences.privacyModeEnabled)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        val isSick = (selectedDate == today && state.preferences.isRecoveryModeActive) ||
                            selectedSymptomKeys.any(CanonicalTags::looksLikeInfection)
                        onSaveCheckInForDate(
                            selectedDate,
                            selectedHabitKeys.toList(),
                            selectedSymptomKeys.toList(),
                            note,
                            isSick
                        )
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.save))
                }
            }
        }

        // 3. Supplements 1-Tap Check-Off Card
        if (state.supplements.isNotEmpty() || state.preferences.cycleTrackingEnabled) {
            item(key = "journal_supplements") {
                GarnewCard(
                    entranceIndex = 2,
                    cornerRadius = GarnewTokens.CardRadius
                ) {
                    GarnewCardHeader(
                        title = stringResource(R.string.supplements_title),
                        icon = Icons.Rounded.Medication,
                        trailing = {
                            FilledTonalButton(
                                onClick = { showAddSuppDialog = true },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.add))
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.supplements.forEach { supp ->
                            val taken = supp.id in state.todayTakenSupplementIds
                            val label = if (supp.dosage.isNotBlank()) "${supp.name} (${supp.dosage})" else supp.name
                            ExpressiveFilterChip(
                                label = label,
                                icon = iconForTagKey(CanonicalTags.HABIT_MAGNESIUM),
                                selected = taken,
                                onClick = { onToggleSupplement(supp.id) }
                            )
                        }
                        if (state.preferences.cycleTrackingEnabled) {
                            ExpressiveFilterChip(
                                label = stringResource(R.string.cycle_log_period_btn),
                                icon = iconForTagKey(CanonicalTags.SYM_SORE_THROAT),
                                selected = state.isTodayPeriodLogged,
                                selectedContainer = sem.alertContainer,
                                selectedContent = sem.onAlertContainer,
                                onClick = onTogglePeriodToday
                            )
                        }
                    }
                }
            }
        }

        // =====================================================================
        // SECTION 2: WHAT WORKS FOR YOU (CORRELATIONS & EARLY SIGNALS)
        // =====================================================================
        item(key = "section_what_works_header") {
            GarnewSectionHeader(
                title = stringResource(R.string.journal_what_works_title),
                icon = Icons.Rounded.AutoAwesome,
                badgeText = if (state.habitAnalysis.correlations.isNotEmpty()) {
                    stringResource(R.string.journal_correlations_count_format, state.habitAnalysis.correlations.size)
                } else null,
                modifier = Modifier.expressiveEntrance(3)
            )
        }

        if (state.habitAnalysis.earlySymptomSignals.isNotEmpty()) {
            item(key = "journal_early_signals") {
                GarnewCard(
                    entranceIndex = 3,
                    containerColor = sem.cautionContainer.copy(alpha = 0.65f),
                    borderColor = sem.caution.copy(alpha = 0.3f),
                    cornerRadius = GarnewTokens.TileRadius,
                    contentPadding = GarnewTokens.CompactTilePadding
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = sem.onCautionContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.journal_early_signals_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = sem.onCautionContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.habitAnalysis.earlySymptomSignals.forEach { signal ->
                            Surface(
                                onClick = { inspectedSignal = signal },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = iconForTagKey(signal.symptomKey),
                                        contentDescription = null,
                                        tint = sem.caution,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${signal.symptomLabel} • HRV ${signal.hrvChangeDayBeforePct.roundToInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.habitAnalysis.correlations.isNotEmpty()) {
            items(
                count = state.habitAnalysis.correlations.size,
                key = { idx -> "corr_${state.habitAnalysis.correlations[idx].tagKey}" }
            ) { idx ->
                val corr = state.habitAnalysis.correlations[idx]
                val accent = if (corr.isPositive) sem.good else sem.alert
                val pillBg = if (corr.isPositive) sem.goodContainer else sem.alertContainer
                val pillFg = if (corr.isPositive) sem.onGoodContainer else sem.onAlertContainer

                GarnewCard(
                    entranceIndex = (idx + 4).coerceAtMost(8),
                    cornerRadius = GarnewTokens.TileRadius,
                    contentPadding = GarnewTokens.CompactTilePadding,
                    onClick = { inspectedCorrelation = corr }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = pillBg,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = iconForTagKey(corr.tagKey),
                                        contentDescription = null,
                                        tint = pillFg,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = corr.tagLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusPill(
                            text = corr.primaryImpactLabel,
                            containerColor = pillBg,
                            contentColor = accent
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    MiniComparisonBar(
                        deltaPercent = corr.readinessDeltaPct,
                        isPositive = corr.isPositive
                    )
                }
            }
        }

        if (state.habitAnalysis.pendingHabits.isNotEmpty()) {
            item(key = "journal_pending_habits") {
                GarnewCard(
                    entranceIndex = 6,
                    cornerRadius = GarnewTokens.CardRadius
                ) {
                    Text(
                        text = stringResource(R.string.journal_pending_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    state.habitAnalysis.pendingHabits.forEachIndexed { idx, pending ->
                        val frac = (pending.daysLogged.toFloat() / pending.requiredDays.toFloat()).coerceIn(0f, 1f)
                        Column(modifier = Modifier.fillMaxWidth()) {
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
                                        imageVector = iconForTagKey(pending.tagKey),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = pending.tagLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = stringResource(
                                        R.string.pending_short_format,
                                        pending.daysLogged,
                                        pending.requiredDays
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            WavyProgressBar(
                                progress = frac,
                                activeColor = MaterialTheme.colorScheme.primary,
                                height = 12.dp,
                                amplitudeDp = 2.5.dp
                            )
                        }
                        if (idx != state.habitAnalysis.pendingHabits.lastIndex) {
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    // BottomSheet: Correlation Breakdown (HRV, RHR, Deep Sleep)
    inspectedCorrelation?.let { corr ->
        GarnewDetailBottomSheet(
            title = corr.tagLabel,
            onDismiss = { inspectedCorrelation = null }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BreakdownTile(
                    label = stringResource(R.string.corr_detail_hrv),
                    value = "${if (corr.hrvDeltaPct >= 0) "+" else ""}${corr.hrvDeltaPct.roundToInt()}%",
                    modifier = Modifier.weight(1f)
                )
                BreakdownTile(
                    label = stringResource(R.string.corr_detail_rhr),
                    value = "${if (corr.rhrDeltaBpm >= 0) "+" else ""}${String.format(locale, "%.1f", corr.rhrDeltaBpm)}",
                    modifier = Modifier.weight(1f)
                )
                BreakdownTile(
                    label = stringResource(R.string.corr_detail_deep),
                    value = "${if (corr.deepSleepDeltaMin >= 0) "+" else ""}${corr.deepSleepDeltaMin.roundToInt()}m",
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = corr.summary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.journal_sample_format, corr.daysWithTag, corr.daysWithoutTag),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // BottomSheet: Early Symptom Signal
    inspectedSignal?.let { signal ->
        GarnewDetailBottomSheet(
            title = stringResource(R.string.journal_early_before_format, signal.symptomLabel),
            onDismiss = { inspectedSignal = null }
        ) {
            Text(
                text = signal.observation,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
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

    if (showAddSuppDialog) {
        var sName by remember { mutableStateOf("") }
        var sDosage by remember { mutableStateOf("") }
        var sTime by remember { mutableStateOf(SupplementTimeOfDay.EVENING) }
        AlertDialog(
            onDismissRequest = { showAddSuppDialog = false },
            title = { Text(stringResource(R.string.supplement_add_btn)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sName,
                        onValueChange = { sName = it },
                        label = { Text(stringResource(R.string.supplement_name_label)) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = sDosage,
                        onValueChange = { sDosage = it },
                        label = { Text(stringResource(R.string.supplement_dosage_label)) },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            SupplementTimeOfDay.MORNING to R.string.supp_time_morning,
                            SupplementTimeOfDay.NOON to R.string.supp_time_noon,
                            SupplementTimeOfDay.EVENING to R.string.supp_time_evening
                        ).forEach { (tod, res) ->
                            FilterChip(
                                selected = sTime == tod,
                                onClick = { sTime = tod },
                                label = { Text(stringResource(res)) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (sName.isNotBlank()) {
                            onAddSupplement(sName.trim(), sDosage.trim(), sTime)
                            showAddSuppDialog = false
                        }
                    },
                    enabled = sName.isNotBlank()
                ) { Text(stringResource(R.string.add)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddSuppDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun BreakdownTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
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
