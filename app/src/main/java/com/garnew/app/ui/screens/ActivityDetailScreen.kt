package com.garnew.app.ui.screens

import android.view.HapticFeedbackConstants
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.BodyRegion
import com.garnew.app.domain.model.HrZoneDistribution
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.GarnewDetailBottomSheet
import com.garnew.app.ui.components.GarnewSectionHeader
import com.garnew.app.ui.components.GarnewTokens
import com.garnew.app.ui.components.GpsRouteCanvas
import com.garnew.app.ui.components.HrZoneBars
import com.garnew.app.ui.components.InteractiveTelemetryChart
import com.garnew.app.ui.components.NoGpsStraightRouteCanvas
import com.garnew.app.ui.components.SplitsBarChart
import com.garnew.app.ui.components.StatusPill
import com.garnew.app.ui.components.WavyProgressBar
import com.garnew.app.ui.components.privacyBlur
import com.garnew.app.ui.theme.ExpressiveConnectedSegmentedPill
import com.garnew.app.ui.theme.GarnewThemeExtras
import com.garnew.app.ui.theme.expressiveEntrance
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Workout Detail Screen organized into 4 clean groups:
 * 1. Top 2×2 Summary Stats Bento (100% localized EN/PL)
 * 2. Route & Telemetry (GPS Canvas, km Splits, Overlaid Telemetry)
 * 3. Physiological Impact (HR Zones Z1–Z5 & Aerobic/Anaerobic Training Effect)
 * 4. Post-Workout Feedback (RPE 1–10, Feeling & Body Pain Map) + Share Card CTA
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityDetailScreen(
    activity: ActivityRecord?,
    hrZones: List<HrZoneDistribution>,
    privacyModeEnabled: Boolean,
    resolveText: (String) -> String,
    onSaveRpe: (activityId: String, rpe: Int, feeling: Int) -> Unit,
    onLogPain: (region: BodyRegion, severity: Int) -> Unit = { _, _ -> },
    onShareCard: (activity: ActivityRecord, resolvedTitle: String, transparent: Boolean, primaryArgb: Int, surfaceArgb: Int, onSurfaceArgb: Int) -> Unit,
    onBack: () -> Unit
) {
    val semantic = GarnewThemeExtras.semantic
    val view = LocalView.current
    val scheme = MaterialTheme.colorScheme
    val locale = Locale.getDefault()
    var showShareSheet by remember { mutableStateOf(false) }
    var showPainSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = activity?.let { resolveText(it.name) } ?: stringResource(R.string.activity_detail_title),
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    if (activity != null) {
                        IconButton(onClick = { showShareSheet = true }) {
                            Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.share_card_btn))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (activity == null) return@Scaffold

        var routeColorByHr by remember { mutableIntStateOf(0) } // 0 = Pace, 1 = HR
        var seriesLayerIdx by remember { mutableIntStateOf(0) } // 0=HR, 1=Pace, 2=Elev, 3=Cadence
        var rpeSlider by remember(activity.id, activity.rpe) { mutableFloatStateOf((activity.rpe ?: 5).toFloat()) }
        var feelingVal by remember(activity.id, activity.feeling) { mutableIntStateOf(activity.feeling ?: 4) }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Balanced 2×2 Summary Bento (100% localized EN/PL, zero cramped truncation)
            item(key = "detail_stats") {
                val hasDistance = activity.distanceMeters > 0
                val primaryLabel = stringResource(if (hasDistance) R.string.stat_distance_short else R.string.stat_calories_short)
                val primaryVal = if (hasDistance) String.format(locale, "%.2f km", activity.distanceKm) else "${activity.calories} kcal"

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .expressiveEntrance(0),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DetailStatTile(primaryLabel, primaryVal, Modifier.weight(1f))
                        DetailStatTile(
                            stringResource(R.string.stat_duration_short),
                            "${activity.durationMin} min",
                            Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DetailStatTile(
                            stringResource(R.string.stat_avg_hr_short),
                            if (activity.avgHr > 0) "${activity.avgHr} bpm" else "—",
                            Modifier
                                .weight(1f)
                                .privacyBlur(privacyModeEnabled)
                        )
                        DetailStatTile(
                            stringResource(R.string.stat_load_short),
                            if (activity.trainingLoad > 0) "${activity.trainingLoad}" else "—",
                            Modifier.weight(1f)
                        )
                    }
                }
            }

            // =================================================================
            // SECTION 1: ROUTE & TELEMETRY
            // =================================================================
            if (activity.gpsPoints.size >= 4 || activity.distanceMeters > 0.0 || activity.splits.isNotEmpty() || activity.series.size >= 2) {
                item(key = "section_detail_perf") {
                    GarnewSectionHeader(
                        title = stringResource(R.string.section_detail_performance),
                        icon = Icons.Rounded.Route,
                        modifier = Modifier.expressiveEntrance(1)
                    )
                }
            }

            if (activity.gpsPoints.size >= 4) {
                item(key = "detail_gps") {
                    GarnewCard(entranceIndex = 1, cornerRadius = GarnewTokens.CardRadius) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.activity_route_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (privacyModeEnabled) {
                                StatusPill(
                                    text = stringResource(R.string.activity_privacy_trimmed),
                                    icon = Icons.Rounded.Lock,
                                    containerColor = semantic.cautionContainer,
                                    contentColor = semantic.onCautionContainer
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        ExpressiveConnectedSegmentedPill(
                            options = listOf(
                                stringResource(R.string.activity_color_pace),
                                stringResource(R.string.activity_color_hr)
                            ),
                            selectedIndex = routeColorByHr,
                            onSelect = { routeColorByHr = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        GpsRouteCanvas(
                            points = activity.gpsPoints,
                            colorByHr = routeColorByHr == 1,
                            privacyModeEnabled = privacyModeEnabled,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                        )
                    }
                }
            } else if (activity.distanceMeters > 0.0) {
                item(key = "detail_gps_straight") {
                    GarnewCard(entranceIndex = 1, cornerRadius = GarnewTokens.CardRadius) {
                        Text(
                            text = stringResource(R.string.activity_route_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        NoGpsStraightRouteCanvas(
                            distanceLabel = String.format(locale, "%.2f km", activity.distanceKm),
                            noGpsLabel = stringResource(R.string.activity_no_exact_gps)
                        )
                    }
                }
            }

            if (activity.splits.isNotEmpty()) {
                item(key = "detail_splits") {
                    GarnewCard(entranceIndex = 2, cornerRadius = GarnewTokens.CardRadius) {
                        Text(
                            text = stringResource(R.string.activity_splits_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SplitsBarChart(splits = activity.splits)
                    }
                }
            }

            if (activity.series.size >= 2) {
                item(key = "detail_series") {
                    GarnewCard(entranceIndex = 2, cornerRadius = GarnewTokens.CardRadius) {
                        Text(
                            text = stringResource(R.string.activity_series_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ExpressiveConnectedSegmentedPill(
                            options = listOf(
                                stringResource(R.string.series_hr),
                                stringResource(R.string.series_pace),
                                stringResource(R.string.series_elev),
                                stringResource(R.string.series_cadence)
                            ),
                            selectedIndex = seriesLayerIdx,
                            onSelect = { seriesLayerIdx = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        InteractiveTelemetryChart(
                            series = activity.series,
                            layerIndex = seriesLayerIdx
                        )
                    }
                }
            }

            // =================================================================
            // SECTION 2: PHYSIOLOGICAL IMPACT (ZONES & TRAINING EFFECT)
            // =================================================================
            item(key = "section_detail_impact") {
                GarnewSectionHeader(
                    title = stringResource(R.string.section_detail_impact),
                    icon = Icons.Rounded.MonitorHeart,
                    modifier = Modifier.expressiveEntrance(3)
                )
            }

            if (hrZones.isNotEmpty()) {
                item(key = "detail_zones") {
                    GarnewCard(entranceIndex = 3, cornerRadius = GarnewTokens.CardRadius) {
                        Text(
                            text = stringResource(R.string.activity_zones_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HrZoneBars(distribution = hrZones)
                    }
                }
            }

            item(key = "detail_te") {
                GarnewCard(entranceIndex = 4, cornerRadius = GarnewTokens.CardRadius) {
                    Text(
                        text = stringResource(R.string.activity_te_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.activity_te_aerobic),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = String.format(locale, "%.1f", activity.aerobicEffect),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = semantic.good
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            WavyProgressBar(
                                progress = (activity.aerobicEffect / 5.0).toFloat().coerceIn(0.05f, 1f),
                                activeColor = semantic.good,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.activity_te_anaerobic),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = String.format(locale, "%.1f", activity.anaerobicEffect),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = semantic.caution
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            WavyProgressBar(
                                progress = (activity.anaerobicEffect / 5.0).toFloat().coerceIn(0.05f, 1f),
                                activeColor = semantic.caution,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // =================================================================
            // SECTION 3: EFFORT & BODY CHECK (RPE + PAIN MAP + SHARE)
            // =================================================================
            item(key = "section_detail_feedback") {
                GarnewSectionHeader(
                    title = stringResource(R.string.section_detail_feedback),
                    icon = Icons.Rounded.SelfImprovement,
                    modifier = Modifier.expressiveEntrance(5)
                )
            }

            item(key = "detail_rpe") {
                GarnewCard(entranceIndex = 5, cornerRadius = GarnewTokens.CardRadius) {
                    val rpeInt = rpeSlider.roundToInt()
                    val rpeTint = when {
                        rpeInt >= 8 -> semantic.alert
                        rpeInt >= 5 -> semantic.caution
                        else -> semantic.good
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.activity_rpe_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill(
                            text = "$rpeInt / 10",
                            containerColor = rpeTint.copy(alpha = 0.16f),
                            contentColor = rpeTint
                        )
                    }
                    Slider(
                        value = rpeSlider,
                        onValueChange = { newVal ->
                            if (newVal.roundToInt() != rpeSlider.roundToInt()) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            rpeSlider = newVal
                        },
                        onValueChangeFinished = {
                            onSaveRpe(activity.id, rpeSlider.roundToInt(), feelingVal)
                        },
                        valueRange = 1f..10f,
                        steps = 8
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val emojis = listOf("😫", "😕", "😐", "🙂", "🤩")
                        emojis.forEachIndexed { idx, emoji ->
                            val score = idx + 1
                            FilterChip(
                                selected = feelingVal == score,
                                onClick = {
                                    feelingVal = score
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSaveRpe(activity.id, rpeSlider.roundToInt(), score)
                                },
                                label = { Text(emoji) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    FilterChip(
                        selected = false,
                        onClick = { showPainSheet = true },
                        label = { Text("+ " + stringResource(R.string.pain_map_btn)) },
                        shape = CircleShape
                    )
                }
            }

            item(key = "detail_share_btn") {
                Button(
                    onClick = { showShareSheet = true },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.share_card_btn))
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        if (showShareSheet) {
            var styleIndex by remember { mutableIntStateOf(0) }
            GarnewDetailBottomSheet(
                title = stringResource(R.string.share_card_title),
                onDismiss = { showShareSheet = false }
            ) {
                ExpressiveConnectedSegmentedPill(
                    options = listOf(
                        stringResource(R.string.share_style_material),
                        stringResource(R.string.share_style_transparent)
                    ),
                    selectedIndex = styleIndex,
                    onSelect = { styleIndex = it },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onShareCard(
                            activity,
                            resolveText(activity.name),
                            styleIndex == 1,
                            scheme.primary.toArgb(),
                            scheme.surfaceContainerLow.toArgb(),
                            scheme.onSurface.toArgb()
                        )
                        showShareSheet = false
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.share_now_btn))
                }
            }
        }

        if (showPainSheet) {
            BodyPainMapSheet(
                onSavePain = onLogPain,
                onDismiss = { showPainSheet = false }
            )
        }
    }
}

@Composable
private fun DetailStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    GarnewCard(
        modifier = modifier,
        cornerRadius = GarnewTokens.TileRadius,
        contentPadding = GarnewTokens.CompactTilePadding
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}
