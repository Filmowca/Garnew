package com.garnew.app.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.domain.model.WrappedPeriod
import com.garnew.app.domain.model.WrappedSummaryResult
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.MiniGpsRouteThumbnail
import com.garnew.app.ui.components.StatusPill
import com.garnew.app.ui.theme.ExpressiveConnectedSegmentedPill
import com.garnew.app.ui.theme.ExpressiveOrganicHero
import com.garnew.app.ui.theme.ExpressiveShapes
import com.garnew.app.ui.theme.GarnewThemeExtras
import java.util.Locale

/**
 * 5-slide animated Stories-style "Garnew Wrapped" recap (Weekly 7D / Monthly 30D)
 * with HorizontalPager, top progress indicators, M3 Expressive organic heroes, and Share Card CTA.
 */
@Composable
fun WrappedScreen(
    weekly: WrappedSummaryResult?,
    monthly: WrappedSummaryResult?,
    resolveText: (String) -> String,
    onShareFitnessAgeCard: (transparent: Boolean, primaryArgb: Int, surfaceArgb: Int, onSurfaceArgb: Int) -> Unit,
    onBack: () -> Unit
) {
    val sem = GarnewThemeExtras.semantic
    val scheme = MaterialTheme.colorScheme
    val view = LocalView.current

    var periodIdx by remember { mutableIntStateOf(0) } // 0 = 7D, 1 = 30D
    val summary = if (periodIdx == 0) weekly else monthly
    val pagerState = rememberPagerState(pageCount = { 5 })

    LaunchedEffect(pagerState.currentPage) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Stories top progress bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(5) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx <= pagerState.currentPage) scheme.primary
                                else scheme.surfaceContainerHighest
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveConnectedSegmentedPill(
                    options = listOf(
                        stringResource(R.string.wrapped_weekly),
                        stringResource(R.string.wrapped_monthly)
                    ),
                    selectedIndex = periodIdx,
                    onSelect = { periodIdx = it },
                    modifier = Modifier.fillMaxWidth(0.56f)
                )
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
                }
            }

            if (summary == null) return@Scaffold

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (page) {
                        0 -> { // Slide 1: Your Rhythm
                            GarnewCard(
                                containerColor = scheme.primaryContainer.copy(alpha = 0.4f),
                                cornerRadius = 34.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(stringResource(R.string.wrapped_slide_rhythm), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    ExpressiveOrganicHero(
                                        containerColor = sem.goodContainer,
                                        size = 160.dp,
                                        shape = ExpressiveShapes.softScallop(10, 0.06f)
                                    ) {
                                        Text(
                                            text = "${summary.avgReadiness}%",
                                            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = sem.onGoodContainer
                                        )
                                    }
                                    StatusPill(
                                        text = stringResource(R.string.wrapped_best_day_format, summary.bestDayOfWeek),
                                        containerColor = scheme.surface,
                                        contentColor = scheme.onSurface
                                    )
                                    Text(
                                        text = "${stringResource(R.string.wrapped_active_days_format, summary.activeDaysCount)} • 🔥 ${summary.streakDays}d${if (summary.shieldedDays > 0) " 🛡️" else ""}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        1 -> { // Slide 2: Fitness Age
                            GarnewCard(
                                containerColor = sem.goodContainer.copy(alpha = 0.45f),
                                cornerRadius = 34.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(stringResource(R.string.wrapped_slide_age), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    ExpressiveOrganicHero(
                                        containerColor = scheme.primaryContainer,
                                        size = 164.dp,
                                        shape = ExpressiveShapes.cloverBurst(8)
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "%.1f", summary.fitnessAge),
                                            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = scheme.onPrimaryContainer
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StatusPill(summary.fitnessAgeDeltaFormatted, sem.goodContainer, sem.onGoodContainer)
                                        StatusPill(summary.agingPaceFormatted, scheme.surface, scheme.onSurface)
                                    }
                                    Text(
                                        text = "★ ${summary.bestPillarName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        2 -> { // Slide 3: Sport & Effort
                            GarnewCard(
                                containerColor = scheme.secondaryContainer.copy(alpha = 0.45f),
                                cornerRadius = 34.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(stringResource(R.string.wrapped_slide_sport), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", summary.totalDistanceKm)} km",
                                        style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = scheme.primary
                                    )
                                    Text(
                                        text = "${summary.workoutCount} sessions • ${summary.totalWorkoutMinutes} min • ACWR ${String.format(Locale.US, "%.2f", summary.acwr)}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                        color = scheme.onSurfaceVariant
                                    )
                                    summary.strongestWorkout?.let { top ->
                                        if (top.gpsPoints.size >= 4) {
                                            MiniGpsRouteThumbnail(
                                                points = top.gpsPoints,
                                                color = sem.good,
                                                modifier = Modifier.size(96.dp)
                                            )
                                        }
                                        StatusPill(
                                            text = "${resolveText(top.name)} • TL ${top.trainingLoad}",
                                            containerColor = scheme.surface,
                                            contentColor = scheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        3 -> { // Slide 4: Best Night & Top Habit
                            GarnewCard(
                                containerColor = scheme.tertiaryContainer.copy(alpha = 0.42f),
                                cornerRadius = 34.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(stringResource(R.string.wrapped_slide_habit), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "🌙 ${ReadinessEngine.formatDuration(summary.bestSleepMinutes)}",
                                        style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = sem.sleepAccent
                                    )
                                    summary.topHabitDiscovery?.let { disc ->
                                        Surface(
                                            shape = CircleShape,
                                            color = if (disc.isPositive) sem.goodContainer else sem.alertContainer
                                        ) {
                                            Text(
                                                text = "${disc.tagLabel}: ${disc.primaryImpactLabel}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (disc.isPositive) sem.onGoodContainer else sem.onAlertContainer,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> { // Slide 5: Final Card + Share PNG
                            GarnewCard(
                                containerColor = scheme.primaryContainer.copy(alpha = 0.5f),
                                cornerRadius = 34.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.wrapped_slide_final),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "${summary.avgReadiness}% • ${String.format(Locale.US, "%.1f", summary.fitnessAge)} yrs • ${String.format(Locale.US, "%.1f", summary.totalDistanceKm)} km",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = {
                                                onShareFitnessAgeCard(
                                                    false,
                                                    scheme.primary.toArgb(),
                                                    scheme.surfaceContainerLow.toArgb(),
                                                    scheme.onSurface.toArgb()
                                                )
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text(stringResource(R.string.share_style_material))
                                        }
                                        Button(
                                            onClick = {
                                                onShareFitnessAgeCard(
                                                    true,
                                                    scheme.primary.toArgb(),
                                                    scheme.surfaceContainerLow.toArgb(),
                                                    scheme.onSurface.toArgb()
                                                )
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(stringResource(R.string.share_style_transparent))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
