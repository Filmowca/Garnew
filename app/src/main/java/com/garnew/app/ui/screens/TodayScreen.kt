package com.garnew.app.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.domain.model.DataSourceMode
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.MetricProgressRing
import com.garnew.app.ui.components.StatusPill
import com.garnew.app.ui.components.radarAccentColor
import com.garnew.app.ui.components.radarContainerColor
import com.garnew.app.ui.components.radarContentColor
import com.garnew.app.ui.theme.GarnewThemeExtras
import com.garnew.app.ui.viewmodel.GarnewUiState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(
    state: GarnewUiState,
    resolveTagLabel: (String) -> String,
    onSyncNow: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTrends: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val locale = Locale.getDefault()
    val todayDateText = LocalDate.now().format(
        DateTimeFormatter.ofPattern("EEEE, d MMMM", locale)
    ).replaceFirstChar { it.uppercase() }

    val syncTimeText = if (state.preferences.lastSyncEpochMs > 0L) {
        val t = Instant.ofEpochMilli(state.preferences.lastSyncEpochMs)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
        stringResource(R.string.synced_at, ReadinessEngine.formatTime(t))
    } else {
        stringResource(R.string.not_synced_yet)
    }

    if (state.isLoading) {
        Column(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(12.dp))
            Text(stringResource(R.string.loading_wellness), style = MaterialTheme.typography.bodyMedium)
        }
        return
    }

    val readiness = state.readiness
    val radar = state.radar
    val fitnessAge = state.fitnessAge
    val insights = state.dailyInsights
    val todayMetric = state.todayMetric

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = insights?.greeting ?: stringResource(R.string.greeting_morning),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$todayDateText • $syncTimeText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.preferences.dataSourceMode == DataSourceMode.DEMO) {
                        StatusPill(
                            text = stringResource(R.string.badge_demo_mode),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    IconButton(onClick = onSyncNow, enabled = !state.isSyncing) {
                        if (state.isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_sync_now)
                            )
                        }
                    }
                }
            }
        }

        if (readiness != null && todayMetric != null) {
            item {
                GarnewCard(onClick = onOpenTrends) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.today_rhythm_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPill(
                            text = readiness.label,
                            containerColor = radarContainerColor(readiness.statusLevel),
                            contentColor = radarContentColor(readiness.statusLevel)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MetricProgressRing(
                            progress = readiness.score / 100f,
                            valueText = "${readiness.score}%",
                            label = stringResource(R.string.ring_readiness),
                            subLabel = "HRV ${todayMetric.hrv.toInt()} ms",
                            ringColor = radarAccentColor(readiness.statusLevel),
                            modifier = Modifier.weight(1f)
                        )
                        MetricProgressRing(
                            progress = readiness.movementGoal.progressFraction,
                            valueText = if (readiness.movementGoal.isSuspendedForRecovery) {
                                stringResource(R.string.ring_paused)
                            } else {
                                "${(readiness.movementGoal.progressFraction * 100).toInt()}%"
                            },
                            label = stringResource(R.string.ring_movement),
                            subLabel = if (readiness.movementGoal.isSuspendedForRecovery) {
                                stringResource(R.string.ring_recovery)
                            } else {
                                "${todayMetric.steps} / ${readiness.movementGoal.targetSteps}"
                            },
                            ringColor = sem.movementAccent,
                            modifier = Modifier.weight(1f)
                        )
                        MetricProgressRing(
                            progress = readiness.sleepProgressFraction,
                            valueText = ReadinessEngine.formatDuration(todayMetric.sleepDurationMin),
                            label = stringResource(R.string.ring_sleep),
                            subLabel = stringResource(
                                R.string.ring_sleep_goal_format,
                                ReadinessEngine.formatDuration(readiness.sleepDebt.goalMinutes)
                            ),
                            ringColor = sem.sleepAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = readiness.movementGoal.headline,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = readiness.movementGoal.suggestion,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (insights != null) {
            item {
                GarnewCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.today_in_brief),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    insights.summarySentences.forEachIndexed { idx, sentence ->
                        Text(
                            text = sentence,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (idx == 0 && insights.summarySentences.size > 1) {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = null,
                                tint = sem.sleepAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = insights.bedtimeAdvice,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        if (radar != null) {
            item {
                val isExpanded = radar.level != HealthRadarLevel.NORMAL || radar.isRecoveryModeActive
                val activeLevel = if (radar.isRecoveryModeActive) HealthRadarLevel.ALERT else radar.level
                val containerColor = radarContainerColor(activeLevel)
                val contentColor = radarContentColor(activeLevel)

                if (!isExpanded) {
                    GarnewCard(
                        containerColor = containerColor,
                        cornerRadius = 20.dp,
                        onClick = onOpenHealth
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
                                    imageVector = Icons.Rounded.HealthAndSafety,
                                    contentDescription = null,
                                    tint = contentColor
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.today_radar_normal_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = contentColor
                                    )
                                    Text(
                                        text = stringResource(R.string.today_radar_normal_sub),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = contentColor.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = contentColor
                            )
                        }
                    }
                } else {
                    GarnewCard(containerColor = containerColor) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.HealthAndSafety,
                                    contentDescription = null,
                                    tint = contentColor
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (radar.isRecoveryModeActive) {
                                        stringResource(R.string.today_radar_active_title)
                                    } else {
                                        stringResource(R.string.today_radar_alert_title, radar.levelTitle)
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = contentColor
                                )
                            }
                            Text(text = radar.level.badgeEmoji, style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = radar.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = contentColor.copy(alpha = 0.92f)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onOpenHealth,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = radarAccentColor(activeLevel))
                        ) {
                            Text(
                                text = if (radar.isRecoveryModeActive) {
                                    stringResource(R.string.today_radar_btn_tips)
                                } else {
                                    stringResource(R.string.today_radar_btn_log)
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            val todayDone = state.todayJournal != null &&
                (state.todayJournal.habits.isNotEmpty() || state.todayJournal.symptoms.isNotEmpty() || state.todayJournal.note.isNotBlank())
            if (!todayDone) {
                GarnewCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    onClick = onOpenJournal
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.today_checkin_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.today_checkin_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    FilledTonalButton(onClick = onOpenJournal, shape = CircleShape) {
                        Text(stringResource(R.string.today_checkin_cta))
                    }
                }
            } else {
                GarnewCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    cornerRadius = 18.dp,
                    onClick = onOpenJournal
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = sem.good
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.today_checkin_saved),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val tagNames = state.todayJournal?.allTags.orEmpty().map(resolveTagLabel)
                            Text(
                                text = tagNames.joinToString(" • ")
                                    .ifBlank { stringResource(R.string.today_checkin_note_saved) },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (fitnessAge != null) {
            item {
                val ageFormatted = String.format(locale, "%.1f", fitnessAge.fitnessAge)
                val younger = fitnessAge.deltaYears <= 0.0
                GarnewCard(onClick = onOpenHealth) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = if (younger) sem.good else sem.caution,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.fitness_age_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = stringResource(R.string.fitness_age_years_format, ageFormatted),
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                StatusPill(
                                    text = fitnessAge.formattedDelta,
                                    containerColor = if (younger) sem.goodContainer else sem.cautionContainer,
                                    contentColor = if (younger) sem.onGoodContainer else sem.onCautionContainer,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.today_pace_format, fitnessAge.agingPaceLabel),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = stringResource(R.string.cd_see_details),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
