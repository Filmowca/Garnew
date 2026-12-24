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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import com.garnew.app.domain.model.RecurringPainWarning
import com.garnew.app.domain.model.TrainingLoadResult
import com.garnew.app.domain.model.TrainingStatus
import com.garnew.app.ui.components.ActivityHeatmapCalendar
import com.garnew.app.ui.components.AcwrSemicircleGauge
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.MiniGpsRouteThumbnail
import com.garnew.app.ui.components.WavyProgressBar
import com.garnew.app.ui.components.iconForActivityType
import com.garnew.app.ui.components.privacyBlur
import com.garnew.app.ui.theme.GarnewThemeExtras
import com.garnew.app.ui.theme.expressiveEntrance
import com.garnew.app.ui.theme.expressivePressScale
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SportScreen(
    trainingLoad: TrainingLoadResult?,
    activities: List<ActivityRecord>,
    gearStatuses: List<GearStatus>,
    recurringPainWarnings: List<RecurringPainWarning> = emptyList(),
    privacyModeEnabled: Boolean,
    resolveText: (String) -> String,
    compareActivities: (ActivityRecord, ActivityRecord) -> FormComparisonResult,
    defaultComparisonPair: Pair<ActivityRecord, ActivityRecord>?,
    onOpenActivity: (String) -> Unit,
    onImportActivityFile: (Uri) -> Unit,
    onOpenGearTracker: () -> Unit
) {
    val semantic = GarnewThemeExtras.semantic
    val fmt = remember { DateTimeFormatter.ofPattern("d MMM") }
    var showVo2Sheet by remember { mutableStateOf(false) }
    var showComparator by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportActivityFile(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Bento Row: ACWR & Training Status + Recovery Time Countdown
        if (trainingLoad != null) {
            item(key = "sport_bento_top") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .expressiveEntrance(0),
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

                    GarnewCard(modifier = Modifier.weight(1f), cornerRadius = 26.dp) {
                        Text(
                            text = stringResource(R.string.sport_acwr_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            AcwrSemicircleGauge(acwr = trainingLoad.acwr)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Surface(shape = CircleShape, color = statusTint.copy(alpha = 0.16f)) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = statusTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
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
                        GarnewCard(cornerRadius = 22.dp) {
                            Text(
                                text = stringResource(R.string.sport_recovery_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                color = recTint
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            WavyProgressBar(
                                progress = freshFraction,
                                activeColor = recTint,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // VO2 Max card -> taps open predictions & PRs BottomSheet
                        val vo2Tier = when {
                            trainingLoad.vo2Max >= 52.0 -> stringResource(R.string.sport_vo2_superior) to semantic.good
                            trainingLoad.vo2Max >= 47.0 -> stringResource(R.string.sport_vo2_excellent) to semantic.good
                            trainingLoad.vo2Max >= 41.0 -> stringResource(R.string.sport_vo2_good) to MaterialTheme.colorScheme.primary
                            else -> stringResource(R.string.sport_vo2_fair) to semantic.caution
                        }
                        GarnewCard(
                            modifier = Modifier.expressivePressScale { showVo2Sheet = true },
                            cornerRadius = 22.dp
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
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1f", trainingLoad.vo2Max),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.privacyBlur(privacyModeEnabled)
                                )
                                Surface(shape = CircleShape, color = vo2Tier.second.copy(alpha = 0.16f)) {
                                    Text(
                                        text = vo2Tier.first,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = vo2Tier.second,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Hidden Fatigue alert pill if detected
            if (trainingLoad.hiddenFatigueDetected) {
                item(key = "hidden_fatigue") {
                    GarnewCard(
                        containerColor = semantic.caution.copy(alpha = 0.14f),
                        cornerRadius = 22.dp,
                        modifier = Modifier.expressiveEntrance(1)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = semantic.caution)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.sport_hidden_fatigue_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.caution
                                )
                                Text(
                                    text = stringResource(R.string.sport_hidden_fatigue_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Recurring Body Pain pattern alert (e.g. Knees >=3x in 30d with specific running shoes)
            if (recurringPainWarnings.isNotEmpty()) {
                item(key = "recurring_pain_warn") {
                    val warn = recurringPainWarnings.first()
                    val regionLabel = stringResource(bodyRegionLabelRes(warn.region))
                    val target = warn.associatedGearName?.let(resolveText)
                        ?: warn.associatedSportType?.let(resolveText)
                        ?: stringResource(R.string.nav_sport)
                    GarnewCard(
                        containerColor = semantic.alert.copy(alpha = 0.13f),
                        cornerRadius = 22.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = semantic.alert)
                            Text(
                                text = stringResource(R.string.pain_warning_format, regionLabel, warn.count30d, target),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = semantic.alert
                            )
                        }
                    }
                }
            }

            // 2. GitHub-style Activity Heatmap Calendar
            item(key = "sport_heatmap") {
                GarnewCard(modifier = Modifier.expressiveEntrance(2)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.sport_heatmap_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "12W",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ActivityHeatmapCalendar(days = trainingLoad.heatmapDays)
                }
            }
        }

        // 3. Action Pills: Import .FIT/.GPX + Compare "Then vs Now"
        item(key = "sport_actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .expressiveEntrance(3),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
            }
        }

        // 4. Compact Gear Tracker Summary Card
        if (gearStatuses.isNotEmpty()) {
            item(key = "sport_gear_summary") {
                val highlighted = gearStatuses.maxByOrNull { it.wearFraction } ?: gearStatuses.first()
                val gearAccent = when {
                    highlighted.isOverLimit -> semantic.alert
                    highlighted.isNearLimit -> semantic.caution
                    else -> semantic.good
                }
                GarnewCard(
                    modifier = Modifier
                        .expressiveEntrance(4)
                        .expressivePressScale { onOpenGearTracker() },
                    cornerRadius = 24.dp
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
                            Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = gearAccent)
                            Column {
                                Text(
                                    text = stringResource(R.string.sport_gear_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${resolveText(highlighted.item.name)} • ${
                                        stringResource(
                                            R.string.gear_usage_format,
                                            highlighted.totalDistanceKm.roundToInt(),
                                            highlighted.item.maxDistanceKm.roundToInt()
                                        )
                                    }",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    WavyProgressBar(
                        progress = highlighted.wearFraction.coerceIn(0f, 1f),
                        activeColor = gearAccent,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 5. Recent Workouts List
        item(key = "workouts_header") {
            Text(
                text = stringResource(R.string.sport_workouts_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
            )
        }

        itemsIndexed(activities.take(20), key = { _, a -> a.id }) { idx, act ->
            val loadColor = when {
                act.trainingLoad >= 85 -> semantic.alert
                act.trainingLoad >= 45 -> semantic.caution
                else -> semantic.good
            }
            GarnewCard(
                modifier = Modifier
                    .expressiveEntrance((idx + 5).coerceAtMost(8))
                    .expressivePressScale { onOpenActivity(act.id) },
                cornerRadius = 22.dp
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
                        Spacer(modifier = Modifier.height(2.dp))
                        val distText = if (act.distanceMeters > 0) {
                            String.format(Locale.US, "%.1f km • ", act.distanceKm)
                        } else ""
                        Text(
                            text = "${act.date.format(fmt)} • ${distText}${act.durationMin} min • ${act.avgHr} bpm",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.privacyBlur(privacyModeEnabled)
                        )
                    }

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(shape = CircleShape, color = loadColor.copy(alpha = 0.16f)) {
                            Text(
                                text = "TL ${act.trainingLoad}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = loadColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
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

    // VO2 Max, Race Predictions & Personal Records BottomSheet
    if (showVo2Sheet && trainingLoad != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { showVo2Sheet = false }, sheetState = sheetState) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.sport_vo2_label),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f ml/kg/min", trainingLoad.vo2Max),
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = semantic.good
                    )
                }

                // Race Predictions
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

                // Personal Records
                if (trainingLoad.personalRecords.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.sport_prs_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    trainingLoad.personalRecords.forEach { pr ->
                        GarnewCard(cornerRadius = 18.dp) {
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
                Spacer(modifier = Modifier.height(20.dp))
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
    GarnewCard(modifier = modifier, cornerRadius = 20.dp) {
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
