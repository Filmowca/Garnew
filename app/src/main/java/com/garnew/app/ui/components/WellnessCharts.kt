package com.garnew.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.model.CaffeineCurvePoint
import com.garnew.app.domain.model.CircadianResult
import com.garnew.app.domain.model.CyclePhase
import com.garnew.app.domain.model.CycleStatusResult
import com.garnew.app.domain.model.WeightTrendPoint
import com.garnew.app.ui.theme.GarnewMotion
import com.garnew.app.ui.theme.GarnewThemeExtras
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Happy Scale / Libra-style weight trend chart: subtle raw measurement dots + smooth 7-day EMA curve
 * with touch scrubbing and CLOCK_TICK haptics.
 */
@Composable
fun WeightTrendChart(
    points: List<WeightTrendPoint>,
    privacyModeEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    val view = LocalView.current
    val primary = MaterialTheme.colorScheme.primary
    val dotMuted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val fmt = remember { DateTimeFormatter.ofPattern("d MMM") }
    var selectedIdx by remember(points) { mutableStateOf<Int?>(null) }

    val progress = remember { Animatable(0f) }
    LaunchedEffect(points) {
        progress.snapTo(0f)
        progress.animateTo(1f, GarnewMotion.spatialLarge())
    }

    val allVals = points.flatMap { listOf(it.rawKg, it.trendKg) }
    val minKg = (allVals.minOrNull() ?: 60.0) - 0.5
    val maxKg = max((allVals.maxOrNull() ?: 80.0) + 0.5, minKg + 1.5)
    val active = points[selectedIdx ?: points.lastIndex]

    Column(modifier = modifier.fillMaxWidth().privacyBlur(privacyModeEnabled)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = active.date.format(fmt),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${String.format(Locale.US, "%.1f", active.trendKg)} kg  (${stringResource(R.string.weight_raw_format, active.rawKg)})",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = primary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .pointerInput(points) {
                    detectHorizontalDragGestures(
                        onDragEnd = { selectedIdx = null },
                        onDragCancel = { selectedIdx = null }
                    ) { change, _ ->
                        val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                        val idx = (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                        if (idx != selectedIdx) {
                            selectedIdx = idx
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    }
                }
        ) {
            val h = size.height
            val stepX = size.width / (points.size - 1).coerceAtLeast(1)

            fun yFor(kg: Double): Float {
                val norm = ((kg - minKg) / (maxKg - minKg)).toFloat().coerceIn(0f, 1f)
                return h - (0.12f + norm * 0.78f) * h
            }

            // Raw daily dots
            points.forEachIndexed { idx, p ->
                drawCircle(dotMuted, 3.dp.toPx(), Offset(idx * stepX, yFor(p.rawKg)))
            }

            // Smooth EMA Bézier curve
            val emaPts = points.mapIndexed { idx, p -> Offset(idx * stepX, yFor(p.trendKg)) }
            val line = Path()
            val area = Path()
            emaPts.forEachIndexed { idx, pt ->
                if (idx == 0) {
                    line.moveTo(pt.x, pt.y)
                    area.moveTo(pt.x, h)
                    area.lineTo(pt.x, pt.y)
                } else {
                    val prev = emaPts[idx - 1]
                    val midX = (prev.x + pt.x) / 2f
                    line.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                    area.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                }
            }
            area.lineTo(emaPts.last().x, h)
            area.close()

            drawPath(area, Brush.verticalGradient(listOf(primary.copy(alpha = 0.24f * progress.value), Color.Transparent)))
            drawPath(line, primary, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

            val idx = selectedIdx ?: points.lastIndex
            val selPt = emaPts[idx]
            if (selectedIdx != null) {
                drawLine(primary.copy(alpha = 0.35f), Offset(selPt.x, 0f), Offset(selPt.x, h), 1.5.dp.toPx())
            }
            drawCircle(Color.White, 5.5.dp.toPx(), selPt)
            drawCircle(primary, 3.8.dp.toPx(), selPt)
        }
    }
}

/**
 * Pharmacokinetic caffeine decay curve (6:00 -> 24:00) with dashed 50 mg sleep threshold
 * and green/coral marker dot at the user's suggested bedtime.
 */
@Composable
fun CaffeineDecayCurveChart(
    points: List<CaffeineCurvePoint>,
    bedtimeHourDecimal: Double,
    bedtimeWarning: Boolean,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    val sem = GarnewThemeExtras.semantic
    val lineColor = if (bedtimeWarning) sem.alert else sem.good
    val thresholdColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val maxMg = max(points.maxOf { it.remainingMg }, 120.0)

    Canvas(modifier = modifier.fillMaxWidth().height(76.dp)) {
        val h = size.height
        val w = size.width
        val minHr = points.first().hourOfDay
        val hrSpan = (points.last().hourOfDay - minHr).coerceAtLeast(1.0)

        fun mapPoint(p: CaffeineCurvePoint): Offset {
            val x = (((p.hourOfDay - minHr) / hrSpan) * w).toFloat()
            val y = h - ((p.remainingMg / maxMg).toFloat().coerceIn(0f, 1f) * (h * 0.85f)) - 4.dp.toPx()
            return Offset(x, y)
        }

        // 50 mg bedtime sleep-quality threshold dashed line
        val threshY = h - ((50.0 / maxMg).toFloat().coerceIn(0f, 1f) * (h * 0.85f)) - 4.dp.toPx()
        drawLine(
            color = thresholdColor,
            start = Offset(0f, threshY),
            end = Offset(w, threshY),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
        )

        val mapped = points.map(::mapPoint)
        val line = Path()
        val area = Path()
        mapped.forEachIndexed { idx, pt ->
            if (idx == 0) {
                line.moveTo(pt.x, pt.y)
                area.moveTo(pt.x, h)
                area.lineTo(pt.x, pt.y)
            } else {
                line.lineTo(pt.x, pt.y)
                area.lineTo(pt.x, pt.y)
            }
        }
        area.lineTo(mapped.last().x, h)
        area.close()

        drawPath(area, Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)))
        drawPath(line, lineColor, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))

        // Bedtime marker dot
        val bedPt = points.minByOrNull { abs(it.hourOfDay - bedtimeHourDecimal) }?.let(::mapPoint)
        if (bedPt != null) {
            drawLine(lineColor.copy(alpha = 0.4f), Offset(bedPt.x, 0f), Offset(bedPt.x, h), 1.4.dp.toPx())
            drawCircle(Color.White, 6.dp.toPx(), bedPt)
            drawCircle(lineColor, 4.dp.toPx(), bedPt)
        }
    }
}

/**
 * 24-hour Circadian Energy Window bar with Focus Peak, Afternoon Dip, Wind-down,
 * and an animated "Now" indicator dot.
 */
@Composable
fun EnergyWindowBar(
    circadian: CircadianResult,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val nowTime = LocalTime.now()
    val nowFraction = ((nowTime.hour + nowTime.minute / 60.0) / 24.0).toFloat().coerceIn(0f, 1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
            val barH = 12.dp.toPx()
            val top = (size.height - barH) / 2f
            val r = CornerRadius(barH / 2f, barH / 2f)

            drawRoundRect(trackColor, Offset(0f, top), Size(size.width, barH), r)

            fun drawSpan(startH: Double, endH: Double, color: Color) {
                val x1 = (startH / 24.0).toFloat().coerceIn(0f, 1f) * size.width
                val x2 = (endH / 24.0).toFloat().coerceIn(0f, 1f) * size.width
                if (x2 > x1) {
                    drawRoundRect(color, Offset(x1, top), Size(x2 - x1, barH), r)
                }
            }

            drawSpan(circadian.peakStartHour, circadian.peakEndHour, sem.good)
            drawSpan(circadian.dipStartHour, circadian.dipEndHour, sem.caution)
            drawSpan(circadian.windDownStartHour, 24.0, sem.sleepRem)

            // "Now" dot
            val nowX = nowFraction * size.width
            drawCircle(Color.White, 8.dp.toPx(), Offset(nowX, size.height / 2f))
            drawCircle(primaryColor, 5.5.dp.toPx(), Offset(nowX, size.height / 2f))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "🟢 ${stringResource(R.string.energy_peak_label)} ${circadian.peakStartHour.roundToInt()}:00–${circadian.peakEndHour.roundToInt()}:00",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "🟣 ${stringResource(R.string.energy_winddown_label)} ${circadian.windDownStartHour.roundToInt()}:00",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Discreet offline Cycle Phase ring for the Health tab (opt-in, Privacy Mode aware).
 */
@Composable
fun CyclePhaseRing(
    cycle: CycleStatusResult,
    privacyModeEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val phaseColor = when (cycle.phase) {
        CyclePhase.MENSTRUAL -> sem.alert
        CyclePhase.FOLLICULAR -> sem.good
        CyclePhase.OVULATORY -> MaterialTheme.colorScheme.primary
        CyclePhase.LUTEAL -> sem.sleepRem
    }
    val frac = (cycle.dayOfCycle.toFloat() / cycle.cycleLengthDays.coerceAtLeast(1)).coerceIn(0.05f, 1f)

    Box(
        modifier = modifier.size(72.dp).privacyBlur(privacyModeEnabled),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = 8.dp.toPx()
            drawArc(track, 0f, 360f, false, style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(phaseColor, -90f, 360f * frac, false, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Text(
            text = "D${cycle.dayOfCycle}",
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.ExtraBold,
            color = phaseColor
        )
    }
}
