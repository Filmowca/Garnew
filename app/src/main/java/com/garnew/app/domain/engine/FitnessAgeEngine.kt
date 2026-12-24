package com.garnew.app.domain.engine

import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.FitnessAgeResult
import com.garnew.app.domain.model.FitnessPillar
import com.garnew.app.domain.model.Gender
import com.garnew.app.domain.model.UserProfile
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Silnik Wieku Sprawnościowego i Tempa Starzenia (FitnessAgeEngine).
 *
 * Bazuje na 5 czytelnych, naukowo uzasadnionych filarach z ostatnich 30 dni (z pominięciem dni choroby):
 * 1. Tętno spoczynkowe (RHR) — im niższe w zdrowym zakresie, tym sprawniejszy układ krążenia.
 * 2. Zmienność rytmu serca (HRV) — wskaźnik równowagi układu autonomicznego.
 * 3. Regularność pory zasypiania i długość snu — stabilność rytmu dobowego + spełnienie celu snu.
 * 4. Średnia dzienna liczba kroków — codzienny ruch NEAT.
 * 5. Tygodniowe minuty intensywnej aktywności — zgodnie z wytycznymi WHO (150 min/tydzień).
 *
 * Każdy filar wnosi określony wpływ w latach (ujemny = odmładza, dodatni = postarza).
 * Suma wpływów koryguje wiek metrykalny, a Tempo Starzenia (Aging Pace) pokazuje, czy obecne
 * nawyki z 30 dni spowalniają (< 1,0x) czy przyspieszają (> 1,0x) tempo zmian.
 */
@Singleton
class FitnessAgeEngine @Inject constructor() {

    fun compute(
        metrics: List<DailyMetric>,
        sickDates: Set<LocalDate>,
        profile: UserProfile,
        today: LocalDate = LocalDate.now()
    ): FitnessAgeResult {
        val chronologicalAge = profile.chronologicalAgeYears(today).coerceIn(16.0, 95.0)
        val sorted = metrics.sortedBy { it.date }
        val last30Clean = sorted.takeLast(30).filter { it.date !in sickDates }
            .ifEmpty { sorted.takeLast(30) }

        if (last30Clean.isEmpty()) {
            return FitnessAgeResult(
                chronologicalAge = round1(chronologicalAge),
                fitnessAge = round1(chronologicalAge),
                deltaYears = 0.0,
                agingPace = 1.0,
                agingPaceLabelPl = "Równe tempo (1,00x)",
                pillars = emptyList(),
                topLevers = emptyList()
            )
        }

        // 1. Filar: Tętno spoczynkowe (RHR)
        val avgRhr = last30Clean.map { it.rhr.toDouble() }.average()
        val refRhr = if (profile.gender == Gender.FEMALE) 63.0 else 60.0
        // Każde 4 bpm poniżej normy ~ -1.0 rok (ograniczone do [-2.5, +2.5])
        val rhrImpact = ((avgRhr - refRhr) / 4.2).coerceIn(-2.5, 2.5)
        val rhrNorm = ((72.0 - avgRhr) / 24.0).toFloat().coerceIn(0f, 1f)
        val rhrPillar = FitnessPillar(
            id = "rhr",
            namePl = "Tętno spoczynkowe (RHR)",
            currentSummaryPl = "${avgRhr.roundToInt()} bpm (śr. 30 dni)",
            targetSummaryPl = "Cel: poniżej ${(refRhr - 3).roundToInt()} bpm",
            ageImpactYears = round1(rhrImpact),
            scoreNormalized = rhrNorm,
            tipPl = "Regularne spacery w spokojnym tempie i mniej alkoholu wieczorem skutecznie obniżają RHR."
        )

        // 2. Filar: Zmienność rytmu serca (HRV) — referencja spada naturalnie wraz z wiekiem
        val avgHrv = last30Clean.map { it.hrv }.average()
        val expectedHrvForAge = (74.0 - (chronologicalAge - 20.0) * 0.65).coerceIn(30.0, 75.0)
        val hrvImpact = ((expectedHrvForAge - avgHrv) / 11.0).coerceIn(-2.5, 2.5)
        val hrvNorm = ((avgHrv - (expectedHrvForAge - 22.0)) / 44.0).toFloat().coerceIn(0f, 1f)
        val hrvPillar = FitnessPillar(
            id = "hrv",
            namePl = "Zmienność rytmu serca (HRV)",
            currentSummaryPl = "${avgHrv.roundToInt()} ms (śr. 30 dni)",
            targetSummaryPl = "Norma dla wieku: ok. ${expectedHrvForAge.roundToInt()} ms",
            ageImpactYears = round1(hrvImpact),
            scoreNormalized = hrvNorm,
            tipPl = "Lżejsze kolacje, wyciszenie wieczorne i lepszy sen wyraźnie podnoszą nocne HRV."
        )

        // 3. Filar: Regularność pory zasypiania i długość snu
        val avgSleepMin = last30Clean.map { it.sleepDurationMin.toDouble() }.average()
        val goalSleepMin = profile.sleepGoalHours * 60.0
        val sleepDeficitHours = ((goalSleepMin - avgSleepMin) / 60.0).coerceAtLeast(-0.5)

        val bedtimeOffsets = last30Clean.map { it.bedtimeOffsetMin.toDouble() }
        val bedtimeMean = bedtimeOffsets.average()
        val bedtimeSdMin = if (bedtimeOffsets.size > 1) {
            sqrt(bedtimeOffsets.sumOf { (it - bedtimeMean) * (it - bedtimeMean) } / (bedtimeOffsets.size - 1))
        } else {
            20.0
        }
        // Idealne odchylenie pory snu <= 25 min; > 60 min daje wyraźny koszt
        val regularityPenalty = ((bedtimeSdMin - 25.0) / 30.0).coerceIn(-0.6, 1.4)
        val durationPenalty = (sleepDeficitHours * 1.1).coerceIn(-0.8, 1.4)
        val sleepImpact = (regularityPenalty + durationPenalty).coerceIn(-1.6, 2.2)
        val sleepNorm = (1.0 - ((sleepImpact + 1.6) / 3.8)).toFloat().coerceIn(0f, 1f)
        val sleepPillar = FitnessPillar(
            id = "sleep",
            namePl = "Regularność i długość snu",
            currentSummaryPl = "Śr. ${ReadinessEngine.formatDurationPl(avgSleepMin.roundToInt())} • rozrzut ±${bedtimeSdMin.roundToInt()} min",
            targetSummaryPl = "Cel: ${ReadinessEngine.formatDurationPl(goalSleepMin.roundToInt())} i stała pora (±25 min)",
            ageImpactYears = round1(sleepImpact),
            scoreNormalized = sleepNorm,
            tipPl = "Kładzenie się o podobnej porze (±30 min) stabilizuje rytm dobowy nawet bardziej niż weekendowe odsypianie."
        )

        // 4. Filar: Średnia dzienna liczba kroków
        val avgSteps = last30Clean.map { it.steps.toDouble() }.average()
        // 7500 kroków = 0 lat; 10500+ = -1.6 roku; 4000 = +1.5 roku
        val stepsImpact = ((7500.0 - avgSteps) / 2100.0).coerceIn(-1.8, 1.8)
        val stepsNorm = ((avgSteps - 3000.0) / 8000.0).toFloat().coerceIn(0f, 1f)
        val stepsPillar = FitnessPillar(
            id = "steps",
            namePl = "Codzienne kroki",
            currentSummaryPl = "${formatThousands(avgSteps.roundToInt())} kroków / dzień",
            targetSummaryPl = "Cel prozdrowotny: 8 000+ kroków",
            ageImpactYears = round1(stepsImpact),
            scoreNormalized = stepsNorm,
            tipPl = "Dodanie jednego 20-minutowego spaceru po obiedzie to ok. +2 000 kroków dziennie bez zmęczenia."
        )

        // 5. Filar: Tygodniowe minuty intensywnej aktywności (WHO = 150 min/tydz.)
        val weeklyIntensity = (last30Clean.map { it.totalIntensityMinutes.toDouble() }.average()) * 7.0
        val intensityImpact = ((150.0 - weeklyIntensity) / 95.0).coerceIn(-1.8, 1.8)
        val intensityNorm = (weeklyIntensity / 240.0).toFloat().coerceIn(0f, 1f)
        val intensityPillar = FitnessPillar(
            id = "intensity",
            namePl = "Minuty intensywnej aktywności",
            currentSummaryPl = "${weeklyIntensity.roundToInt()} min / tydzień",
            targetSummaryPl = "Rekomendacja WHO: 150+ min / tydzień",
            ageImpactYears = round1(intensityImpact),
            scoreNormalized = intensityNorm,
            tipPl = "Dwa 30-minutowe szybsze marsze lub lekkie treningi tygodniowo mocno poprawiają kondycję serca."
        )

        val pillars = listOf(rhrPillar, hrvPillar, sleepPillar, stepsPillar, intensityPillar)
        val totalDelta = round1(pillars.sumOf { it.ageImpactYears }.coerceIn(-9.0, 9.0))
        val fitnessAge = round1((chronologicalAge + totalDelta).coerceIn(16.0, 99.0))

        // Tempo starzenia: 1.00x to neutralne; delta -3.0 lat -> ~0.82x (spowalniasz), +3.0 lat -> ~1.18x (przyspieszasz)
        val agingPace = (((1.0 + totalDelta * 0.06).coerceIn(0.65, 1.45)) * 100.0).roundToInt() / 100.0
        val paceFormatted = String.format(Locale("pl", "PL"), "%.2fx", agingPace)
        val agingPaceLabel = when {
            agingPace <= 0.92 -> "Spowalniasz ($paceFormatted)"
            agingPace >= 1.08 -> "Lekko przyspieszasz ($paceFormatted)"
            else -> "Stabilne tempo ($paceFormatted)"
        }

        // Wybieramy 1–2 najważniejsze dźwignie (filary o najwyższym dodatnim wpływie / najniższym wyniku)
        val topLevers = pillars
            .sortedByDescending { it.ageImpactYears }
            .take(2)
            .filter { it.ageImpactYears > -0.3 || it.scoreNormalized < 0.75 }
            .ifEmpty { listOf(pillars.minBy { it.scoreNormalized }) }

        return FitnessAgeResult(
            chronologicalAge = round1(chronologicalAge),
            fitnessAge = fitnessAge,
            deltaYears = totalDelta,
            agingPace = agingPace,
            agingPaceLabelPl = agingPaceLabel,
            pillars = pillars,
            topLevers = topLevers
        )
    }

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0

    private fun formatThousands(value: Int): String =
        String.format(Locale("pl", "PL"), "%,d", value).replace(',', ' ')

    companion object {
        fun formatYearsDeltaPl(delta: Double): String {
            val sign = if (delta > 0.05) "+" else ""
            val absVal = abs(delta)
            val suffix = when {
                absVal == 1.0 -> "rok"
                else -> "roku"
            }
            return "$sign${String.format(Locale("pl", "PL"), "%.1f", delta)} $suffix"
        }
    }
}
