package com.garnew.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.model.AlgorithmConfig
import com.garnew.app.domain.model.AlgorithmPreset
import com.garnew.app.domain.model.MetricOrigin
import com.garnew.app.ui.components.DataOriginBadge
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.components.StatusPill
import com.garnew.app.ui.viewmodel.GarnewUiState
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Power-user / Geek "Algorithms & Formulas Lab":
 * Inspect exact mathematical formulas + live plugged-in values from today's biometrics
 * and tune engine weights, thresholds, and physiological constants in real time.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlgorithmLabScreen(
    state: GarnewUiState,
    onUpdateAlgorithmConfig: (AlgorithmConfig) -> Unit,
    onUpdateCaffeineHalfLife: (Double) -> Unit,
    onResetDefaults: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cfg = state.preferences.algorithmConfig
    val halfLife = state.preferences.caffeineHalfLifeHours
    val locale = Locale.getDefault()
    val context = LocalContext.current
    val copiedMsg = stringResource(R.string.algo_copied_msg)

    var readinessOpen by remember { mutableStateOf(true) }
    var radarOpen by remember { mutableStateOf(false) }
    var sleepOpen by remember { mutableStateOf(false) }
    var strainOpen by remember { mutableStateOf(false) }
    var strengthOpen by remember { mutableStateOf(false) }
    var pharmOpen by remember { mutableStateOf(false) }

    val rWeights = cfg.normalizedReadinessWeights()
    val sWeights = cfg.normalizedSleepWeights()

    fun buildTextSnapshot(): String = buildString {
        appendLine("=== Garnew Algorithm Lab Snapshot ===")
        appendLine("Baseline window: ${cfg.baselineWindowDays} d")
        appendLine(
            "Readiness weights: HRV ${(rWeights.hrv * 100).roundToInt()}% | RHR ${(rWeights.rhr * 100).roundToInt()}% | " +
                "Sleep ${(rWeights.sleep * 100).roundToInt()}% | BB ${(rWeights.bodyBattery * 100).roundToInt()}% (k=${String.format(Locale.US, "%.1f", cfg.readinessZScoreSensitivity)})"
        )
        appendLine(
            "Sleep Quality weights: Dur ${(sWeights.duration * 100).roundToInt()}% | Arch ${(sWeights.architecture * 100).roundToInt()}% | " +
                "Eff ${(sWeights.efficiency * 100).roundToInt()}% | NightRec ${(sWeights.nightRecovery * 100).roundToInt()}%"
        )
        appendLine(
            "Radar Z thresholds: Warn=${String.format(Locale.US, "%.2f", cfg.radarWarnZThreshold)} SD | " +
                "Alert=${String.format(Locale.US, "%.2f", cfg.radarAlertZThreshold)} SD"
        )
        appendLine(
            "Strain scale: ${String.format(Locale.US, "%.1f", cfg.strainScaleFactor)} | " +
                "Recovery mult: ${String.format(Locale.US, "%.2f", cfg.recoveryTimeMultiplier)}x"
        )
        appendLine("Muscle recovery tau (large): ${cfg.muscleRecoveryBaseHours} h")
        appendLine("Caffeine half-life: ${String.format(Locale.US, "%.1f", halfLife)} h | Sweat rate: ${cfg.workoutSweatMlPerHour} ml/h")
        state.readiness?.let { r ->
            appendLine("--- Live Today ---")
            appendLine("Readiness=${r.score}% (HRV=${r.hrvContribution}, RHR=${r.rhrContribution}, Sleep=${r.sleepContribution}, BB=${r.bodyBatteryContribution})")
        }
        state.dailyPulse?.let { p ->
            appendLine("SleepScore=${p.sleepQuality.score}/100 | Strain=${String.format(Locale.US, "%.1f", p.strain.score)}/21 | BB=${p.bodyBattery.currentLevel}%")
        }
        state.baseline?.let { b ->
            appendLine(
                "Z-scores: HRV=${String.format(Locale.US, "%+.2f", b.hrv.zScore)}, " +
                    "RHR=${String.format(Locale.US, "%+.2f", b.rhr.zScore)}, " +
                    "Resp=${String.format(Locale.US, "%+.2f", b.respirationRate.zScore)}, " +
                    "NightStress=${String.format(Locale.US, "%+.2f", b.nightStress.zScore)}, " +
                    "SpO2=${String.format(Locale.US, "%+.2f", b.spo2.zScore)}"
            )
        }
    }.trim()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live Preview + Presets Hero Card
        item {
            GarnewCard(cornerRadius = 24.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Science,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.algo_live_preview_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    StatusPill(
                        text = stringResource(
                            if (cfg.isDefault && halfLife == 5.0) R.string.algo_badge_default
                            else R.string.algo_badge_custom
                        ),
                        containerColor = if (cfg.isDefault && halfLife == 5.0) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        contentColor = if (cfg.isDefault && halfLife == 5.0) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.algo_lab_intro),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiveMetricChip(
                        label = stringResource(R.string.ring_readiness),
                        value = state.readiness?.let { "${it.score}%" } ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                    LiveMetricChip(
                        label = stringResource(R.string.algo_chip_sleep),
                        value = state.dailyPulse?.let { "${it.sleepQuality.score}" } ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                    LiveMetricChip(
                        label = stringResource(R.string.algo_chip_strain),
                        value = state.dailyPulse?.let { String.format(locale, "%.1f", it.strain.score) } ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                    LiveMetricChip(
                        label = stringResource(R.string.algo_chip_recovery),
                        value = state.trainingLoad?.let { "${it.recoveryHoursRemaining}h" } ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.algo_presets_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val presets = listOf(
                        AlgorithmPreset.BALANCED to R.string.algo_preset_balanced,
                        AlgorithmPreset.HRV_FIRST to R.string.algo_preset_hrv,
                        AlgorithmPreset.SLEEP_FIRST to R.string.algo_preset_sleep,
                        AlgorithmPreset.ATHLETE to R.string.algo_preset_athlete
                    )
                    presets.forEach { (preset, labelRes) ->
                        val presetCfg = AlgorithmConfig.fromPreset(preset)
                        FilterChip(
                            selected = cfg == presetCfg,
                            onClick = { onUpdateAlgorithmConfig(presetCfg) },
                            label = { Text(stringResource(labelRes)) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onResetDefaults,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.algo_reset_btn))
                    }
                    FilledTonalButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Garnew Algorithm Lab", buildTextSnapshot()))
                            onNotifyMessage(copiedMsg)
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.algo_copy_btn))
                    }
                }
            }
        }

        // 2. Readiness Engine Card
        item {
            AlgoAccordionCard(
                title = stringResource(R.string.algo_card_readiness),
                badge = state.readiness?.let { "${it.score}%" } ?: "0–100%",
                origin = state.readiness?.origin ?: MetricOrigin.CALCULATED,
                expanded = readinessOpen,
                onToggle = { readinessOpen = !readinessOpen }
            ) {
                FormulaCodeBox(
                    formula = "S_HRV = clamp(75 + Z_HRV × k, 15..100)\n" +
                        "S_RHR = clamp(75 - Z_RHR × k, 15..100)\n" +
                        "Readiness = w_HRV·S_HRV + w_RHR·S_RHR + w_Sleep·S_Sleep + w_BB·BB"
                )
                state.readiness?.let { r ->
                    val b = state.baseline
                    LiveTraceBox(
                        text = buildString {
                            if (b != null) {
                                appendLine("Z_HRV=${String.format(locale, "%+.2f", b.hrv.zScore)} → S_HRV=${r.hrvContribution} (×${(rWeights.hrv * 100).roundToInt()}%)")
                                appendLine("Z_RHR=${String.format(locale, "%+.2f", b.rhr.zScore)} → S_RHR=${r.rhrContribution} (×${(rWeights.rhr * 100).roundToInt()}%)")
                            }
                            appendLine("S_Sleep=${r.sleepContribution} (×${(rWeights.sleep * 100).roundToInt()}%) · BB=${r.bodyBatteryContribution} (×${(rWeights.bodyBattery * 100).roundToInt()}%)")
                            append("⇒ ${r.score}%")
                        }
                    )
                }

                AlgoIntSlider(
                    label = stringResource(R.string.algo_weight_hrv, (rWeights.hrv * 100).roundToInt()),
                    value = cfg.readinessWeightHrv,
                    range = 0..100,
                    step = 5,
                    onChange = { onUpdateAlgorithmConfig(cfg.copy(readinessWeightHrv = it)) }
                )
                AlgoIntSlider(
                    label = stringResource(R.string.algo_weight_rhr, (rWeights.rhr * 100).roundToInt()),
                    value = cfg.readinessWeightRhr,
                    range = 0..100,
                    step = 5,
                    onChange = { onUpdateAlgorithmConfig(cfg.copy(readinessWeightRhr = it)) }
                )
                AlgoIntSlider(
                    label = stringResource(R.string.algo_weight_sleep, (rWeights.sleep * 100).roundToInt()),
                    value = cfg.readinessWeightSleep,
                    range = 0..100,
                    step = 5,
                    onChange = { onUpdateAlgorithmConfig(cfg.copy(readinessWeightSleep = it)) }
                )
                AlgoIntSlider(
                    label = stringResource(R.string.algo_weight_bb, (rWeights.bodyBattery * 100).roundToInt()),
                    value = cfg.readinessWeightBodyBattery,
                    range = 0..100,
                    step = 5,
                    onChange = { onUpdateAlgorithmConfig(cfg.copy(readinessWeightBodyBattery = it)) }
                )
                AlgoDoubleSlider(
                    label = stringResource(R.string.algo_z_sensitivity, cfg.readinessZScoreSensitivity),
                    value = cfg.readinessZScoreSensitivity,
                    range = 8.0f..28.0f,
                    step = 1.0,
                    onChange = { onUpdateAlgorithmConfig(cfg.copy(readinessZScoreSensitivity = it)) }
                )
            }
        }

        // 3. Baseline & Health Radar Card
        item {
            AlgoAccordionCard(
                title = stringResource(R.string.algo_card_radar),
                badge = state.radar?.let { "${it.level.badgeEmoji} ${5 - it.flaggedCount}/5" } ?: "${cfg.baselineWindowDays}d",
                origin = MetricOrigin.CALCULATED,
                expanded = radarOpen,
                onToggle = { radarOpen = !radarOpen }
            ) {
                FormulaCodeBox(
                    formula = "Z = (x_today - μ_N) / max(SD_N, SD_floor)\n" +
                        "Caution: ≥1 metric |Z| ≥ Z_warn (sick days excluded)\n" +
                        "Alert: ≥2 metrics |Z| ≥ Z_alert  OR  (≥3 warn & ≥1 alert)"
                )
                state.baseline?.let { b ->
                    LiveTraceBox(
                        text = buildString {
                            appendLine("Window N = ${cfg.baselineWindowDays}d (samples=${b.hrv.sampleSize})")
                            appendLine("HRV: ${String.format(locale, "%.1f", b.hrv.currentValue)} vs μ=${String.format(locale, "%.1f", b.hrv.mean30d)} (Z=${String.format(locale, "%+.2f", b.hrv.zScore)})")
                            appendLine("RHR: ${b.rhr.currentValue.roundToInt()} vs μ=${String.format(locale, "%.1f", b.rhr.mean30d)} (Z=${String.format(locale, "%+.2f", b.rhr.zScore)})")
                            appendLine("Resp: ${String.format(locale, "%.1f", b.respirationRate.currentValue)} (Z=${String.format(locale, "%+.2f", b.respirationRate.zScore)}) · SpO2 Z=${String.format(locale, "%+.2f", b.spo2.zScore)}")
                            append("NightStress: ${b.nightStress.currentValue.roundToInt()} (Z=${String.format(locale, "%+.2f", b.nightStress.zScore)})")
                        }
                    )
                }

                AlgoIntSlider(
                    label = stringResource(R.string.algo_baseline_window, cfg.baselineWindowDays),
                    value = cfg.baselineWindowDays,
                    range = 14..60,
                    step = 2,
                    onChange = { onUpdateAlgorithmConfig(cfg.copy(baselineWindowDays = it)) }
                )
                AlgoDoubleSlider(
                    label = stringResource(R.string.algo_radar_warn_z, cfg.radarWarnZThreshold),
                    value = cfg.radarWarnZThreshold,
                    range = 0.6f..1.6f,
                    step = 0.05,
                    onChange = { newWarn ->
                        val nextAlert = maxOf(cfg.radarAlertZThreshold, newWarn + 0.25)
                        onUpdateAlgorithmConfig(cfg.copy(radarWarnZThreshold = newWarn, radarAlertZThreshold = nextAlert))
                    }
                )
                AlgoDoubleSlider(
                    label = stringResource(R.string.algo_radar_alert_z, cfg.radarAlertZThreshold),
                    value = cfg.radarAlertZThreshold,
                    range = 1.0f..2.5f,
                    step = 0.05,
                    onChange = { newAlert ->
                        val safeAlert = maxOf(newAlert, cfg.radarWarnZThreshold + 0.25)
                        onUpdateAlgorithmConfig(cfg.copy(radarAlertZThreshold = safeAlert))
                    }
                )
            }
        }

        // 4. Sleep Quality Score Card
        item {
            AlgoAccordionCard(
                title = stringResource(R.string.algo_card_sleep),
                badge = state.dailyPulse?.let { "${it.sleepQuality.score}/100" } ?: "0–100",
                origin = state.dailyPulse?.sleepQuality?.origin ?: MetricOrigin.CALCULATED,
                expanded = sleepOpen,
                onToggle = { sleepOpen = !sleepOpen }
            ) {
                FormulaCodeBox(
                    formula = "Q = w_Dur·S_dur + w_Arch·S_arch(Deep/20%, REM/23%)\n" +
                        "  + w_Eff·S_eff + w_Rec·S_nightStress"
                )
                state.dailyPulse?.sleepQuality?.let { sq ->
                    LiveTraceBox(
                        text = "Dur=${sq.durationScore} (×${(sWeights.duration * 100).roundToInt()}%) · " +
                            "Arch=${sq.architectureScore} (×${(sWeights.architecture * 100).roundToInt()}%)\n" +
                            "Eff=${sq.efficiencyScore} (×${(sWeights.efficiency * 100).roundToInt()}%) · " +
                            "NightRec=${sq.nightRecoveryScore} (×${(sWeights.nightRecovery * 100).roundToInt()}%) ⇒ ${sq.score}/100"
                    )
                }

                AlgoIntSlider(
                    label = stringResource(R.string.algo_sleep_w_dur, (sWeights.duration * 100).roundToInt()),
                    value = cfg.sleepWeightDuration,
                    range = 0..100,
                    step = 5,
                    onChange = { onUpdateAlgorithmConfig(cfg.copy(sleepWeightDuration = it)) }
                )
                AlgoIntSlider(
                    label = stringResource(R.string.algo_sleep_w_arch, (sWeights.architecture * 100).roundToInt()),
                    value = cfg.sleepWeightArchitecture,
                    range = 0..100,
                    step = 5,
                    onChange = { onUpdateAlgorithmConfig(cfg.copy(sleepWeightArchitecture = it)) }
                )
                AlgoIntSlider(
                    label = stringResource(R.string.algo_sleep_w_eff, (sWeights.efficiency * 100).roundToInt()),
                    value = cfg.sleepWeightEfficiency,
                    range = 0..100,
                    step = 5,
                    onChange = { onUpdateAlgorithmConfig(cfg.copy(sleepWeightEfficiency = it)) }
                )
                AlgoIntSlider(
                    label = stringResource(R.string.algo_sleep_w_rec, (sWeights.nightRecovery * 100).roundToInt()),
                    value = cfg.sleepWeightNightRecovery,
                    range = 0..100,
                    step = 5,
                    onChange = { onUpdateAlgorithmConfig(cfg.copy(sleepWeightNightRecovery = it)) }
                )
            }
        }

        // 5. Daily Strain & Sport Recovery Card
        item {
            AlgoAccordionCard(
                title = stringResource(R.string.algo_card_strain),
                badge = state.dailyPulse?.let { String.format(locale, "%.1f/21", it.strain.score) } ?: "0–21",
                origin = MetricOrigin.CALCULATED,
                expanded = strainOpen,
                onToggle = { strainOpen = !strainOpen }
            ) {
                FormulaCodeBox(
                    formula = "rawLoad = TRIMP_today + steps/320 + intMin·1.15\n" +
                        "Strain = clamp(ln(1 + rawLoad / 18) × α, 0..21)\n" +
                        "ACWR = avgLoad_7d / avgLoad_28d\n" +
                        "Recovery_h = (baseHrs · hrvMod + sleepDebtHrs) × mult"
                )
                state.trainingLoad?.let { tl ->
                    val strainStr = state.dailyPulse?.let { String.format(locale, "%.1f", it.strain.score) } ?: "—"
                    LiveTraceBox(
                        text = "Strain=$strainStr · Acute7d=${String.format(locale, "%.1f", tl.acuteLoad7d)} · " +
                            "Chronic28d=${String.format(locale, "%.1f", tl.chronicLoad28d)}\n" +
                            "ACWR=${String.format(locale, "%.2f", tl.acwr)} · Recovery=${tl.recoveryHoursRemaining}h"
                    )
                }

                AlgoDoubleSlider(
                    label = stringResource(R.string.algo_strain_scale, cfg.strainScaleFactor),
                    value = cfg.strainScaleFactor,
                    range = 4.0f..9.0f,
                    step = 0.2,
                    onChange = { onUpdateAlgorithmConfig(cfg.copy(strainScaleFactor = it)) }
                )
                AlgoDoubleSlider(
                    label = stringResource(R.string.algo_recovery_mult, cfg.recoveryTimeMultiplier),
                    value = cfg.recoveryTimeMultiplier,
                    range = 0.6f..1.5f,
                    step = 0.05,
                    onChange = { onUpdateAlgorithmConfig(cfg.copy(recoveryTimeMultiplier = it)) }
                )
            }
        }

        // 6. Strength 1RM & Muscle Freshness Card
        item {
            AlgoAccordionCard(
                title = stringResource(R.string.algo_card_strength),
                badge = "τ=${cfg.muscleRecoveryBaseHours}h",
                origin = MetricOrigin.CALCULATED,
                expanded = strengthOpen,
                onToggle = { strengthOpen = !strengthOpen }
            ) {
                FormulaCodeBox(
                    formula = "1RM (Epley) = weight_kg × (1 + reps / 30)\n" +
                        "Freshness = 100 - Σ(sets × 8.5 × rpeFactor × e^(-Δt / τ))\n" +
                        "τ_large = ${cfg.muscleRecoveryBaseHours}h | τ_med = ${(cfg.muscleRecoveryBaseHours - 6).coerceAtLeast(18)}h | τ_small = ${(cfg.muscleRecoveryBaseHours - 12).coerceAtLeast(14)}h"
                )
                state.strengthSummary?.let { st ->
                    val lowest = st.muscleRecoveries.minByOrNull { it.freshnessPct }
                    LiveTraceBox(
                        text = "7d Volume=${st.totalVolume7dKg.roundToInt()} kg (${st.sessions7d} sessions)" +
                            if (lowest != null) "\nMost fatigued: ${lowest.muscleGroup.name} = ${lowest.freshnessPct}%" else ""
                    )
                }

                AlgoIntSlider(
                    label = stringResource(R.string.algo_muscle_tau, cfg.muscleRecoveryBaseHours),
                    value = cfg.muscleRecoveryBaseHours,
                    range = 24..72,
                    step = 2,
                    onChange = { onUpdateAlgorithmConfig(cfg.copy(muscleRecoveryBaseHours = it)) }
                )
            }
        }

        // 7. Hydration & Caffeine Pharmacokinetics Card
        item {
            AlgoAccordionCard(
                title = stringResource(R.string.algo_card_pharm),
                badge = "t½=${String.format(locale, "%.1f", halfLife)}h",
                origin = MetricOrigin.CALCULATED,
                expanded = pharmOpen,
                onToggle = { pharmOpen = !pharmOpen }
            ) {
                FormulaCodeBox(
                    formula = "C(t) = Σ C₀ · 0.5^(Δt / t½)\n" +
                        "WaterTarget = BaseGoal + duration_min × (sweat_ml_h / 60)\n" +
                        "Vigorous workout (HR≥145 or TRIMP≥70): ×1.41"
                )
                state.hydrationCaffeine?.let { hc ->
                    LiveTraceBox(
                        text = "Caffeine now=${hc.caffeineActiveNowMg} mg · bedtime=${hc.caffeineAtBedtimeMg} mg\n" +
                            "Water target=${hc.waterBaseGoalMl} + ${hc.waterWorkoutBonusMl} (workout) = ${hc.waterTargetMl} ml"
                    )
                }

                AlgoDoubleSlider(
                    label = stringResource(R.string.algo_caffeine_hl, halfLife),
                    value = halfLife,
                    range = 3.0f..8.0f,
                    step = 0.25,
                    onChange = onUpdateCaffeineHalfLife
                )
                AlgoIntSlider(
                    label = stringResource(R.string.algo_sweat_rate, cfg.workoutSweatMlPerHour),
                    value = cfg.workoutSweatMlPerHour,
                    range = 300..1000,
                    step = 25,
                    onChange = { onUpdateAlgorithmConfig(cfg.copy(workoutSweatMlPerHour = it)) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun LiveMetricChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AlgoAccordionCard(
    title: String,
    badge: String,
    origin: MetricOrigin = MetricOrigin.CALCULATED,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    GarnewCard(cornerRadius = 22.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onToggle)
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    text = badge,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                DataOriginBadge(origin = origin)
                content()
            }
        }
    }
}

@Composable
private fun FormulaCodeBox(formula: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = formula,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(10.dp)
        )
    }
}

@Composable
private fun LiveTraceBox(text: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(10.dp)
        )
    }
}

@Composable
private fun AlgoIntSlider(
    label: String,
    value: Int,
    range: IntRange,
    step: Int,
    onChange: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface
        )
        Slider(
            value = value.toFloat().coerceIn(range.first.toFloat(), range.last.toFloat()),
            onValueChange = { raw ->
                val snapped = ((raw / step).roundToInt() * step).coerceIn(range.first, range.last)
                if (snapped != value) onChange(snapped)
            },
            valueRange = range.first.toFloat()..range.last.toFloat()
        )
    }
}

@Composable
private fun AlgoDoubleSlider(
    label: String,
    value: Double,
    range: ClosedFloatingPointRange<Float>,
    step: Double,
    onChange: (Double) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface
        )
        Slider(
            value = value.toFloat().coerceIn(range.start, range.endInclusive),
            onValueChange = { raw ->
                val snapped = (((raw / step).roundToInt()) * step)
                    .coerceIn(range.start.toDouble(), range.endInclusive.toDouble())
                val rounded = (snapped * 100.0).roundToInt() / 100.0
                if (rounded != value) onChange(rounded)
            },
            valueRange = range
        )
    }
}
