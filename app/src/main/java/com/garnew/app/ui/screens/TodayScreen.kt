package com.garnew.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.domain.model.DataSourceMode
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.ui.components.CaffeineDecayCurveChart
import com.garnew.app.ui.components.DetailsPill
import com.garnew.app.ui.components.ExpressiveFilterChip
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.GarnewCardHeader
import com.garnew.app.ui.components.GarnewDetailBottomSheet
import com.garnew.app.ui.components.GarnewSectionHeader
import com.garnew.app.ui.components.GarnewTokens
import com.garnew.app.ui.components.HeroReadinessRing
import com.garnew.app.ui.components.MiniSleepStagesStrip
import com.garnew.app.ui.components.StatusPill
import com.garnew.app.ui.components.WavyProgressBar
import com.garnew.app.ui.components.iconForTagKey
import com.garnew.app.ui.components.privacyBlur
import com.garnew.app.ui.components.radarAccentColor
import com.garnew.app.ui.components.radarContainerColor
import com.garnew.app.ui.components.radarContentColor
import com.garnew.app.ui.theme.AnimatedFloatCounter
import com.garnew.app.ui.theme.AnimatedIntCounter
import com.garnew.app.ui.theme.ExpressiveOrganicHero
import com.garnew.app.ui.theme.ExpressiveShapes
import com.garnew.app.ui.theme.GarnewThemeExtras
import com.garnew.app.ui.theme.expressiveEntrance
import com.garnew.app.ui.viewmodel.GarnewUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Material 3 Expressive "Today" Screen organized by the Cognitive-Purpose Pyramid:
 * - Tier 1 (Immediate State & Action): Urgent Radar Alert (when active) + Dominant Readiness Ring Hero
 *   with integrated "What today?" plan + 2-column Movement & Sleep/Bedtime Bento.
 * - Tier 2 (Daily Fuel & Micro-Actions): Hydration (+250 ml), Caffeine Decay, Quick Habits & Mindful Reset.
 * - Tier 3 (Long-Term Trajectory): Fitness Age Organic Scallop Mini-Hero & Streaks with Illness Shield.
 */
@Composable
fun TodayScreen(
    state: GarnewUiState,
    onSyncNow: () -> Unit,
    onToggleQuickHabit: (String) -> Unit,
    onAddWater250: () -> Unit,
    onAddCaffeine: (Int, String) -> Unit,
    onOpenBreathing: () -> Unit,
    onOpenWrapped: () -> Unit,
    onOpenSport: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenJournal: () -> Unit,
    onDialogOpenChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val locale = Locale.getDefault()
    val todayDateText = LocalDate.now().format(
        DateTimeFormatter.ofPattern("EEEE, d MMMM", locale)
    ).replaceFirstChar { it.uppercase() }

    var showBriefSheet by remember { mutableStateOf(false) }
    var showWhatTodaySheet by remember { mutableStateOf(false) }
    var showStreakSheet by remember { mutableStateOf(false) }
    val privacy = state.preferences.privacyModeEnabled

    if (state.isLoading) {
        Column(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val readiness = state.readiness
    val radar = state.radar
    val fitnessAge = state.fitnessAge
    val insights = state.dailyInsights
    val todayMetric = state.todayMetric
    val quickHabitTags = remember(state.customTags) {
        state.customTags.filter { it.category == TagCategory.HABIT && !it.isHidden }.take(8)
    }
    val selectedHabitKeys = remember(state.todayJournal) {
        state.todayJournal?.habits.orEmpty().map(CanonicalTags::canonicalize).toSet()
    }
    val radarNeedsAttention = radar != null && (radar.isRecoveryModeActive || radar.level != HealthRadarLevel.NORMAL)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0. Greeting & Sync Header
        item(key = "today_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .expressiveEntrance(0),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = insights?.greeting ?: stringResource(R.string.greeting_morning),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = todayDateText,
                        style = MaterialTheme.typography.labelMedium,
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
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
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

        // 0B. Dynamic Priority Banner: Surfaces Health Radar at top ONLY when Caution / Alert / Recovery Mode
        if (radar != null && radarNeedsAttention) {
            item(key = "today_radar_priority") {
                val activeLevel = if (radar.isRecoveryModeActive) HealthRadarLevel.ALERT else radar.level
                val infinite = rememberInfiniteTransition(label = "radar_pulse")
                val pulseScale by infinite.animateFloat(
                    initialValue = 1f,
                    targetValue = 1.02f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1500, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "pulse_scale"
                )
                val bannerTitle = when {
                    radar.isRecoveryModeActive -> stringResource(R.string.ring_recovery)
                    radar.level == HealthRadarLevel.ALERT -> stringResource(R.string.radar_compact_alert)
                    else -> stringResource(R.string.radar_compact_caution)
                }
                GarnewCard(
                    modifier = Modifier.graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    },
                    containerColor = radarContainerColor(activeLevel),
                    borderColor = radarAccentColor(activeLevel).copy(alpha = 0.35f),
                    cornerRadius = GarnewTokens.TileRadius,
                    contentPadding = GarnewTokens.CompactTilePadding,
                    entranceIndex = 1,
                    onClick = onOpenHealth
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (radar.isRecoveryModeActive) Icons.Rounded.Shield else Icons.Rounded.HealthAndSafety,
                                contentDescription = null,
                                tint = radarContentColor(activeLevel),
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "${radar.level.badgeEmoji} $bannerTitle",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = radarContentColor(activeLevel),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = radar.headline,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = radarContentColor(activeLevel).copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        StatusPill(
                            text = "${5 - radar.flaggedCount}/5 OK",
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            contentColor = radarContentColor(activeLevel)
                        )
                    }
                }
            }
        }

        // =====================================================================
        // TIER 1: DOMINANT READINESS HERO + INTEGRATED "WHAT TODAY?" + PILLARS
        // =====================================================================
        if (readiness != null && todayMetric != null && insights != null) {
            item(key = "today_hero") {
                val accent = radarAccentColor(readiness.statusLevel)
                GarnewCard(
                    entranceIndex = 1,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    cornerRadius = GarnewTokens.HeroRadius,
                    onClick = {
                        showBriefSheet = true
                        onDialogOpenChange(true)
                    }
                ) {
                    // Top Vitals & Calm Radar Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = "HRV ${todayMetric.hrv.toInt()} ms • RHR ${todayMetric.rhr}",
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.privacyBlur(privacy)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!radarNeedsAttention && radar != null) {
                                Surface(
                                    onClick = onOpenHealth,
                                    shape = CircleShape,
                                    color = sem.goodContainer
                                ) {
                                    Text(
                                        text = "🟢 5/5 OK",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = sem.onGoodContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            DetailsPill(onClick = {
                                showBriefSheet = true
                                onDialogOpenChange(true)
                            })
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    HeroReadinessRing(
                        score = readiness.score,
                        accentColor = accent,
                        secondaryColor = MaterialTheme.colorScheme.primary,
                        statusPillText = "${readiness.statusLevel.badgeEmoji} ${insights.shortCaption}",
                        pillContainer = radarContainerColor(readiness.statusLevel),
                        pillContent = radarContentColor(readiness.statusLevel),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Integrated "What today?" actionable plan inside Hero containment
                    state.trainingLoad?.let { load ->
                        val wt = load.whatToday
                        val wtTint = when (wt.level) {
                            "REST" -> sem.alert
                            "WALK" -> sem.caution
                            "TEMPO" -> MaterialTheme.colorScheme.primary
                            else -> sem.good
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            onClick = {
                                showWhatTodaySheet = true
                                onDialogOpenChange(true)
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = wtTint.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = wtTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = stringResource(R.string.what_today_label),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = wt.shortTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = wtTint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    onClick = onOpenSport,
                                    shape = CircleShape,
                                    color = wtTint.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = if (load.recoveryHoursRemaining == 0) {
                                            stringResource(R.string.sport_recovery_fresh)
                                        } else {
                                            stringResource(R.string.sport_recovery_hours_format, load.recoveryHoursRemaining)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = wtTint,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Core Daily Pillars Bento: Movement + Sleep (with integrated Bedtime & Debt)
            item(key = "today_pillars_bento") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .expressiveEntrance(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Movement Bento tile
                    GarnewCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = GarnewTokens.CardRadius,
                        contentPadding = GarnewTokens.CompactTilePadding,
                        onClick = onOpenSport
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                                contentDescription = null,
                                tint = sem.movementAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.ring_movement),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (readiness.movementGoal.isSuspendedForRecovery) {
                            Text(
                                text = stringResource(R.string.ring_paused),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            WavyProgressBar(progress = 1f, activeColor = sem.caution)
                            Spacer(modifier = Modifier.height(8.dp))
                            StatusPill(
                                text = "🛡️ ${stringResource(R.string.ring_recovery)}",
                                containerColor = sem.cautionContainer,
                                contentColor = sem.onCautionContainer
                            )
                        } else {
                            AnimatedIntCounter(
                                targetValue = todayMetric.steps,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            WavyProgressBar(
                                progress = readiness.movementGoal.progressFraction,
                                activeColor = sem.movementAccent
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "/ ${readiness.movementGoal.targetSteps} ${stringResource(R.string.unit_steps)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Sleep & Bedtime Bento tile
                    GarnewCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = GarnewTokens.CardRadius,
                        contentPadding = GarnewTokens.CompactTilePadding,
                        onClick = onOpenHealth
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
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = null,
                                    tint = sem.sleepAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.ring_sleep),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = ReadinessEngine.formatDuration(todayMetric.sleepDurationMin),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        MiniSleepStagesStrip(
                            deepMin = todayMetric.deepSleepMin,
                            remMin = todayMetric.remSleepMin,
                            lightMin = todayMetric.lightSleepMin,
                            awakeMin = todayMetric.awakeMin
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NightlightRound,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = insights.bedtimeShort,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // =====================================================================
        // TIER 2: ENERGY, HYDRATION & DAILY HABITS
        // =====================================================================
        item(key = "section_fuel_header") {
            GarnewSectionHeader(
                title = stringResource(R.string.section_today_fuel),
                icon = Icons.Rounded.WaterDrop,
                modifier = Modifier.expressiveEntrance(3)
            )
        }

        state.hydrationCaffeine?.let { hc ->
            // Hydration Card
            item(key = "today_water") {
                GarnewCard(
                    entranceIndex = 3,
                    cornerRadius = GarnewTokens.CardRadius
                ) {
                    GarnewCardHeader(
                        title = stringResource(R.string.water_progress_format, hc.waterTodayMl, hc.waterTargetMl),
                        subtitle = if (hc.waterWorkoutBonusMl > 0) {
                            stringResource(R.string.water_bonus_format, hc.waterWorkoutBonusMl)
                        } else {
                            stringResource(R.string.water_title)
                        },
                        icon = Icons.Rounded.WaterDrop,
                        iconTint = sem.sleepLight,
                        trailing = {
                            FilledTonalButton(
                                onClick = onAddWater250,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(stringResource(R.string.water_plus_250), fontWeight = FontWeight.Bold)
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    WavyProgressBar(
                        progress = hc.waterProgressFraction.coerceIn(0f, 1f),
                        activeColor = sem.sleepLight
                    )
                }
            }

            // Caffeine Decay Card
            item(key = "today_caffeine") {
                val cafAccent = if (hc.bedtimeCaffeineWarning) sem.alert else sem.good
                GarnewCard(
                    entranceIndex = 3,
                    cornerRadius = GarnewTokens.CardRadius
                ) {
                    GarnewCardHeader(
                        title = stringResource(R.string.caffeine_now_format, hc.caffeineActiveNowMg),
                        subtitle = stringResource(R.string.caffeine_title),
                        icon = Icons.Rounded.LocalCafe,
                        iconTint = cafAccent,
                        trailing = {
                            StatusPill(
                                text = stringResource(R.string.caffeine_bedtime_format, hc.caffeineAtBedtimeMg),
                                containerColor = if (hc.bedtimeCaffeineWarning) sem.alertContainer else sem.goodContainer,
                                contentColor = if (hc.bedtimeCaffeineWarning) sem.onAlertContainer else sem.onGoodContainer
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    CaffeineDecayCurveChart(
                        points = hc.curvePoints,
                        bedtimeHourDecimal = hc.bedtimeHourDecimal,
                        bedtimeWarning = hc.bedtimeCaffeineWarning
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { onAddCaffeine(75, "Espresso") },
                                label = { Text(stringResource(R.string.caffeine_chip_espresso)) },
                                shape = CircleShape
                            )
                        }
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { onAddCaffeine(120, "Coffee") },
                                label = { Text(stringResource(R.string.caffeine_chip_coffee)) },
                                shape = CircleShape
                            )
                        }
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { onAddCaffeine(45, "Tea") },
                                label = { Text(stringResource(R.string.caffeine_chip_tea)) },
                                shape = CircleShape
                            )
                        }
                    }
                }
            }
        }

        // Quick Check-in Horizontal Pills
        if (quickHabitTags.isNotEmpty()) {
            item(key = "today_quick_habits") {
                GarnewCard(
                    entranceIndex = 4,
                    cornerRadius = GarnewTokens.CardRadius,
                    contentPadding = GarnewTokens.CompactTilePadding
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.quick_habits_label),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            onClick = onOpenJournal,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.nav_journal),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickHabitTags, key = { it.id }) { tag ->
                            val key = if (tag.isDefault) tag.id else tag.label
                            val selected = key in selectedHabitKeys
                            ExpressiveFilterChip(
                                label = tag.label,
                                icon = iconForTagKey(key),
                                selected = selected,
                                onClick = { onToggleQuickHabit(key) }
                            )
                        }
                    }
                }
            }
        }

        // Mindful Reset (2-min Breathe) + Garnew Wrapped Recap Strip
        item(key = "today_mindful_recap") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .expressiveEntrance(4),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GarnewCard(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    cornerRadius = GarnewTokens.TileRadius,
                    contentPadding = GarnewTokens.CompactTilePadding,
                    onClick = onOpenBreathing
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SelfImprovement,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.breathe_quick_chip),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (state.wrappedWeekly != null) {
                    GarnewCard(
                        modifier = Modifier.weight(1f),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                        cornerRadius = GarnewTokens.TileRadius,
                        contentPadding = GarnewTokens.CompactTilePadding,
                        onClick = onOpenWrapped
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.wrapped_short_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // =====================================================================
        // TIER 3: LONG-TERM TRAJECTORY (FITNESS AGE & STREAKS)
        // =====================================================================
        if (fitnessAge != null || state.streakSummary != null) {
            item(key = "section_long_term_header") {
                GarnewSectionHeader(
                    title = stringResource(R.string.section_today_long_term),
                    icon = Icons.Rounded.AutoAwesome,
                    modifier = Modifier.expressiveEntrance(5)
                )
            }
        }

        if (fitnessAge != null) {
            item(key = "today_fitness_age") {
                val younger = fitnessAge.deltaYears <= 0.0
                val slower = fitnessAge.agingPace <= 1.0
                val paceFormatted = String.format(locale, "%.2fx", fitnessAge.agingPace)
                GarnewCard(
                    entranceIndex = 5,
                    cornerRadius = GarnewTokens.CardRadius,
                    onClick = onOpenHealth
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ExpressiveOrganicHero(
                            containerColor = if (younger) sem.goodContainer else sem.cautionContainer,
                            size = 84.dp,
                            shape = ExpressiveShapes.softScallop(lobes = 10, depthFraction = 0.06f)
                        ) {
                            AnimatedFloatCounter(
                                targetValue = fitnessAge.fitnessAge.toFloat(),
                                formatter = { String.format(locale, "%.1f", it) },
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (younger) sem.onGoodContainer else sem.onCautionContainer,
                                modifier = Modifier.privacyBlur(privacy)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.fitness_age_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(
                                    text = fitnessAge.formattedDelta,
                                    containerColor = if (younger) sem.goodContainer else sem.cautionContainer,
                                    contentColor = if (younger) sem.onGoodContainer else sem.onCautionContainer
                                )
                                StatusPill(
                                    text = paceFormatted,
                                    icon = if (slower) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (slower) sem.good else sem.alert
                                )
                            }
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

        state.streakSummary?.let { streak ->
            item(key = "today_streaks") {
                val shielded = streak.isCurrentlyShielded
                val streakTint = if (shielded) sem.sleepRem else sem.caution
                GarnewCard(
                    entranceIndex = 5,
                    cornerRadius = GarnewTokens.TileRadius,
                    contentPadding = GarnewTokens.CompactTilePadding,
                    onClick = {
                        showStreakSheet = true
                        onDialogOpenChange(true)
                    }
                ) {
                    GarnewCardHeader(
                        title = stringResource(R.string.streak_detail_title),
                        icon = if (shielded) Icons.Rounded.Shield else Icons.Rounded.LocalFireDepartment,
                        iconTint = streakTint,
                        trailing = {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    text = stringResource(R.string.streak_days_format, streak.movementStreakDays),
                                    containerColor = sem.goodContainer,
                                    contentColor = sem.onGoodContainer
                                )
                                if (shielded || streak.shieldedDaysCount > 0) {
                                    StatusPill(
                                        text = "🛡️ ${stringResource(R.string.streak_shield_active)}",
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    // Progressive Disclosure BottomSheet for Today's detailed explanation
    if (showBriefSheet && insights != null && readiness != null) {
        GarnewDetailBottomSheet(
            title = insights.headline,
            onDismiss = {
                showBriefSheet = false
                onDialogOpenChange(false)
            }
        ) {
            insights.summarySentences.forEach { sentence ->
                Text(
                    text = sentence,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = insights.bedtimeAdvice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Text(
                text = readiness.movementGoal.suggestion,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showWhatTodaySheet && state.trainingLoad != null) {
        val wt = state.trainingLoad.whatToday
        GarnewDetailBottomSheet(
            title = "${stringResource(R.string.what_today_label)} • ${wt.shortTitle}",
            onDismiss = {
                showWhatTodaySheet = false
                onDialogOpenChange(false)
            }
        ) {
            Text(
                text = wt.detailExplanation,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

    if (showStreakSheet && state.streakSummary != null) {
        val s = state.streakSummary
        GarnewDetailBottomSheet(
            title = stringResource(R.string.streak_detail_title),
            onDismiss = {
                showStreakSheet = false
                onDialogOpenChange(false)
            }
        ) {
            Text(
                text = stringResource(
                    R.string.streak_detail_body,
                    s.movementStreakDays,
                    s.sleepStreakDays,
                    s.checkInStreakDays,
                    s.shieldedDaysCount
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
