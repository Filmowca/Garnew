package com.garnew.app.domain.engine

import com.garnew.app.domain.model.CustomTag
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.EarlySymptomSignal
import com.garnew.app.domain.model.HabitAnalysisResult
import com.garnew.app.domain.model.HabitCorrelation
import com.garnew.app.domain.model.JournalEntry
import com.garnew.app.domain.model.PendingHabitProgress
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.domain.text.GarnewTextProvider
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Local Habit Correlation & Early Symptom Precursor Engine.
 * Compares next-morning metrics (D+1) on days WITH vs WITHOUT each habit tag
 * (minimum sample: 4 days with & 4 days without, excluding sick days).
 */
@Singleton
class HabitCorrelationEngine @Inject constructor(
    private val text: GarnewTextProvider
) {

    companion object {
        const val MIN_SAMPLE_DAYS = 4
    }

    fun analyze(
        metrics: List<DailyMetric>,
        journalEntries: List<JournalEntry>,
        availableTags: List<CustomTag>,
        sleepGoalHours: Double = 7.5,
        syntheticDailyHabits: Map<LocalDate, Set<String>> = emptyMap(),
        syntheticLabels: Map<String, String> = emptyMap()
    ): HabitAnalysisResult {
        if (metrics.size < 6) {
            return HabitAnalysisResult(emptyList(), emptyList(), emptyList())
        }

        val metricByDate = metrics.associateBy { it.date }
        val normalizedJournals = journalEntries.map { entry ->
            entry.copy(
                habits = entry.habits.map(CanonicalTags::canonicalize),
                symptoms = entry.symptoms.map(CanonicalTags::canonicalize)
            )
        }
        val journalByDate = normalizedJournals.associateBy { it.date }
        val sickDates = normalizedJournals.filter { it.isSickDay }.map { it.date }.toSet()

        val healthyMetrics = metrics.filter { it.date !in sickDates }.ifEmpty { metrics }
        val validHrvAll = healthyMetrics.map { it.hrv }.filter { it > 0.0 }
        val validRhrAll = healthyMetrics.map { it.rhr.toDouble() }.filter { it > 0.0 }
        val meanHrv = if (validHrvAll.isNotEmpty()) validHrvAll.average().coerceAtLeast(15.0) else 0.0
        val meanRhr = if (validRhrAll.isNotEmpty()) validRhrAll.average().coerceAtLeast(35.0) else 0.0
        val goalSleepMin = sleepGoalHours * 60.0

        fun dailyReadinessProxy(m: DailyMetric): Double? {
            var num = 0.0
            var w = 0.0
            if (m.hrv > 0.0 && meanHrv > 0.0) {
                val hrvPart = (75.0 + ((m.hrv - meanHrv) / (meanHrv * 0.14)) * 16.0).coerceIn(15.0, 100.0)
                num += hrvPart * 0.35; w += 0.35
            }
            if (m.rhr > 0 && meanRhr > 0.0) {
                val rhrPart = (75.0 - ((m.rhr - meanRhr) / 2.8) * 16.0).coerceIn(15.0, 100.0)
                num += rhrPart * 0.25; w += 0.25
            }
            if (m.sleepDurationMin > 0) {
                val sleepPart = ((m.sleepDurationMin / goalSleepMin) * 85.0).coerceIn(20.0, 100.0)
                num += sleepPart * 0.25; w += 0.25
            }
            val bbVal = m.bodyBatteryCurrent?.takeIf { it > 0 } ?: m.bodyBatteryMorning.takeIf { it > 0 } ?: 0
            if (bbVal > 0) {
                num += bbVal.toDouble().coerceIn(15.0, 100.0) * 0.15; w += 0.15
            }
            return if (w > 0.0) num / w else null
        }

        val validPairs: List<Pair<LocalDate, DailyMetric>> = metrics.mapNotNull { m ->
            val prevDate = m.date.minusDays(1)
            if (m.date in sickDates || prevDate in sickDates) return@mapNotNull null
            if (!metricByDate.containsKey(prevDate)) return@mapNotNull null
            prevDate to m
        }

        val habitTagKeys = (
            availableTags
                .filter { it.category == TagCategory.HABIT && !it.isHidden }
                .map { if (it.isDefault) CanonicalTags.canonicalize(it.id) else CanonicalTags.canonicalize(it.label) } +
                normalizedJournals.flatMap { it.habits } +
                syntheticDailyHabits.values.flatten()
            ).distinct()

        val correlations = mutableListOf<HabitCorrelation>()
        val pending = mutableListOf<PendingHabitProgress>()

        for (tagKey in habitTagKeys) {
            val displayLabel = syntheticLabels[tagKey] ?: text.resolveTagLabel(tagKey)
            val withTag = validPairs.filter { (d, _) ->
                tagKey in journalByDate[d]?.habits.orEmpty() || tagKey in syntheticDailyHabits[d].orEmpty()
            }
            val withoutTag = validPairs.filter { (d, _) ->
                tagKey !in journalByDate[d]?.habits.orEmpty() && tagKey !in syntheticDailyHabits[d].orEmpty()
            }

            if (withTag.size >= MIN_SAMPLE_DAYS && withoutTag.size >= MIN_SAMPLE_DAYS) {
                val withMetrics = withTag.map { it.second }
                val withoutMetrics = withoutTag.map { it.second }

                // Filter strictly > 0 per metric so missing watch nights never pollute averages!
                val rWith = withMetrics.mapNotNull { dailyReadinessProxy(it) }
                val rWithout = withoutMetrics.mapNotNull { dailyReadinessProxy(it) }
                if (rWith.size < MIN_SAMPLE_DAYS || rWithout.size < MIN_SAMPLE_DAYS) {
                    if (withTag.isNotEmpty()) {
                        pending += PendingHabitProgress(tagKey, displayLabel, rWith.size, MIN_SAMPLE_DAYS)
                    }
                    continue
                }

                val readinessDelta = rWith.average() - rWithout.average()

                val hrvWithList = withMetrics.map { it.hrv }.filter { it > 0.0 }
                val hrvWithoutList = withoutMetrics.map { it.hrv }.filter { it > 0.0 }
                val hrvDeltaPct = if (hrvWithList.size >= 2 && hrvWithoutList.size >= 2) {
                    val base = hrvWithoutList.average().coerceAtLeast(1.0)
                    ((hrvWithList.average() - base) / base) * 100.0
                } else 0.0

                val rhrWithList = withMetrics.map { it.rhr.toDouble() }.filter { it > 0.0 }
                val rhrWithoutList = withoutMetrics.map { it.rhr.toDouble() }.filter { it > 0.0 }
                val rhrDelta = if (rhrWithList.size >= 2 && rhrWithoutList.size >= 2) {
                    rhrWithList.average() - rhrWithoutList.average()
                } else 0.0

                val deepWithList = withMetrics.filter { it.sleepDurationMin > 0 }.map { it.deepSleepMin.toDouble() }
                val deepWithoutList = withoutMetrics.filter { it.sleepDurationMin > 0 }.map { it.deepSleepMin.toDouble() }
                val deepDelta = if (deepWithList.size >= 2 && deepWithoutList.size >= 2) {
                    deepWithList.average() - deepWithoutList.average()
                } else 0.0

                val sleepWithList = withMetrics.map { it.sleepDurationMin.toDouble() }.filter { it > 0.0 }
                val sleepWithoutList = withoutMetrics.map { it.sleepDurationMin.toDouble() }.filter { it > 0.0 }
                val sleepDelta = if (sleepWithList.size >= 2 && sleepWithoutList.size >= 2) {
                    sleepWithList.average() - sleepWithoutList.average()
                } else 0.0

                // Welch t-statistic noise gate: require statistically meaningful signal on readiness OR HRV
                val tReadiness = abs(welchTStat(rWith, rWithout))
                val tHrv = if (hrvWithList.size >= 2 && hrvWithoutList.size >= 2) abs(welchTStat(hrvWithList, hrvWithoutList)) else 0.0
                if (tReadiness < 1.0 && tHrv < 1.0 && abs(readinessDelta) < 3.0 && abs(hrvDeltaPct) < 5.0) {
                    continue
                }

                val compositeImpact = readinessDelta + hrvDeltaPct * 0.45 - rhrDelta * 2.0
                val isPositive = compositeImpact >= 0.0

                val (primaryLabel, secondaryLabel) = formatImpactLabels(
                    readinessDelta,
                    hrvDeltaPct,
                    rhrDelta,
                    deepDelta
                )
                val deepClause = if (abs(deepDelta) >= 6.0) {
                    val sign = if (deepDelta > 0) "+" else ""
                    text.corrDeepClause("$sign${deepDelta.roundToInt()}")
                } else {
                    ""
                }

                correlations += HabitCorrelation(
                    tagKey = tagKey,
                    tagLabel = displayLabel,
                    daysWithTag = withTag.size,
                    daysWithoutTag = withoutTag.size,
                    readinessDeltaPct = round1(readinessDelta),
                    hrvDeltaPct = round1(hrvDeltaPct),
                    rhrDeltaBpm = round1(rhrDelta),
                    deepSleepDeltaMin = round1(deepDelta),
                    sleepDurationDeltaMin = round1(sleepDelta),
                    isPositive = isPositive,
                    primaryImpactLabel = primaryLabel,
                    secondaryImpactLabel = secondaryLabel,
                    summary = text.corrSummary(
                        tag = displayLabel,
                        isPositive = isPositive,
                        absReadiness = abs(readinessDelta).roundToInt(),
                        absHrv = abs(hrvDeltaPct).roundToInt(),
                        deepClause = deepClause
                    )
                )
            } else if (withTag.isNotEmpty()) {
                pending += PendingHabitProgress(
                    tagKey = tagKey,
                    tagLabel = displayLabel,
                    daysLogged = withTag.size,
                    requiredDays = MIN_SAMPLE_DAYS
                )
            }
        }

        val sortedCorrelations = correlations.sortedByDescending {
            abs(it.readinessDeltaPct) + abs(it.hrvDeltaPct) * 0.5
        }

        val earlySignals = detectEarlySymptomSignals(
            metrics = metrics,
            journalEntries = normalizedJournals,
            meanHrv = meanHrv,
            meanRhr = meanRhr
        )

        return HabitAnalysisResult(
            correlations = sortedCorrelations,
            pendingHabits = pending.sortedByDescending { it.daysLogged },
            earlySymptomSignals = earlySignals
        )
    }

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

        for (symptomKey in allSymptoms) {
            val onsetDates = journalEntries
                .filter { symptomKey in it.symptoms }
                .map { it.date }
                .sorted()
                .filter { date -> symptomKey !in journalByDate[date.minusDays(1)]?.symptoms.orEmpty() }

            val dayBeforeMetrics = onsetDates.mapNotNull { metricByDate[it.minusDays(1)] }
            val validPreHrv = dayBeforeMetrics.map { it.hrv }.filter { it > 0.0 }
            val validPreRhr = dayBeforeMetrics.map { it.rhr.toDouble() }.filter { it > 0.0 }
            if (dayBeforeMetrics.size >= 2 && (validPreHrv.isNotEmpty() || validPreRhr.isNotEmpty())) {
                val hrvChangePct = if (validPreHrv.isNotEmpty() && meanHrv > 0.0) {
                    ((validPreHrv.average() - meanHrv) / meanHrv) * 100.0
                } else 0.0
                val rhrChangeBpm = if (validPreRhr.isNotEmpty() && meanRhr > 0.0) {
                    validPreRhr.average() - meanRhr
                } else 0.0

                if (hrvChangePct <= -6.0 || rhrChangeBpm >= 1.8) {
                    val symptomLabel = text.resolveTagLabel(symptomKey)
                    val hrvTxt = "${hrvChangePct.roundToInt()}%"
                    val rhrSign = if (rhrChangeBpm >= 0) "+" else ""
                    val rhrTxt = "$rhrSign${String.format(text.currentLocale(), "%.1f", rhrChangeBpm)} bpm"

                    signals += EarlySymptomSignal(
                        symptomKey = symptomKey,
                        symptomLabel = symptomLabel,
                        occurrences = dayBeforeMetrics.size,
                        hrvChangeDayBeforePct = round1(hrvChangePct),
                        rhrChangeDayBeforeBpm = round1(rhrChangeBpm),
                        observation = text.earlySymptomObservation(
                            symptom = symptomLabel,
                            hrvTxt = hrvTxt,
                            rhrTxt = rhrTxt,
                            occurrences = dayBeforeMetrics.size
                        )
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

        val primary = text.corrPrimaryReadiness("$rSign${readinessDelta.roundToInt()}")
        val secondary = when {
            abs(hrvDeltaPct) >= 5.0 -> text.corrSecondaryHrv("$hSign${hrvDeltaPct.roundToInt()}")
            abs(deepDelta) >= 6.0 -> text.corrSecondaryDeep("$dSign${deepDelta.roundToInt()}")
            else -> text.corrSecondaryRhr("$rhrSign${String.format(text.currentLocale(), "%.1f", rhrDelta)}")
        }
        return primary to secondary
    }

    private fun welchTStat(a: List<Double>, b: List<Double>): Double {
        if (a.size < 2 || b.size < 2) return 0.0
        val ma = a.average()
        val mb = b.average()
        val va = a.sumOf { (it - ma) * (it - ma) } / (a.size - 1)
        val vb = b.sumOf { (it - mb) * (it - mb) } / (b.size - 1)
        val se = sqrt(va / a.size + vb / b.size)
        return if (se > 1e-6) (ma - mb) / se else 0.0
    }

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0
}
