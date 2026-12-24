package com.garnew.app.domain.engine

import com.garnew.app.domain.model.CustomTag
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.EarlySymptomSignal
import com.garnew.app.domain.model.HabitAnalysisResult
import com.garnew.app.domain.model.HabitCorrelation
import com.garnew.app.domain.model.JournalEntry
import com.garnew.app.domain.model.PendingHabitProgress
import com.garnew.app.domain.model.TagCategory
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Silnik Korelacji Nawyków i Wczesnych Sygnałów Objawów (HabitCorrelationEngine).
 *
 * 1. Dla każdego tagu nawyku porównuje metryki Z NASTĘPNEGO PORANKA (dzień D+1):
 *    - Gotowość (uproszczony indeks regeneracji porannej dla spójności historycznej)
 *    - HRV (% różnicy)
 *    - RHR (różnica w bpm)
 *    - Sen głęboki (różnica w min)
 *    - Długość snu (różnica w min)
 *    w dni Z danym tagiem (dzień D) kontra dni BEZ tego tagu (wykluczając dni choroby).
 * 2. Korelacja jest pokazywana dopiero po osiągnięciu minimalnej próby:
 *    min. 4 dni Z tagiem oraz min. 4 dni BEZ tagu.
 *    Dla pozostałych tagów zwracany jest pasek postępu ("Zebrałeś X/4 dni").
 * 3. Wczesne sygnały objawów: jeśli użytkownik wielokrotnie logował objaw (min. 2 razy,
 *    np. "Ból gardła"), silnik bada średnią zmianę HRV i RHR na 1 dzień przed pierwszym
 *    dniem zalogowania objawu względem zdrowej bazy.
 */
@Singleton
class HabitCorrelationEngine @Inject constructor() {

    companion object {
        const val MIN_SAMPLE_DAYS = 4
    }

    fun analyze(
        metrics: List<DailyMetric>,
        journalEntries: List<JournalEntry>,
        availableTags: List<CustomTag>,
        sleepGoalHours: Double = 7.5
    ): HabitAnalysisResult {
        if (metrics.size < 6) {
            return HabitAnalysisResult(emptyList(), emptyList(), emptyList())
        }

        val metricByDate = metrics.associateBy { it.date }
        val journalByDate = journalEntries.associateBy { it.date }
        val sickDates = journalEntries.filter { it.isSickDay }.map { it.date }.toSet()

        // Obliczamy zdrową bazę do spójnego historycznego wskaźnika gotowości porannej
        val healthyMetrics = metrics.filter { it.date !in sickDates }.ifEmpty { metrics }
        val meanHrv = healthyMetrics.map { it.hrv }.average().coerceAtLeast(15.0)
        val meanRhr = healthyMetrics.map { it.rhr.toDouble() }.average().coerceAtLeast(40.0)
        val goalSleepMin = sleepGoalHours * 60.0

        fun dailyReadinessProxy(m: DailyMetric): Double {
            val hrvPart = (75.0 + ((m.hrv - meanHrv) / (meanHrv * 0.14)) * 16.0).coerceIn(15.0, 100.0)
            val rhrPart = (75.0 - ((m.rhr - meanRhr) / 2.8) * 16.0).coerceIn(15.0, 100.0)
            val sleepPart = ((m.sleepDurationMin / goalSleepMin) * 85.0).coerceIn(20.0, 100.0)
            val bbPart = m.bodyBatteryMorning.toDouble().coerceIn(15.0, 100.0)
            return hrvPart * 0.35 + rhrPart * 0.25 + sleepPart * 0.25 + bbPart * 0.15
        }

        // Wszystkie pary (dzień D -> metryki z następnego poranka D+1), gdzie D+1 nie jest dniem choroby
        val validPairs: List<Pair<LocalDate, DailyMetric>> = metrics.mapNotNull { m ->
            val prevDate = m.date.minusDays(1)
            if (m.date in sickDates || prevDate in sickDates) return@mapNotNull null
            if (!metricByDate.containsKey(prevDate)) return@mapNotNull null
            prevDate to m
        }

        val habitTagLabels = (
            availableTags.filter { it.category == TagCategory.HABIT && !it.isHidden }.map { it.label } +
                journalEntries.flatMap { it.habits }
            ).distinct()

        val correlations = mutableListOf<HabitCorrelation>()
        val pending = mutableListOf<PendingHabitProgress>()

        for (tag in habitTagLabels) {
            val withTag = validPairs.filter { (d, _) -> tag in journalByDate[d]?.habits.orEmpty() }
            val withoutTag = validPairs.filter { (d, _) -> tag !in journalByDate[d]?.habits.orEmpty() }

            if (withTag.size >= MIN_SAMPLE_DAYS && withoutTag.size >= MIN_SAMPLE_DAYS) {
                val withMetrics = withTag.map { it.second }
                val withoutMetrics = withoutTag.map { it.second }

                val readinessWith = withMetrics.map { dailyReadinessProxy(it) }.average()
                val readinessWithout = withoutMetrics.map { dailyReadinessProxy(it) }.average()
                val readinessDelta = readinessWith - readinessWithout

                val hrvWith = withMetrics.map { it.hrv }.average()
                val hrvWithout = withoutMetrics.map { it.hrv }.average().coerceAtLeast(1.0)
                val hrvDeltaPct = ((hrvWith - hrvWithout) / hrvWithout) * 100.0

                val rhrDelta = withMetrics.map { it.rhr.toDouble() }.average() -
                    withoutMetrics.map { it.rhr.toDouble() }.average()

                val deepDelta = withMetrics.map { it.deepSleepMin.toDouble() }.average() -
                    withoutMetrics.map { it.deepSleepMin.toDouble() }.average()

                val sleepDelta = withMetrics.map { it.sleepDurationMin.toDouble() }.average() -
                    withoutMetrics.map { it.sleepDurationMin.toDouble() }.average()

                // Pozytywny wpływ, gdy rośnie gotowość i HRV lub spada RHR
                val compositeImpact = readinessDelta + hrvDeltaPct * 0.45 - rhrDelta * 2.0
                val isPositive = compositeImpact >= 0.0

                val (primaryLabel, secondaryLabel) = formatImpactLabels(
                    readinessDelta = readinessDelta,
                    hrvDeltaPct = hrvDeltaPct,
                    rhrDelta = rhrDelta,
                    deepDelta = deepDelta
                )

                val summaryPl = buildCorrelationSummary(
                    tag = tag,
                    isPositive = isPositive,
                    readinessDelta = readinessDelta,
                    hrvDeltaPct = hrvDeltaPct,
                    deepDelta = deepDelta
                )

                correlations += HabitCorrelation(
                    tagLabel = tag,
                    daysWithTag = withTag.size,
                    daysWithoutTag = withoutTag.size,
                    readinessDeltaPct = round1(readinessDelta),
                    hrvDeltaPct = round1(hrvDeltaPct),
                    rhrDeltaBpm = round1(rhrDelta),
                    deepSleepDeltaMin = round1(deepDelta),
                    sleepDurationDeltaMin = round1(sleepDelta),
                    isPositive = isPositive,
                    primaryImpactLabelPl = primaryLabel,
                    secondaryImpactLabelPl = secondaryLabel,
                    summaryPl = summaryPl
                )
            } else if (withTag.isNotEmpty()) {
                pending += PendingHabitProgress(
                    tagLabel = tag,
                    daysLogged = withTag.size,
                    requiredDays = MIN_SAMPLE_DAYS
                )
            }
        }

        // Sortowanie od najsilniejszego efektu (zarówno pozytywnego, jak i negatywnego)
        val sortedCorrelations = correlations.sortedByDescending {
            abs(it.readinessDeltaPct) + abs(it.hrvDeltaPct) * 0.5
        }

        val earlySignals = detectEarlySymptomSignals(
            metrics = metrics,
            journalEntries = journalEntries,
            meanHrv = meanHrv,
            meanRhr = meanRhr
        )

        return HabitAnalysisResult(
            correlations = sortedCorrelations,
            pendingHabits = pending.sortedByDescending { it.daysLogged },
            earlySymptomSignals = earlySignals
        )
    }

    /**
     * Sprawdza średnią zmianę HRV oraz RHR na 1 dzień przed zalogowaniem pierwszego dnia objawu.
     */
    private fun detectEarlySymptomSignals(
        metrics: List<DailyMetric>,
        journalEntries: List<JournalEntry>,
        meanHrv: Double,
        meanRhr: Double
    ): List<EarlySymptomSignal> {
        val metricByDate = metrics.associateBy { it.date }
        val journalByDate = journalEntries.associateBy { it.date }

        val allSymptoms = journalEntries.flatMap { it.symptoms }.distinct()
        val signals = mutableListOf<EarlySymptomSignal>()

        for (symptom in allSymptoms) {
            // Wybieramy dni rozpoczęcia objawu (dzień D ma objaw, a D-1 nie miał tego objawu)
            val onsetDates = journalEntries
                .filter { symptom in it.symptoms }
                .map { it.date }
                .sorted()
                .filter { date -> symptom !in journalByDate[date.minusDays(1)]?.symptoms.orEmpty() }

            val dayBeforeMetrics = onsetDates.mapNotNull { metricByDate[it.minusDays(1)] }
            if (dayBeforeMetrics.size >= 2) {
                val avgPreHrv = dayBeforeMetrics.map { it.hrv }.average()
                val avgPreRhr = dayBeforeMetrics.map { it.rhr.toDouble() }.average()

                val hrvChangePct = ((avgPreHrv - meanHrv) / meanHrv) * 100.0
                val rhrChangeBpm = avgPreRhr - meanRhr

                if (hrvChangePct <= -6.0 || rhrChangeBpm >= 1.8) {
                    val hrvTxt = "${hrvChangePct.roundToInt()}%"
                    val rhrSign = if (rhrChangeBpm >= 0) "+" else ""
                    val rhrTxt = "$rhrSign${String.format(Locale("pl", "PL"), "%.1f", rhrChangeBpm)} bpm"
                    val observation = "Na 1 dzień przed pojawieniem się objawu „$symptom” Twoje HRV spadało średnio o $hrvTxt, " +
                        "a tętno spoczynkowe zmieniało się o $rhrTxt (na podstawie ${dayBeforeMetrics.size} epizodów)."

                    signals += EarlySymptomSignal(
                        symptomLabel = symptom,
                        occurrences = dayBeforeMetrics.size,
                        hrvChangeDayBeforePct = round1(hrvChangePct),
                        rhrChangeDayBeforeBpm = round1(rhrChangeBpm),
                        observationPl = observation
                    )
                }
            }
        }
        return signals.sortedBy { it.hrvChangeDayBeforePct }
    }

    private fun formatImpactLabels(
        readinessDelta: Double,
        hrvDeltaPct: Double,
        rhrDelta: Double,
        deepDelta: Double
    ): Pair<String, String> {
        val rSign = if (readinessDelta >= 0) "+" else ""
        val hSign = if (hrvDeltaPct >= 0) "+" else ""
        val dSign = if (deepDelta >= 0) "+" else ""
        val rhrSign = if (rhrDelta >= 0) "+" else ""

        val primary = "$rSign${readinessDelta.roundToInt()}% Gotowość"
        val secondary = when {
            abs(hrvDeltaPct) >= 5.0 -> "$hSign${hrvDeltaPct.roundToInt()}% HRV"
            abs(deepDelta) >= 6.0 -> "$dSign${deepDelta.roundToInt()} min sen głęboki"
            else -> "$rhrSign${String.format(Locale("pl", "PL"), "%.1f", rhrDelta)} bpm RHR"
        }
        return primary to secondary
    }

    private fun buildCorrelationSummary(
        tag: String,
        isPositive: Boolean,
        readinessDelta: Double,
        hrvDeltaPct: Double,
        deepDelta: Double
    ): String {
        val deepPart = if (abs(deepDelta) >= 6.0) {
            val sign = if (deepDelta > 0) "+" else ""
            " i zmienia sen głęboki o $sign${deepDelta.roundToInt()} min"
        } else {
            ""
        }
        return if (isPositive) {
            "Po dniach z tagiem „$tag” Twoja poranna Gotowość była wyższa średnio o +${abs(readinessDelta).roundToInt()}% " +
                "(HRV +${abs(hrvDeltaPct).roundToInt()}%)$deepPart."
        } else {
            "Po dniach z tagiem „$tag” poranna Gotowość spadała średnio o -${abs(readinessDelta).roundToInt()}% " +
                "(HRV -${abs(hrvDeltaPct).roundToInt()}%)$deepPart."
        }
    }

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0
}
