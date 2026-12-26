package com.garnew.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingFlat
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.garnew.app.R
import com.garnew.app.data.ai.InstalledLocalModel
import com.garnew.app.data.ai.LocalModelCatalog
import com.garnew.app.data.ai.ModelDownloadState
import com.garnew.app.domain.model.AiChatMessage
import com.garnew.app.domain.model.AiReviewKind
import com.garnew.app.domain.model.AiReviewRecord
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.LocalAiConfig
import com.garnew.app.domain.model.LocalMlAnalysisResult
import com.garnew.app.domain.model.LocalModelPreset
import com.garnew.app.domain.model.MetricForecast
import com.garnew.app.domain.model.TrendDirection
import com.garnew.app.ui.components.GarnewCard
import com.garnew.app.ui.theme.GarnewThemeExtras
import com.garnew.app.ui.viewmodel.GarnewUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiCoachScreen(
    state: GarnewUiState,
    initialTab: Int = 0,
    onGenerateReview: (AiReviewKind) -> Unit,
    onSendChat: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onDeleteReview: (Long) -> Unit,
    onClearReviews: () -> Unit,
    onClearChat: () -> Unit,
    onApplyMlWeights: () -> Unit,
    onDownloadPreset: (LocalModelPreset) -> Unit,
    onCancelDownload: () -> Unit,
    onImportCustomGguf: (Uri) -> Unit,
    onSelectModel: (InstalledLocalModel) -> Unit,
    onDeleteModel: (String) -> Unit,
    onUnloadModel: () -> Unit,
    onUpdateAiConfig: (LocalAiConfig) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val cfg = state.preferences.localAiConfig
    val activeModel = state.installedModels.firstOrNull { it.absolutePath == cfg.activeModelPath }
        ?: state.installedModels.firstOrNull()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.ai_coach_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = activeModel?.displayName ?: stringResource(R.string.ai_model_local_ml_only),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            val tabLabels = listOf(
                stringResource(R.string.ai_tab_reviews),
                stringResource(R.string.ai_tab_chat),
                stringResource(R.string.ai_tab_models)
            )
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                tabLabels.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabLabels.size)
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            when (selectedTab) {
                0 -> AiReviewsAndTrendsTab(
                    ml = state.localMl,
                    reviews = state.aiReviews,
                    isGenerating = state.isAiGenerating,
                    streamingText = state.aiStreamingText,
                    activeModelName = activeModel?.displayName,
                    config = cfg,
                    onGenerateReview = onGenerateReview,
                    onStopGeneration = onStopGeneration,
                    onDeleteReview = onDeleteReview,
                    onClearReviews = onClearReviews,
                    onApplyMlWeights = onApplyMlWeights,
                    onToggleAutoNotify = { enabled ->
                        onUpdateAiConfig(cfg.copy(autoReviewNotificationsEnabled = enabled))
                    },
                    onOpenModelsTab = { selectedTab = 2 },
                    modifier = Modifier.weight(1f)
                )

                1 -> AiChatTab(
                    messages = state.aiChatMessages,
                    isGenerating = state.isAiGenerating,
                    streamingText = state.aiStreamingText,
                    activeModelName = activeModel?.displayName,
                    onSendChat = onSendChat,
                    onStopGeneration = onStopGeneration,
                    onClearChat = onClearChat,
                    onOpenModelsTab = { selectedTab = 2 },
                    modifier = Modifier.weight(1f)
                )

                else -> AiModelsManagerTab(
                    config = cfg,
                    installedModels = state.installedModels,
                    loadedModelPath = state.loadedModelPath,
                    downloadState = state.modelDownloadState,
                    onDownloadPreset = onDownloadPreset,
                    onCancelDownload = onCancelDownload,
                    onImportCustomGguf = onImportCustomGguf,
                    onSelectModel = onSelectModel,
                    onDeleteModel = onDeleteModel,
                    onUnloadModel = onUnloadModel,
                    onUpdateAiConfig = onUpdateAiConfig,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AiReviewsAndTrendsTab(
    ml: LocalMlAnalysisResult?,
    reviews: List<AiReviewRecord>,
    isGenerating: Boolean,
    streamingText: String,
    activeModelName: String?,
    config: LocalAiConfig,
    onGenerateReview: (AiReviewKind) -> Unit,
    onStopGeneration: () -> Unit,
    onDeleteReview: (Long) -> Unit,
    onClearReviews: () -> Unit,
    onApplyMlWeights: () -> Unit,
    onToggleAutoNotify: (Boolean) -> Unit,
    onOpenModelsTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Quick Generate Day / Night / Trend AI Review + Notification Switch
        item(key = "ai_review_actions") {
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
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.ai_review_card_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = activeModelName
                                    ?.let { stringResource(R.string.ai_active_engine_llm, it) }
                                    ?: stringResource(R.string.ai_active_engine_ml_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (activeModelName == null) {
                        TextButton(onClick = onOpenModelsTab) {
                            Text(stringResource(R.string.ai_get_model_btn))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onGenerateReview(AiReviewKind.MORNING_NIGHT_REVIEW) },
                        enabled = !isGenerating,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Bedtime, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.ai_btn_morning_review), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = { onGenerateReview(AiReviewKind.DAY_SUMMARY) },
                        enabled = !isGenerating,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.ai_btn_day_review), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { onGenerateReview(AiReviewKind.TREND_CHECK) },
                    enabled = !isGenerating,
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.ShowChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.ai_btn_trend_review))
                }

                Spacer(modifier = Modifier.height(10.dp))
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
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.ai_send_as_notification_toggle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = config.autoReviewNotificationsEnabled,
                        onCheckedChange = onToggleAutoNotify
                    )
                }
            }
        }

        // 2. Live streaming card
        if (isGenerating) {
            item(key = "ai_review_streaming") {
                GarnewCard(
                    cornerRadius = 24.dp,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.ai_generating_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FilledTonalButton(
                            onClick = onStopGeneration,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.ai_stop_btn))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    if (streamingText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = streamingText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 3. On-Device ML Analytics Card (Mahalanobis + Holt 5d Forecasts + Ridge Weights)
        if (ml != null) {
            item(key = "ai_local_ml_card") {
                val riskColor = when (ml.anomalyLevel) {
                    HealthRadarLevel.ALERT -> sem.alert
                    HealthRadarLevel.CAUTION -> sem.caution
                    HealthRadarLevel.NORMAL -> sem.good
                }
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
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.ai_ml_card_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = riskColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = stringResource(R.string.ai_ml_risk_pill, ml.multivariateAnomalyRiskPct),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = riskColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (ml.topAnomalyDrivers.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = ml.topAnomalyDrivers.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 5-day Holt Forecasts strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ml.hrvForecast?.let { f ->
                            ForecastMiniTile(
                                label = "HRV 5d",
                                forecast = f,
                                unit = "ms",
                                higherIsBetter = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        ml.rhrForecast?.let { f ->
                            ForecastMiniTile(
                                label = "RHR 5d",
                                forecast = f,
                                unit = "bpm",
                                higherIsBetter = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        ml.sleepForecast?.let { f ->
                            ForecastMiniTile(
                                label = stringResource(R.string.ai_ml_sleep_5d),
                                forecast = f,
                                unit = "m",
                                higherIsBetter = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Ridge Regression personalized Readiness weights
                    ml.suggestedWeights?.let { w ->
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(
                                R.string.ai_ml_ridge_summary,
                                w.hrvWeightPct,
                                w.rhrWeightPct,
                                w.sleepWeightPct,
                                w.bodyBatteryWeightPct,
                                w.sampleDays
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = onApplyMlWeights,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.ai_ml_apply_weights_btn))
                        }
                    }
                }
            }
        }

        // 4. Saved Longitudinal AI Review History Header
        item(key = "ai_history_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.ai_history_title, reviews.size),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (reviews.isNotEmpty()) {
                    TextButton(onClick = onClearReviews) {
                        Text(stringResource(R.string.ai_clear_history_btn))
                    }
                }
            }
        }

        if (reviews.isEmpty()) {
            item(key = "ai_history_empty") {
                GarnewCard(cornerRadius = 22.dp) {
                    Text(
                        text = stringResource(R.string.ai_history_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(reviews, key = { it.id }) { record ->
                AiReviewHistoryCard(
                    record = record,
                    onDelete = { onDeleteReview(record.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ForecastMiniTile(
    label: String,
    forecast: MetricForecast,
    unit: String,
    higherIsBetter: Boolean,
    modifier: Modifier = Modifier
) {
    val sem = GarnewThemeExtras.semantic
    val icon = when (forecast.direction) {
        TrendDirection.RISING -> Icons.Rounded.TrendingUp
        TrendDirection.DECLINING -> Icons.Rounded.TrendingDown
        TrendDirection.STABLE -> Icons.Rounded.TrendingFlat
    }
    val tint = when (forecast.direction) {
        TrendDirection.STABLE -> MaterialTheme.colorScheme.onSurfaceVariant
        TrendDirection.RISING -> if (higherIsBetter) sem.good else sem.caution
        TrendDirection.DECLINING -> if (higherIsBetter) sem.caution else sem.good
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = "${forecast.currentValue.roundToInt()}→${forecast.projected5dValue.roundToInt()} $unit",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = tint,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AiReviewHistoryCard(
    record: AiReviewRecord,
    onDelete: () -> Unit
) {
    val timeText = remember(record.createdAtEpochMs) {
        Instant.ofEpochMilli(record.createdAtEpochMs)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.getDefault()))
    }
    GarnewCard(cornerRadius = 22.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = record.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (record.sentAsNotification) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = "$timeText • ${record.modelName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.btn_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = record.content,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (record.readinessScore > 0 || record.hrvMs > 0 || record.rhrBpm > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (record.readinessScore > 0) {
                    MetricChipSmall("${record.readinessScore}%")
                }
                if (record.hrvMs > 0) {
                    MetricChipSmall("HRV ${record.hrvMs.roundToInt()} ms")
                }
                if (record.rhrBpm > 0) {
                    MetricChipSmall("RHR ${record.rhrBpm}")
                }
                MetricChipSmall("ML ${record.mlAnomalyRiskPct}%")
            }
        }
    }
}

@Composable
private fun MetricChipSmall(text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun AiChatTab(
    messages: List<AiChatMessage>,
    isGenerating: Boolean,
    streamingText: String,
    activeModelName: String?,
    onSendChat: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onClearChat: () -> Unit,
    onOpenModelsTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    val quickPrompts = listOf(
        stringResource(R.string.ai_prompt_q1),
        stringResource(R.string.ai_prompt_q2),
        stringResource(R.string.ai_prompt_q3),
        stringResource(R.string.ai_prompt_q4)
    )

    Column(modifier = modifier.fillMaxSize()) {
        if (activeModelName == null) {
            Surface(
                onClick = onOpenModelsTab,
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.ai_chat_no_model_banner),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.ai_get_model_btn),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickPrompts) { prompt ->
                FilterChip(
                    selected = false,
                    onClick = { if (!isGenerating) onSendChat(prompt) },
                    label = { Text(prompt, style = MaterialTheme.typography.labelMedium) }
                )
            }
            if (messages.isNotEmpty()) {
                item {
                    FilterChip(
                        selected = false,
                        onClick = onClearChat,
                        label = { Text(stringResource(R.string.ai_clear_chat_btn)) }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && !isGenerating) {
                item {
                    GarnewCard(cornerRadius = 22.dp) {
                        Text(
                            text = stringResource(R.string.ai_chat_empty_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 20.dp,
                            topEnd = 20.dp,
                            bottomStart = if (isUser) 20.dp else 6.dp,
                            bottomEnd = if (isUser) 6.dp else 20.dp
                        ),
                        color = if (isUser) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isUser) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (!isUser && msg.modelName.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = msg.modelName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            if (isGenerating) {
                item(key = "streaming_chat_bubble") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = streamingText.ifBlank { stringResource(R.string.ai_generating_label) },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }

        // Bottom input row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text(stringResource(R.string.ai_chat_input_hint)) },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f)
            )
            if (isGenerating) {
                IconButton(onClick = onStopGeneration) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = stringResource(R.string.ai_stop_btn),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                IconButton(
                    onClick = {
                        val trimmed = inputText.trim()
                        if (trimmed.isNotEmpty()) {
                            onSendChat(trimmed)
                            inputText = ""
                        }
                    },
                    enabled = inputText.isNotBlank()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.ai_send_btn),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiModelsManagerTab(
    config: LocalAiConfig,
    installedModels: List<InstalledLocalModel>,
    loadedModelPath: String?,
    downloadState: ModelDownloadState,
    onDownloadPreset: (LocalModelPreset) -> Unit,
    onCancelDownload: () -> Unit,
    onImportCustomGguf: (Uri) -> Unit,
    onSelectModel: (InstalledLocalModel) -> Unit,
    onDeleteModel: (String) -> Unit,
    onUnloadModel: () -> Unit,
    onUpdateAiConfig: (LocalAiConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val ggufPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportCustomGguf(uri)
    }

    val installedByFile = remember(installedModels) {
        installedModels.associateBy { it.fileName }
    }
    val customModels = remember(installedModels) {
        installedModels.filter { it.presetId == null }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Privacy & Offline Banner + Unload RAM button
        item(key = "ai_privacy_banner") {
            GarnewCard(
                cornerRadius = 24.dp,
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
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
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.ai_offline_badge_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.ai_offline_badge_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (loadedModelPath != null) {
                        FilledTonalButton(
                            onClick = onUnloadModel,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(stringResource(R.string.ai_unload_ram_btn), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Active Download Progress Card
        if (downloadState.isDownloading) {
            item(key = "ai_download_progress") {
                val mbDone = (downloadState.downloadedBytes / (1024L * 1024L)).toInt()
                val mbTotal = (downloadState.totalBytes / (1024L * 1024L)).toInt().coerceAtLeast(1)
                GarnewCard(cornerRadius = 22.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.ai_downloading_fmt, downloadState.activeFileName.orEmpty(), mbDone, mbTotal),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onCancelDownload) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.btn_cancel))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { downloadState.progressFraction },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Recommended GGUF Presets
        item(key = "ai_presets_header") {
            Text(
                text = stringResource(R.string.ai_presets_section_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        items(LocalModelCatalog.PRESETS, key = { it.id }) { preset ->
            val installed = installedByFile[preset.fileName]
            val isActive = installed != null && config.activeModelPath == installed.absolutePath
            val tierText = when (preset.tierTag) {
                "FLAGSHIP" -> stringResource(R.string.ai_tier_flagship)
                "POLISH" -> stringResource(R.string.ai_tier_polish)
                "ULTRA" -> stringResource(R.string.ai_tier_ultra)
                else -> stringResource(R.string.ai_tier_light)
            }
            GarnewCard(cornerRadius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MetricChipSmall(tierText)
                            MetricChipSmall(String.format(Locale.getDefault(), "%.2f GB", preset.approxSizeGb))
                            MetricChipSmall("${preset.recommendedRamGb}+ GB RAM")
                        }
                    }
                    if (isActive) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (installed == null) {
                        Button(
                            onClick = { onDownloadPreset(preset) },
                            enabled = !downloadState.isDownloading,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.ai_download_model_btn))
                        }
                    } else {
                        if (!isActive) {
                            Button(
                                onClick = { onSelectModel(installed) },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.ai_activate_model_btn))
                            }
                        } else {
                            FilledTonalButton(
                                onClick = {},
                                enabled = false,
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.ai_active_model_badge))
                            }
                        }
                        OutlinedButton(
                            onClick = { onDeleteModel(installed.fileName) },
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.btn_delete), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // BYOM — Import any custom .gguf file
        item(key = "ai_byom_card") {
            GarnewCard(cornerRadius = 24.dp) {
                Text(
                    text = stringResource(R.string.ai_byom_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.ai_byom_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = { ggufPicker.launch(arrayOf("*/*")) },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.ai_byom_pick_btn))
                }

                if (customModels.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    customModels.forEach { custom ->
                        val isActive = config.activeModelPath == custom.absolutePath
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = custom.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${custom.sizeMb} MB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!isActive) {
                                TextButton(onClick = { onSelectModel(custom) }) {
                                    Text(stringResource(R.string.ai_activate_model_btn))
                                }
                            } else {
                                MetricChipSmall(stringResource(R.string.ai_active_model_badge))
                            }
                            IconButton(onClick = { onDeleteModel(custom.fileName) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.btn_delete), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Geek LLM Parameters
        item(key = "ai_geek_params") {
            GarnewCard(cornerRadius = 24.dp) {
                Text(
                    text = stringResource(R.string.ai_geek_params_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.ai_param_threads, config.numThreads),
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = config.numThreads.toFloat(),
                    onValueChange = { onUpdateAiConfig(config.copy(numThreads = it.roundToInt())) },
                    valueRange = 1f..8f,
                    steps = 6
                )

                Text(
                    text = stringResource(R.string.ai_param_context, config.contextLength),
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = config.contextLength.toFloat(),
                    onValueChange = { onUpdateAiConfig(config.copy(contextLength = (it / 512f).roundToInt() * 512)) },
                    valueRange = 2048f..8192f,
                    steps = 11
                )

                Text(
                    text = stringResource(R.string.ai_param_temp, String.format(Locale.getDefault(), "%.2f", config.temperature)),
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = config.temperature,
                    onValueChange = { onUpdateAiConfig(config.copy(temperature = it)) },
                    valueRange = 0.1f..1.0f
                )

                Text(
                    text = stringResource(R.string.ai_param_max_tokens, config.maxTokens),
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = config.maxTokens.toFloat(),
                    onValueChange = { onUpdateAiConfig(config.copy(maxTokens = (it / 64f).roundToInt() * 64)) },
                    valueRange = 192f..1024f,
                    steps = 12
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.ai_param_thinking_title),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = stringResource(R.string.ai_param_thinking_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = config.enableThinkingMode,
                        onCheckedChange = { onUpdateAiConfig(config.copy(enableThinkingMode = it)) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
