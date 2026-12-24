package com.garnew.app.domain.engine

import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.BaselineSnapshot
import com.garnew.app.domain.model.DailyInsights
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.FitnessAgeResult
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.HealthRadarResult
import com.garnew.app.domain.model.ReadinessResult
import com.garnew.app.domain.model.TrendInsights
import java.time.LocalTime
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Silnik Tłumacza Danych (InsightsTranslatorEngine).
 *
 * Deterministyczne, priorytetyzowane reguły tłumaczące liczby z zegarka Garmin
 * na 1–2 konkretne, naturalne polskie zdania dla codziennego użytkownika.
 */
@Singleton
class InsightsTranslatorEngine @Inject constructor() {

    fun buildDailyInsights(
        today: DailyMetric,
        baseline: BaselineSnapshot,
        readiness: ReadinessResult,
        radar: HealthRadarResult,
        fitnessAge: FitnessAgeResult,
        nowTime: LocalTime = LocalTime.now()
    ): DailyInsights {
        val greeting = when (nowTime.hour) {
            in 5..11 -> "Dzień dobry"
            in 12..17 -> "Cześć"
            in 18..22 -> "Dobry wieczór"
            else -> "Spokojnej nocy"
        }

        val sentences = mutableListOf<String>()

        // Priorytet 1: Tryb Regeneracji / Alert Radaru Zdrowia
        when {
            radar.isRecoveryModeActive -> {
                sentences += "Masz włączony Tryb Regeneracji — wszystkie cele aktywności są dziś wstrzymane, aby ułatwić powrót do sił."
                sentences += "Twoje HRV (${today.hrv.roundToInt()} ms) i RHR (${today.rhr} bpm) pokazują, że organizm nadal potrzebuje spokoju i nawodnienia."
            }
            radar.level == HealthRadarLevel.ALERT -> {
                sentences += "Twoje nocne parametry (${baseline.hrv.formattedDelta} HRV, ${baseline.rhr.formattedDelta} RHR) odbiegają dziś od osobistej normy."
                sentences += "Zwolnij tempo, unikaj ciężkiego treningu i zaznacz w Radarze Zdrowia, jak się czujesz."
            }
            radar.level == HealthRadarLevel.CAUTION -> {
                sentences += "Dziś organizm jest lekko obciążony (Gotowość ${readiness.score}%), więc postaw na spokojniejszy rytm dnia."
                sentences += "${readiness.movementGoal.headlinePl} będzie dziś idealnym wyborem."
            }
            readiness.score >= 78 -> {
                sentences += "Świetnie się zregenerowałeś — HRV (${today.hrv.roundToInt()} ms) i spokojne tętno spoczynkowe dają zielone światło na aktywny dzień."
                sentences += "${readiness.movementGoal.headlinePl} świetnie wykorzysta dzisiejszą energię."
            }
            else -> {
                sentences += "Twoja Gotowość wynosi ${readiness.score}% i mieści się w stabilnym, codziennym paśmie."
                sentences += "${readiness.movementGoal.headlinePl} pozwoli utrzymać dobrą formę bez przeciążenia."
            }
        }

        val bedtimeText = "Sugerowana pora snu dziś: ${ReadinessEngine.formatTime(readiness.sleepDebt.suggestedBedtime)}" +
            if (readiness.sleepDebt.debtMinutes7d >= 30) {
                " (pomoże odrobić ${ReadinessEngine.formatDurationPl(readiness.sleepDebt.debtMinutes7d)} długu sennego)"
            } else {
                " (utrzyma świetny rytm dobowy)"
            }

        val motto = when {
            radar.isRecoveryModeActive -> "Odpoczywaj i nawadniaj się"
            radar.level == HealthRadarLevel.ALERT -> "Zwolnij • Sprawdź Radar"
            readiness.score >= 75 -> "Dzień na ruch i energię"
            readiness.score >= 52 -> "Spokojne, równe tempo"
            else -> "Postaw na regenerację"
        }

        val headline = when {
            radar.isRecoveryModeActive -> "Dzień pod znakiem regeneracji"
            radar.level == HealthRadarLevel.ALERT -> "Organizm prosi o lżejszy dzień"
            readiness.score >= 75 -> "Masz dziś świetny zapas energii"
            readiness.score >= 52 -> "Stabilny dzień na spokojny ruch"
            else -> "Warto dziś odpuścić intensywność"
        }

        return DailyInsights(
            greetingPl = greeting,
            headlinePl = headline,
            summarySentencesPl = sentences.take(2),
            bedtimeAdvicePl = bedtimeText,
            widgetMottoPl = motto
        )
    }

    fun buildTrendInsights(
        periodMetrics: List<DailyMetric>,
        baseline: BaselineSnapshot,
        readiness: ReadinessResult,
        activities: List<ActivityRecord>,
        periodDays: Int
    ): TrendInsights {
        if (periodMetrics.isEmpty()) {
            return TrendInsights(
                sleepExplanationPl = "Brak wystarczających danych snu dla wybranego okresu.",
                heartExplanationPl = "Brak wystarczających danych tętna dla wybranego okresu.",
                stressExplanationPl = "Brak wystarczających danych stresu dla wybranego okresu.",
                activityExplanationPl = "Brak zapisanych aktywności w wybranym okresie."
            )
        }

        val avgSleepMin = periodMetrics.map { it.sleepDurationMin }.average().roundToInt()
        val avgDeepPct = periodMetrics.map {
            if (it.sleepDurationMin > 0) (it.deepSleepMin * 100.0 / it.sleepDurationMin) else 0.0
        }.average().roundToInt()

        val sleepExplanation = when {
            readiness.sleepDebt.debtMinutes7d >= 90 ->
                "Średnio spałeś ${ReadinessEngine.formatDurationPl(avgSleepMin)} ($avgDeepPct% snu głębokiego), ale w ostatnim tygodniu uzbierało się " +
                    "${ReadinessEngine.formatDurationPl(readiness.sleepDebt.debtMinutes7d)} długu sennego. Wcześniejsze wyciszenie szybko wyrówna krzywą."
            avgSleepMin >= readiness.sleepDebt.goalMinutes - 15 ->
                "Świetna konsekwencja! W ostatnich $periodDays dniach spałeś średnio ${ReadinessEngine.formatDurationPl(avgSleepMin)} " +
                    "z solidnym udziałem snu głębokiego ($avgDeepPct%)."
            else ->
                "Średni sen to ${ReadinessEngine.formatDurationPl(avgSleepMin)} — brakuje ok. " +
                    "${(readiness.sleepDebt.goalMinutes - avgSleepMin).coerceAtLeast(10)} min do Twojego celu. Dodatkowe pół godziny wyraźnie podniesie poranną energię."
        }

        val avgHrv = periodMetrics.map { it.hrv }.average()
        val avgRhr = periodMetrics.map { it.rhr }.average()
        val lastHrv = periodMetrics.last().hrv
        val heartExplanation = when {
            baseline.hrv.zScore <= -1.2 && baseline.rhr.zScore >= 1.2 ->
                "Ostatnie dni pokazują spadek HRV do ${lastHrv.roundToInt()} ms przy wyższym RHR (${periodMetrics.last().rhr} bpm). " +
                    "Taka rozbieżność względem pasma normy (śr. ${avgHrv.roundToInt()} ms) zwykle oznacza stres, gorszy sen lub początek infekcji."
            baseline.hrv.zScore >= 0.8 ->
                "Twoje HRV (${lastHrv.roundToInt()} ms) utrzymuje się w górnej części osobistego pasma (śr. ${avgHrv.roundToInt()} ms, RHR ${avgRhr.roundToInt()} bpm) — to oznaka sprawnej regeneracji."
            else ->
                "W ostatnich $periodDays dniach serce pracowało stabilnie: średnie HRV ${avgHrv.roundToInt()} ms oraz RHR ${avgRhr.roundToInt()} bpm mieszczą się w bezpiecznej strefie."
        }

        val avgStress = periodMetrics.map { it.avgStress }.average().roundToInt()
        val avgMorningBb = periodMetrics.map { it.bodyBatteryMorning }.average().roundToInt()
        val stressExplanation = when {
            avgStress >= 38 || avgMorningBb < 60 ->
                "Średni stres ($avgStress pkt) lekko ograniczał ładowanie Body Battery (poranna średnia $avgMorningBb/100). " +
                    "Krótkie przerwy oddechowe w ciągu dnia i spokojniejszy wieczór pomogą lepiej naładować baterię."
            else ->
                "Dobra równowaga obciążenia i odpoczynku: poranna Body Battery osiągała średnio $avgMorningBb/100 przy spokojnym stresie dziennym ($avgStress pkt)."
        }

        val avgSteps = periodMetrics.map { it.steps }.average().roundToInt()
        val weeklyIntensity = (periodMetrics.map { it.totalIntensityMinutes }.average() * 7.0).roundToInt()
        val recentCount = activities.count { !it.date.isBefore(periodMetrics.first().date) }
        val activityExplanation = "W ostatnich $periodDays dniach robiłeś średnio ${formatThousands(avgSteps)} kroków dziennie " +
            "($weeklyIntensity min intensywnych w skali tygodnia) i zapisałeś $recentCount aktywności. " +
            if (weeklyIntensity >= 150) {
                "Taki poziom ruchu wyraźnie wspiera Twój Wiek Sprawnościowy."
            } else {
                "Dołożenie 1–2 żwawych spacerów tygodniowo zbliży Cię do prozdrowotnego celu 150 min."
            }

        return TrendInsights(
            sleepExplanationPl = sleepExplanation,
            heartExplanationPl = heartExplanation,
            stressExplanationPl = stressExplanation,
            activityExplanationPl = activityExplanation
        )
    }

    fun formatMorningWatchNotification(
        readiness: ReadinessResult,
        fitnessAge: FitnessAgeResult,
        radar: HealthRadarResult
    ): Pair<String, String> {
        val ageText = String.format(Locale("pl", "PL"), "%.1f", fitnessAge.fitnessAge)
        val title = "Garnew • Gotowość ${readiness.score}% ${readiness.statusLevel.badgeEmoji} | Wiek: $ageText lat"
        val body = when {
            radar.isRecoveryModeActive -> "Tryb Regeneracji aktywny. Odpoczywaj, pij wodę i obserwuj samopoczucie."
            radar.level == HealthRadarLevel.ALERT -> "Radar Zdrowia wykrył spadek parametrów. Zwolnij dziś i sprawdź aplikację."
            else -> "${readiness.movementGoal.headlinePl}. Sugerowany sen: ${ReadinessEngine.formatTime(readiness.sleepDebt.suggestedBedtime)}."
        }
        return title to body
    }

    private fun formatThousands(value: Int): String =
        String.format(Locale("pl", "PL"), "%,d", value).replace(',', ' ')
}
