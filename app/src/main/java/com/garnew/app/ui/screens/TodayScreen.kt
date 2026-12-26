package com.garnew.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import com.garnew.app.domain.model.AnsBalanceState
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.MetricOrigin
import com.garnew.app.domain.model.SleepQualityGrade
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.ui.components.ApiAlertBannerCard
import com.garnew.app.ui.components.BodyBatteryGauge
import com.garnew.app.ui.components.CaffeineDecayCurveChart
import com.garnew.app.ui.components.CompactReadinessRing
import com.garnew.app.ui.components.DailyNutritionCard
import com.garnew.app.ui.components.DataOriginBadge
import com.garnew.app.ui.components.DetailsPill
import com.garnew.app.ui.components.ExpressiveFilterChip
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.GarnewCardHeader
import com.garnew.app.ui.components.GarnewDetailBottomSheet
import com.garnew.app.ui.components.GarnewSectionHeader
import com.garnew.app.ui.components.GarnewTokens
import com.garnew.app.ui.components.IntradayBodyBatteryCard
import com.garnew.app.ui.components.IntradayHeartRateCard
import com.garnew.app.ui.components.MiniSleepStagesStrip
import com.garnew.app.ui.components.MiniSparkline
import com.garnew.app.ui.components.StatusPill
import com.garnew.app.ui.components.StrainTargetBar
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

private val BentoTightPadding = PaddingValues(horizontal = 13.dp, vertical = 11.dp)

/**
 * Compact, high-density Material 3 Expressive "Today" Dashboard engineered to display
 * maximum actionable biometrics ABOVE THE FOLD (zero scroll fatigue):
 * 1. Single-line Greeting + Sync + Priority Radar Pill (when anomalous)
 * 2. Compact Horizontal Hero: Readiness Ring + "What today?" + Daily Strain vs Adaptive Target (0–21)
 * 3. Core Vitals 2×2 Bento Grid (every tile interactive -> detail BottomSheet):
 *    - Body Battery (live reserve, charge/drain, stress, gauge)
 *    - Sleep Quality Score (0–100 grade, duration, stages strip, bedtime)
 *    - Heart Rate & ANS Balance (RHR bpm + delta, HRV ms, ANS state, 7d sparkline)
 *    - Movement & Weekly WHO Intensity Minutes (steps, wavy bar, 150m/wk tracker)
 * 4. Compact Fuel 2-Col Strip: Hydration (+250 ml) & Caffeine (bedtime mg + quick chips -> full curve sheet)
 * 5. Expressive Quick-Action Strip (Fitness Age, Streak/Shield, 2-min Breathe, Wrapped)
 * Below the fold: Quick Habits Check-in + Fitness Age Scallop Mini-Hero + Weekly WHO Cardio Card.
 */
@Composable
fun TodayScreen(
    state: GarnewUiState,
    onSyncNow: () -> Unit,
    onOpenDataSourceSettings: () -> Unit = {},
    onToggleQuickHabit: (String) -> Unit,
    onAddWater250: () -> Unit,
    onAddCaffeine: (Int, String) -> Unit,
    onLogNap: (Int) -> Unit = {},
    onOpenMorningReport: () -> Unit = {},
    onOpenBreathing: () -> Unit,
    onOpenWrapped: () -> Unit,
    onOpenSport: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenAiCoach: () -> Unit = {},
    onDialogOpenChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val locale = Locale.getDefault()
    val todayDateText = LocalDate.now().format(
        DateTimeFormatter.ofPattern("EEE, d MMM", locale)
    ).replaceFirstChar { it.uppercase() }

    var showBriefSheet by remember { mutableStateOf(false) }
    var showWhatTodaySheet by remember { mutableStateOf(false) }
    var showStreakSheet by remember { mutableStateOf(false) }
    var showBodyBatterySheet by remember { mutableStateOf(false) }
    var showSleepScoreSheet by remember { mutableStateOf(false) }
    var showHeartAnsSheet by remember { mutableStateOf(false) }
    var showCaffeineSheet by remember { mutableStateOf(false) }
    val privacy = state.preferences.privacyModeEnabled

    fun setSheetOpen(open: Boolean) = onDialogOpenChange(open)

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
    val pulse = state.dailyPulse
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
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 0. Ultra-Compact Single-Line Header (~38 dp)
        item(key = "today_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
                    .expressiveEntrance(0),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = insights?.greeting ?: stringResource(R.string.greeting_morning),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "· $todayDateText",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onSyncNow,
                        enabled = !state.isSyncing,
                        modifier = Modifier.size(36.dp)
                    ) {
                        if (state.isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_sync_now),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // 0A. IMMEDIATE GARMIN API HEALTH ALERT (if key missing or API error)
        state.apiAlertMessage?.let { alertMsg ->
            item(key = "today_api_alert_banner") {
                ApiAlertBannerCard(
                    message = alertMsg,
                    isSyncing = state.isSyncing,
                    onRetry = onSyncNow,
                    onOpenApiSettings = onOpenDataSourceSettings
                )
            }
        }

        // 0B. Compact Priority Radar Pill (surfaces ONLY when Caution / Alert / Recovery Mode)
        if (radar != null && radarNeedsAttention) {
            item(key = "today_radar_priority") {
                val activeLevel = if (radar.isRecoveryModeActive) HealthRadarLevel.ALERT else radar.level
                val infinite = rememberInfiniteTransition(label = "radar_pulse")
                val pulseScale by infinite.animateFloat(
                    initialValue = 1f,
                    targetValue = 1.018f,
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
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    onClick = onOpenHealth
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (radar.isRecoveryModeActive) Icons.Rounded.Shield else Icons.Rounded.HealthAndSafety,
                                contentDescription = null,
                                tint = radarContentColor(activeLevel),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${radar.level.badgeEmoji} $bannerTitle · ${radar.checks.size - radar.flaggedCount}/${radar.checks.size} OK",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = radarContentColor(activeLevel),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = radarContentColor(activeLevel),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // =====================================================================
        // 0C. Clean Empty State (before first Garmin API / Health Connect sync)
        // =====================================================================
        if (todayMetric == null) {
            item(key = "today_empty_api") {
                GarnewCard(cornerRadius = 26.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.today_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.today_empty_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onSyncNow,
                            enabled = !state.isSyncing,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.today_empty_sync_btn))
                        }
                        FilledTonalButton(
                            onClick = onOpenDataSourceSettings,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.today_empty_settings_btn))
                        }
                    }
                }
            }
        }

        // =====================================================================
        // 1. COMPACT HORIZONTAL HERO (~142 dp): Readiness Ring + Plan + Strain
        // =====================================================================
        if (readiness != null && todayMetric != null && insights != null) {
            item(key = "today_compact_hero") {
                val accent = radarAccentColor(readiness.statusLevel)
                GarnewCard(
                    entranceIndex = 0,
                    cornerRadius = 28.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = {
                        showBriefSheet = true
                        setSheetOpen(true)
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CompactReadinessRing(
                            score = readiness.score,
                            accentColor = accent,
                            secondaryColor = MaterialTheme.colorScheme.primary,
                            ringSize = 94.dp
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${readiness.statusLevel.badgeEmoji} ${insights.shortCaption}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!radarNeedsAttention && radar != null && radar.checks.isNotEmpty()) {
                                    Surface(
                                        onClick = onOpenHealth,
                                        shape = CircleShape,
                                        color = sem.goodContainer
                                    ) {
                                        Text(
                                            text = "${radar.checks.size}/${radar.checks.size} OK",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = sem.onGoodContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            // Integrated "What today?" pill inside Hero
                            state.trainingLoad?.let { load ->
                                val wt = load.whatToday
                                val wtTint = when (wt.level) {
                                    "REST" -> sem.alert
                                    "WALK" -> sem.caution
                                    "TEMPO" -> MaterialTheme.colorScheme.primary
                                    else -> sem.good
                                }
                                Surface(
                                    onClick = {
                                        showWhatTodaySheet = true
                                        setSheetOpen(true)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = wtTint.copy(alpha = 0.13f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Bolt,
                                                contentDescription = null,
                                                tint = wtTint,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = wt.shortTitle,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = wtTint,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = if (load.recoveryHoursRemaining == 0) {
                                                stringResource(R.string.sport_recovery_fresh)
                                            } else {
                                                stringResource(R.string.sport_recovery_hours_format, load.recoveryHoursRemaining)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = wtTint.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }

                            // Live Daily Strain (0..21) vs Readiness-Adaptive Target
                            pulse?.strain?.let { strain ->
                                val strainColor = when {
                                    strain.aboveTarget -> sem.alert
                                    strain.inOptimalZone -> sem.good
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = stringResource(R.string.strain_label_format, strain.score),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = strainColor
                                        )
                                        Text(
                                            text = stringResource(R.string.strain_target_format, strain.targetLow, strain.targetHigh),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StrainTargetBar(
                                        score = strain.score,
                                        targetLow = strain.targetLow,
                                        targetHigh = strain.targetHigh,
                                        accentColor = strainColor
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // =================================================================
            // 2. CORE VITALS BENTO GRID (ZERO-GUESSWORK: ONLY SHOW REAL DATA!)
            // =================================================================
            val bb = pulse?.bodyBattery
            val bbLevel = bb?.currentLevel ?: (todayMetric.bodyBatteryCurrent ?: todayMetric.bodyBatteryMorning)
            val hasBb = bbLevel > 0
            val sq = pulse?.sleepQuality
            val hasSleep = todayMetric.sleepDurationMin > 0 || (sq?.score ?: 0) > 0
            if (hasBb || hasSleep) {
                item(key = "today_vitals_row_a") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .expressiveEntrance(1),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // TILE 1: BODY BATTERY & DAY STRESS (only if real data exists)
                        if (hasBb) {
                            val bbPeak = bb?.morningPeak ?: todayMetric.bodyBatteryMax
                            val bbColor = when {
                                bbLevel >= 65 -> sem.good
                                bbLevel >= 35 -> sem.caution
                                else -> sem.alert
                            }
                            GarnewCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = GarnewTokens.TileRadius,
                                contentPadding = BentoTightPadding,
                                onClick = {
                                    showBodyBatterySheet = true
                                    setSheetOpen(true)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BatteryChargingFull,
                                            contentDescription = null,
                                            tint = bbColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.bb_title),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    if (bb != null && bb.avgStress > 0) {
                                        Text(
                                            text = stringResource(R.string.bb_stress_short, bb.avgStress),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = radarAccentColor(bb.stressLevel),
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AnimatedIntCounter(
                                        targetValue = bbLevel,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (bb != null && (bb.overnightCharge > 0 || bb.todayDrain > 0)) {
                                        Text(
                                            text = stringResource(R.string.bb_charge_drain_format, bb.overnightCharge, bb.todayDrain),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(bottom = 4.dp),
                                            maxLines = 1
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                BodyBatteryGauge(
                                    currentLevel = bbLevel,
                                    morningPeak = bbPeak.coerceAtLeast(bbLevel),
                                    accentColor = bbColor
                                )
                                if (bb != null && bb.sparkline7d.size >= 2) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    MiniSparkline(values = bb.sparkline7d, color = bbColor, height = 18.dp)
                                }
                            }
                        }

                        // TILE 2: SLEEP QUALITY SCORE (only if real sleep data exists)
                        if (hasSleep) {
                            val sleepScore = sq?.score ?: 0
                            val sleepGradeRes = when (sq?.grade) {
                                SleepQualityGrade.EXCELLENT -> R.string.sleep_grade_excellent
                                SleepQualityGrade.GOOD -> R.string.sleep_grade_good
                                SleepQualityGrade.FAIR -> R.string.sleep_grade_fair
                                else -> R.string.sleep_grade_poor
                            }
                            val sleepTint = when (sq?.grade) {
                                SleepQualityGrade.EXCELLENT, SleepQualityGrade.GOOD -> sem.good
                                SleepQualityGrade.FAIR -> sem.caution
                                else -> sem.alert
                            }
                            GarnewCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = GarnewTokens.TileRadius,
                                contentPadding = BentoTightPadding,
                                onClick = {
                                    showSleepScoreSheet = true
                                    setSheetOpen(true)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bedtime,
                                            contentDescription = null,
                                            tint = sem.sleepAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.ring_sleep),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    if (todayMetric.sleepDurationMin > 0) {
                                        Text(
                                            text = ReadinessEngine.formatDuration(todayMetric.sleepDurationMin),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                if (sleepScore > 0) {
                                    Row(
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AnimatedIntCounter(
                                            targetValue = sleepScore,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(sleepGradeRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = sleepTint,
                                            modifier = Modifier.padding(bottom = 4.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                MiniSleepStagesStrip(
                                    deepMin = todayMetric.deepSleepMin,
                                    remMin = todayMetric.remSleepMin,
                                    lightMin = todayMetric.lightSleepMin,
                                    awakeMin = todayMetric.awakeMin
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NightlightRound,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = insights.bedtimeShort,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "today_vitals_row_b") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .expressiveEntrance(2),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // TILE 3: HEART RATE (ZERO-GUESSWORK: ONLY SHOW WHEN REAL RHR OR HRV EXISTS!)
                    val hasHeartData = todayMetric.rhr > 0 || todayMetric.hrv > 0.0
                    if (hasHeartData) {
                        val heart = pulse?.heartAns
                        val ansLabelRes = when (heart?.ansState) {
                            AnsBalanceState.RESTORATIVE -> R.string.ans_state_restorative
                            AnsBalanceState.STRAINED -> R.string.ans_state_strained
                            else -> R.string.ans_state_balanced
                        }
                        val ansTint = when (heart?.ansState) {
                            AnsBalanceState.RESTORATIVE -> sem.good
                            AnsBalanceState.STRAINED -> sem.alert
                            else -> MaterialTheme.colorScheme.primary
                        }
                        GarnewCard(
                            modifier = Modifier.weight(1f),
                            cornerRadius = GarnewTokens.TileRadius,
                            contentPadding = BentoTightPadding,
                            onClick = {
                                showHeartAnsSheet = true
                                setSheetOpen(true)
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = sem.alert,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.heart_tile_title),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = stringResource(ansLabelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ansTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .privacyBlur(privacy),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                if (todayMetric.rhr > 0) {
                                    Row(
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "${todayMetric.rhr}",
                                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "bpm",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(bottom = 4.dp)
                                        )
                                    }
                                }
                                if (todayMetric.hrv > 0.0) {
                                    Text(
                                        text = "HRV ${todayMetric.hrv.toInt()}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = ansTint,
                                        modifier = Modifier.padding(bottom = 3.dp)
                                    )
                                }
                            }

                            if (heart != null && heart.hrvSparkline7d.size >= 2) {
                                Spacer(modifier = Modifier.height(6.dp))
                                MiniSparkline(
                                    values = heart.hrvSparkline7d,
                                    color = ansTint,
                                    height = 22.dp,
                                    modifier = Modifier.privacyBlur(privacy)
                                )
                            }
                        }
                    }

                    // TILE 4: MOVEMENT STEPS & WEEKLY WHO 150m INTENSITY
                    val whoMin = pulse?.strain?.weeklyIntensityMinutes ?: 0
                    val whoGoal = pulse?.strain?.weeklyIntensityGoal ?: 150
                    GarnewCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = GarnewTokens.TileRadius,
                        contentPadding = BentoTightPadding,
                        onClick = onOpenSport
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                                    contentDescription = null,
                                    tint = sem.movementAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.ring_movement),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = stringResource(R.string.who_intensity_short_format, whoMin, whoGoal),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = if (whoMin >= whoGoal) sem.good else MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        if (readiness.movementGoal.isSuspendedForRecovery) {
                            Text(
                                text = stringResource(R.string.ring_paused),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            WavyProgressBar(progress = 1f, activeColor = sem.caution, height = 10.dp, amplitudeDp = 2.dp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "🛡️ ${stringResource(R.string.ring_recovery)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = sem.caution,
                                maxLines = 1
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AnimatedIntCounter(
                                    targetValue = todayMetric.steps,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "/${readiness.movementGoal.targetSteps}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            WavyProgressBar(
                                progress = readiness.movementGoal.progressFraction,
                                activeColor = sem.movementAccent,
                                height = 12.dp,
                                amplitudeDp = 2.5.dp
                            )
                        }
                    }
                }
            }
        }

        // =====================================================================
        // 3. COMPACT FUEL STRIP (HYDRATION +250ml & CAFFEINE) — ABOVE THE FOLD!
        // =====================================================================
        state.hydrationCaffeine?.let { hc ->
            item(key = "today_compact_fuel") {
                val cafAccent = if (hc.bedtimeCaffeineWarning) sem.alert else sem.good
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .expressiveEntrance(3),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Compact Hydration Tile
                    GarnewCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = GarnewTokens.TileRadius,
                        contentPadding = BentoTightPadding
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WaterDrop,
                                    contentDescription = null,
                                    tint = sem.sleepLight,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.water_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Surface(
                                onClick = onAddWater250,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = stringResource(R.string.water_plus_250),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.water_progress_format, hc.waterTodayMl, hc.waterTargetMl),
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        WavyProgressBar(
                            progress = hc.waterProgressFraction.coerceIn(0f, 1f),
                            activeColor = sem.sleepLight,
                            height = 10.dp,
                            amplitudeDp = 2.dp
                        )
                    }

                    // Compact Caffeine Tile (tap -> full pharmacokinetic decay curve BottomSheet)
                    GarnewCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = GarnewTokens.TileRadius,
                        contentPadding = BentoTightPadding,
                        onClick = {
                            showCaffeineSheet = true
                            setSheetOpen(true)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalCafe,
                                    contentDescription = null,
                                    tint = cafAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.caffeine_now_format, hc.caffeineActiveNowMg),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = stringResource(R.string.caffeine_bedtime_short_format, hc.caffeineAtBedtimeMg),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = cafAccent,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = { onAddCaffeine(75, "Espresso") },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "+75 mg",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    maxLines = 1
                                )
                            }
                            Surface(
                                onClick = { onAddCaffeine(120, "Coffee") },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "+120 mg",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // =====================================================================
        // 4. COMPACT EXPRESSIVE QUICK-ACTION PILL STRIP (ABOVE THE FOLD!)
        // =====================================================================
        item(key = "today_quick_pill_strip") {
            LazyRow(
                modifier = Modifier.expressiveEntrance(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (fitnessAge != null) {
                    item {
                        val younger = fitnessAge.deltaYears <= 0.0
                        Surface(
                            onClick = onOpenHealth,
                            shape = CircleShape,
                            color = if (younger) sem.goodContainer else sem.cautionContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .privacyBlur(privacy),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (fitnessAge.agingPace <= 1.0) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                    contentDescription = null,
                                    tint = if (younger) sem.onGoodContainer else sem.onCautionContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${stringResource(R.string.quick_age_pill_format, fitnessAge.fitnessAge)} (${fitnessAge.formattedDelta})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (younger) sem.onGoodContainer else sem.onCautionContainer
                                )
                            }
                        }
                    }
                }
                state.streakSummary?.let { streak ->
                    item {
                        val shielded = streak.isCurrentlyShielded
                        Surface(
                            onClick = {
                                showStreakSheet = true
                                setSheetOpen(true)
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (shielded) Icons.Rounded.Shield else Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = if (shielded) sem.sleepRem else sem.caution,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.streak_days_format, streak.movementStreakDays),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                item {
                    Surface(
                        onClick = onOpenBreathing,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SelfImprovement,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.breathe_quick_chip),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
                if (state.wrappedWeekly != null) {
                    item {
                        Surface(
                            onClick = onOpenWrapped,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.wrapped_short_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
                item {
                    Surface(
                        onClick = onOpenMorningReport,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.morning_report_pill),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        // =====================================================================
        // 5. LOCAL AI & ON-DEVICE ML REVIEW CARD (1-TAP TO AI COACH & HISTORY)
        // =====================================================================
        item(key = "today_local_ai_review_card") {
            val latestReview = state.aiReviews.firstOrNull()
            val ml = state.localMl
            val mlRiskColor = when (ml?.anomalyLevel) {
                HealthRadarLevel.ALERT -> sem.alert
                HealthRadarLevel.CAUTION -> sem.caution
                else -> sem.good
            }
            GarnewCard(
                entranceIndex = 4,
                cornerRadius = GarnewTokens.CardRadius,
                contentPadding = BentoTightPadding,
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                onClick = onOpenAiCoach
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = latestReview?.title ?: stringResource(R.string.today_ai_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (ml != null) {
                            Surface(
                                shape = CircleShape,
                                color = mlRiskColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = stringResource(R.string.ai_ml_risk_pill, ml.multivariateAnomalyRiskPct),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = mlRiskColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = latestReview?.content ?: stringResource(R.string.today_ai_card_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // =====================================================================
        // 5B. NEW OFFICIAL GARMIN API EXPRESSIVE TILES (ONLY WHEN API HAS DATA!)
        // =====================================================================
        pulse?.intradayHeartRate?.let { hrCurve ->
            item(key = "today_api_intraday_hr") {
                IntradayHeartRateCard(
                    summary = hrCurve,
                    privacyMode = privacy
                )
            }
        }
        if (pulse != null && pulse.intradayBodyBattery.size >= 3) {
            item(key = "today_api_intraday_bb") {
                IntradayBodyBatteryCard(points = pulse.intradayBodyBattery)
            }
        }
        pulse?.nutrition?.let { nutr ->
            item(key = "today_api_nutrition") {
                DailyNutritionCard(nutrition = nutr)
            }
        }

        // =====================================================================
        // BELOW THE FOLD: QUICK HABITS + WEEKLY WHO CARDIO + FITNESS AGE HERO
        // =====================================================================
        if (quickHabitTags.isNotEmpty()) {
            item(key = "today_quick_habits") {
                GarnewCard(
                    entranceIndex = 4,
                    cornerRadius = GarnewTokens.CardRadius,
                    contentPadding = BentoTightPadding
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
                    Spacer(modifier = Modifier.height(8.dp))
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

        // Weekly WHO 150-min Intensity Progress + Fitness Age Mini-Hero
        if (pulse != null || fitnessAge != null) {
            item(key = "section_long_term_header") {
                GarnewSectionHeader(
                    title = stringResource(R.string.section_today_long_term),
                    icon = Icons.Rounded.AutoAwesome
                )
            }
        }

        pulse?.strain?.let { strain ->
            item(key = "today_who_intensity") {
                val metGoal = strain.weeklyIntensityMinutes >= strain.weeklyIntensityGoal
                val barTint = if (metGoal) sem.good else MaterialTheme.colorScheme.primary
                GarnewCard(
                    cornerRadius = GarnewTokens.TileRadius,
                    contentPadding = BentoTightPadding,
                    onClick = onOpenSport
                ) {
                    GarnewCardHeader(
                        title = stringResource(R.string.who_intensity_card_title),
                        subtitle = stringResource(R.string.who_intensity_card_sub, strain.weeklyIntensityMinutes, strain.weeklyIntensityGoal),
                        icon = Icons.Rounded.Bolt,
                        iconTint = barTint,
                        trailing = {
                            StatusPill(
                                text = "${(strain.weeklyIntensityFraction * 100).toInt()}%",
                                containerColor = if (metGoal) sem.goodContainer else MaterialTheme.colorScheme.primaryContainer,
                                contentColor = if (metGoal) sem.onGoodContainer else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    WavyProgressBar(
                        progress = strain.weeklyIntensityFraction,
                        activeColor = barTint,
                        height = 12.dp,
                        amplitudeDp = 2.5.dp
                    )
                }
            }
        }

        if (fitnessAge != null) {
            item(key = "today_fitness_age") {
                val younger = fitnessAge.deltaYears <= 0.0
                val slower = fitnessAge.agingPace <= 1.0
                val paceFormatted = String.format(locale, "%.2fx", fitnessAge.agingPace)
                GarnewCard(
                    cornerRadius = GarnewTokens.CardRadius,
                    contentPadding = BentoTightPadding,
                    onClick = onOpenHealth
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ExpressiveOrganicHero(
                            containerColor = if (younger) sem.goodContainer else sem.cautionContainer,
                            size = 76.dp,
                            shape = ExpressiveShapes.softScallop(lobes = 10, depthFraction = 0.06f)
                        ) {
                            AnimatedFloatCounter(
                                targetValue = fitnessAge.fitnessAge.toFloat(),
                                formatter = { String.format(locale, "%.1f", it) },
                                style = MaterialTheme.typography.headlineSmall,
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
                            Spacer(modifier = Modifier.height(6.dp))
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

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }

    // =========================================================================
    // PROGRESSIVE DISCLOSURE BOTTOM SHEETS (RICH DEPTH ON TAP!)
    // =========================================================================

    if (showBriefSheet && insights != null && readiness != null) {
        GarnewDetailBottomSheet(
            title = insights.headline,
            onDismiss = {
                showBriefSheet = false
                setSheetOpen(false)
            }
        ) {
            DataOriginBadge(origin = readiness.origin)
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

    if (showBodyBatterySheet && pulse != null) {
        val bb = pulse.bodyBattery
        GarnewDetailBottomSheet(
            title = stringResource(R.string.bb_detail_title),
            onDismiss = {
                showBodyBatterySheet = false
                setSheetOpen(false)
            }
        ) {
            DataOriginBadge(origin = bb.origin)
            BodyBatteryGauge(
                currentLevel = bb.currentLevel,
                morningPeak = bb.morningPeak,
                accentColor = if (bb.currentLevel >= 65) sem.good else if (bb.currentLevel >= 35) sem.caution else sem.alert
            )
            Text(
                text = stringResource(
                    R.string.bb_detail_body,
                    bb.currentLevel,
                    bb.morningPeak,
                    bb.overnightCharge,
                    bb.todayDrain,
                    bb.avgStress
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (pulse.bodyBatteryFactors.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                Text(
                    text = stringResource(R.string.bb_factors_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                pulse.bodyBatteryFactors.forEach { factor ->
                    val labelRes = when (factor.key) {
                        "SLEEP" -> R.string.bb_factor_sleep
                        "NAP" -> R.string.bb_factor_nap
                        "WORKOUT" -> R.string.bb_factor_workout
                        "CAFFEINE" -> R.string.bb_factor_caffeine
                        else -> R.string.bb_factor_stress
                    }
                    val positive = factor.delta >= 0
                    val fColor = if (positive) sem.good else sem.alert
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = buildString {
                                append(stringResource(labelRes))
                                if (factor.detailText.isNotBlank()) append(" (${factor.detailText})")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPill(
                            text = "${if (positive) "+" else ""}${factor.delta}",
                            containerColor = fColor.copy(alpha = 0.16f),
                            contentColor = fColor
                        )
                    }
                }
            }
        }
    }

    if (showSleepScoreSheet && pulse != null && insights != null) {
        val sq = pulse.sleepQuality
        GarnewDetailBottomSheet(
            title = stringResource(R.string.sleep_score_breakdown_title, sq.score),
            onDismiss = {
                showSleepScoreSheet = false
                setSheetOpen(false)
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.sleep_detail_stats_format, sq.deepPct, sq.remPct, sq.efficiencyPct),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                DataOriginBadge(origin = sq.origin)
            }
            SleepScoreFactorRow(stringResource(R.string.sleep_factor_duration), sq.durationScore, sem.sleepAccent)
            SleepScoreFactorRow(stringResource(R.string.sleep_factor_stages), sq.architectureScore, sem.sleepRem)
            SleepScoreFactorRow(stringResource(R.string.sleep_factor_efficiency), sq.efficiencyScore, sem.good)
            SleepScoreFactorRow(stringResource(R.string.sleep_factor_calm), sq.nightRecoveryScore, MaterialTheme.colorScheme.primary)
            pulse.sleepCoach?.let { coach ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.sleep_coach_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(
                                R.string.sleep_coach_need_format,
                                ReadinessEngine.formatDuration(coach.tonightNeedMin),
                                ReadinessEngine.formatTime(coach.recommendedBedtime)
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = stringResource(
                                R.string.sleep_coach_breakdown_format,
                                ReadinessEngine.formatDuration(coach.baseGoalMin),
                                coach.strainBonusMin,
                                coach.debtPaybackMin,
                                coach.napCreditMin
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.nap_log_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(15, 20, 45, 90)) { mins ->
                    FilterChip(
                        selected = false,
                        onClick = { onLogNap(mins) },
                        label = { Text("+${mins} min") },
                        shape = CircleShape
                    )
                }
            }
        }
    }

    if (showHeartAnsSheet && pulse != null) {
        val h = pulse.heartAns
        val ansText = stringResource(
            when (h.ansState) {
                AnsBalanceState.RESTORATIVE -> R.string.ans_state_restorative
                AnsBalanceState.STRAINED -> R.string.ans_state_strained
                AnsBalanceState.BALANCED -> R.string.ans_state_balanced
            }
        )
        GarnewDetailBottomSheet(
            title = stringResource(R.string.heart_ans_detail_title),
            onDismiss = {
                showHeartAnsSheet = false
                setSheetOpen(false)
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = "$ansText (${if (h.ansBalanceScore >= 0) "+" else ""}${h.ansBalanceScore})",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                DataOriginBadge(origin = MetricOrigin.CALCULATED)
            }
            Text(
                text = stringResource(
                    R.string.heart_ans_detail_body,
                    h.rhrBpm,
                    h.rhrBaselineBpm,
                    h.hrvMs.toInt(),
                    h.hrvBaselineMs.toInt(),
                    ansText
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

    if (showCaffeineSheet && state.hydrationCaffeine != null) {
        val hc = state.hydrationCaffeine
        GarnewDetailBottomSheet(
            title = stringResource(R.string.caffeine_title),
            onDismiss = {
                showCaffeineSheet = false
                setSheetOpen(false)
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.caffeine_now_format, hc.caffeineActiveNowMg),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(
                    text = stringResource(R.string.caffeine_bedtime_format, hc.caffeineAtBedtimeMg),
                    containerColor = if (hc.bedtimeCaffeineWarning) sem.alertContainer else sem.goodContainer,
                    contentColor = if (hc.bedtimeCaffeineWarning) sem.onAlertContainer else sem.onGoodContainer
                )
            }
            CaffeineDecayCurveChart(
                points = hc.curvePoints,
                bedtimeHourDecimal = hc.bedtimeHourDecimal,
                bedtimeWarning = hc.bedtimeCaffeineWarning
            )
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

    if (showWhatTodaySheet && state.trainingLoad != null) {
        val wt = state.trainingLoad.whatToday
        GarnewDetailBottomSheet(
            title = "${stringResource(R.string.what_today_label)} • ${wt.shortTitle}",
            onDismiss = {
                showWhatTodaySheet = false
                setSheetOpen(false)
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
                setSheetOpen(false)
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

@Composable
private fun SleepScoreFactorRow(
    label: String,
    score: Int,
    color: androidx.compose.ui.graphics.Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = "$score / 100",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
        WavyProgressBar(
            progress = (score / 100f).coerceIn(0.05f, 1f),
            activeColor = color,
            height = 10.dp,
            amplitudeDp = 2.dp
        )
    }
}
