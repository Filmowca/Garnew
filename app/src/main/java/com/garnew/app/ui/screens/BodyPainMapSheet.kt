package com.garnew.app.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.domain.model.BodyRegion
import com.garnew.app.ui.theme.ExpressiveConnectedSegmentedPill
import com.garnew.app.ui.theme.GarnewThemeExtras
import kotlin.math.hypot

private data class BodyZoneHotspot(
    val region: BodyRegion,
    val normX: Float,
    val normY: Float
)

/**
 * Interactive minimalist vector Body Pain / Injury Map BottomSheet (Front / Back Canvas silhouette)
 * with 9 clickable body regions and 1–3 severity selector.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BodyPainMapSheet(
    onSavePain: (region: BodyRegion, severity: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val view = LocalView.current
    val sem = GarnewThemeExtras.semantic
    val scheme = MaterialTheme.colorScheme

    var sideIdx by remember { mutableIntStateOf(0) } // 0 = Front, 1 = Back
    var selectedRegion by remember { mutableStateOf(BodyRegion.KNEES) }
    var severity by remember { mutableIntStateOf(1) }

    val hotspots = remember(sideIdx) {
        if (sideIdx == 0) {
            listOf(
                BodyZoneHotspot(BodyRegion.NECK, 0.50f, 0.19f),
                BodyZoneHotspot(BodyRegion.SHOULDERS, 0.34f, 0.25f),
                BodyZoneHotspot(BodyRegion.SHOULDERS, 0.66f, 0.25f),
                BodyZoneHotspot(BodyRegion.HIPS, 0.50f, 0.51f),
                BodyZoneHotspot(BodyRegion.THIGHS, 0.42f, 0.64f),
                BodyZoneHotspot(BodyRegion.THIGHS, 0.58f, 0.64f),
                BodyZoneHotspot(BodyRegion.KNEES, 0.42f, 0.75f),
                BodyZoneHotspot(BodyRegion.KNEES, 0.58f, 0.75f),
                BodyZoneHotspot(BodyRegion.ANKLES_FEET, 0.42f, 0.92f),
                BodyZoneHotspot(BodyRegion.ANKLES_FEET, 0.58f, 0.92f)
            )
        } else {
            listOf(
                BodyZoneHotspot(BodyRegion.NECK, 0.50f, 0.19f),
                BodyZoneHotspot(BodyRegion.UPPER_BACK, 0.50f, 0.31f),
                BodyZoneHotspot(BodyRegion.LOWER_BACK, 0.50f, 0.44f),
                BodyZoneHotspot(BodyRegion.HIPS, 0.50f, 0.53f),
                BodyZoneHotspot(BodyRegion.CALVES, 0.42f, 0.83f),
                BodyZoneHotspot(BodyRegion.CALVES, 0.58f, 0.83f),
                BodyZoneHotspot(BodyRegion.ANKLES_FEET, 0.42f, 0.92f),
                BodyZoneHotspot(BodyRegion.ANKLES_FEET, 0.58f, 0.92f)
            )
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.pain_map_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )

            ExpressiveConnectedSegmentedPill(
                options = listOf(stringResource(R.string.pain_front), stringResource(R.string.pain_back)),
                selectedIndex = sideIdx,
                onSelect = { sideIdx = it },
                modifier = Modifier.fillMaxWidth(0.65f)
            )

            // Minimalist rounded vector silhouette with tappable hotspots
            val bodyColor = scheme.surfaceContainerHigh
            val sevColor = when (severity) {
                3 -> sem.alert
                2 -> sem.caution
                else -> scheme.primary
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(215.dp)
                    .pointerInput(hotspots) {
                        detectTapGestures { tap ->
                            val nearest = hotspots.minByOrNull { hs ->
                                hypot(tap.x - hs.normX * size.width, tap.y - hs.normY * size.height)
                            }
                            if (nearest != null) {
                                selectedRegion = nearest.region
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        }
                    }
            ) {
                val cx = size.width / 2f
                val h = size.height
                // Head
                drawCircle(bodyColor, radius = h * 0.068f, center = Offset(cx, h * 0.10f))
                // Torso
                drawRoundRect(
                    color = bodyColor,
                    topLeft = Offset(cx - h * 0.14f, h * 0.20f),
                    size = Size(h * 0.28f, h * 0.32f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
                // Arms
                drawRoundRect(bodyColor, Offset(cx - h * 0.22f, h * 0.22f), Size(h * 0.07f, h * 0.28f), CornerRadius(14f, 14f))
                drawRoundRect(bodyColor, Offset(cx + h * 0.15f, h * 0.22f), Size(h * 0.07f, h * 0.28f), CornerRadius(14f, 14f))
                // Legs
                drawRoundRect(bodyColor, Offset(cx - h * 0.12f, h * 0.54f), Size(h * 0.10f, h * 0.40f), CornerRadius(16f, 16f))
                drawRoundRect(bodyColor, Offset(cx + h * 0.02f, h * 0.54f), Size(h * 0.10f, h * 0.40f), CornerRadius(16f, 16f))

                // Interactive hotspots
                hotspots.forEach { hs ->
                    val active = hs.region == selectedRegion
                    val center = Offset(hs.normX * size.width, hs.normY * h)
                    drawCircle(
                        color = if (active) sevColor.copy(alpha = 0.28f) else scheme.outline.copy(alpha = 0.18f),
                        radius = if (active) 16.dp.toPx() else 10.dp.toPx(),
                        center = center
                    )
                    drawCircle(
                        color = if (active) sevColor else scheme.onSurfaceVariant.copy(alpha = 0.55f),
                        radius = if (active) 8.dp.toPx() else 5.dp.toPx(),
                        center = center
                    )
                }
            }

            // Quick region chips for exact accessibility selection
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                BodyRegion.entries.forEach { reg ->
                    FilterChip(
                        selected = selectedRegion == reg,
                        onClick = {
                            selectedRegion = reg
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        },
                        label = { Text(stringResource(bodyRegionLabelRes(reg))) },
                        shape = CircleShape
                    )
                }
            }

            // Severity selector (1..3)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1 to R.string.pain_mild, 2 to R.string.pain_moderate, 3 to R.string.pain_severe).forEach { (lvl, res) ->
                    FilterChip(
                        selected = severity == lvl,
                        onClick = { severity = lvl },
                        label = { Text(stringResource(res)) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Button(
                onClick = {
                    onSavePain(selectedRegion, severity)
                    onDismiss()
                },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("${stringResource(R.string.save)} • ${stringResource(bodyRegionLabelRes(selectedRegion))}")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

fun bodyRegionLabelRes(region: BodyRegion): Int = when (region) {
    BodyRegion.NECK -> R.string.pain_region_neck
    BodyRegion.SHOULDERS -> R.string.pain_region_shoulders
    BodyRegion.UPPER_BACK -> R.string.pain_region_upper_back
    BodyRegion.LOWER_BACK -> R.string.pain_region_lower_back
    BodyRegion.HIPS -> R.string.pain_region_hips
    BodyRegion.THIGHS -> R.string.pain_region_thighs
    BodyRegion.KNEES -> R.string.pain_region_knees
    BodyRegion.CALVES -> R.string.pain_region_calves
    BodyRegion.ANKLES_FEET -> R.string.pain_region_ankles
}
