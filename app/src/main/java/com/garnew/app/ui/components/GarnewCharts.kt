package com.garnew.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MoodBad
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Pool
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Sick
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.domain.model.BaselineMetric
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.FitnessPillar
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.HrvStatusCategory
import com.garnew.app.domain.model.HrvStatusResult
import com.garnew.app.domain.model.LoadFocusResult
import com.garnew.app.domain.model.MetricOrigin
import com.garnew.app.domain.model.MetricStatus
import com.garnew.app.domain.model.MuscleGroup
import com.garnew.app.domain.model.MuscleRecoveryStatus
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.ui.theme.AnimatedIntCounter
import com.garnew.app.ui.theme.GarnewMotion
import com.garnew.app.ui.theme.GarnewThemeExtras
import com.garnew.app.ui.theme.expressiveEntrance
import com.garnew.app.ui.theme.expressivePressScale
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Standardized Material 3 Expressive containment tokens used across all 4 tabs and sheets.
 */
object GarnewTokens {
    val HeroRadius = 32.dp
    val CardRadius = 26.dp
    val TileRadius = 22.dp
    val CardPadding = PaddingValues(18.dp)
    val CompactTilePadding = PaddingValues(horizontal = 15.dp, vertical = 14.dp)
}

/**
 * Compact transparency badge shown inside expanded detail sheets / accordions
 * indicating whether a value comes directly from Garmin Personal API or local calculation.
 */
@Composable
fun DataOriginBadge(
    origin: MetricOrigin,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val isApi = origin == MetricOrigin.GARMIN_API
    val bg = if (isApi) sem.goodContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surfaceContainerHighest
    val fg = if (isApi) sem.onGoodContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isApi) Icons.Rounded.CloudDone else Icons.Rounded.Functions,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = stringResource(if (isApi) R.string.origin_garmin_api else R.string.origin_calculated),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun GarnewCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    cornerRadius: Dp = GarnewTokens.CardRadius,
    contentPadding: PaddingValues = GarnewTokens.CardPadding,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
    entranceIndex: Int? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val baseModifier = modifier
        .fillMaxWidth()
        .then(if (entranceIndex != null) Modifier.expressiveEntrance(entranceIndex) else Modifier)
        .then(if (onClick != null) Modifier.expressivePressScale(onClick = onClick) else Modifier)

    Card(
        modifier = baseModifier,
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Editorial section header creating clear visual chunking and breathing room between cognitive groups.
 */
@Composable
fun GarnewSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    badgeText: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Unified top header inside cards: 34.dp tonal icon badge + crisp title/subtitle + trailing pill/action.
 */
@Composable
fun GarnewCardHeader(
    title: String,
    icon: ImageVector,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconContainerColor: Color = iconTint.copy(alpha = 0.14f),
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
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
                color = iconContainerColor,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DetailsPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.expressivePressScale(pressedScale = 0.93f, onClick = onClick),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                contentDescription = stringResource(R.string.details_pill),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = stringResource(R.string.details_pill),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarnewDetailBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            content()
        }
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
 * Material 3 Expressive Wavy Progress Bar rendered smoothly on Compose Canvas.
 */
@Composable
fun WavyProgressBar(
    progress: Float,
    activeColor: Color,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
    amplitudeDp: Dp = 3.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = GarnewMotion.spatialLarge(),
        label = "wavy_progress"
    )
    val infinite = rememberInfiniteTransition(label = "wavy_phase")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val midY = size.height / 2f
        val strokePx = 4.dp.toPx()
        val amp = amplitudeDp.toPx()
        val fillEndX = (size.width * animatedProgress).coerceIn(0f, size.width)

        // Straight subtle track ahead of progress
        if (fillEndX < size.width) {
            drawLine(
                color = trackColor,
                start = Offset((fillEndX + 4.dp.toPx()).coerceAtMost(size.width), midY),
                end = Offset(size.width, midY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }

        // Animated sinusoidal wave for filled progress
        if (fillEndX > 2f) {
            val waveLen = 22.dp.toPx()
            val path = Path()
            val step = 3f
            var x = 0f
            while (x <= fillEndX) {
                val edgeTaper = min(1f, min(x / 10f, (fillEndX - x) / 10f)).coerceIn(0f, 1f)
                val y = midY + sin((x / waveLen) * (2.0 * PI).toFloat() - phase) * amp * edgeTaper
                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                x += step
            }
            path.lineTo(fillEndX, midY)
            drawPath(
                path = path,
                color = activeColor,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Large thick animated Hero Readiness Ring with gradient sweep and tabular animated counter.
 */
@Composable
fun HeroReadinessRing(
    score: Int,
    accentColor: Color,
    secondaryColor: Color,
    statusPillText: String,
    pillContainer: Color,
    pillContent: Color,
    modifier: Modifier = Modifier,
    ringSize: Dp = 176.dp,
    strokeWidth: Dp = 16.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (score / 100f).coerceIn(0.05f, 1f),
        animationSpec = GarnewMotion.spatialLarge(),
        label = "hero_ring_progress"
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
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(secondaryColor, accentColor, accentColor)
                    ),
                    startAngle = 135f,
                    sweepAngle = (animatedProgress * 270f).coerceAtLeast(10f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedIntCounter(
                    targetValue = score,
                    suffix = "%",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.ring_readiness),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        StatusPill(
            text = statusPillText,
            containerColor = pillContainer,
            contentColor = pillContent
        )
    }
}

/**
 * Miniature proportional sleep-stages bar for the Today Bento Sleep tile.
 */
@Composable
fun MiniSleepStagesStrip(
    deepMin: Int,
    remMin: Int,
    lightMin: Int,
    awakeMin: Int,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val total = (deepMin + remMin + lightMin + awakeMin).coerceAtLeast(1).toFloat()
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(deepMin, remMin, lightMin) {
        reveal.animateTo(1f, GarnewMotion.spatialLarge())
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(CircleShape)
    ) {
        val w = size.width * reveal.value
        val gap = 2.dp.toPx()
        var x = 0f
        listOf(
            deepMin to sem.sleepDeep,
            remMin to sem.sleepRem,
            lightMin to sem.sleepLight,
            awakeMin to sem.sleepAwake
        ).forEach { (mins, color) ->
            if (mins > 0) {
                val segW = ((mins / total) * w - gap).coerceAtLeast(3f)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, 0f),
                    size = Size(segW, size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
                x += segW + gap
            }
        }
    }
}

/**
 * Graphical Slower <- | -> Faster gauge for Fitness Age Aging Pace (e.g. 0.85x).
 */
@Composable
fun AgingPaceSlider(
    pace: Double,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    // Map pace [0.65 .. 1.35] -> [0f .. 1f], where 1.0x = 0.5f center
    val targetFrac = ((pace.toFloat() - 0.65f) / 0.70f).coerceIn(0.05f, 0.95f)
    val animatedFrac by animateFloatAsState(
        targetValue = targetFrac,
        animationSpec = GarnewMotion.spatialLarge(),
        label = "aging_pace_dot"
    )
    val dotColor = when {
        pace <= 0.95 -> sem.good
        pace >= 1.06 -> sem.alert
        else -> sem.caution
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
        ) {
            val midY = size.height / 2f
            val barH = 8.dp.toPx()
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(sem.good.copy(alpha = 0.45f), sem.caution.copy(alpha = 0.35f), sem.alert.copy(alpha = 0.45f))
                ),
                topLeft = Offset(0f, midY - barH / 2f),
                size = Size(size.width, barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f)
            )
            // Center 1.0x tick
            drawLine(
                color = Color.White.copy(alpha = 0.7f),
                start = Offset(size.width / 2f, midY - barH),
                end = Offset(size.width / 2f, midY + barH),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            val cx = size.width * animatedFrac
            drawCircle(color = Color.White, radius = 8.5.dp.toPx(), center = Offset(cx, midY))
            drawCircle(color = dotColor, radius = 6.dp.toPx(), center = Offset(cx, midY))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "← ${stringResource(R.string.pace_slower)}",
                style = MaterialTheme.typography.labelSmall,
                color = sem.good
            )
            Text(
                text = "1.0x",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${stringResource(R.string.pace_faster)} →",
                style = MaterialTheme.typography.labelSmall,
                color = sem.alert
            )
        }
    }
}

/**
 * Tornado / Diverging Bar for each Fitness Age Pillar:
 * Negative impact (younger) extends LEFT in green; positive impact (older) extends RIGHT in coral.
 */
@Composable
fun DivergingPillarRow(
    pillar: FitnessPillar,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val isGood = pillar.ageImpactYears <= 0.0
    val barColor = if (isGood) sem.good else sem.alert
    val normalizedMag = (abs(pillar.ageImpactYears).toFloat() / 2.5f).coerceIn(0.06f, 1f)
    val animatedMag by animateFloatAsState(
        targetValue = normalizedMag,
        animationSpec = GarnewMotion.spatialLarge(),
        label = "pillar_bar_${pillar.id}"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .expressivePressScale(pressedScale = 0.97f, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = barColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = pillar.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = pillar.formattedImpact,
                containerColor = if (isGood) sem.goodContainer else sem.alertContainer,
                contentColor = if (isGood) sem.onGoodContainer else sem.onAlertContainer
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        ) {
            val midX = size.width / 2f
            val h = size.height
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, 1.dp.toPx()),
                size = Size(size.width, h - 2.dp.toPx()),
                cornerRadius = CornerRadius(h / 2f, h / 2f)
            )
            val barW = (midX * 0.92f) * animatedMag
            val leftX = if (isGood) midX - barW else midX
            drawRoundRect(
                color = barColor,
                topLeft = Offset(leftX, 0f),
                size = Size(barW.coerceAtLeast(6.dp.toPx()), h),
                cornerRadius = CornerRadius(h / 2f, h / 2f)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(midX, 0f),
                end = Offset(midX, h),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}

/**
 * Compact Visual-First Personal Norm Slider (no paragraphs; tap opens detail BottomSheet).
 */
@Composable
fun CompactNormSlider(
    metric: BaselineMetric,
    isFlagged: Boolean = false,
    isSevere: Boolean = false,
    onClick: () -> Unit,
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

    val locale = Locale.getDefault()
    val currentFormatted = when (metric.key) {
        "rhr", "nightStress", "steps" -> "${metric.currentValue.roundToInt()} ${metric.unit}"
        "sleep" -> ReadinessEngine.formatDuration(metric.currentValue.roundToInt())
        else -> "${String.format(locale, "%.1f", metric.currentValue)} ${metric.unit}"
    }

    val targetFraction = ((metric.zScore.toFloat() + 2.5f) / 5.0f).coerceIn(0.05f, 0.95f)
    val animatedMarker by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = GarnewMotion.spatialLarge(),
        label = "norm_marker_${metric.key}"
    )
    val trackBg = MaterialTheme.colorScheme.surfaceVariant
    val normalBandColor = sem.good.copy(alpha = 0.28f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .expressivePressScale(pressedScale = 0.97f, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = metric.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = currentFormatted,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(
                text = metric.formattedDelta,
                containerColor = pillBg,
                contentColor = pillFg
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
        ) {
            val barH = 8.dp.toPx()
            val midY = size.height / 2f
            drawRoundRect(
                color = trackBg,
                topLeft = Offset(0f, midY - barH / 2f),
                size = Size(size.width, barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f)
            )
            drawRoundRect(
                color = normalBandColor,
                topLeft = Offset(size.width * 0.30f, midY - barH / 2f),
                size = Size(size.width * 0.40f, barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f)
            )
            val markerX = size.width * animatedMarker
            drawCircle(color = Color.White, radius = 7.5.dp.toPx(), center = Offset(markerX, midY))
            drawCircle(color = accent, radius = 5.5.dp.toPx(), center = Offset(markerX, midY))
        }
    }
}

/**
 * Expressive Shape-Morphing Filter Chip:
 * Morphs corner radius between `14.dp` (unselected) and `28.dp` full pill (selected),
 * with animated check icon, spring color shift, and subtle haptic feedback.
 */
@Composable
fun ExpressiveFilterChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedContainer: Color = MaterialTheme.colorScheme.primaryContainer,
    selectedContent: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 26.dp else 14.dp,
        animationSpec = GarnewMotion.spatialSmall(),
        label = "chip_morph_radius"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) selectedContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = GarnewMotion.effects(),
        label = "chip_bg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) selectedContent else MaterialTheme.colorScheme.onSurface,
        animationSpec = GarnewMotion.effects(),
        label = "chip_fg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) selectedContent.copy(alpha = 0.25f) else Color.Transparent,
        animationSpec = GarnewMotion.effects(),
        label = "chip_border"
    )

    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .expressivePressScale(pressedScale = 0.94f, onClick = onClick)
            .border(1.dp, borderColor, shape),
        shape = shape,
        color = bgColor,
        contentColor = fgColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AnimatedVisibility(
                visible = selected,
                enter = fadeIn(GarnewMotion.effects()) + expandHorizontally(GarnewMotion.spatialSmall()),
                exit = fadeOut(GarnewMotion.effects()) + shrinkHorizontally(GarnewMotion.spatialSmall())
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (!selected) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Visual comparison bar (`With tag` vs `Without`) for Journal correlation cards.
 */
@Composable
fun MiniComparisonBar(
    deltaPercent: Double,
    isPositive: Boolean,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val baseFrac = 0.65f
    val withFrac = (baseFrac + (deltaPercent.toFloat() / 100f)).coerceIn(0.18f, 0.98f)
    val animWith by animateFloatAsState(
        targetValue = withFrac,
        animationSpec = GarnewMotion.spatialLarge(),
        label = "comp_with"
    )
    val activeColor = if (isPositive) sem.good else sem.alert
    val mutedColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.with_habit),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(62.dp)
            )
            Canvas(modifier = Modifier.weight(1f).height(8.dp)) {
                drawRoundRect(
                    color = activeColor,
                    size = Size(size.width * animWith, size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.without_habit),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(62.dp)
            )
            Canvas(modifier = Modifier.weight(1f).height(8.dp)) {
                drawRoundRect(
                    color = mutedColor,
                    size = Size(size.width * baseFrac, size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
            }
        }
    }
}

/**
 * Interactive Touch-Scrubbable Sleep Stages Bar Chart with animated bar growth + CLOCK_TICK haptic.
 */
@Composable
fun InteractiveSleepStagesChart(
    metrics: List<DailyMetric>,
    goalMinutes: Int,
    modifier: Modifier = Modifier
) {
    if (metrics.isEmpty()) return
    val sem = GarnewThemeExtras.semantic
    val view = LocalView.current
    val maxMinutes = max(metrics.maxOf { it.sleepDurationMin + it.awakeMin }, goalMinutes + 45).coerceAtLeast(360)
    val goalLineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    val shortDateFmt = DateTimeFormatter.ofPattern("dd.MM")

    val grow = remember(metrics.size) { Animatable(0f) }
    LaunchedEffect(metrics.size, metrics.lastOrNull()?.date) {
        grow.snapTo(0f)
        grow.animateTo(1f, GarnewMotion.spatialLarge())
    }

    var selectedIdx by remember(metrics.size) { mutableStateOf<Int?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        // Touch-scrub tooltip pill
        val active = selectedIdx?.let { metrics.getOrNull(it) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (active != null) {
                StatusPill(
                    text = "${active.date.format(shortDateFmt)} • ${ReadinessEngine.formatDuration(active.sleepDurationMin)} (D ${active.deepSleepMin}m / R ${active.remSleepMin}m)",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            } else {
                Text(
                    text = stringResource(R.string.scrub_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .pointerInput(metrics) {
                    detectTapGestures { offset ->
                        val idx = ((offset.x / size.width) * metrics.size).toInt().coerceIn(0, metrics.lastIndex)
                        if (selectedIdx != idx) {
                            selectedIdx = idx
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    }
                }
                .pointerInput(metrics) {
                    detectHorizontalDragGestures(
                        onDragEnd = { selectedIdx = null },
                        onDragCancel = { selectedIdx = null }
                    ) { change, _ ->
                        val idx = ((change.position.x / size.width) * metrics.size).toInt().coerceIn(0, metrics.lastIndex)
                        if (selectedIdx != idx) {
                            selectedIdx = idx
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    }
                }
        ) {
            val count = metrics.size
            val slotWidth = size.width / count.coerceAtLeast(1)
            val barWidth = (slotWidth * 0.64f).coerceIn(5.dp.toPx(), 26.dp.toPx())
            val h = size.height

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
                val dimmed = selectedIdx != null && selectedIdx != idx
                val alphaFactor = if (dimmed) 0.35f else 1f
                var currentBottom = h

                fun drawSegment(minutes: Int, color: Color) {
                    if (minutes <= 0) return
                    val segHeight = (minutes.toFloat() / maxMinutes.toFloat()) * h * grow.value
                    val top = (currentBottom - segHeight).coerceAtLeast(0f)
                    drawRoundRect(
                        color = color.copy(alpha = alphaFactor),
                        topLeft = Offset(leftX, top),
                        size = Size(barWidth, (currentBottom - top).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    currentBottom = top
                }

                drawSegment(m.deepSleepMin, sem.sleepDeep)
                drawSegment(m.remSleepMin, sem.sleepRem)
                drawSegment(m.lightSleepMin, sem.sleepLight)
                drawSegment(m.awakeMin, sem.sleepAwake)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LegendDot(color = sem.sleepDeep, label = stringResource(R.string.stage_deep))
            LegendDot(color = sem.sleepRem, label = stringResource(R.string.stage_rem))
            LegendDot(color = sem.sleepLight, label = stringResource(R.string.stage_light))
            LegendDot(color = sem.sleepAwake, label = stringResource(R.string.stage_awake))
        }
    }
}

/**
 * Interactive Touch-Scrubbable Bézier Trend Chart with shaded 30d personal norm band & haptic tooltip.
 */
@Composable
fun InteractiveTrendLineChart(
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
            text = stringResource(R.string.not_enough_chart_data),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val view = LocalView.current
    val minVal = min(values.min(), bandLow ?: values.min())
    val maxVal = max(values.max(), bandHigh ?: values.max())
    val range = (maxVal - minVal).coerceAtLeast(1.0)
    val paddedMin = minVal - range * 0.14
    val paddedMax = maxVal + range * 0.14
    val totalRange = (paddedMax - paddedMin).coerceAtLeast(1.0)

    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val bandColor = lineColor.copy(alpha = 0.14f)

    val progress = remember(values.size) { Animatable(0f) }
    LaunchedEffect(values.size, values.lastOrNull()) {
        progress.snapTo(0f)
        progress.animateTo(1f, GarnewMotion.spatialLarge())
    }

    var selectedIdx by remember(values.size) { mutableStateOf<Int?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        val activeIdx = selectedIdx
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (activeIdx != null) {
                val valStr = String.format(Locale.getDefault(), "%.1f", values[activeIdx])
                StatusPill(
                    text = "${dates.getOrElse(activeIdx) { "" }} • $valStr $unit",
                    containerColor = lineColor.copy(alpha = 0.18f),
                    contentColor = lineColor
                )
            } else {
                Text(
                    text = stringResource(
                        R.string.avg_label_format,
                        String.format(Locale.getDefault(), "%.1f", values.average()),
                        unit
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = lineColor
                )
            }
            Text(
                text = "${dates.firstOrNull().orEmpty()} – ${dates.lastOrNull().orEmpty()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .pointerInput(values) {
                    detectTapGestures { offset ->
                        val idx = ((offset.x / size.width) * (values.size - 1)).roundToInt().coerceIn(0, values.lastIndex)
                        if (selectedIdx != idx) {
                            selectedIdx = idx
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    }
                }
                .pointerInput(values) {
                    detectHorizontalDragGestures(
                        onDragEnd = { selectedIdx = null },
                        onDragCancel = { selectedIdx = null }
                    ) { change, _ ->
                        val idx = ((change.position.x / size.width) * (values.size - 1)).roundToInt().coerceIn(0, values.lastIndex)
                        if (selectedIdx != idx) {
                            selectedIdx = idx
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val stepX = w / (values.size - 1).coerceAtLeast(1)

            fun yFor(v: Double): Float {
                val frac = ((v - paddedMin) / totalRange).toFloat().coerceIn(0f, 1f)
                return h - frac * h * progress.value
            }

            listOf(0.25f, 0.55f, 0.85f).forEach { frac ->
                drawLine(gridColor, Offset(0f, h * frac), Offset(w, h * frac), 1.dp.toPx())
            }

            if (bandLow != null && bandHigh != null) {
                val topY = h - (((bandHigh - paddedMin) / totalRange).toFloat().coerceIn(0f, 1f)) * h
                val bottomY = h - (((bandLow - paddedMin) / totalRange).toFloat().coerceIn(0f, 1f)) * h
                drawRoundRect(
                    color = bandColor,
                    topLeft = Offset(0f, topY),
                    size = Size(w, (bottomY - topY).coerceAtLeast(4f)),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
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
                brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.24f), Color.Transparent))
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Active scrubbed indicator or latest point
            val highlightIdx = selectedIdx ?: points.lastIndex
            val pt = points[highlightIdx]
            if (selectedIdx != null) {
                drawLine(
                    color = lineColor.copy(alpha = 0.45f),
                    start = Offset(pt.x, 0f),
                    end = Offset(pt.x, h),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
            drawCircle(color = Color.White, radius = 6.5.dp.toPx(), center = pt)
            drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = pt)
        }
    }
}

/**
 * Interactive Gradient Area Chart for Body Battery & Stress with touch scrubbing.
 */
@Composable
fun InteractiveStressBatteryAreaChart(
    metrics: List<DailyMetric>,
    modifier: Modifier = Modifier
) {
    if (metrics.size < 2) return
    val sem = GarnewThemeExtras.semantic
    val view = LocalView.current
    val bbColor = sem.good
    val stressColor = sem.caution
    val shortDateFmt = DateTimeFormatter.ofPattern("dd.MM")

    val progress = remember(metrics.size) { Animatable(0f) }
    LaunchedEffect(metrics.size, metrics.lastOrNull()?.date) {
        progress.snapTo(0f)
        progress.animateTo(1f, GarnewMotion.spatialLarge())
    }

    var selectedIdx by remember(metrics.size) { mutableStateOf<Int?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        val active = selectedIdx?.let { metrics.getOrNull(it) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (active != null) {
                StatusPill(
                    text = "${active.date.format(shortDateFmt)} • BB ${active.bodyBatteryMorning} / S ${active.avgStress}",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LegendDot(color = bbColor, label = stringResource(R.string.legend_body_battery))
                    LegendDot(color = stressColor, label = stringResource(R.string.legend_stress))
                }
            }
            Text(
                text = "${metrics.first().date.format(shortDateFmt)} – ${metrics.last().date.format(shortDateFmt)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
                .pointerInput(metrics) {
                    detectTapGestures { offset ->
                        val idx = ((offset.x / size.width) * (metrics.size - 1)).roundToInt().coerceIn(0, metrics.lastIndex)
                        if (selectedIdx != idx) {
                            selectedIdx = idx
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    }
                }
                .pointerInput(metrics) {
                    detectHorizontalDragGestures(
                        onDragEnd = { selectedIdx = null },
                        onDragCancel = { selectedIdx = null }
                    ) { change, _ ->
                        val idx = ((change.position.x / size.width) * (metrics.size - 1)).roundToInt().coerceIn(0, metrics.lastIndex)
                        if (selectedIdx != idx) {
                            selectedIdx = idx
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    }
                }
        ) {
            val h = size.height
            val stepX = size.width / (metrics.size - 1).coerceAtLeast(1)

            fun buildCurves(selector: (DailyMetric) -> Int): Pair<Path, Path> {
                val line = Path()
                val area = Path()
                val pts = metrics.mapIndexed { idx, m ->
                    val y = h - (selector(m).coerceIn(0, 100) / 100f) * h * progress.value
                    Offset(idx * stepX, y)
                }
                pts.forEachIndexed { idx, pt ->
                    if (idx == 0) {
                        line.moveTo(pt.x, pt.y)
                        area.moveTo(pt.x, h)
                        area.lineTo(pt.x, pt.y)
                    } else {
                        val prev = pts[idx - 1]
                        val midX = (prev.x + pt.x) / 2f
                        line.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                        area.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                    }
                }
                area.lineTo(pts.last().x, h)
                area.close()
                return line to area
            }

            val (bbLine, bbArea) = buildCurves { it.bodyBatteryMorning }
            val (stLine, stArea) = buildCurves { it.avgStress }

            drawPath(
                path = bbArea,
                brush = Brush.verticalGradient(listOf(bbColor.copy(alpha = 0.30f), Color.Transparent))
            )
            drawPath(
                path = stArea,
                brush = Brush.verticalGradient(listOf(stressColor.copy(alpha = 0.24f), Color.Transparent))
            )
            drawPath(bbLine, bbColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            drawPath(stLine, stressColor, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))

            val idx = selectedIdx ?: metrics.lastIndex
            val x = idx * stepX
            val bbY = h - (metrics[idx].bodyBatteryMorning / 100f) * h * progress.value
            val stY = h - (metrics[idx].avgStress / 100f) * h * progress.value
            if (selectedIdx != null) {
                drawLine(bbColor.copy(alpha = 0.4f), Offset(x, 0f), Offset(x, h), 1.5.dp.toPx())
            }
            drawCircle(Color.White, 6.dp.toPx(), Offset(x, bbY))
            drawCircle(bbColor, 4.dp.toPx(), Offset(x, bbY))
            drawCircle(Color.White, 5.dp.toPx(), Offset(x, stY))
            drawCircle(stressColor, 3.5.dp.toPx(), Offset(x, stY))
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

/** Maps canonical habit, symptom, and activity keys to expressive Material icons. */
fun iconForTagKey(keyOrLabel: String): ImageVector = when (CanonicalTags.canonicalize(keyOrLabel)) {
    CanonicalTags.HABIT_LATE_DINNER -> Icons.Rounded.Restaurant
    CanonicalTags.HABIT_COFFEE_15 -> Icons.Rounded.LocalCafe
    CanonicalTags.HABIT_ALCOHOL -> Icons.Rounded.LocalBar
    CanonicalTags.HABIT_WALK -> Icons.AutoMirrored.Rounded.DirectionsWalk
    CanonicalTags.HABIT_WORKOUT -> Icons.Rounded.FitnessCenter
    CanonicalTags.HABIT_MAGNESIUM -> Icons.Rounded.Medication
    CanonicalTags.HABIT_SCREEN_BED -> Icons.Rounded.PhoneAndroid
    CanonicalTags.HABIT_HIGH_STRESS -> Icons.Rounded.Bolt
    CanonicalTags.SYM_SORE_THROAT -> Icons.Rounded.Sick
    CanonicalTags.SYM_COLD -> Icons.Rounded.Air
    CanonicalTags.SYM_FEVER -> Icons.Rounded.Thermostat
    CanonicalTags.SYM_ALLERGY -> Icons.Rounded.Air
    CanonicalTags.SYM_STRESS_FATIGUE -> Icons.Rounded.Psychology
    CanonicalTags.SYM_HANGOVER -> Icons.Rounded.LocalBar
    CanonicalTags.SYM_MUSCLE_ACHE -> Icons.Rounded.FitnessCenter
    CanonicalTags.SYM_HEADACHE -> Icons.Rounded.MoodBad
    else -> Icons.Rounded.Tag
}

fun iconForActivityType(type: String): ImageVector = when {
    type.contains("run", true) || type.contains("bieg", true) -> Icons.AutoMirrored.Rounded.DirectionsRun
    type.contains("walk", true) || type.contains("spacer", true) || type.contains("marsz", true) -> Icons.AutoMirrored.Rounded.DirectionsWalk
    type.contains("cycl", true) || type.contains("rower", true) -> Icons.AutoMirrored.Rounded.DirectionsBike
    type.contains("swim", true) || type.contains("pływ", true) -> Icons.Rounded.Pool
    type.contains("yoga", true) || type.contains("joga", true) || type.contains("mobil", true) -> Icons.Rounded.SelfImprovement
    type.contains("sleep", true) || type.contains("sen", true) -> Icons.Rounded.Bedtime
    else -> Icons.Rounded.FitnessCenter
}

// =============================================================================
// v1.2.0: Compact High-Density Today Dashboard Visualizations
// =============================================================================

/**
 * Compact 96.dp animated M3 Expressive Readiness Ring designed for horizontal above-the-fold Hero.
 */
@Composable
fun CompactReadinessRing(
    score: Int,
    accentColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
    ringSize: Dp = 94.dp
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val progress = remember { Animatable(0f) }
    LaunchedEffect(score) {
        progress.animateTo(
            targetValue = (score / 100f).coerceIn(0.04f, 1f),
            animationSpec = GarnewMotion.spatialLarge()
        )
    }

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(ringSize)) {
            val strokePx = 10.5.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(accentColor, secondaryColor, accentColor)),
                startAngle = -90f,
                sweepAngle = 360f * progress.value,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedIntCounter(
                targetValue = score,
                suffix = "%",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.ring_readiness),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/**
 * Ultra-lightweight 7-day smooth Bézier sparkline with glowing end-dot for compact Bento tiles.
 */
@Composable
fun MiniSparkline(
    values: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 24.dp
) {
    if (values.size < 2) return
    val minVal = values.minOrNull() ?: 0f
    val maxVal = values.maxOrNull() ?: 1f
    val span = (maxVal - minVal).coerceAtLeast(1f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val w = size.width
        val h = size.height
        val padY = 4.dp.toPx()
        val usableH = (h - padY * 2f).coerceAtLeast(4f)
        val stepX = w / (values.size - 1).coerceAtLeast(1)

        val pts = values.mapIndexed { idx, v ->
            val norm = ((v - minVal) / span).coerceIn(0f, 1f)
            Offset(idx * stepX, h - padY - norm * usableH)
        }
        val line = Path()
        val area = Path()
        pts.forEachIndexed { idx, pt ->
            if (idx == 0) {
                line.moveTo(pt.x, pt.y)
                area.moveTo(pt.x, h)
                area.lineTo(pt.x, pt.y)
            } else {
                val prev = pts[idx - 1]
                val midX = (prev.x + pt.x) / 2f
                line.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                area.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
            }
        }
        area.lineTo(pts.last().x, h)
        area.close()

        drawPath(
            path = area,
            brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.24f), Color.Transparent))
        )
        drawPath(
            path = line,
            color = color,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
        val last = pts.last()
        drawCircle(Color.White, 3.6.dp.toPx(), last)
        drawCircle(color, 2.3.dp.toPx(), last)
    }
}

/**
 * Compact horizontal Body Battery reserve gauge (0..100) showing live level and morning peak marker.
 */
@Composable
fun BodyBatteryGauge(
    currentLevel: Int,
    morningPeak: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val peakMarkColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val animFill by animateFloatAsState(
        targetValue = (currentLevel / 100f).coerceIn(0.04f, 1f),
        animationSpec = GarnewMotion.spatialLarge(),
        label = "bb_fill"
    )
    val peakFrac = (morningPeak / 100f).coerceIn(0.05f, 1f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
    ) {
        val barH = 8.dp.toPx()
        val top = (size.height - barH) / 2f
        val r = CornerRadius(barH / 2f, barH / 2f)
        drawRoundRect(trackColor, Offset(0f, top), Size(size.width, barH), r)

        val fillW = (size.width * animFill).coerceAtLeast(barH)
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.72f), accentColor)),
            topLeft = Offset(0f, top),
            size = Size(fillW, barH),
            cornerRadius = r
        )

        // Subtle morning peak marker tick
        val peakX = (size.width * peakFrac).coerceIn(2f, size.width - 2f)
        drawLine(
            color = peakMarkColor,
            start = Offset(peakX, 0f),
            end = Offset(peakX, size.height),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Compact 0..21 Daily Strain progress bar with shaded adaptive Readiness target window.
 */
@Composable
fun StrainTargetBar(
    score: Double,
    targetLow: Double,
    targetHigh: Double,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val targetBandColor = accentColor.copy(alpha = 0.24f)
    val animScore by animateFloatAsState(
        targetValue = (score / 21.0).toFloat().coerceIn(0.02f, 1f),
        animationSpec = GarnewMotion.spatialLarge(),
        label = "strain_fill"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val barH = 6.dp.toPx()
        val top = (size.height - barH) / 2f
        val r = CornerRadius(barH / 2f, barH / 2f)
        drawRoundRect(trackColor, Offset(0f, top), Size(size.width, barH), r)

        // Highlighted adaptive target range
        val tLowX = (targetLow / 21.0).toFloat().coerceIn(0f, 1f) * size.width
        val tHighX = (targetHigh / 21.0).toFloat().coerceIn(0f, 1f) * size.width
        if (tHighX > tLowX) {
            drawRoundRect(
                color = targetBandColor,
                topLeft = Offset(tLowX, top),
                size = Size(tHighX - tLowX, barH),
                cornerRadius = r
            )
        }

        val dotX = (size.width * animScore).coerceIn(barH / 2f, size.width - barH / 2f)
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(0f, top),
            size = Size(dotX.coerceAtLeast(barH), barH),
            cornerRadius = r
        )
        drawCircle(Color.White, 4.5.dp.toPx(), Offset(dotX, size.height / 2f))
        drawCircle(accentColor, 3.dp.toPx(), Offset(dotX, size.height / 2f))
    }
}

// =============================================================================
// v1.3.0: HRV Status (7d vs 30d Band), Load Focus (28d) & Muscle Recovery Bars
// =============================================================================

/**
 * Garmin-style HRV Status chart: plots the 7-day rolling HRV curve over the user's
 * personal shaded green balanced band (baselineLow..baselineHigh).
 */
@Composable
fun HrvStatusBandChart(
    hrvStatus: HrvStatusResult,
    privacyModeEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val series = hrvStatus.rollingSeries14d
    if (series.size < 2) return

    val statusColor = when (hrvStatus.status) {
        HrvStatusCategory.BALANCED -> sem.good
        HrvStatusCategory.UNBALANCED -> sem.caution
        HrvStatusCategory.LOW, HrvStatusCategory.POOR -> sem.alert
    }
    val bandFill = sem.good.copy(alpha = 0.16f)
    val bandBorder = sem.good.copy(alpha = 0.45f)

    val allVals = series + listOf(hrvStatus.baselineLowMs, hrvStatus.baselineHighMs)
    val minV = (allVals.minOrNull() ?: 25.0) - 5.0
    val maxV = max((allVals.maxOrNull() ?: 80.0) + 5.0, minV + 10.0)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .privacyBlur(privacyModeEnabled)
    ) {
        val h = size.height
        val w = size.width
        fun yFor(v: Double): Float {
            val norm = ((v - minV) / (maxV - minV)).toFloat().coerceIn(0f, 1f)
            return h - (0.10f + norm * 0.80f) * h
        }

        // Personal green balanced band
        val yHigh = yFor(hrvStatus.baselineHighMs)
        val yLow = yFor(hrvStatus.baselineLowMs)
        drawRoundRect(
            color = bandFill,
            topLeft = Offset(0f, yHigh),
            size = Size(w, (yLow - yHigh).coerceAtLeast(4f)),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        drawLine(bandBorder, Offset(0f, yHigh), Offset(w, yHigh), 1.dp.toPx())
        drawLine(bandBorder, Offset(0f, yLow), Offset(w, yLow), 1.dp.toPx())

        val stepX = w / (series.size - 1).coerceAtLeast(1)
        val pts = series.mapIndexed { idx, v -> Offset(idx * stepX, yFor(v)) }
        val line = Path()
        pts.forEachIndexed { idx, pt ->
            if (idx == 0) line.moveTo(pt.x, pt.y)
            else {
                val prev = pts[idx - 1]
                val midX = (prev.x + pt.x) / 2f
                line.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
            }
        }
        drawPath(line, statusColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        pts.forEachIndexed { idx, pt ->
            if (idx == pts.lastIndex) {
                drawCircle(Color.White, 6.dp.toPx(), pt)
                drawCircle(statusColor, 4.dp.toPx(), pt)
            } else if (idx % 3 == 0) {
                drawCircle(statusColor.copy(alpha = 0.7f), 2.5.dp.toPx(), pt)
            }
        }
    }
}

/**
 * Garmin-style 3-bar Load Focus visualization (Low Aerobic, High Aerobic, Anaerobic)
 * with shaded optimal target windows.
 */
@Composable
fun LoadFocusBars(
    loadFocus: LoadFocusResult,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val maxScale = listOf(
        loadFocus.lowAerobicLoad28d,
        loadFocus.lowAerobicOptimalMax,
        loadFocus.highAerobicLoad28d,
        loadFocus.highAerobicOptimalMax,
        loadFocus.anaerobicLoad28d,
        loadFocus.anaerobicOptimalMax
    ).maxOrNull()?.coerceAtLeast(100) ?: 300

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LoadFocusSingleBar(
            label = stringResource(R.string.load_focus_low_aerobic),
            value = loadFocus.lowAerobicLoad28d,
            optMin = loadFocus.lowAerobicOptimalMin,
            optMax = loadFocus.lowAerobicOptimalMax,
            maxScale = maxScale,
            color = sem.sleepLight
        )
        LoadFocusSingleBar(
            label = stringResource(R.string.load_focus_high_aerobic),
            value = loadFocus.highAerobicLoad28d,
            optMin = loadFocus.highAerobicOptimalMin,
            optMax = loadFocus.highAerobicOptimalMax,
            maxScale = maxScale,
            color = sem.caution
        )
        LoadFocusSingleBar(
            label = stringResource(R.string.load_focus_anaerobic),
            value = loadFocus.anaerobicLoad28d,
            optMin = loadFocus.anaerobicOptimalMin,
            optMax = loadFocus.anaerobicOptimalMax,
            maxScale = maxScale,
            color = sem.sleepRem
        )
    }
}

@Composable
private fun LoadFocusSingleBar(
    label: String,
    value: Int,
    optMin: Int,
    optMax: Int,
    maxScale: Int,
    color: Color
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val animFrac by animateFloatAsState(
        targetValue = (value.toFloat() / maxScale.toFloat()).coerceIn(0.02f, 1f),
        animationSpec = GarnewMotion.spatialLarge(),
        label = "lf_bar"
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$value · ${stringResource(R.string.load_focus_opt_format, optMin, optMax)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
            val barH = 8.dp.toPx()
            val top = (size.height - barH) / 2f
            val r = CornerRadius(barH / 2f, barH / 2f)
            drawRoundRect(trackColor, Offset(0f, top), Size(size.width, barH), r)

            // Optimal dashed/outlined target band
            val xMin = (optMin.toFloat() / maxScale).coerceIn(0f, 1f) * size.width
            val xMax = (optMax.toFloat() / maxScale).coerceIn(0f, 1f) * size.width
            if (xMax > xMin) {
                drawRoundRect(
                    color = color.copy(alpha = 0.22f),
                    topLeft = Offset(xMin, 0f),
                    size = Size(xMax - xMin, size.height),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }

            val fillW = (size.width * animFrac).coerceAtLeast(barH)
            drawRoundRect(color, Offset(0f, top), Size(fillW, barH), r)
        }
    }
}

fun muscleGroupLabelRes(group: MuscleGroup): Int = when (group) {
    MuscleGroup.CHEST -> R.string.muscle_chest
    MuscleGroup.BACK -> R.string.muscle_back
    MuscleGroup.SHOULDERS -> R.string.muscle_shoulders
    MuscleGroup.QUADS -> R.string.muscle_quads
    MuscleGroup.HAMSTRINGS_GLUTES -> R.string.muscle_hamstrings
    MuscleGroup.ARMS -> R.string.muscle_arms
    MuscleGroup.CORE -> R.string.muscle_core
    MuscleGroup.CALVES -> R.string.muscle_calves
}

/**
 * Compact 2-column Muscle Recovery Freshness Grid (0–100% per muscle group).
 */
@Composable
fun MuscleRecoveryGrid(
    recoveries: List<MuscleRecoveryStatus>,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        recoveries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { status ->
                    val tint = when {
                        status.freshnessPct >= 80 -> sem.good
                        status.freshnessPct >= 50 -> sem.caution
                        else -> sem.alert
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(muscleGroupLabelRes(status.muscleGroup)),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${status.freshnessPct}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = tint
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            WavyProgressBar(
                                progress = (status.freshnessPct / 100f).coerceIn(0.05f, 1f),
                                activeColor = tint,
                                height = 8.dp,
                                amplitudeDp = 1.8.dp
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}
