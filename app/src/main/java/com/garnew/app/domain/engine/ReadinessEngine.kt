package com.garnew.app.domain.engine

import com.garnew.app.domain.model.BaselineSnapshot
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.MovementGoal
import com.garnew.app.domain.model.ReadinessResult
import com.garnew.app.domain.model.SleepDebtInfo
import com.garnew.app.domain.model.UserProfile
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Silnik Gotowości, Adaptacyjnego Celu Ruchu i Długu Sennego (ReadinessEngine).
 *
 * Wzór na Gotowość (0–100%):
 *   Gotowość = 0.35 * S_HRV + 0.25 * S_RHR + 0.25 * S_Sen + 0.15 * S_BodyBattery
 *
 * gdzie każda składowa S_* jest skalowana względem osobistej 30-dniowej bazy użytkownika:
 *   - S_HRV:         clamp(75 + z_HRV * 16, 15, 100)
 *   - S_RHR:         clamp(75 - z_RHR * 16, 15, 100)   (niższe RHR = lepsza regeneracja)
 *   - S_Sen:         połączenie realizacji celu snu (65%) i udziału faz głębokiej+REM (35%)
 *   - S_BodyBattery: poranny wynik Body Battery z lekką korektą względem typowego maksimum
 */
@Singleton
class ReadinessEngine @Inject constructor() {

    fun compute(
        metrics: List<DailyMetric>,
        baseline: BaselineSnapshot,
        profile: UserProfile,
        radarLevel: HealthRadarLevel,
        isRecoveryModeActive: Boolean
    ): ReadinessResult {
        val sorted = metrics.sortedBy { it.date }
        val today = sorted.last()

        val hrvScore = (75.0 + baseline.hrv.zScore * 16.0).coerceIn(15.0, 100.0)
        val rhrScore = (75.0 - baseline.rhr.zScore * 16.0).coerceIn(15.0, 100.0)

        val goalMinutes = (profile.sleepGoalHours * 60.0).roundToInt().coerceAtLeast(300)
        val sleepRatio = (today.sleepDurationMin.toDouble() / goalMinutes).coerceIn(0.4, 1.15)
        val restorativeRatio = if (today.sleepDurationMin > 0) {
            (today.deepSleepMin + today.remSleepMin).toDouble() / today.sleepDurationMin
        } else {
            0.35
        }
        val qualityFactor = (restorativeRatio / 0.42).coerceIn(0.55, 1.1)
        val sleepScore = ((sleepRatio * 0.68 + qualityFactor * 0.32) * 92.0).coerceIn(15.0, 100.0)

        val bbScore = today.bodyBatteryMorning.toDouble().coerceIn(10.0, 100.0)

        var weightedScore = (
            hrvScore * 0.35 +
                rhrScore * 0.25 +
                sleepScore * 0.25 +
                bbScore * 0.15
            ).roundToInt().coerceIn(5, 100)

        // Jeśli aktywny jest Alert zdrowotny lub Tryb Regeneracji, wynik nie powinien wprowadzać w błąd
        if (radarLevel == HealthRadarLevel.ALERT) {
            weightedScore = weightedScore.coerceAtMost(58)
        }
        if (isRecoveryModeActive) {
            weightedScore = weightedScore.coerceAtMost(50)
        }

        val statusLevel = when {
            isRecoveryModeActive || weightedScore < 50 -> HealthRadarLevel.ALERT
            weightedScore < 72 -> HealthRadarLevel.CAUTION
            else -> HealthRadarLevel.NORMAL
        }

        val labelPl = when {
            isRecoveryModeActive -> "Tryb Regeneracji"
            weightedScore >= 75 -> "Wysoka gotowość"
            weightedScore >= 52 -> "Umiarkowana gotowość"
            else -> "Czas na regenerację"
        }

        val movementGoal = computeAdaptiveMovementGoal(
            today = today,
            baselineSteps = baseline.steps.mean30d,
            readinessScore = weightedScore,
            radarLevel = radarLevel,
            isRecoveryModeActive = isRecoveryModeActive
        )

        val sleepDebt = computeSleepDebt(
            recent7Days = sorted.takeLast(7),
            goalMinutes = goalMinutes
        )

        return ReadinessResult(
            score = weightedScore,
            statusLevel = statusLevel,
            labelPl = labelPl,
            hrvContribution = hrvScore.roundToInt(),
            rhrContribution = rhrScore.roundToInt(),
            sleepContribution = sleepScore.roundToInt(),
            bodyBatteryContribution = bbScore.roundToInt(),
            movementGoal = movementGoal,
            sleepDebt = sleepDebt,
            sleepProgressFraction = (today.sleepDurationMin.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f)
        )
    }

    private fun computeAdaptiveMovementGoal(
        today: DailyMetric,
        baselineSteps: Double,
        readinessScore: Int,
        radarLevel: HealthRadarLevel,
        isRecoveryModeActive: Boolean
    ): MovementGoal {
        if (isRecoveryModeActive) {
            return MovementGoal(
                targetSteps = 0,
                currentSteps = today.steps,
                progressFraction = 1f,
                headlinePl = "Cele zawieszone",
                suggestionPl = "Tryb Regeneracji chroni Twoje serie — dziś skup się na odpoczynku i płynach.",
                isSuspendedForRecovery = true
            )
        }

        val baseSteps = baselineSteps.coerceIn(5500.0, 11500.0)
        val (multiplier, headline, suggestion) = when {
            radarLevel == HealthRadarLevel.ALERT || readinessScore < 50 -> Triple(
                0.55,
                "Spokojny spacer 15–20 min",
                "Organizm wysyła sygnały zmęczenia. Postaw na lekki spacer lub rozciąganie zamiast intensywnego wysiłku."
            )
            radarLevel == HealthRadarLevel.CAUTION || readinessScore < 72 -> Triple(
                0.80,
                "Umiarkowany ruch 25–30 min",
                "Dobry dzień na żwawy spacer, jogę lub spokojną jazdę na rowerze bez przeciążania tętna."
            )
            else -> Triple(
                1.08,
                "Świetny dzień na 30–40 min aktywności",
                "Twoja regeneracja jest wysoka — możesz śmiało zaplanować trening lub dłuższy, energiczny marsz."
            )
        }

        val target = ((baseSteps * multiplier) / 500.0).roundToInt() * 500
        val safeTarget = target.coerceAtLeast(3500)
        val fraction = (today.steps.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)

        return MovementGoal(
            targetSteps = safeTarget,
            currentSteps = today.steps,
            progressFraction = fraction,
            headlinePl = headline,
            suggestionPl = suggestion,
            isSuspendedForRecovery = false
        )
    }

    /**
     * Liczy skumulowany dług senny z ostatnich 7 dni względem osobistego celu snu
     * i proponuje realistyczną godzinę położenia się spać (odrabiając ok. 45% długu jednej nocy, maks. +60 min).
     */
    private fun computeSleepDebt(
        recent7Days: List<DailyMetric>,
        goalMinutes: Int
    ): SleepDebtInfo {
        if (recent7Days.isEmpty()) {
            return SleepDebtInfo(
                debtMinutes7d = 0,
                avgSleepMin7d = goalMinutes,
                goalMinutes = goalMinutes,
                suggestedBedtime = LocalTime.of(22, 45),
                explanationPl = "Trzymaj stałą porę snu, aby wspierać rytm dobowy."
            )
        }

        val totalDeficit = recent7Days.sumOf { goalMinutes - it.sleepDurationMin }
        val debtMin = totalDeficit.coerceAtLeast(0)
        val avgSleep = recent7Days.map { it.sleepDurationMin }.average().roundToInt()

        // Średnia pora pobudki z ostatnich 7 dni
        val avgWakeMin = recent7Days.map { it.wakeTimeMin }.average().roundToInt().coerceIn(300, 600)
        // Ile dodatkowego snu warto dziś dołożyć (bez nierealistycznego spania o 19:00)
        val recoveryBonusMin = (debtMin * 0.45).roundToInt().coerceIn(0, 60)
        val desiredSleepTonight = goalMinutes + recoveryBonusMin + 15 // +15 min na zaśnięcie

        val rawBedtimeMin = (avgWakeMin - desiredSleepTonight + 24 * 60) % (24 * 60)
        // Zaokrąglamy do 5 minut
        val roundedBedtimeMin = ((rawBedtimeMin + 2) / 5) * 5 % (24 * 60)
        val suggestedBedtime = LocalTime.of(roundedBedtimeMin / 60, roundedBedtimeMin % 60)

        val explanation = when {
            debtMin >= 90 -> "Masz ok. ${formatDurationPl(debtMin)} długu sennego z ostatniego tygodnia. " +
                "Położenie się około ${formatTime(suggestedBedtime)} pomoże bezpiecznie nadrobić zaległości."
            debtMin >= 30 -> "Niewielki dług senny (${formatDurationPl(debtMin)} w 7 dni). " +
                "Zacznij wyciszać się ok. ${formatTime(suggestedBedtime)}."
            else -> "Brak długu sennego! Utrzymaj stałą porę snu około ${formatTime(suggestedBedtime)}."
        }

        return SleepDebtInfo(
            debtMinutes7d = debtMin,
            avgSleepMin7d = avgSleep,
            goalMinutes = goalMinutes,
            suggestedBedtime = suggestedBedtime,
            explanationPl = explanation
        )
    }

    companion object {
        fun formatDurationPl(minutes: Int): String {
            val h = minutes / 60
            val m = minutes % 60
            return when {
                h > 0 && m > 0 -> "${h}h ${m}m"
                h > 0 -> "${h}h"
                else -> "${m} min"
            }
        }

        fun formatTime(time: LocalTime): String =
            String.format("%02d:%02d", time.hour, time.minute)
    }
}
