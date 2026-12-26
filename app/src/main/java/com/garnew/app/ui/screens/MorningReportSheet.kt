package com.garnew.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.domain.model.HrvStatusCategory
import com.garnew.app.ui.components.GarnewDetailBottomSheet
import com.garnew.app.ui.components.StatusPill
import com.garnew.app.ui.theme.GarnewThemeExtras
import com.garnew.app.ui.viewmodel.GarnewUiState

/**
 * Garmin-inspired 3-second Morning Report briefing modal shown once per morning (opt-in/toggleable)
 * or replayed on demand from the Today screen.
 */
@Composable
fun MorningReportSheet(
    state: GarnewUiState,
    onDismiss: () -> Unit
) {
    val sem = GarnewThemeExtras.semantic
    val pulse = state.dailyPulse ?: return
    val readiness = state.readiness ?: return
    val insights = state.dailyInsights ?: return

    val hrvStatusLabel = when (pulse.hrvStatus?.status) {
        HrvStatusCategory.BALANCED -> stringResource(R.string.hrv_status_balanced)
        HrvStatusCategory.UNBALANCED -> stringResource(R.string.hrv_status_unbalanced)
        HrvStatusCategory.LOW -> stringResource(R.string.hrv_status_low)
        HrvStatusCategory.POOR -> stringResource(R.string.hrv_status_poor)
        null -> "—"
    }

    GarnewDetailBottomSheet(
        title = "☀️ ${stringResource(R.string.morning_report_title)}",
        onDismiss = onDismiss
    ) {
        Text(
            text = "${insights.greeting} · ${insights.shortCaption}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MorningMiniTile(
                icon = Icons.Rounded.WbSunny,
                tint = MaterialTheme.colorScheme.primary,
                label = stringResource(R.string.ring_readiness),
                value = if (readiness.score > 0) "${readiness.score}%" else "—",
                modifier = Modifier.weight(1f)
            )
            MorningMiniTile(
                icon = Icons.Rounded.Bedtime,
                tint = sem.sleepAccent,
                label = stringResource(R.string.sleep_quality_title),
                value = if (pulse.sleepQuality.score > 0) "${pulse.sleepQuality.score}/100" else "—",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MorningMiniTile(
                icon = Icons.Rounded.Favorite,
                tint = sem.good,
                label = "HRV",
                value = hrvStatusLabel,
                modifier = Modifier.weight(1f)
            )
            MorningMiniTile(
                icon = Icons.Rounded.BatteryChargingFull,
                tint = sem.caution,
                label = stringResource(R.string.bb_title),
                value = if (pulse.bodyBattery.currentLevel > 0) "${pulse.bodyBattery.currentLevel}" else "—",
                modifier = Modifier.weight(1f)
            )
        }

        state.trainingLoad?.whatToday?.let { wt ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = "${stringResource(R.string.what_today_label)}: ${wt.shortTitle}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        pulse.sleepCoach?.let { sc ->
                            Text(
                                text = stringResource(
                                    R.string.sleep_coach_need_format,
                                    ReadinessEngine.formatDuration(sc.tonightNeedMin),
                                    ReadinessEngine.formatTime(sc.recommendedBedtime)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Button(
            onClick = onDismiss,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.morning_report_cta))
        }
    }
}

@Composable
private fun MorningMiniTile(
    icon: ImageVector,
    tint: Color,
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
