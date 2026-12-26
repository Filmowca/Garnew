package com.garnew.app.domain.engine

import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.AiReviewKind
import com.garnew.app.domain.model.AiReviewRecord
import com.garnew.app.domain.model.BaselineSnapshot
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.DailyPulseResult
import com.garnew.app.domain.model.FitnessAgeResult
import com.garnew.app.domain.model.HabitAnalysisResult
import com.garnew.app.domain.model.HealthRadarResult
import com.garnew.app.domain.model.HydrationCaffeineResult
import com.garnew.app.domain.model.JournalEntry
import com.garnew.app.domain.model.LocalMlAnalysisResult
import com.garnew.app.domain.model.ReadinessResult
import com.garnew.app.domain.model.TrainingLoadResult
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Builds a compact, strictly verified, zero-hallucination biometric context packet
 * (RAW Garmin API metrics + On-Device ML forecasts + longitudinal AI review history)
 * for the local GGUF LLM runtime.
 */
@Singleton
class AiContextBuilder @Inject constructor() {

    fun buildSystemPrompt(isPolish: Boolean, enableThinking: Boolean): String {
        val noThinkTag = if (!enableThinking) "\nRespond directly without <think> blocks." else ""
        return if (isPolish) {
            """
            Jesteś lokalnym asystentem wellness i treningowym w aplikacji Garnew (100% offline).
            ZASADY BEZWZGLĘDNE:
            1. Opieraj się WYŁĄCZNIE na liczbach i faktach z bloku KONTEKST DANYCH. Nigdy nie zmyślaj pomiarów.
            2. Jeśli dla jakiejś metryki widnieje "brak danych" albo 0, powiedz wprost, że brak pomiaru.
            3. Pisz naturalną, zwięzłą polszczyzną (konkretne wnioski, bez lania wody).
            4. To NIE jest porada ani diagnoza medyczna — przy niepokojących objawach sugeruj odpoczynek lub konsultację z lekarzem.
            5. Zwracaj uwagę na trendy z ostatnich dni i porównuj je z wcześniejszymi wpisami z historii AI, jeśli są w kontekście.
            """.trimIndent() + noThinkTag
        } else {
            """
            You are a 100% local offline wellness and training assistant inside Garnew.
            STRICT RULES:
            1. Rely EXCLUSIVELY on the numbers and facts inside DATA CONTEXT. Never invent measurements.
            2. If a metric is marked "no data" or missing, state clearly that it is unavailable.
            3. Keep answers clear, concise, and actionable — no fluff.
            4. This is NOT medical advice or diagnosis; for concerning symptoms suggest rest or consulting a clinician.
            5. Track multi-day trends and reference prior saved AI reviews when present in context.
            """.trimIndent() + noThinkTag
        }
    }

    fun buildContextBlock(
        dailyMetrics: List<DailyMetric>,
        baseline: BaselineSnapshot?,
        readiness: ReadinessResult?,
        pulse: DailyPulseResult?,
        radar: HealthRadarResult?,
        fitnessAge: FitnessAgeResult?,
        trainingLoad: TrainingLoadResult?,
        ml: LocalMlAnalysisResult?,
        habits: HabitAnalysisResult?,
        hydroCaf: HydrationCaffeineResult?,
        recentActivities: List<ActivityRecord>,
        recentJournals: List<JournalEntry>,
        recentReviews: List<AiReviewRecord>
    ): String = buildString {
        val sorted = dailyMetrics.sortedBy { it.date }
        val today = sorted.lastOrNull()
        appendLine("=== VERIFIED LOCAL GARMIN DATA CONTEXT ===")
        if (today == null) {
            appendLine("No Garmin API daily metrics synced yet.")
            return@buildString
        }

        appendLine("Latest date: ${today.date}")
        appendLine(
            "Today RAW: steps=${today.steps}, " +
                "RHR=${if (today.rhr > 0) "${today.rhr} bpm" else "no data"}, " +
                "HRV=${if (today.hrv > 0) "${today.hrv.roundToInt()} ms" else "no data"}, " +
                "Sleep=${if (today.sleepDurationMin > 0) "${today.sleepDurationMin} min (deep=${today.deepSleepMin}m, rem=${today.remSleepMin}m, awake=${today.awakeMin}m)" else "no data"}, " +
                "BB=${pulse?.bodyBattery?.let { if (it.currentLevel > 0) "${it.currentLevel} (${it.origin}, +${it.overnightCharge}/-${it.todayDrain})" else "no data" } ?: "no data"}, " +
                "Stress=${if (today.avgStress > 0) today.avgStress else "no data"}, " +
                "Resp=${if (today.respirationRate > 0) String.format(Locale.US, "%.1f", today.respirationRate) else "no data"}, " +
                "SpO2=${if (today.spo2 > 0) String.format(Locale.US, "%.1f%%", today.spo2) else "no data"}"
        )

        readiness?.let {
            appendLine("Readiness (CALCULATED): ${if (it.score > 0) "${it.score}%" else "no data"} | SleepDebt7d=${it.sleepDebt.debtMinutes7d}m")
        }
        pulse?.sleepQuality?.let {
            if (it.score > 0) appendLine("SleepScore (${it.origin}): ${it.score}/100 (eff=${it.efficiencyPct}%, deep=${it.deepPct}%, rem=${it.remPct}%)")
        }
        pulse?.hrvStatus?.let {
            appendLine("HRV Status (${it.origin}): ${it.status} (7d=${it.rolling7dAvgMs} ms vs norm ${it.baselineLowMs}..${it.baselineHighMs} ms)")
        }
        radar?.let {
            appendLine("HealthRadar: ${it.level} (flagged=${it.flaggedCount}/5, recoveryMode=${it.isRecoveryModeActive})")
        }
        fitnessAge?.let {
            appendLine("FitnessAge (${it.origin}): ${it.fitnessAge} yrs (chrono=${it.chronologicalAge}, delta=${it.formattedDelta})")
        }
        trainingLoad?.let {
            appendLine("Sport: ACWR=${String.format(Locale.US, "%.2f", it.acwr)} (${it.status}), Recovery=${it.recoveryHoursRemaining}h, VO2Max=${it.vo2Max} (${it.vo2MaxOrigin})")
        }
        hydroCaf?.let {
            appendLine("Hydration/Caffeine: water=${it.waterTodayMl}/${it.waterTargetMl} ml, caffeineNow=${it.caffeineActiveNowMg} mg, atBedtime=${it.caffeineAtBedtimeMg} mg")
        }

        // On-Device ML block
        ml?.let {
            appendLine("--- ON-DEVICE ML ---")
            appendLine("Multivariate Anomaly Risk: ${it.multivariateAnomalyRiskPct}% (Mahalanobis=${it.mahalanobisDistance}, drivers=${it.topAnomalyDrivers.joinToString().ifBlank { "none" }})")
            it.hrvForecast?.let { f -> appendLine("HRV 5d forecast: ${f.currentValue} -> ${f.projected5dValue} ms (${f.direction})") }
            it.rhrForecast?.let { f -> appendLine("RHR 5d forecast: ${f.currentValue} -> ${f.projected5dValue} bpm (${f.direction})") }
            it.sleepForecast?.let { f -> appendLine("Sleep 5d forecast: ${f.currentValue.roundToInt()} -> ${f.projected5dValue.roundToInt()} min (${f.direction})") }
            it.suggestedWeights?.let { w ->
                appendLine("Ridge ML suggested readiness weights (n=${w.sampleDays}, R2=${w.confidenceR2}): HRV=${w.hrvWeightPct}%, RHR=${w.rhrWeightPct}%, Sleep=${w.sleepWeightPct}%, BB=${w.bodyBatteryWeightPct}%")
            }
        }

        // Last 7 days compact RAW table
        val last7 = sorted.takeLast(7)
        if (last7.size >= 2) {
            appendLine("--- LAST 7 DAYS RAW ---")
            last7.forEach { d ->
                appendLine("${d.date}: steps=${d.steps}, rhr=${d.rhr}, hrv=${d.hrv.roundToInt()}, sleep=${d.sleepDurationMin}m, stress=${d.avgStress}, bb=${d.bodyBatteryCurrent ?: d.bodyBatteryMorning}")
            }
        }

        // Recent workouts
        val acts = recentActivities.take(5)
        if (acts.isNotEmpty()) {
            appendLine("--- RECENT WORKOUTS ---")
            acts.forEach { a ->
                appendLine("${a.date}: ${a.name} (${a.durationMin}m, ${String.format(Locale.US, "%.1f", a.distanceKm)}km, avgHR=${a.avgHr}, load=${a.trainingLoad}, RPE=${a.rpe ?: "-"})")
            }
        }

        // Recent journal entries & notes
        val journals = recentJournals.take(5).filter { it.habits.isNotEmpty() || it.symptoms.isNotEmpty() || it.note.isNotBlank() }
        if (journals.isNotEmpty()) {
            appendLine("--- RECENT JOURNAL ---")
            journals.forEach { j ->
                appendLine("${j.date}: habits=${j.habits.joinToString()}, symptoms=${j.symptoms.joinToString()}, note=${j.note.take(120)}")
            }
        }

        // Top habit correlations
        val corrs = habits?.correlations?.take(4).orEmpty()
        if (corrs.isNotEmpty()) {
            appendLine("--- HABIT CORRELATIONS ---")
            corrs.forEach { c ->
                appendLine("${c.tagLabel}: Readiness ${c.readinessDeltaPct.roundToInt()}%, HRV ${c.hrvDeltaPct.roundToInt()}%, DeepSleep ${c.deepSleepDeltaMin.roundToInt()}m")
            }
        }

        // Longitudinal AI review memory (last 3 saved reviews)
        val prev = recentReviews.take(3)
        if (prev.isNotEmpty()) {
            appendLine("--- PRIOR SAVED AI REVIEWS (LONGITUDINAL MEMORY) ---")
            prev.forEach { r ->
                appendLine("${r.date} [${r.kind}]: ${r.content.replace('\n', ' ').take(220)}")
            }
        }
    }.trim()

    fun buildReviewPrompt(kind: AiReviewKind, isPolish: Boolean): String = when (kind) {
        AiReviewKind.MORNING_NIGHT_REVIEW -> if (isPolish) {
            "Napisz zwięzłe, przyjazne poranne podsumowanie minionej nocy i gotowości na dziś (3–4 zdania + 1 konkretna wskazówka). Porównaj dzisiejsze HRV, RHR, sen i Body Battery z trendem ostatnich 7 dni oraz wcześniejszymi raportami."
        } else {
            "Write a concise, friendly morning review of last night's sleep and today's readiness (3–4 sentences + 1 actionable tip). Compare HRV, RHR, sleep, and Body Battery against the 7-day trend and prior saved reviews."
        }

        AiReviewKind.DAY_SUMMARY -> if (isPolish) {
            "Napisz krótkie wieczorne podsumowanie dzisiejszego dnia (3–4 zdania + 1 rekomendacja na regenerację przed snem): oceń ruch, obciążenie treningowe, Body Battery, stres, nawodnienie/kofeinę oraz wpis w dzienniku na tle ostatnich dni."
        } else {
            "Write a brief evening summary of today (3–4 sentences + 1 wind-down recommendation): evaluate movement, training strain, Body Battery, stress, hydration/caffeine, and journal notes in the context of recent days."
        }

        AiReviewKind.TREND_CHECK -> if (isPolish) {
            "Przeanalizuj moje trendy z ostatnich 7–30 dni (HRV, RHR, sen, prognozę 5-dniową z lokalnego ML, obciążenie ACWR i korelacje nawyków). Wypunktuj 2 najważniejsze obserwacje i 1 konkretną korektę na najbliższe dni."
        } else {
            "Analyze my 7–30 day trends (HRV, RHR, sleep, 5-day local ML forecast, ACWR load, and habit correlations). Highlight the top 2 insights and 1 concrete adjustment for the coming days."
        }
    }
}
