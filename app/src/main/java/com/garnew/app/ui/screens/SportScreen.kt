package com.garnew.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilledTonalButton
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
import com.garnew.app.domain.engine.TrainingLoadEngine
import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.FormComparisonResult
import com.garnew.app.domain.model.GearStatus
import com.garnew.app.domain.model.LoadFocusHint
import com.garnew.app.domain.model.MetricOrigin
import com.garnew.app.domain.model.RecurringPainWarning
import com.garnew.app.domain.model.StrengthSummaryResult
import com.garnew.app.domain.model.TrainingLoadResult
import com.garnew.app.domain.model.TrainingStatus
import com.garnew.app.ui.components.ActivityHeatmapCalendar
import com.garnew.app.ui.components.AcwrSemicircleGauge
import com.garnew.app.ui.components.DataOriginBadge
import com.garnew.app.ui.components.DetailsPill
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.GarnewCardHeader
import com.garnew.app.ui.components.GarnewDetailBottomSheet
import com.garnew.app.ui.components.GarnewSectionHeader
import com.garnew.app.ui.components.GarnewTokens
import com.garnew.app.ui.components.LoadFocusBars
import com.garnew.app.ui.components.MiniGpsRouteThumbnail
import com.garnew.app.ui.components.StatusPill
import com.garnew.app.ui.components.WavyProgressBar
import com.garnew.app.ui.components.iconForActivityType
import com.garnew.app.ui.components.muscleGroupLabelRes
import com.garnew.app.ui.components.privacyBlur
import com.garnew.app.ui.theme.GarnewThemeExtras
import com.garnew.app.ui.theme.expressiveEntrance
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Material 3 Expressive "Sport" Hub organized into 3 logical cognitive sections:
 * - Immediate Warnings (if Hidden Fatigue or Recurring Pain detected)
 * - Section 1: Training Readiness (ACWR Semicircle Gauge + Recovery Countdown + VO2 Max & Predictions)
 * - Section 2: Consistency & Gear (12-Week Activity Heatmap + Gear Wear Tracker)
 * - Section 3: Recent Workouts (Compare & .FIT/.GPX Import toolbar + rich GPS workout list)
 */
@Composable
fun SportScreen(
    trainingLoad: TrainingLoadResult?,
    activities: List<ActivityRecord>,
    gearStatuses: List<GearStatus>,
    strengthSummary: StrengthSummaryResult? = null,
    recurringPainWarnings: List<RecurringPainWarning> = emptyList(),
    privacyModeEnabled: Boolean,
    resolveText: (String) -> String,
    compareActivities: (ActivityRecord, ActivityRecord) -> FormComparisonResult,
    defaultComparisonPair: Pair<ActivityRecord, ActivityRecord>?,
    onOpenActivity: (String) -> Unit,
    onImportActivityFile: (Uri) -> Unit,
    onOpenGearTracker: () -> Unit,
    onOpenStrengthBuilder: () -> Unit = {}
) {
    val semantic = GarnewThemeExtras.semantic
    val locale = Locale.getDefault()
    val fmt = remember(locale) { DateTimeFormatter.ofPattern("d MMM", locale) }
    var showVo2Sheet by remember { mutableStateOf(false) }
    var showAcwrSheet by remember { mutableStateOf(false) }
    var showComparator by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportActivityFile(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0. Priority Warnings (Hidden Fatigue & Recurring Pain Patterns first!)
        if (trainingLoad?.hiddenFatigueDetected == true) {
            item(key = "hidden_fatigue") {
                GarnewCard(
                    containerColor = semantic.cautionContainer.copy(alpha = 0.7f),
                    borderColor = semantic.caution.copy(alpha = 0.35f),
                    cornerRadius = GarnewTokens.TileRadius,
                    contentPadding = GarnewTokens.CompactTilePadding,
                    entranceIndex = 0
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = semantic.onCautionContainer)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.sport_hidden_fatigue_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = semantic.onCautionContainer
                            )
                            Text(
                                text = stringResource(R.string.sport_hidden_fatigue_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.onCautionContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        if (recurringPainWarnings.isNotEmpty()) {
            item(key = "recurring_pain_warn") {
                val warn = recurringPainWarnings.first()
                val regionLabel = stringResource(bodyRegionLabelRes(warn.region))
                val target = warn.associatedGearName?.let(resolveText)
                    ?: warn.associatedSportType?.let(resolveText)
                    ?: stringResource(R.string.nav_sport)
                GarnewCard(
                    containerColor = semantic.alertContainer.copy(alpha = 0.72f),
                    borderColor = semantic.alert.copy(alpha = 0.35f),
                    cornerRadius = GarnewTokens.TileRadius,
                    contentPadding = GarnewTokens.CompactTilePadding,
                    entranceIndex = 0,
                    onClick = onOpenGearTracker
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = semantic.onAlertContainer)
                        Text(
                            text = stringResource(R.string.pain_warning_format, regionLabel, warn.count30d, target),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = semantic.onAlertContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = semantic.onAlertContainer
                        )
                    }
                }
            }
        }

        // =====================================================================
        // SECTION 1: TRAINING READINESS (ACWR + RECOVERY + VO2 MAX)
        // =====================================================================
        if (trainingLoad != null) {
            item(key = "section_sport_readiness") {
                GarnewSectionHeader(
                    title = stringResource(R.string.section_sport_readiness),
                    icon = Icons.Rounded.Bolt,
                    modifier = Modifier.expressiveEntrance(0)
                )
            }

            item(key = "sport_bento_top") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .expressiveEntrance(1),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val statusTint = when (trainingLoad.status) {
                        TrainingStatus.PRODUCTIVE -> semantic.good
                        TrainingStatus.MAINTAINING -> MaterialTheme.colorScheme.primary
                        TrainingStatus.RECOVERY -> semantic.sleepRem
                        TrainingStatus.OVERREACHING -> semantic.alert
                        TrainingStatus.DETRAINING -> semantic.caution
                    }
                    val statusLabel = when (trainingLoad.status) {
                        TrainingStatus.PRODUCTIVE -> stringResource(R.string.training_status_productive)
                        TrainingStatus.MAINTAINING -> stringResource(R.string.training_status_maintaining)
                        TrainingStatus.RECOVERY -> stringResource(R.string.training_status_recovery)
                        TrainingStatus.OVERREACHING -> stringResource(R.string.training_status_overreaching)
                        TrainingStatus.DETRAINING -> stringResource(R.string.training_status_detraining)
                    }

                    // Left Bento: ACWR Gauge
                    GarnewCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = GarnewTokens.CardRadius,
                        contentPadding = GarnewTokens.CompactTilePadding,
                        onClick = { showAcwrSheet = true }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.sport_acwr_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            DetailsPill(onClick = { showAcwrSheet = true })
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            AcwrSemicircleGauge(acwr = trainingLoad.acwr)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            StatusPill(
                                text = statusLabel,
                                containerColor = statusTint.copy(alpha = 0.16f),
                                contentColor = statusTint
                            )
                        }
                    }

                    // Right column: Recovery Time + VO2 Max stacked Bento tiles
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val recHrs = trainingLoad.recoveryHoursRemaining
                        val freshFraction = (1f - (recHrs / 48f)).coerceIn(0.08f, 1f)
                        val recTint = when {
                            recHrs == 0 -> semantic.good
                            recHrs <= 18 -> semantic.caution
                            else -> semantic.alert
                        }
                        GarnewCard(
                            cornerRadius = GarnewTokens.TileRadius,
                            contentPadding = GarnewTokens.CompactTilePadding
                        ) {
                            Text(
                                text = stringResource(R.string.sport_recovery_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (recHrs == 0) {
                                    stringResource(R.string.sport_recovery_fresh)
                                } else {
                                    stringResource(R.string.sport_recovery_hours_format, recHrs)
                                },
                                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = recTint,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            WavyProgressBar(
                                progress = freshFraction,
                                activeColor = recTint,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Zero-guesswork: display VO2 Max ONLY when real Garmin API or real RHR estimate exists!
                        if (trainingLoad.vo2Max > 0.0) {
                            val vo2Tier = when {
                                trainingLoad.vo2Max >= 52.0 -> stringResource(R.string.sport_vo2_superior) to semantic.good
                                trainingLoad.vo2Max >= 47.0 -> stringResource(R.string.sport_vo2_excellent) to semantic.good
                                trainingLoad.vo2Max >= 41.0 -> stringResource(R.string.sport_vo2_good) to MaterialTheme.colorScheme.primary
                                else -> stringResource(R.string.sport_vo2_fair) to semantic.caution
                            }
                            GarnewCard(
                                cornerRadius = GarnewTokens.TileRadius,
                                contentPadding = GarnewTokens.CompactTilePadding,
                                onClick = { showVo2Sheet = true }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.sport_vo2_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Icon(
                                        Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = String.format(locale, "%.1f", trainingLoad.vo2Max),
                                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.privacyBlur(privacyModeEnabled)
                                    )
                                    StatusPill(
                                        text = vo2Tier.first,
                                        containerColor = vo2Tier.second.copy(alpha = 0.16f),
                                        contentColor = vo2Tier.second
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1B. Garmin-style 4-week Load Focus (Low Aerobic / High Aerobic / Anaerobic)
            trainingLoad.loadFocus?.let { lf ->
                item(key = "sport_load_focus") {
                    val hintRes = when (lf.hint) {
                        LoadFocusHint.BALANCED -> R.string.load_focus_hint_balanced
                        LoadFocusHint.NEED_LOW_AEROBIC -> R.string.load_focus_hint_need_low
                        LoadFocusHint.NEED_HIGH_AEROBIC -> R.string.load_focus_hint_need_high
                        LoadFocusHint.NEED_ANAEROBIC -> R.string.load_focus_hint_need_anaerobic
                        LoadFocusHint.OVERLOADED -> R.string.load_focus_hint_overloaded
                    }
                    val hintColor = when (lf.hint) {
                        LoadFocusHint.BALANCED -> semantic.good
                        LoadFocusHint.OVERLOADED -> semantic.alert
                        else -> semantic.caution
                    }
                    GarnewCard(
                        entranceIndex = 1,
                        cornerRadius = GarnewTokens.CardRadius
                    ) {
                        GarnewCardHeader(
                            title = stringResource(R.string.load_focus_title),
                            subtitle = stringResource(hintRes),
                            icon = Icons.Rounded.Bolt,
                            iconTint = hintColor
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LoadFocusBars(loadFocus = lf)
                    }
                }
            }

            // =================================================================
            // SECTION 2: CONSISTENCY, STRENGTH & GEAR
            // =================================================================
            item(key = "section_sport_consistency") {
                GarnewSectionHeader(
                    title = stringResource(R.string.section_sport_consistency),
                    icon = Icons.Rounded.FitnessCenter,
                    modifier = Modifier.expressiveEntrance(2)
                )
            }

            // Bevel Strength Builder Lite & Muscle Recovery Summary Card
            if (strengthSummary != null) {
                item(key = "sport_strength_summary") {
                    val fatigued = strengthSummary.muscleRecoveries
                        .sortedBy { it.freshnessPct }
                        .take(4)
                    GarnewCard(
                        entranceIndex = 2,
                        cornerRadius = GarnewTokens.CardRadius,
                        onClick = onOpenStrengthBuilder
                    ) {
                        GarnewCardHeader(
                            title = stringResource(R.string.strength_title),
                            subtitle = "${stringResource(R.string.strength_volume_7d_format, strengthSummary.totalVolume7dKg)} · ${stringResource(R.string.strength_sessions_7d_format, strengthSummary.sessions7d)}",
                            icon = Icons.Rounded.FitnessCenter,
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(
                                        text = stringResource(R.string.strength_log_btn),
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Icon(
                                        Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            fatigued.forEach { m ->
                                val mTint = when {
                                    m.freshnessPct >= 80 -> semantic.good
                                    m.freshnessPct >= 50 -> semantic.caution
                                    else -> semantic.alert
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = mTint.copy(alpha = 0.13f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = stringResource(muscleGroupLabelRes(m.muscleGroup)),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${m.freshnessPct}%",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = mTint
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "sport_heatmap") {
                GarnewCard(
                    entranceIndex = 2,
                    cornerRadius = GarnewTokens.CardRadius
                ) {
                    GarnewCardHeader(
                        title = stringResource(R.string.sport_heatmap_title),
                        icon = Icons.Rounded.CalendarMonth,
                        trailing = {
                            StatusPill(
                                text = stringResource(R.string.sport_heatmap_12w),
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ActivityHeatmapCalendar(days = trainingLoad.heatmapDays)
                }
            }
        }

        if (gearStatuses.isNotEmpty()) {
            item(key = "sport_gear_summary") {
                val highlighted = gearStatuses.maxByOrNull { it.wearFraction } ?: gearStatuses.first()
                val gearAccent = when {
                    highlighted.isOverLimit -> semantic.alert
                    highlighted.isNearLimit -> semantic.caution
                    else -> semantic.good
                }
                GarnewCard(
                    entranceIndex = 3,
                    cornerRadius = GarnewTokens.CardRadius,
                    onClick = onOpenGearTracker
                ) {
                    GarnewCardHeader(
                        title = resolveText(highlighted.item.name),
                        subtitle = "${stringResource(R.string.sport_gear_title)} • ${
                            stringResource(
                                R.string.gear_usage_format,
                                highlighted.totalDistanceKm.roundToInt(),
                                highlighted.item.maxDistanceKm.roundToInt()
                            )
                        }",
                        icon = Icons.Rounded.FitnessCenter,
                        iconTint = gearAccent,
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (highlighted.isOverLimit || highlighted.isNearLimit) {
                                    StatusPill(
                                        text = stringResource(
                                            if (highlighted.isOverLimit) R.string.gear_over_limit else R.string.gear_near_limit
                                        ),
                                        containerColor = if (highlighted.isOverLimit) semantic.alertContainer else semantic.cautionContainer,
                                        contentColor = if (highlighted.isOverLimit) semantic.onAlertContainer else semantic.onCautionContainer
                                    )
                                }
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    WavyProgressBar(
                        progress = highlighted.wearFraction.coerceIn(0f, 1f),
                        activeColor = gearAccent,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // =====================================================================
        // SECTION 3: RECENT WORKOUTS (TOOLBAR + WORKOUT CARDS)
        // =====================================================================
        item(key = "workouts_header") {
            GarnewSectionHeader(
                title = stringResource(R.string.section_sport_workouts),
                icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                badgeText = activities.size.toString(),
                modifier = Modifier.expressiveEntrance(3)
            )
        }

        // Contextual Workouts Toolbar: Compare Form + Import .FIT/.GPX right above the list
        item(key = "sport_actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .expressiveEntrance(3),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = { showComparator = true },
                    modifier = Modifier.weight(1f),
                    shape = CircleShape
                ) {
                    Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.sport_compare_btn),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.weight(1f),
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.sport_import_btn),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        itemsIndexed(activities.take(20), key = { _, a -> a.id }) { idx, act ->
            val loadColor = when {
                act.trainingLoad >= 85 -> semantic.alert
                act.trainingLoad >= 45 -> semantic.caution
                else -> semantic.good
            }
            GarnewCard(
                entranceIndex = (idx + 4).coerceAtMost(8),
                cornerRadius = GarnewTokens.TileRadius,
                contentPadding = GarnewTokens.CompactTilePadding,
                onClick = { onOpenActivity(act.id) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (act.gpsPoints.size >= 4) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            MiniGpsRouteThumbnail(
                                points = act.gpsPoints,
                                color = loadColor,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(loadColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                iconForActivityType(act.type),
                                contentDescription = null,
                                tint = loadColor
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = resolveText(act.name),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        val distText = if (act.distanceMeters > 0) {
                            String.format(locale, "%.1f km • ", act.distanceKm)
                        } else ""
                        Text(
                            text = "${act.date.format(fmt)} • ${distText}${act.durationMin} min • ${act.avgHr} bpm",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.privacyBlur(privacyModeEnabled)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusPill(
                            text = stringResource(R.string.sport_load_short_format, act.trainingLoad),
                            containerColor = loadColor.copy(alpha = 0.16f),
                            contentColor = loadColor
                        )
                        act.rpe?.let { rpe ->
                            Text(
                                text = "RPE $rpe/10",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    // ACWR Explanation BottomSheet
    if (showAcwrSheet && trainingLoad != null) {
        GarnewDetailBottomSheet(
            title = stringResource(R.string.sport_acwr_detail_title),
            onDismiss = { showAcwrSheet = false }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = "ACWR ${String.format(locale, "%.2f", trainingLoad.acwr)}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                DataOriginBadge(origin = MetricOrigin.CALCULATED)
            }
            Text(
                text = stringResource(R.string.sport_acwr_detail_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

    // VO2 Max, Race Predictions & Personal Records BottomSheet
    if (showVo2Sheet && trainingLoad != null) {
        GarnewDetailBottomSheet(
            title = stringResource(R.string.sport_vo2_label),
            onDismiss = { showVo2Sheet = false }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = String.format(locale, "%.1f ml/kg/min", trainingLoad.vo2Max),
                    containerColor = semantic.goodContainer,
                    contentColor = semantic.onGoodContainer
                )
                DataOriginBadge(origin = trainingLoad.vo2MaxOrigin)
            }

            Text(
                text = stringResource(R.string.sport_predictions_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RacePredictionPill("5K", TrainingLoadEngine.formatDurationSec(trainingLoad.racePredictions.fiveKmSec), Modifier.weight(1f))
                RacePredictionPill("10K", TrainingLoadEngine.formatDurationSec(trainingLoad.racePredictions.tenKmSec), Modifier.weight(1f))
                RacePredictionPill("21.1K", TrainingLoadEngine.formatDurationSec(trainingLoad.racePredictions.halfMarathonSec), Modifier.weight(1f))
            }

            if (trainingLoad.personalRecords.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.sport_prs_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                trainingLoad.personalRecords.forEach { pr ->
                    GarnewCard(
                        cornerRadius = 18.dp,
                        contentPadding = GarnewTokens.CompactTilePadding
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
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = semantic.caution)
                                Column {
                                    Text(pr.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(pr.date.format(fmt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                text = pr.valueFormatted,
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showComparator) {
        FormComparatorSheet(
            activities = activities,
            resolveText = resolveText,
            compareFn = compareActivities,
            defaultPair = defaultComparisonPair,
            onDismiss = { showComparator = false }
        )
    }
}

@Composable
private fun RacePredictionPill(
    distance: String,
    timeFormatted: String,
    modifier: Modifier = Modifier
) {
    GarnewCard(
        modifier = modifier,
        cornerRadius = 20.dp,
        contentPadding = GarnewTokens.CompactTilePadding
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = distance,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = timeFormatted,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
