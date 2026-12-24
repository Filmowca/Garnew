package com.garnew.app.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.model.BreathingProtocol
import com.garnew.app.ui.theme.ExpressiveConnectedSegmentedPill
import com.garnew.app.ui.theme.ExpressiveShapes
import com.garnew.app.ui.theme.GarnewMotion
import com.garnew.app.ui.theme.GarnewThemeExtras
import kotlinx.coroutines.delay

private enum class BreathPhase { INHALE, HOLD_IN, EXHALE, HOLD_OUT }

/**
 * Material 3 Expressive 2-minute Breathing Exercise screen with organic Soft Scallop breathing motion,
 * eyes-closed gentle VibrationEffect cues, and automatic Journal habit logging upon completion.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BreathingExerciseScreen(
    onSessionCompleted: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sem = GarnewThemeExtras.semantic
    val scheme = MaterialTheme.colorScheme

    var protocol by remember { mutableStateOf(BreathingProtocol.BOX_4_4_4_4) }
    var durationIdx by remember { mutableIntStateOf(1) } // 0=1m, 1=2m, 2=5m
    val totalTargetSec = when (durationIdx) {
        0 -> 60
        2 -> 300
        else -> 120
    }

    var isRunning by remember { mutableStateOf(false) }
    var hapticsEnabled by remember { mutableStateOf(true) }
    var remainingTotalSec by remember(totalTargetSec) { mutableIntStateOf(totalTargetSec) }
    var phase by remember { mutableStateOf(BreathPhase.INHALE) }
    var phaseSecLeft by remember(protocol) { mutableIntStateOf(protocol.inhaleSec) }

    fun pulseHaptic(strong: Boolean) {
        if (!hapticsEnabled) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createOneShot(
                        if (strong) 45L else 22L,
                        if (strong) 120 else 70
                    )
                )
            }
        }
    }

    LaunchedEffect(isRunning, protocol, totalTargetSec) {
        if (!isRunning) return@LaunchedEffect
        if (remainingTotalSec <= 0) remainingTotalSec = totalTargetSec
        pulseHaptic(true)
        while (isRunning && remainingTotalSec > 0) {
            delay(1000L)
            remainingTotalSec -= 1
            if (phaseSecLeft > 1) {
                phaseSecLeft -= 1
            } else {
                // Transition to next non-zero phase
                val next = nextPhase(phase, protocol)
                phase = next.first
                phaseSecLeft = next.second
                pulseHaptic(phase == BreathPhase.INHALE || phase == BreathPhase.EXHALE)
            }
        }
        if (remainingTotalSec <= 0 && isRunning) {
            isRunning = false
            pulseHaptic(true)
            onSessionCompleted()
        }
    }

    val targetScale = when {
        !isRunning -> 0.78f
        phase == BreathPhase.INHALE -> 1.12f
        phase == BreathPhase.HOLD_IN -> 1.15f
        phase == BreathPhase.EXHALE -> 0.68f
        else -> 0.66f
    }
    val animDurationMs = when (phase) {
        BreathPhase.INHALE -> protocol.inhaleSec * 1000
        BreathPhase.EXHALE -> protocol.exhaleSec * 1000
        else -> 650
    }
    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = animDurationMs.coerceAtLeast(350)),
        label = "breath_scale"
    )
    val shapeColor by animateColorAsState(
        targetValue = when (phase) {
            BreathPhase.INHALE -> scheme.primaryContainer
            BreathPhase.HOLD_IN -> sem.goodContainer
            BreathPhase.EXHALE -> scheme.secondaryContainer
            BreathPhase.HOLD_OUT -> scheme.surfaceContainerHigh
        },
        animationSpec = GarnewMotion.effects(),
        label = "breath_color"
    )
    val labelRes = when (phase) {
        BreathPhase.INHALE -> R.string.breathe_phase_inhale
        BreathPhase.HOLD_IN, BreathPhase.HOLD_OUT -> R.string.breathe_phase_hold
        BreathPhase.EXHALE -> R.string.breathe_phase_exhale
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.breathe_title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = { hapticsEnabled = !hapticsEnabled }) {
                        Icon(
                            imageVector = if (hapticsEnabled) Icons.Rounded.Vibration else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = null,
                            tint = if (hapticsEnabled) scheme.primary else scheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Protocol selector pills
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        BreathingProtocol.BOX_4_4_4_4 to R.string.breathe_box,
                        BreathingProtocol.SLEEP_4_7_8 to R.string.breathe_sleep,
                        BreathingProtocol.RESET_4_6 to R.string.breathe_reset
                    ).forEach { (proto, res) ->
                        FilterChip(
                            selected = protocol == proto,
                            onClick = {
                                protocol = proto
                                isRunning = false
                                phase = BreathPhase.INHALE
                                phaseSecLeft = proto.inhaleSec
                                remainingTotalSec = totalTargetSec
                            },
                            label = { Text(stringResource(res)) },
                            shape = CircleShape
                        )
                    }
                }
                ExpressiveConnectedSegmentedPill(
                    options = listOf("1 min", "2 min", "5 min"),
                    selectedIndex = durationIdx,
                    onSelect = {
                        durationIdx = it
                        isRunning = false
                    },
                    modifier = Modifier.fillMaxWidth(0.72f)
                )
            }

            // Center Organic Soft Scallop breathing hero
            Box(
                modifier = Modifier.size(260.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = ExpressiveShapes.softScallop(lobes = 10, depthFraction = 0.06f),
                    color = shapeColor,
                    modifier = Modifier
                        .size(220.dp)
                        .scale(animatedScale)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onPrimaryContainer
                        )
                        Text(
                            text = if (isRunning) "$phaseSecLeft" else "${remainingTotalSec / 60}:${"%02d".format(remainingTotalSec % 60)}",
                            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Bottom Start/Pause CTA + remaining time
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "%d:%02d".format(remainingTotalSec / 60, remainingTotalSec % 60),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = scheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        if (!isRunning && remainingTotalSec <= 0) {
                            remainingTotalSec = totalTargetSec
                            phase = BreathPhase.INHALE
                            phaseSecLeft = protocol.inhaleSec
                        }
                        isRunning = !isRunning
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(stringResource(if (isRunning) R.string.breathe_pause else R.string.breathe_start))
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

private fun nextPhase(current: BreathPhase, p: BreathingProtocol): Pair<BreathPhase, Int> {
    return when (current) {
        BreathPhase.INHALE -> if (p.holdInSec > 0) BreathPhase.HOLD_IN to p.holdInSec else BreathPhase.EXHALE to p.exhaleSec
        BreathPhase.HOLD_IN -> BreathPhase.EXHALE to p.exhaleSec
        BreathPhase.EXHALE -> if (p.holdOutSec > 0) BreathPhase.HOLD_OUT to p.holdOutSec else BreathPhase.INHALE to p.inhaleSec
        BreathPhase.HOLD_OUT -> BreathPhase.INHALE to p.inhaleSec
    }
}
