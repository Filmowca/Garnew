package com.garnew.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.garnew.app.domain.model.BaselineMetric
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.MetricStatus
import com.garnew.app.ui.theme.GarnewThemeExtras
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun GarnewCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    cornerRadius: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(cornerRadius),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                content = content
            )
        }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(cornerRadius),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                content = content
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun radarContainerColor(level: HealthRadarLevel): Color {
    val sem = GarnewThemeExtras.semantic
    return when (level) {
        HealthRadarLevel.NORMAL -> sem.goodContainer
        HealthRadarLevel.CAUTION -> sem.cautionContainer
        HealthRadarLevel.ALERT -> sem.alertContainer
    }
}

@Composable
fun radarContentColor(level: HealthRadarLevel): Color {
    val sem = GarnewThemeExtras.semantic
    return when (level) {
        HealthRadarLevel.NORMAL -> sem.onGoodContainer
        HealthRadarLevel.CAUTION -> sem.onCautionContainer
        HealthRadarLevel.ALERT -> sem.onAlertContainer
    }
}

@Composable
fun radarAccentColor(level: HealthRadarLevel): Color {
    val sem = GarnewThemeExtras.semantic
    return when (level) {
        HealthRadarLevel.NORMAL -> sem.good
        HealthRadarLevel.CAUTION -> sem.caution
        HealthRadarLevel.ALERT -> sem.alert
    }
}

/**
 * Pierścień postępu w stylu Whoop / Material You rysowany na natywnym Canvas.
 */
@Composable
fun MetricProgressRing(
    progress: Float,
    valueText: String,
    label: String,
    subLabel: String,
    ringColor: Color,
    modifier: Modifier = Modifier,
    ringSize: Dp = 92.dp,
    strokeWidth: Dp = 9.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "ring_progress"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(ringSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(ringSize)) {
                val strokePx = strokeWidth.toPx()
                val inset = strokePx / 2f
                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = (animatedProgress * 360f).coerceAtLeast(8f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = subLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Wizualny pasek zakresu osobistej normy (poniżej / w normie / powyżej) + ludzkie wyjaśnienie.
 */
@Composable
fun PersonalNormBar(
    metric: BaselineMetric,
    explanationPl: String,
    isFlagged: Boolean = false,
    isSevere: Boolean = false,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val accent = when {
        isSevere -> sem.alert
        isFlagged -> sem.caution
        metric.status == MetricStatus.NORMAL -> sem.good
        (metric.status == MetricStatus.ABOVE_NORMAL && metric.higherIsBetter) ||
            (metric.status == MetricStatus.BELOW_NORMAL && !metric.higherIsBetter) -> sem.good
        else -> sem.caution
    }
    val pillBg = when {
        isSevere -> sem.alertContainer
        isFlagged -> sem.cautionContainer
        accent == sem.good -> sem.goodContainer
        else -> sem.cautionContainer
    }
    val pillFg = when {
        isSevere -> sem.onAlertContainer
        isFlagged -> sem.onCautionContainer
        accent == sem.good -> sem.onGoodContainer
        else -> sem.onCautionContainer
    }

    val currentFormatted = when (metric.unit) {
        "bpm", "pkt", "kroków" -> "${metric.currentValue.roundToInt()} ${metric.unit}"
        "min" -> {
            val mins = metric.currentValue.roundToInt()
            "${mins / 60}h ${mins % 60}m"
        }
        else -> "${String.format(Locale("pl", "PL"), "%.1f", metric.currentValue)} ${metric.unit}"
    }
    val meanFormatted = when (metric.unit) {
        "bpm", "pkt", "kroków" -> "${metric.mean30d.roundToInt()} ${metric.unit}"
        "min" -> {
            val mins = metric.mean30d.roundToInt()
            "${mins / 60}h ${mins % 60}m"
        }
        else -> "${String.format(Locale("pl", "PL"), "%.1f", metric.mean30d)} ${metric.unit}"
    }

    // Pozycja markera na osi Z-score w zakresie [-2.5, +2.5] -> [0.0, 1.0]
    val markerFraction = ((metric.zScore.toFloat() + 2.5f) / 5.0f).coerceIn(0.04f, 0.96f)
    val trackBg = MaterialTheme.colorScheme.surfaceVariant
    val normalBandColor = sem.good.copy(alpha = 0.25f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = metric.labelPl,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Dziś: $currentFormatted • Twoja norma: $meanFormatted",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = metric.formattedDelta,
                containerColor = pillBg,
                contentColor = pillFg
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Pasek z zaznaczonym pasmem normy osobistej (Z od -1 do +1 -> [0.30, 0.70])
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
        ) {
            val barHeight = 8.dp.toPx()
            val centerY = size.height / 2f
            val topY = centerY - barHeight / 2f

            // Tło paska
            drawRoundRect(
                color = trackBg,
                topLeft = Offset(0f, topY),
                size = Size(size.width, barHeight),
                cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
            )
            // Pasmo osobistej normy (-1 SD .. +1 SD)
            val normLeft = size.width * 0.30f
            val normWidth = size.width * 0.40f
            drawRoundRect(
                color = normalBandColor,
                topLeft = Offset(normLeft, topY),
                size = Size(normWidth, barHeight),
                cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
            )
            // Środek (średnia 30d)
            drawLine(
                color = accent.copy(alpha = 0.45f),
                start = Offset(size.width * 0.5f, topY - 2.dp.toPx()),
                end = Offset(size.width * 0.5f, topY + barHeight + 2.dp.toPx()),
                strokeWidth = 1.5.dp.toPx()
            )
            // Marker aktualnego wyniku
            val markerX = size.width * markerFraction
            drawCircle(
                color = Color.White,
                radius = 8.dp.toPx(),
                center = Offset(markerX, centerY)
            )
            drawCircle(
                color = accent,
                radius = 6.dp.toPx(),
                center = Offset(markerX, centerY)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Poniżej normy",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Twoja norma",
                style = MaterialTheme.typography.labelSmall,
                color = sem.good
            )
            Text(
                text = "Powyżej normy",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = explanationPl,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Wykres liniowy trendu w Canvas z zaznaczonym pasmem osobistej normy (mean ± SD).
 */
@Composable
fun TrendLineChart(
    values: List<Double>,
    dates: List<String>,
    lineColor: Color,
    bandLow: Double? = null,
    bandHigh: Double? = null,
    unit: String,
    modifier: Modifier = Modifier
) {
    if (values.size < 2) {
        Text(
            text = "Za mało punktów danych do wyświetlenia wykresu.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val minVal = min(values.min(), bandLow ?: values.min())
    val maxVal = max(values.max(), bandHigh ?: values.max())
    val range = (maxVal - minVal).coerceAtLeast(1.0)
    val paddedMin = minVal - range * 0.12
    val paddedMax = maxVal + range * 0.12
    val totalRange = (paddedMax - paddedMin).coerceAtLeast(1.0)

    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val bandColor = lineColor.copy(alpha = 0.14f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            val w = size.width
            val h = size.height
            val stepX = w / (values.size - 1).coerceAtLeast(1)

            fun yFor(v: Double): Float {
                val frac = ((v - paddedMin) / totalRange).toFloat().coerceIn(0f, 1f)
                return h - frac * h
            }

            // Poziome linie siatki
            listOf(0.2f, 0.5f, 0.8f).forEach { frac ->
                drawLine(
                    color = gridColor,
                    start = Offset(0f, h * frac),
                    end = Offset(w, h * frac),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Pasmo osobistej normy
            if (bandLow != null && bandHigh != null) {
                val topY = yFor(bandHigh)
                val bottomY = yFor(bandLow)
                drawRoundRect(
                    color = bandColor,
                    topLeft = Offset(0f, topY),
                    size = Size(w, (bottomY - topY).coerceAtLeast(4f)),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }

            val linePath = Path()
            val fillPath = Path()
            val points = values.mapIndexed { idx, v -> Offset(idx * stepX, yFor(v)) }

            points.forEachIndexed { idx, pt ->
                if (idx == 0) {
                    linePath.moveTo(pt.x, pt.y)
                    fillPath.moveTo(pt.x, h)
                    fillPath.lineTo(pt.x, pt.y)
                } else {
                    val prev = points[idx - 1]
                    val midX = (prev.x + pt.x) / 2f
                    linePath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                    fillPath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                }
            }
            fillPath.lineTo(points.last().x, h)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
            )

            // Punkty (w widoku 7-dniowym wszystkie, w 30-dniowym co kilka + ostatni)
            val stride = if (values.size <= 10) 1 else 5
            points.forEachIndexed { idx, pt ->
                if (idx % stride == 0 || idx == points.lastIndex) {
                    drawCircle(
                        color = lineColor,
                        radius = if (idx == points.lastIndex) 5.dp.toPx() else 3.2.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = dates.firstOrNull().orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Śr. ${String.format(Locale("pl", "PL"), "%.1f", values.average())} $unit",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = lineColor
            )
            Text(
                text = dates.lastOrNull().orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Wykres faz snu (Głęboki / REM / Płytki / Czuwanie) jako skumulowane słupki na Canvas.
 */
@Composable
fun SleepStagesChart(
    metrics: List<DailyMetric>,
    goalMinutes: Int,
    modifier: Modifier = Modifier
) {
    if (metrics.isEmpty()) return
    val sem = GarnewThemeExtras.semantic
    val maxMinutes = max(metrics.maxOf { it.sleepDurationMin + it.awakeMin }, goalMinutes + 45).coerceAtLeast(360)
    val goalLineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
    val shortDateFmt = DateTimeFormatter.ofPattern("dd.MM")

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val count = metrics.size
            val slotWidth = size.width / count.coerceAtLeast(1)
            val barWidth = (slotWidth * 0.62f).coerceIn(5.dp.toPx(), 24.dp.toPx())
            val h = size.height

            // Linia celu snu
            val goalY = h - (goalMinutes.toFloat() / maxMinutes.toFloat()) * h
            drawLine(
                color = goalLineColor,
                start = Offset(0f, goalY),
                end = Offset(size.width, goalY),
                strokeWidth = 1.5.dp.toPx()
            )

            metrics.forEachIndexed { idx, m ->
                val centerX = idx * slotWidth + slotWidth / 2f
                val leftX = centerX - barWidth / 2f
                var currentBottom = h

                fun drawSegment(minutes: Int, color: Color) {
                    if (minutes <= 0) return
                    val segHeight = (minutes.toFloat() / maxMinutes.toFloat()) * h
                    val top = (currentBottom - segHeight).coerceAtLeast(0f)
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(leftX, top),
                        size = Size(barWidth, (currentBottom - top).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    currentBottom = top
                }

                drawSegment(m.deepSleepMin, sem.sleepDeep)
                drawSegment(m.remSleepMin, sem.sleepRem)
                drawSegment(m.lightSleepMin, sem.sleepLight)
                drawSegment(m.awakeMin, sem.sleepAwake)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = metrics.first().date.format(shortDateFmt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Cel: ${goalMinutes / 60}h ${goalMinutes % 60}m",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = metrics.last().date.format(shortDateFmt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LegendDot(color = sem.sleepDeep, label = "Głęboki")
            LegendDot(color = sem.sleepRem, label = "REM")
            LegendDot(color = sem.sleepLight, label = "Płytki")
            LegendDot(color = sem.sleepAwake, label = "Czuwanie")
        }
    }
}

/**
 * Podwójny wykres Body Battery (linia poranna) i Stres dzienny (słupki) na Canvas.
 */
@Composable
fun StressBodyBatteryChart(
    metrics: List<DailyMetric>,
    modifier: Modifier = Modifier
) {
    if (metrics.size < 2) return
    val sem = GarnewThemeExtras.semantic
    val bbColor = sem.good
    val stressColor = sem.caution.copy(alpha = 0.65f)
    val shortDateFmt = DateTimeFormatter.ofPattern("dd.MM")

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
        ) {
            val h = size.height
            val count = metrics.size
            val slotW = size.width / count.coerceAtLeast(1)
            val barW = (slotW * 0.48f).coerceIn(4.dp.toPx(), 18.dp.toPx())

            // Słupki stresu (0..100)
            metrics.forEachIndexed { idx, m ->
                val barH = (m.avgStress.coerceIn(0, 100) / 100f) * h
                val x = idx * slotW + (slotW - barW) / 2f
                drawRoundRect(
                    color = stressColor,
                    topLeft = Offset(x, h - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }

            // Krzywa porannego Body Battery (0..100)
            val path = Path()
            val pts = metrics.mapIndexed { idx, m ->
                val x = idx * slotW + slotW / 2f
                val y = h - (m.bodyBatteryMorning.coerceIn(0, 100) / 100f) * h
                Offset(x, y)
            }
            pts.forEachIndexed { idx, pt ->
                if (idx == 0) path.moveTo(pt.x, pt.y) else {
                    val prev = pts[idx - 1]
                    val midX = (prev.x + pt.x) / 2f
                    path.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                }
            }
            drawPath(
                path = path,
                color = bbColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            pts.lastOrNull()?.let { last ->
                drawCircle(color = bbColor, radius = 5.dp.toPx(), center = last)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = metrics.first().date.format(shortDateFmt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                LegendDot(color = bbColor, label = "Body Battery")
                LegendDot(color = sem.caution, label = "Stres")
            }
            Text(
                text = metrics.last().date.format(shortDateFmt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
