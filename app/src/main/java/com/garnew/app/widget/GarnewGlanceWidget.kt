package com.garnew.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.garnew.app.MainActivity
import com.garnew.app.R
import com.garnew.app.data.repository.GarnewRepository
import com.garnew.app.data.text.AndroidGarnewTextProvider
import com.garnew.app.domain.engine.BaselineEngine
import com.garnew.app.domain.engine.FitnessAgeEngine
import com.garnew.app.domain.engine.HealthRadarEngine
import com.garnew.app.domain.engine.InsightsTranslatorEngine
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.domain.engine.TrainingLoadEngine
import com.garnew.app.domain.model.HealthRadarLevel
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

data class WidgetSnapshot(
    val readinessScore: Int,
    val readinessLabel: String,
    val fitnessAgePill: String,
    val radarEmoji: String,
    val shortCaption: String,
    val whatTodayPill: String = ""
)

@EntryPoint
@InstallIn(SingletonComponent::class)
interface GarnewWidgetEntryPoint {
    fun repository(): GarnewRepository
    fun baselineEngine(): BaselineEngine
    fun readinessEngine(): ReadinessEngine
    fun fitnessAgeEngine(): FitnessAgeEngine
    fun healthRadarEngine(): HealthRadarEngine
    fun insightsTranslatorEngine(): InsightsTranslatorEngine
    fun trainingLoadEngine(): TrainingLoadEngine
    fun textProvider(): AndroidGarnewTextProvider
}

/**
 * Glanceable-First Material 3 Expressive Widget:
 * Oversized Readiness %, compact Fitness Age pill, colored Radar dot/emoji, and 3-word caption.
 */
class GarnewGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = loadSnapshot(context)
        provideContent {
            GlanceTheme {
                WidgetContent(snapshot)
            }
        }
    }

    private suspend fun loadSnapshot(context: Context): WidgetSnapshot {
        return runCatching {
            val ep = EntryPointAccessors.fromApplication(context, GarnewWidgetEntryPoint::class.java)
            val repo = ep.repository()
            val text = ep.textProvider()
            repo.ensureInitialized()
            val metrics = repo.getSnapshotDailyMetrics()
            val prefs = repo.getSnapshotPreferences()
            val sickDates = repo.getSnapshotJournalEntries()
                .filter { it.isSickDay }
                .map { it.date }
                .toSet()

            val baseline = ep.baselineEngine().compute(metrics, sickDates)
            if (baseline != null && metrics.isNotEmpty()) {
                val radar = ep.healthRadarEngine().evaluate(baseline, prefs.isRecoveryModeActive)
                val readiness = ep.readinessEngine().compute(
                    metrics = metrics,
                    baseline = baseline,
                    profile = prefs.profile,
                    radarLevel = radar.level,
                    isRecoveryModeActive = prefs.isRecoveryModeActive
                )
                val fitnessAge = ep.fitnessAgeEngine().compute(metrics, sickDates, prefs.profile)
                val activities = repo.getSnapshotActivities()
                val trainingLoad = ep.trainingLoadEngine().analyze(
                    activities = activities,
                    dailyMetrics = metrics,
                    baseline = baseline,
                    readiness = readiness,
                    radar = radar,
                    hrConfig = prefs.hrZoneConfig
                )
                val insights = ep.insightsTranslatorEngine().buildDailyInsights(
                    today = metrics.last(),
                    baseline = baseline,
                    readiness = readiness,
                    radar = radar,
                    fitnessAge = fitnessAge
                )
                val ageFormatted = String.format(text.currentLocale(), "%.1f", fitnessAge.fitnessAge)
                WidgetSnapshot(
                    readinessScore = readiness.score,
                    readinessLabel = text.string(R.string.ring_readiness),
                    fitnessAgePill = text.string(R.string.fitness_age_years_format, ageFormatted),
                    radarEmoji = if (radar.isRecoveryModeActive) "🛡️" else radar.level.badgeEmoji,
                    shortCaption = insights.widgetMotto,
                    whatTodayPill = trainingLoad.whatToday.shortTitle
                )
            } else {
                defaultSnapshot(text)
            }
        }.getOrElse {
            WidgetSnapshot(
                readinessScore = 80,
                readinessLabel = "Readiness",
                fitnessAgePill = "30.5 yrs",
                radarEmoji = HealthRadarLevel.NORMAL.badgeEmoji,
                shortCaption = "All within baseline"
            )
        }
    }

    private fun defaultSnapshot(text: AndroidGarnewTextProvider) = WidgetSnapshot(
        readinessScore = 80,
        readinessLabel = text.string(R.string.ring_readiness),
        fitnessAgePill = text.string(R.string.fitness_age_years_format, "30.5"),
        radarEmoji = HealthRadarLevel.NORMAL.badgeEmoji,
        shortCaption = text.string(R.string.short_daily_steady)
    )

    @Composable
    private fun WidgetContent(snapshot: WidgetSnapshot) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(28.dp)
                .background(GlanceTheme.colors.surface)
                .clickable(actionStartActivity<MainActivity>())
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Garnew",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(16.dp)
                        .background(GlanceTheme.colors.primaryContainer)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${snapshot.radarEmoji} ${snapshot.fitnessAgePill}",
                        style = TextStyle(
                            color = GlanceTheme.colors.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "${snapshot.readinessScore}%",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 38.sp
                    )
                )
                Spacer(modifier = GlanceModifier.width(10.dp))
                Column(modifier = GlanceModifier.padding(bottom = 5.dp)) {
                    Text(
                        text = snapshot.readinessLabel,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    )
                    Text(
                        text = if (snapshot.whatTodayPill.isNotBlank()) "⚡ ${snapshot.whatTodayPill}" else snapshot.shortCaption,
                        style = TextStyle(
                            color = GlanceTheme.colors.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            runCatching {
                GarnewGlanceWidget().updateAll(context)
            }
        }
    }
}

class GarnewGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GarnewGlanceWidget()
}
