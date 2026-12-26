package com.garnew.app.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.model.ActivitySeriesPoint
import com.garnew.app.domain.model.ActivitySplit
import com.garnew.app.domain.model.GpsPoint
import com.garnew.app.domain.model.HeatmapDay
import com.garnew.app.domain.model.HrZoneDistribution
import com.garnew.app.ui.theme.GarnewMotion
import com.garnew.app.ui.theme.GarnewThemeExtras
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Privacy Mode visual helper: uses GPU Gaussian blur on Android 12+ (API 31+)
 * and falls back cleanly on older API levels where callers can also use [privacyMask].
 */
fun Modifier.privacyBlur(enabled: Boolean): Modifier =
    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.blur(10.dp)
    } else {
        this
    }

fun privacyMask(value: String, enabled: Boolean, mask: String = "•••"): String =
    if (enabled && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) mask else value

/**
 * Material 3 Expressive semicircle ACWR gauge (0.4 .. 1.8) with optimal green zone (0.8..1.3).
 */
@Composable
fun AcwrSemicircleGauge(
    acwr: Double,
    modifier: Modifier = Modifier,
    size: Dp = 128.dp
) {
    val semantic = GarnewThemeExtras.semantic
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val optimalColor = semantic.good
    val cautionColor = semantic.caution
    val alertColor = semantic.alert
    val primaryColor = MaterialTheme.colorScheme.primary

    val progress = remember { Animatable(0f) }
    val targetFraction = ((acwr - 0.4) / 1.4).toFloat().coerceIn(0.04f, 0.98f)
    LaunchedEffect(targetFraction) {
        progress.animateTo(targetFraction, GarnewMotion.spatialLarge())
    }

    Box(modifier = modifier.size(width = size, height = size * 0.62f), contentAlignment = Alignment.BottomCenter) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = 11.dp.toPx()
            val arcSize = Size(this.size.width - strokePx * 2, (this.size.width - strokePx * 2))
            val topLeft = Offset(strokePx, strokePx * 0.6f)

            // Base arc
            drawArc(
                color = trackColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            // Optimal green sweet-spot (0.8 .. 1.3 -> 28.5%..64.3% of 180 deg)
            drawArc(
                color = optimalColor.copy(alpha = 0.40f),
                startAngle = 180f + 180f * 0.285f,
                sweepAngle = 180f * 0.358f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
            )
            // Overreaching coral zone (>1.38 -> 70%..100%)
            drawArc(
                color = alertColor.copy(alpha = 0.35f),
                startAngle = 180f + 180f * 0.70f,
                sweepAngle = 180f * 0.30f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active sweep + needle dot
            val sweep = 180f * progress.value
            val dotColor = when {
                acwr > 1.38 -> alertColor
                acwr in 0.80..1.35 -> optimalColor
                acwr > 0.0 -> cautionColor
                else -> primaryColor
            }
            drawArc(
                color = dotColor,
                startAngle = 180f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            val rad = Math.toRadians((180f + sweep).toDouble())
            val radius = arcSize.width / 2f
            val center = Offset(topLeft.x + radius, topLeft.y + radius)
            val dotPos = Offset(
                x = center.x + (radius * cos(rad)).toFloat(),
                y = center.y + (radius * sin(rad)).toFloat()
            )
            drawCircle(Color.White, 6.5.dp.toPx(), dotPos)
            drawCircle(dotColor, 4.5.dp.toPx(), dotPos)
        }
        Text(
            text = String.format(Locale.US, "%.2f", acwr),
            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * 12-week (84-day) GitHub-style Activity Heatmap Calendar. Tapping a cell highlights its load & date.
 */
@Composable
fun ActivityHeatmapCalendar(
    days: List<HeatmapDay>,
    modifier: Modifier = Modifier
) {
    if (days.isEmpty()) return
    val view = LocalView.current
    val primary = MaterialTheme.colorScheme.primary
    val emptyColor = MaterialTheme.colorScheme.surfaceContainerHighest
    var selectedDay by remember(days) { mutableStateOf<HeatmapDay?>(days.lastOrNull { it.load > 0 }) }
    val fmt = remember { DateTimeFormatter.ofPattern("d MMM") }

    val weeks = days.chunked(7)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(102.dp)
                .pointerInput(days) {
                    detectTapGestures { offset ->
                        val cols = weeks.size.coerceAtLeast(1)
                        val col = ((offset.x / size.width) * cols).toInt().coerceIn(0, cols - 1)
                        val row = ((offset.y / size.height) * 7).toInt().coerceIn(0, 6)
                        val picked = weeks.getOrNull(col)?.getOrNull(row)
                        if (picked != null) {
                            selectedDay = picked
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    }
                }
        ) {
            val cols = weeks.size.coerceAtLeast(1)
            val rows = 7
            val gap = 4.dp.toPx()
            val cellW = (size.width - gap * (cols - 1)) / cols
            val cellH = (size.height - gap * (rows - 1)) / rows
            val cellSide = min(cellW, cellH)
            val totalW = cols * cellSide + (cols - 1) * gap
            val startX = (size.width - totalW) / 2f

            weeks.forEachIndexed { colIdx, week ->
                week.forEachIndexed { rowIdx, day ->
                    val color = when (day.intensityLevel) {
                        0 -> emptyColor
                        1 -> primary.copy(alpha = 0.28f)
                        2 -> primary.copy(alpha = 0.52f)
                        3 -> primary.copy(alpha = 0.78f)
                        else -> primary
                    }
                    val left = startX + colIdx * (cellSide + gap)
                    val top = rowIdx * (cellSide + gap)
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(cellSide, cellSide),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    if (selectedDay?.date == day.date) {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.9f),
                            topLeft = Offset(left, top),
                            size = Size(cellSide, cellSide),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
        }
        selectedDay?.let { day ->
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${day.date.format(fmt)} • TRIMP ${day.load}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf(0.12f, 0.30f, 0.55f, 0.80f, 1f).forEach { alpha ->
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (alpha < 0.2f) emptyColor else primary.copy(alpha = alpha))
                        )
                    }
                }
            }
        }
    }
}

/**
 * Renders a smooth GPS route outline in Canvas, colored by Pace or Heart Rate zone.
 * In Privacy Mode, automatically trims the first and last ~15% of points to hide home address.
 */
@Composable
fun GpsRouteCanvas(
    points: List<GpsPoint>,
    colorByHr: Boolean,
    privacyModeEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val visiblePoints = remember(points, privacyModeEnabled) {
        if (privacyModeEnabled && points.size >= 10) {
            val trim = (points.size * 0.15).roundToInt().coerceAtLeast(2)
            points.subList(trim, (points.size - trim).coerceAtLeast(trim + 2))
        } else {
            points
        }
    }
    if (visiblePoints.size < 2) return

    val semantic = GarnewThemeExtras.semantic
    val progress = remember { Animatable(0f) }
    LaunchedEffect(visiblePoints, colorByHr) {
        progress.snapTo(0f)
        progress.animateTo(1f, GarnewMotion.spatialLarge())
    }

    val minLat = visiblePoints.minOf { it.lat }
    val maxLat = visiblePoints.maxOf { it.lat }
    val minLon = visiblePoints.minOf { it.lon }
    val maxLon = visiblePoints.maxOf { it.lon }
    val latSpan = (maxLat - minLat).coerceAtLeast(0.0002)
    val lonSpan = (maxLon - minLon).coerceAtLeast(0.0002)

    val minPace = visiblePoints.map { it.paceSecPerKm }.filter { it > 0 }.minOrNull() ?: 260
    val maxPace = visiblePoints.map { it.paceSecPerKm }.filter { it > 0 }.maxOrNull() ?: 420
    val minHr = visiblePoints.map { it.hr }.filter { it > 0 }.minOrNull() ?: 115
    val maxHr = visiblePoints.map { it.hr }.filter { it > 0 }.maxOrNull() ?: 175

    Canvas(modifier = modifier) {
        val pad = 18.dp.toPx()
        val drawW = size.width - pad * 2
        val drawH = size.height - pad * 2
        val scale = min(drawW / lonSpan, drawH / latSpan)
        val xOff = pad + (drawW - (lonSpan * scale).toFloat()) / 2f
        val yOff = pad + (drawH - (latSpan * scale).toFloat()) / 2f

        fun mapPt(p: GpsPoint): Offset {
            val x = xOff + ((p.lon - minLon) * scale).toFloat()
            val y = yOff + ((maxLat - p.lat) * scale).toFloat()
            return Offset(x, y)
        }

        val mapped = visiblePoints.map(::mapPt)
        val countToDraw = ((mapped.size - 1) * progress.value).roundToInt().coerceAtLeast(1)

        // Subtle soft glow under path
        val fullPath = Path().apply {
            moveTo(mapped.first().x, mapped.first().y)
            for (i in 1..countToDraw.coerceAtMost(mapped.lastIndex)) {
                lineTo(mapped[i].x, mapped[i].y)
            }
        }
        drawPath(
            path = fullPath,
            color = semantic.good.copy(alpha = 0.14f),
            style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Colored segments
        for (i in 1..countToDraw.coerceAtMost(mapped.lastIndex)) {
            val pt = visiblePoints[i]
            val ratio = if (colorByHr) {
                ((pt.hr - minHr).toFloat() / (maxHr - minHr).coerceAtLeast(10)).coerceIn(0f, 1f)
            } else {
                // Faster pace (lower sec/km) -> higher ratio
                1f - ((pt.paceSecPerKm - minPace).toFloat() / (maxPace - minPace).coerceAtLeast(10)).coerceIn(0f, 1f)
            }
            val segColor = when {
                ratio >= 0.72f -> semantic.alert
                ratio >= 0.42f -> semantic.caution
                else -> semantic.good
            }
            drawLine(
                color = segColor,
                start = mapped[i - 1],
                end = mapped[i],
                strokeWidth = 4.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Start & finish dots
        val start = mapped.first()
        val end = mapped[countToDraw.coerceAtMost(mapped.lastIndex)]
        drawCircle(Color.White, 6.dp.toPx(), start)
        drawCircle(semantic.good, 4.dp.toPx(), start)
        drawCircle(Color.White, 6.dp.toPx(), end)
        drawCircle(semantic.alert, 4.dp.toPx(), end)
    }
}

/**
 * Honest straight-line distance indicator when no exact GPS polyline track is available.
 * Never invents synthetic curves or fake map shapes.
 */
@Composable
fun NoGpsStraightRouteCanvas(
    distanceLabel: String,
    noGpsLabel: String,
    modifier: Modifier = Modifier
) {
    val semantic = GarnewThemeExtras.semantic
    val lineColor = MaterialTheme.colorScheme.primary
    val trackBg = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            val pad = 16.dp.toPx()
            val y = size.height / 2f
            val start = Offset(pad, y)
            val end = Offset(size.width - pad, y)

            drawLine(
                color = trackBg,
                start = start,
                end = end,
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = lineColor,
                start = start,
                end = end,
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(Color.White, 6.dp.toPx(), start)
            drawCircle(semantic.good, 4.dp.toPx(), start)
            drawCircle(Color.White, 6.dp.toPx(), end)
            drawCircle(semantic.alert, 4.dp.toPx(), end)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = noGpsLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = distanceLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun MiniGpsRouteThumbnail(
    points: List<GpsPoint>,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier.size(48.dp)
) {
    if (points.size < 3) return
    val minLat = points.minOf { it.lat }
    val maxLat = points.maxOf { it.lat }
    val minLon = points.minOf { it.lon }
    val maxLon = points.maxOf { it.lon }
    val latSpan = (maxLat - minLat).coerceAtLeast(0.0002)
    val lonSpan = (maxLon - minLon).coerceAtLeast(0.0002)

    Canvas(modifier = modifier) {
        val pad = 5.dp.toPx()
        val drawW = size.width - pad * 2
        val drawH = size.height - pad * 2
        val scale = min(drawW / lonSpan, drawH / latSpan)
        val xOff = pad + (drawW - (lonSpan * scale).toFloat()) / 2f
        val yOff = pad + (drawH - (latSpan * scale).toFloat()) / 2f

        val path = Path()
        points.forEachIndexed { idx, p ->
            val x = xOff + ((p.lon - minLon) * scale).toFloat()
            val y = yOff + ((maxLat - p.lat) * scale).toFloat()
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Animated 5-zone Heart Rate distribution horizontal bar chart.
 */
@Composable
fun HrZoneBars(
    distribution: List<HrZoneDistribution>,
    modifier: Modifier = Modifier
) {
    val semantic = GarnewThemeExtras.semantic
    val zoneColors = listOf(
        MaterialTheme.colorScheme.outline,
        semantic.sleepRem,
        semantic.good,
        semantic.caution,
        semantic.alert
    )
    val progress = remember { Animatable(0f) }
    LaunchedEffect(distribution) {
        progress.snapTo(0f)
        progress.animateTo(1f, GarnewMotion.spatialLarge())
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        distribution.forEachIndexed { idx, z ->
            val color = zoneColors.getOrElse(idx) { MaterialTheme.colorScheme.primary }
            val pct = (z.fraction * 100).roundToInt()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Z${z.zoneNumber}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = color,
                    modifier = Modifier.width(24.dp)
                )
                Text(
                    text = "${z.minBpm}-${z.maxBpm}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(56.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((z.fraction * progress.value).coerceIn(0.02f, 1f))
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
                Text(
                    text = "${z.minutes}m ($pct%)",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(64.dp)
                )
            }
        }
    }
}

/**
 * Horizontal km Splits bar chart highlighting the fastest split.
 */
@Composable
fun SplitsBarChart(
    splits: List<ActivitySplit>,
    modifier: Modifier = Modifier
) {
    if (splits.isEmpty()) return
    val semantic = GarnewThemeExtras.semantic
    val fastestPace = splits.minOf { it.paceSecPerKm }.coerceAtLeast(1)
    val slowestPace = splits.maxOf { it.paceSecPerKm }.coerceAtLeast(fastestPace + 10)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        splits.forEach { split ->
            val isFastest = split.paceSecPerKm == fastestPace
            val frac = (1f - ((split.paceSecPerKm - fastestPace).toFloat() / (slowestPace - fastestPace + 45f)))
                .coerceIn(0.28f, 1f)
            val mins = split.paceSecPerKm / 60
            val secs = split.paceSecPerKm % 60
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${split.index} km",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(38.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(if (isFastest) semantic.good else MaterialTheme.colorScheme.primary.copy(alpha = 0.72f))
                    )
                }
                Text(
                    text = String.format(Locale.US, "%d:%02d", mins, secs),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = if (isFastest) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (isFastest) semantic.good else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(44.dp)
                )
                if (split.avgHr > 0) {
                    Text(
                        text = "${split.avgHr}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(30.dp)
                    )
                }
            }
        }
    }
}

/**
 * Interactive touch-scrubbable telemetry chart with CLOCK_TICK haptics for HR, Pace, Elevation & Cadence.
 */
@Composable
fun InteractiveTelemetryChart(
    series: List<ActivitySeriesPoint>,
    layerIndex: Int, // 0=HR, 1=Pace, 2=Elev, 3=Cadence
    modifier: Modifier = Modifier
) {
    if (series.size < 2) return
    val view = LocalView.current
    val semantic = GarnewThemeExtras.semantic
    val lineColor = when (layerIndex) {
        0 -> semantic.alert
        1 -> MaterialTheme.colorScheme.primary
        2 -> semantic.good
        else -> semantic.caution
    }

    val values = remember(series, layerIndex) {
        series.map { pt ->
            when (layerIndex) {
                0 -> pt.hr.toDouble()
                1 -> if (pt.paceSecPerKm > 0) 600.0 - pt.paceSecPerKm.coerceIn(150, 600) else 0.0
                2 -> pt.elevationM
                else -> pt.cadence.toDouble()
            }
        }
    }
    var selectedIdx by remember(series, layerIndex) { mutableStateOf<Int?>(null) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(series, layerIndex) {
        progress.snapTo(0f)
        progress.animateTo(1f, GarnewMotion.spatialLarge())
    }

    val minVal = values.minOrNull() ?: 0.0
    val maxVal = max(values.maxOrNull() ?: 1.0, minVal + 1.0)
    val activePoint = series[selectedIdx ?: series.lastIndex]

    val readout = when (layerIndex) {
        0 -> "${activePoint.hr} bpm"
        1 -> {
            val m = activePoint.paceSecPerKm / 60
            val s = activePoint.paceSecPerKm % 60
            if (activePoint.paceSecPerKm > 0) String.format(Locale.US, "%d:%02d /km", m, s) else "—"
        }
        2 -> "${activePoint.elevationM.roundToInt()} m"
        else -> if (activePoint.cadence > 0) "${activePoint.cadence} spm" else "—"
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = String.format(Locale.US, "%.1f min", activePoint.minuteOffset),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(shape = CircleShape, color = lineColor.copy(alpha = 0.14f)) {
                Text(
                    text = readout,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = lineColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .pointerInput(series) {
                    detectHorizontalDragGestures(
                        onDragEnd = { selectedIdx = null },
                        onDragCancel = { selectedIdx = null }
                    ) { change, _ ->
                        val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                        val idx = (frac * (series.size - 1)).roundToInt().coerceIn(0, series.lastIndex)
                        if (idx != selectedIdx) {
                            selectedIdx = idx
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    }
                }
        ) {
            val h = size.height
            val stepX = size.width / (series.size - 1).coerceAtLeast(1)
            val pts = values.mapIndexed { idx, v ->
                val norm = ((v - minVal) / (maxVal - minVal)).toFloat().coerceIn(0f, 1f)
                val y = h - (0.12f + norm * 0.78f) * h * progress.value
                Offset(idx * stepX, y)
            }

            val linePath = Path()
            val areaPath = Path()
            pts.forEachIndexed { idx, pt ->
                if (idx == 0) {
                    linePath.moveTo(pt.x, pt.y)
                    areaPath.moveTo(pt.x, h)
                    areaPath.lineTo(pt.x, pt.y)
                } else {
                    val prev = pts[idx - 1]
                    val midX = (prev.x + pt.x) / 2f
                    linePath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                    areaPath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                }
            }
            areaPath.lineTo(pts.last().x, h)
            areaPath.close()

            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), Color.Transparent))
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            val idx = selectedIdx ?: series.lastIndex
            val pt = pts[idx]
            if (selectedIdx != null) {
                drawLine(lineColor.copy(alpha = 0.4f), Offset(pt.x, 0f), Offset(pt.x, h), 1.5.dp.toPx())
            }
            drawCircle(Color.White, 6.dp.toPx(), pt)
            drawCircle(lineColor, 4.dp.toPx(), pt)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.scrub_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
