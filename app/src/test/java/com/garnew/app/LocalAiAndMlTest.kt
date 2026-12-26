package com.garnew.app

import com.garnew.app.data.ai.LocalLlmManager
import com.garnew.app.data.ai.LocalModelCatalog
import com.garnew.app.domain.engine.AiContextBuilder
import com.garnew.app.domain.engine.LocalMlAnalyticsEngine
import com.garnew.app.domain.model.AiReviewKind
import com.garnew.app.domain.model.AiReviewRecord
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.LocalAiConfig
import com.garnew.app.domain.model.TrendDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LocalAiAndMlTest {

    private val mlEngine = LocalMlAnalyticsEngine()
    private val contextBuilder = AiContextBuilder()

    private fun buildHealthySeries(days: Int, startDate: LocalDate = LocalDate.of(2026, 11, 1)): List<DailyMetric> {
        return (0 until days).map { i ->
            DailyMetric(
                date = startDate.plusDays(i.toLong()),
                steps = 8000 + (i % 4) * 500,
                rhr = 54 + (i % 3),
                hrv = 65.0 + (i % 5) * 1.5,
                sleepDurationMin = 450 + (i % 4) * 10,
                deepSleepMin = 95,
                remSleepMin = 105,
                lightSleepMin = 240,
                awakeMin = 15,
                bedtimeOffsetMin = -45,
                wakeTimeMin = 420,
                bodyBatteryMorning = 82 + (i % 5),
                bodyBatteryMin = 25,
                bodyBatteryMax = 90,
                avgStress = 26 + (i % 4),
                nightStress = 16 + (i % 3),
                respirationRate = 13.8,
                spo2 = 97.5,
                intensityMinutesModerate = 25,
                intensityMinutesVigorous = 10
            )
        }
    }

    @Test
    fun mahalanobisAnomalyDetectsCorrelatedMultiMetricDip() {
        val base = buildHealthySeries(25)
        val anomalyDay = base.last().copy(
            date = base.last().date.plusDays(1),
            rhr = 68,               // +13 bpm spike
            hrv = 32.0,             // sharp drop
            respirationRate = 17.5, // elevated breathing
            nightStress = 42,       // high night stress
            spo2 = 93.5,
            sleepDurationMin = 300
        )

        val healthyResult = mlEngine.analyze(base, emptySet())
        val anomalyResult = mlEngine.analyze(base + anomalyDay, emptySet())

        assertNotNull(healthyResult)
        assertNotNull(anomalyResult)
        assertTrue(
            "Expected anomaly risk (${anomalyResult!!.multivariateAnomalyRiskPct}%) > healthy (${healthyResult!!.multivariateAnomalyRiskPct}%)",
            anomalyResult.multivariateAnomalyRiskPct > healthyResult.multivariateAnomalyRiskPct
        )
        assertTrue(anomalyResult.multivariateAnomalyRiskPct >= 60)
        assertEquals(HealthRadarLevel.ALERT, anomalyResult.anomalyLevel)
        assertTrue(anomalyResult.topAnomalyDrivers.isNotEmpty())
    }

    @Test
    fun holtForecastTracksSustainedHrvRiseAndRhrDrop() {
        val start = LocalDate.of(2026, 11, 1)
        val improving = (0 until 18).map { i ->
            DailyMetric(
                date = start.plusDays(i.toLong()),
                steps = 9000,
                rhr = 62 - (i / 2),       // steadily improving RHR
                hrv = 50.0 + i * 1.4,     // steadily rising HRV
                sleepDurationMin = 440 + i * 2,
                deepSleepMin = 95,
                remSleepMin = 105,
                lightSleepMin = 230,
                awakeMin = 15,
                bedtimeOffsetMin = -45,
                wakeTimeMin = 420,
                bodyBatteryMorning = 80,
                bodyBatteryMin = 25,
                bodyBatteryMax = 90,
                avgStress = 25,
                nightStress = 15,
                respirationRate = 13.8,
                spo2 = 97.5,
                intensityMinutesModerate = 25,
                intensityMinutesVigorous = 10
            )
        }

        val result = mlEngine.analyze(improving, emptySet())
        assertNotNull(result)
        assertEquals(TrendDirection.RISING, result!!.hrvForecast?.direction)
        assertEquals(TrendDirection.DECLINING, result.rhrForecast?.direction)
        assertTrue((result.hrvForecast?.projected5dValue ?: 0.0) > (result.hrvForecast?.currentValue ?: 0.0))
    }

    @Test
    fun ridgeRegressionSuggestsNormalizedWeightsOnSufficientHistory() {
        val start = LocalDate.of(2026, 10, 1)
        val series = (0 until 24).map { i ->
            val hrvVal = 55.0 + (i % 7) * 4.0
            val bbNext = (60 + (hrvVal - 55.0) * 1.2 + (i % 3) * 3).toInt().coerceIn(30, 100)
            DailyMetric(
                date = start.plusDays(i.toLong()),
                steps = 8500,
                rhr = 58 - (i % 5),
                hrv = hrvVal,
                sleepDurationMin = 420 + (i % 6) * 12,
                deepSleepMin = 90,
                remSleepMin = 100,
                lightSleepMin = 220,
                awakeMin = 15,
                bedtimeOffsetMin = -45,
                wakeTimeMin = 420,
                bodyBatteryMorning = bbNext,
                bodyBatteryMin = 25,
                bodyBatteryMax = 90,
                avgStress = 28 - (i % 5),
                nightStress = 16,
                respirationRate = 14.0,
                spo2 = 97.0,
                intensityMinutesModerate = 20,
                intensityMinutesVigorous = 10
            )
        }

        val result = mlEngine.analyze(series, emptySet())
        val weights = result?.suggestedWeights
        assertNotNull("Expected Ridge ML weight suggestion for 24-day history", weights)
        val total = weights!!.hrvWeightPct + weights.rhrWeightPct + weights.sleepWeightPct + weights.bodyBatteryWeightPct
        assertEquals(100, total)
        assertTrue(weights.sampleDays >= 14)
    }

    @Test
    fun aiContextBuilderIncludesRawMetricsMlAndLongitudinalHistory() {
        val metrics = buildHealthySeries(10)
        val ml = mlEngine.analyze(metrics, emptySet())
        val priorReview = AiReviewRecord(
            id = 1L,
            date = metrics.last().date.minusDays(1),
            createdAtEpochMs = 1_700_000_000_000L,
            kind = AiReviewKind.MORNING_NIGHT_REVIEW,
            title = "Morning review",
            content = "HRV was steady at 66 ms and sleep hit 7h 30m.",
            modelName = "Qwen3 4B (Q4_K_M)",
            mlAnomalyRiskPct = 12,
            readinessScore = 84,
            hrvMs = 66.0,
            rhrBpm = 54,
            sleepMin = 450
        )

        val ctx = contextBuilder.buildContextBlock(
            dailyMetrics = metrics,
            baseline = null,
            readiness = null,
            pulse = null,
            radar = null,
            fitnessAge = null,
            trainingLoad = null,
            ml = ml,
            habits = null,
            hydroCaf = null,
            recentActivities = emptyList(),
            recentJournals = emptyList(),
            recentReviews = listOf(priorReview)
        )

        assertTrue(ctx.contains("VERIFIED LOCAL GARMIN DATA CONTEXT"))
        assertTrue(ctx.contains("ON-DEVICE ML"))
        assertTrue(ctx.contains("PRIOR SAVED AI REVIEWS"))
        assertTrue(ctx.contains("HRV was steady at 66 ms"))
    }

    @Test
    fun localModelCatalogAndThinkStripperAreValid() {
        assertEquals(4, LocalModelCatalog.PRESETS.size)
        assertTrue(LocalModelCatalog.PRESETS.all { it.downloadUrl.startsWith("https://huggingface.co/") })
        assertTrue(LocalModelCatalog.PRESETS.all { it.fileName.endsWith(".gguf") })

        val rawWithThink = "<think>internal chain of thought</think>\nYour HRV looks strong today."
        assertEquals("Your HRV looks strong today.", LocalLlmManager.cleanModelOutput(rawWithThink, keepThinking = false))
        assertTrue(LocalLlmManager.cleanModelOutput(rawWithThink, keepThinking = true).contains("<think>"))

        val streamingThink = "<think>still thinking..."
        assertEquals("", LocalLlmManager.cleanModelOutput(streamingThink, keepThinking = false))

        val clamped = LocalAiConfig(contextLength = 99999, numThreads = 32, temperature = 5f, maxTokens = 9999).clamped()
        assertEquals(8192, clamped.contextLength)
        assertEquals(8, clamped.numThreads)
        assertEquals(1024, clamped.maxTokens)
        assertFalse(clamped.hasModelConfigured)
    }
}
