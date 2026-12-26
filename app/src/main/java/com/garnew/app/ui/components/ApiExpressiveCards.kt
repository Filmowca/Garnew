package com.garnew.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.model.DailyHeartRateCurveSummary
import com.garnew.app.domain.model.DailyNutritionSummary
import com.garnew.app.domain.model.IntradayBbPoint
import com.garnew.app.domain.model.MetricOrigin
import com.garnew.app.domain.model.Spo2AcclimationSummary
import com.garnew.app.ui.theme.GarnewThemeExtras
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Prominent Material 3 Expressive API Alert Banner shown immediately whenever
 * Garmin Personal API is unconfigured or failing.
 */
@Composable
fun ApiAlertBannerCard(
    message: String,
    isSyncing: Boolean,
    onRetry: () -> Unit,
    onOpenApiSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    GarnewCard(
        modifier = modifier,
        containerColor = sem.alertContainer,
        borderColor = sem.alert.copy(alpha = 0.45f),
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = sem.alert.copy(alpha = 0.18f),
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = sem.alert,
                    modifier = Modifier.padding(8.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.api_banner_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = sem.onAlertContainer
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.onAlertContainer.copy(alpha = 0.9f)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onOpenApiSettings,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = sem.alert,
                    contentColor = Color.White
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.api_banner_fix_btn))
            }
            FilledTonalButton(
                onClick = onRetry,
                enabled = !isSyncing,
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.api_banner_retry_btn))
            }
        }
    }
}

/**
 * Material 3 Expressive tile for Garmin's real 2-minute intraday Heart Rate curve
 * (`GET /wellness-service/wellness/dailyHeartRate`).
 */
@Composable
fun IntradayHeartRateCard(
    summary: DailyHeartRateCurveSummary,
    privacyMode: Boolean,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    GarnewCard(
        modifier = modifier,
        cornerRadius = GarnewTokens.CardRadius,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = sem.alert,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.api_tile_intraday_hr_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            DataOriginBadge(origin = summary.origin)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .privacyBlur(privacyMode),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatMiniBadge(label = stringResource(R.string.api_hr_min), value = "${summary.minHr} bpm", modifier = Modifier.weight(1f))
            if (summary.restingHr > 0) {
                StatMiniBadge(label = stringResource(R.string.metric_short_rhr), value = "${summary.restingHr} bpm", modifier = Modifier.weight(1f))
            }
            StatMiniBadge(label = stringResource(R.string.api_hr_max), value = "${summary.maxHr} bpm", modifier = Modifier.weight(1f))
        }
        if (summary.samples.size >= 4) {
            Spacer(modifier = Modifier.height(10.dp))
            IntradayAreaCanvas(
                values = summary.samples.map { it.bpm.toFloat() },
                lineColor = sem.alert,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .privacyBlur(privacyMode)
            )
        }
    }
}

/**
 * Material 3 Expressive tile for Garmin's real 24h Body Battery intraday curve
 * (`GET /wellness-service/wellness/bodyBattery/reports/daily`).
 */
@Composable
fun IntradayBodyBatteryCard(
    points: List<IntradayBbPoint>,
    modifier: Modifier = Modifier
) {
    if (points.size < 3) return
    val sem = GarnewThemeExtras.semantic
    val latest = points.last().level
    val peak = points.maxOf { it.level }
    val low = points.minOf { it.level }
    val tint = when {
        latest >= 65 -> sem.good
        latest >= 35 -> sem.caution
        else -> sem.alert
    }
    GarnewCard(
        modifier = modifier,
        cornerRadius = GarnewTokens.CardRadius,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.BatteryChargingFull,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.api_tile_bb_curve_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            DataOriginBadge(origin = MetricOrigin.GARMIN_API)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatMiniBadge(label = stringResource(R.string.api_bb_now), value = "$latest", modifier = Modifier.weight(1f))
            StatMiniBadge(label = stringResource(R.string.api_bb_peak), value = "$peak", modifier = Modifier.weight(1f))
            StatMiniBadge(label = stringResource(R.string.api_bb_low), value = "$low", modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(10.dp))
        IntradayAreaCanvas(
            values = points.map { it.level.toFloat() },
            lineColor = tint,
            fixedMin = 0f,
            fixedMax = 100f,
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
        )
    }
}

/**
 * Material 3 Expressive tile for Garmin Nutrition & Macros (`GET /nutrition-service/food/logs/{date}`).
 * Displayed ONLY when real food logs exist in Garmin API.
 */
@Composable
fun DailyNutritionCard(
    nutrition: DailyNutritionSummary,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    GarnewCard(
        modifier = modifier,
        cornerRadius = GarnewTokens.CardRadius,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Restaurant,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.api_tile_nutrition_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            DataOriginBadge(origin = nutrition.origin)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "${nutrition.calories} kcal",
            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatMiniBadge(
                label = stringResource(R.string.api_macro_protein),
                value = "${nutrition.proteinGrams.roundToInt()} g",
                accent = sem.good,
                modifier = Modifier.weight(1f)
            )
            StatMiniBadge(
                label = stringResource(R.string.api_macro_carbs),
                value = "${nutrition.carbsGrams.roundToInt()} g",
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            StatMiniBadge(
                label = stringResource(R.string.api_macro_fat),
                value = "${nutrition.fatGrams.roundToInt()} g",
                accent = sem.caution,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Material 3 Expressive tile for SpO2 & Altitude Acclimation
 * (`GET /wellness-service/wellness/daily/spo2acclimation/{date}`).
 */
@Composable
fun Spo2AcclimationCard(
    summary: Spo2AcclimationSummary,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val locale = Locale.getDefault()
    val spo2Color = when {
        summary.avgSpo2 in 1.0..92.9 -> sem.alert
        summary.avgSpo2 in 93.0..94.9 -> sem.caution
        else -> sem.good
    }
    GarnewCard(
        modifier = modifier,
        cornerRadius = GarnewTokens.CardRadius,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Air,
                    contentDescription = null,
                    tint = spo2Color,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.api_tile_spo2_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            DataOriginBadge(origin = summary.origin)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (summary.avgSpo2 > 0.0) {
                StatMiniBadge(
                    label = stringResource(R.string.api_spo2_avg),
                    value = String.format(locale, "%.1f%%", summary.avgSpo2),
                    accent = spo2Color,
                    modifier = Modifier.weight(1f)
                )
            }
            summary.lowestSpo2?.let { low ->
                StatMiniBadge(
                    label = stringResource(R.string.api_spo2_low),
                    value = String.format(locale, "%.0f%%", low),
                    modifier = Modifier.weight(1f)
                )
            }
            summary.altitudeAcclimationPct?.let { acc ->
                StatMiniBadge(
                    label = stringResource(R.string.api_altitude_acc),
                    value = "$acc%",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatMiniBadge(
    label: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun IntradayAreaCanvas(
    values: List<Float>,
    lineColor: Color,
    fixedMin: Float? = null,
    fixedMax: Float? = null,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val minVal = fixedMin ?: (values.min() - 4f)
        val maxVal = fixedMax ?: (values.max() + 4f)
        val span = (maxVal - minVal).coerceAtLeast(1f)
        val w = size.width
        val h = size.height
        val stepX = w / (values.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()
        values.forEachIndexed { idx, v ->
            val x = idx * stepX
            val norm = ((v - minVal) / span).coerceIn(0f, 1f)
            val y = h - norm * (h - 8f) - 4f
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(w, h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f))
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val lastNorm = ((values.last() - minVal) / span).coerceIn(0f, 1f)
        drawCircle(
            color = lineColor,
            radius = 4.dp.toPx(),
            center = Offset(w, h - lastNorm * (h - 8f) - 4f)
        )
    }
}
